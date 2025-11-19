# finance/services/report_builder.py
"""
Funções para construir e validar o objeto `report` que será enviado ao pipeline de candidates e ranker.
- Normaliza categorias e descrições.
- Converte strings de datas para datetime.
- Calcula aggregates (categories totals, total_expenses, total_revenues, saving_rate).
- Gera transactions_sample (top-N + amostra).
- Tenta chamar candidate_generator.generate_candidates_from_report(report) se o módulo existir.
"""

from typing import List, Dict, Any, Optional
from datetime import datetime, date
from decimal import Decimal, ROUND_HALF_UP
from unidecode import unidecode
import random
import re
import uuid
import math

DEFAULT_SAMPLE_TOP_N = 8
DEFAULT_SAMPLE_RANDOM_N = 4


def _to_datetime(d):
    if d is None:
        return None
    if isinstance(d, (datetime, date)):
        # normalize to datetime
        return datetime(d.year, d.month, d.day)
    if isinstance(d, str):
        # Accept YYYY-MM-DD or full ISO
        try:
            return datetime.fromisoformat(d)
        except Exception:
            # try fallback formats
            for fmt in ("%Y-%m-%d", "%Y/%m/%d"):
                try:
                    return datetime.strptime(d, fmt)
                except Exception:
                    pass
            raise
    raise TypeError("Unsupported date type: %r" % (type(d),))


def _normalize_category(cat: Optional[str]) -> str:
    """Normaliza para ascii-lowercase sem acentos"""
    if not cat:
        return "outros"
    s = str(cat).strip().lower()
    s = unidecode(s)
    s = re.sub(r"\s+", "_", s)
    s = re.sub(r"[^a-z0-9_]", "", s)
    return s or "outros"


def _pretty_display_from_norm(norm: Optional[str]) -> Optional[str]:
    if not norm:
        return None
    try:
        return str(norm).strip().replace("_", " ").title()
    except Exception:
        return None


def _normalize_description(desc: Optional[str]) -> str:
    if not desc:
        return ""
    s = str(desc).strip().lower()
    s = unidecode(s)
    s = re.sub(r"[^a-z0-9\s]", " ", s)
    s = re.sub(r"\s+", "_", s).strip("_")
    return s or ""


def _safe_float(v):
    try:
        return float(v)
    except Exception:
        return 0.0


def build_and_validate_report(
    report: Optional[Dict[str, Any]] = None,
    *,
    report_id: Optional[str] = None,
    user_id: Optional[int] = None,
    period_start: Optional[str] = None,
    period_end: Optional[str] = None,
    transactions: Optional[List[Dict[str, Any]]] = None,
    revenues: Optional[List[Dict[str, Any]]] = None,
    metas: Optional[List[Dict[str, Any]]] = None,
    categories: Optional[List[Dict[str, Any]]] = None,
    sample_top_n: int = DEFAULT_SAMPLE_TOP_N,
    sample_random_n: int = DEFAULT_SAMPLE_RANDOM_N,
    generate_candidates: bool = True
) -> Dict[str, Any]:
    """
    Monta e valida um report. Retorna o report normalizado e enriquecido.
    Se possível, tenta chamar candidate_generator.generate_candidates_from_report(report)
    e adiciona 'candidates' ao report (caso o módulo exista).
    """
    # Accept full report dict or keyword args
    if report is None:
        report = {}

    # Merge provided args into report if present
    def _set_if_present(k, v):
        if v is not None and k not in report:
            report[k] = v

    _set_if_present("report_id", report_id or report.get("report_id") or str(uuid.uuid4()))
    _set_if_present("user_id", user_id or report.get("user_id"))
    _set_if_present("period_start", period_start or report.get("period_start"))
    _set_if_present("period_end", period_end or report.get("period_end"))
    _set_if_present("transactions", transactions if transactions is not None else report.get("transactions", []))
    _set_if_present("revenues", revenues if revenues is not None else report.get("revenues", []))
    _set_if_present("metas", metas if metas is not None else report.get("metas", []))
    _set_if_present("categories", categories if categories is not None else report.get("categories", []))

    # Basic required checks
    if report.get("user_id") is None:
        raise ValueError("user_id is required")

    if report.get("period_start") is None or report.get("period_end") is None:
        raise ValueError("period_start and period_end are required")

    # Parse dates
    try:
        period_start_dt = _to_datetime(report["period_start"])
        period_end_dt = _to_datetime(report["period_end"])
    except Exception as e:
        raise ValueError(f"Invalid period_start / period_end: {e}")

    report["period_start"] = period_start_dt.isoformat()
    report["period_end"] = period_end_dt.isoformat()

    # Normalize and validate transactions
    txs = report.get("transactions") or []
    seen_ids = set()
    normalized_txs = []
    for tx in txs:
        tx_id = tx.get("id") or f"{report['user_id']}-{uuid.uuid4()}"
        if tx_id in seen_ids:
            # ensure uniqueness by suffixing
            tx_id = f"{tx_id}-{uuid.uuid4().hex[:6]}"
        seen_ids.add(tx_id)

        # parse date
        tx_date = tx.get("date")
        if tx_date is None:
            raise ValueError(f"Transaction {tx_id} missing date")
        try:
            tx_date_dt = _to_datetime(tx_date)
        except Exception:
            raise ValueError(f"Transaction {tx_id} has invalid date: {tx_date}")

        amt = _safe_float(tx.get("amount", 0.0))

        # keep original/raw category for display if present
        original_cat_raw = None
        if tx.get("category") is not None:
            # caller sometimes passes human label in "category" (we'll still normalize)
            original_cat_raw = tx.get("category")
        elif tx.get("category_raw") is not None:
            original_cat_raw = tx.get("category_raw")

        cat_norm = _normalize_category(tx.get("category") or tx.get("category_norm") or (original_cat_raw or ""))
        # pretty display: prefer the original raw label when available, else pretty from normalized
        if original_cat_raw:
            try:
                category_display = str(original_cat_raw).strip().title()
            except Exception:
                category_display = _pretty_display_from_norm(cat_norm) or None
        else:
            category_display = _pretty_display_from_norm(cat_norm)

        desc_norm = tx.get("description_norm") or _normalize_description(tx.get("description") or tx.get("raw_description") or "")
        recurring = bool(tx.get("recurring", False))

        normalized_txs.append({
            "id": tx_id,
            "date": tx_date_dt.isoformat(),
            "amount": round(float(amt), 8),  # keep precision; convert to Decimal in production
            "category": cat_norm,
            "category_display": category_display,
            "description_norm": desc_norm,
            "recurring": recurring
        })

    report["transactions"] = normalized_txs

    # Revenues normalization (add source_display)
    revs = report.get("revenues") or []
    normalized_revs = []
    for r in revs:
        rid = r.get("id") or f"r-{uuid.uuid4()}"
        r_date = r.get("date") or report["period_end"]
        try:
            r_date_dt = _to_datetime(r_date)
        except Exception:
            r_date_dt = period_end_dt
        amt = _safe_float(r.get("amount", 0.0))
        source_raw = r.get("source") or r.get("source_raw")
        source_norm = _normalize_category(source_raw or r.get("source_norm") or "outros")
        source_display = str(source_raw).strip().title() if source_raw else _pretty_display_from_norm(source_norm)
        normalized_revs.append({
            "id": rid,
            "date": r_date_dt.isoformat(),
            "amount": round(float(amt), 8),
            "source_norm": source_norm,
            "source_display": source_display
        })
    report["revenues"] = normalized_revs

    # Compute categories aggregation if not provided
    cat_map: Dict[str, float] = {}
    for t in report["transactions"]:
        cat_map.setdefault(t["category"], 0.0)
        cat_map[t["category"]] += _safe_float(t["amount"])

    categories_list = report.get("categories") or []
    # If categories explicitly provided, normalize them
    if categories_list:
        normalized_cats = []
        for c in categories_list:
            if isinstance(c, dict):
                raw_name = c.get("name") or c.get("name_norm") or ""
                name = _normalize_category(raw_name)
                total = _safe_float(c.get("total", 0.0))
                # preserve provided display if present, else create pretty display
                display = c.get("display") if c.get("display") else _pretty_display_from_norm(c.get("name") or name)
            else:
                name = _normalize_category(c)
                total = 0.0
                display = _pretty_display_from_norm(name)
            normalized_cats.append({"name": name, "total": round(float(total), 8), "display": display})
        report["categories"] = normalized_cats
    else:
        # generate from transactions (include display)
        generated = []
        for k, v in cat_map.items():
            display = _pretty_display_from_norm(k)
            generated.append({"name": k, "total": round(v, 8), "display": display})
        report["categories"] = generated

    # Compute totals
    total_expenses = sum([_safe_float(t["amount"]) for t in report["transactions"]])
    total_revenues = sum([_safe_float(r["amount"]) for r in report["revenues"]])
    report["total_expenses"] = round(float(total_expenses), 8)
    report["total_revenues"] = round(float(total_revenues), 8)

    # Saving rate (safe)
    if total_revenues <= 0:
        saving_rate = 0.0
    else:
        saving_rate = (total_revenues - total_expenses) / (total_revenues + 1e-9)
    # clamp [-1.0, +inf) but keep at least 0 for UX
    report["saving_rate"] = round(float(max(saving_rate, 0.0)), 6)

    # Normalize metas (add display name)
    metas_in = report.get("metas") or []
    normalized_metas = []
    for m in metas_in:
        mid = m.get("id") or f"meta-{uuid.uuid4()}"
        raw_name = m.get("name") or m.get("name_norm") or ""
        name_norm = _normalize_description(raw_name)
        name_display = str(m.get("name")) if m.get("name") else _pretty_display_from_norm(name_norm)
        target = _safe_float(m.get("target") or m.get("goal") or 0.0)
        acc = _safe_float(m.get("accumulated") or m.get("acc") or 0.0)
        dl = m.get("deadline")
        if dl:
            try:
                dl_dt = _to_datetime(dl)
                dl_iso = dl_dt.isoformat()
            except Exception:
                dl_iso = None
        else:
            dl_iso = None
        normalized_metas.append({
            "id": mid,
            "name_norm": name_norm,
            "name_display": name_display,
            "target": round(float(target), 8),
            "accumulated": round(float(acc), 8),
            "deadline": dl_iso
        })
    report["metas"] = normalized_metas

    # transactions_sample: top-N by amount + a random sample (avoid duplicates)
    txs_sorted = sorted(report["transactions"], key=lambda x: abs(x["amount"]), reverse=True)
    top = txs_sorted[:sample_top_n]
    remaining = [t for t in report["transactions"] if t not in top]
    random.shuffle(remaining)
    sample_random = remaining[:sample_random_n]
    sample = top + sample_random
    report["transactions_sample"] = sample

    # Validate categories sum vs total_expenses (tolerance)
    cats_sum = sum([_safe_float(c.get("total", 0.0)) for c in report["categories"]])
    if not math.isclose(cats_sum, report["total_expenses"], rel_tol=1e-3, abs_tol=0.01):
        # If discrepancy, prefer computed cat_map totals (ensure display present)
        computed = []
        for k, v in cat_map.items():
            computed.append({"name": k, "total": round(v, 8), "display": _pretty_display_from_norm(k)})
        report["categories"] = computed

    # Ensure candidates list exists (generated by rules later)
    report.setdefault("candidates", [])

    # Call candidate generator if available AND requested
    if generate_candidates:
        try:
            # import local candidate generator module (should expose generate_candidates_from_report)
            from finance.services import candidate_generator
            # candidate_generator should accept the normalized report dict and return a list
            gen = getattr(candidate_generator, "generate_candidates_from_report", None)
            if callable(gen):
                try:
                    report["candidates"] = gen(report)
                except Exception as e:
                    # generator failed at runtime; keep empty candidates but don't crash the builder
                    report["candidates"] = report.get("candidates", [])
                    report["_candidate_generator_error"] = str(e)
            else:
                # no suitable function; leave candidates as-is
                report["candidates"] = report.get("candidates", [])
        except ImportError:
            # module not available yet; return report without candidates
            report["candidates"] = report.get("candidates", [])
        except Exception as e:
            report["_candidate_generator_error"] = str(e)

    # final housekeeping: ensure report_id present
    if not report.get("report_id"):
        report["report_id"] = str(uuid.uuid4())

    return report
