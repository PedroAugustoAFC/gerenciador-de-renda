# finance/services/candidate_generator.py
"""
Candidate generator rules for the finance app.

Exports:
- generate_candidates_from_report(report, cfg=None)
- generate_cut_category_candidates(report, cfg)
- generate_review_recurring_candidates(report, cfg)
- generate_check_transaction_candidates(report, cfg)
- generate_boost_meta_candidates(report, cfg)
- generate_increase_savings_candidate(report, cfg)

Candidate format (dict) example:
{
  "candidate_id": "uuid",
  "type": "cut_category",
  "category_norm": "saude",
  "pct": 0.393,
  "score_base": 0.9,
  "template": "cut_category",
  "tx_snapshot": {...}  # optional, when tx referenced
}
"""
from datetime import datetime
from statistics import median
from decimal import Decimal
import uuid
import math
from typing import Dict, Any, List, Optional

# Default thresholds/config
DEFAULT_CFG = {
    "CUT_CATEGORY_PCT": 0.30, # 0.30
    "CUT_CATEGORY_TOPK": 3,
    "RECURRING_MIN_AMOUNT": 50.0, # 50.0
    "OUTLIER_MED_MULT": 3.0,
    "OUTLIER_ABS_THRESHOLD": 500.0,
    "META_PERCENT_THRESHOLD": 0.5,
    "META_MONTHS_THRESHOLD": 6,
    "SAVING_RATE_THRESHOLD": 0.10
}

# ----------------- Helpers -----------------
def _ensure_period_end_dt(report: Dict[str, Any]) -> datetime:
    pe = report.get("period_end")
    if isinstance(pe, str):
        try:
            return datetime.fromisoformat(pe)
        except Exception:
            # try date-only
            return datetime.fromisoformat(pe + "T00:00:00")
    if isinstance(pe, datetime):
        return pe
    raise ValueError("report['period_end'] must be ISO string or datetime")

def _months_between(a: datetime, b: datetime) -> int:
    """Return months from a to b (b - a) as integer (can be negative)."""
    return (b.year - a.year) * 12 + (b.month - a.month)

def _to_float_safe(v) -> float:
    try:
        return float(v)
    except Exception:
        return 0.0

def _tx_snapshot_for(report: Dict[str, Any], tx_id: str) -> Optional[Dict[str, Any]]:
    for t in report.get("transactions", []):
        if t.get("id") == tx_id:
            # copy minimal fields
            return {
                "tx_id": t.get("id"),
                "date": t.get("date"),
                "amount": _to_float_safe(t.get("amount")),
                "category": t.get("category"),
                "category_display": t.get("category_display") if t.get("category_display") else None,
                "description_norm": t.get("description_norm"),
                "recurring": bool(t.get("recurring", False))
            }
    return None

def _deduplicate_candidates(cands: List[Dict[str,Any]]) -> List[Dict[str,Any]]:
    unique = {}
    out = []
    for c in cands:
        # build key from type + main identifiers
        key_parts = [c.get("type","")]
        if "category_norm" in c:
            key_parts.append(f"cat:{c['category_norm']}")
        if "tx_id" in c:
            key_parts.append(f"tx:{c['tx_id']}")
        if "meta_id" in c:
            key_parts.append(f"meta:{c['meta_id']}")
        key = "|".join(key_parts)
        if key not in unique:
            unique[key] = True
            out.append(c)
    return out

# ----------------- Rule implementations -----------------
def generate_cut_category_candidates(report: Dict[str, Any], cfg: Dict[str,Any]=None) -> List[Dict[str,Any]]:
    cfg = {**DEFAULT_CFG, **(cfg or {})}
    res = []
    total_expenses = _to_float_safe(report.get("total_expenses", 0.0)) or 1.0
    cats = report.get("categories", [])
    # sort descending by total
    sorted_cats = sorted(cats, key=lambda x: _to_float_safe(x.get("total",0.0)), reverse=True)
    topk = sorted_cats[:cfg["CUT_CATEGORY_TOPK"]]
    for c in topk:
        total = _to_float_safe(c.get("total", 0.0))
        pct = total / total_expenses if total_expenses else 0.0
        if pct >= cfg["CUT_CATEGORY_PCT"]:
            res.append({
                "candidate_id": str(uuid.uuid4()),
                "type": "cut_category",
                "category_norm": c.get("name"),
                "category_display": c.get("display") or None,
                "pct": round(pct, 3),
                "score_base": 0.9,
                "template": "cut_category"
            })
    return res

def generate_review_recurring_candidates(report: Dict[str, Any], cfg: Dict[str,Any]=None) -> List[Dict[str,Any]]:
    cfg = {**DEFAULT_CFG, **(cfg or {})}
    res = []
    for t in report.get("transactions", []):
        if t.get("recurring") and _to_float_safe(t.get("amount",0.0)) > cfg["RECURRING_MIN_AMOUNT"]:
            tx_id = t.get("id")
            snap = _tx_snapshot_for(report, tx_id)
            res.append({
                "candidate_id": str(uuid.uuid4()),
                "type": "review_recurring",
                "tx_id": tx_id,
                "amount": round(_to_float_safe(t.get("amount",0.0)), 2),
                "category_norm": t.get("category"),
                "score_base": 0.75,
                "template": "review_recurring",
                "tx_snapshot": snap
            })
    return res

def generate_check_transaction_candidates(report: Dict[str, Any], cfg: Dict[str,Any]=None) -> List[Dict[str,Any]]:
    cfg = {**DEFAULT_CFG, **(cfg or {})}
    res = []
    # group amounts by category
    cat_amounts = {}
    for t in report.get("transactions", []):
        cat = t.get("category") or "outros"
        cat_amounts.setdefault(cat, []).append(_to_float_safe(t.get("amount",0.0)))
    # compute medians
    medians = {}
    for cat, vals in cat_amounts.items():
        try:
            med = median(vals) if vals else 0.0
        except Exception:
            med = float(sum(vals)/len(vals)) if vals else 0.0
        medians[cat] = med
    # detect outliers
    for t in report.get("transactions", []):
        cat = t.get("category") or "outros"
        amt = _to_float_safe(t.get("amount",0.0))
        med = medians.get(cat, 0.0) or 0.0
        threshold = max(med * cfg["OUTLIER_MED_MULT"], med + cfg["OUTLIER_ABS_THRESHOLD"])
        if med > 0 and amt > threshold:
            tx_id = t.get("id")
            snap = _tx_snapshot_for(report, tx_id)
            res.append({
                "candidate_id": str(uuid.uuid4()),
                "type": "check_transaction",
                "tx_id": tx_id,
                "amount": round(amt, 2),
                "category_norm": cat,
                "score_base": 0.85,
                "template": "check_transaction",
                "tx_snapshot": snap
            })
    return res

def generate_boost_meta_candidates(report: Dict[str, Any], cfg: Dict[str,Any]=None) -> List[Dict[str,Any]]:
    cfg = {**DEFAULT_CFG, **(cfg or {})}
    res = []
    if not report.get("metas"):
        return res
    period_end_dt = _ensure_period_end_dt(report)
    for m in report.get("metas", []):
        # parse deadline
        dl = m.get("deadline")
        if not dl:
            continue
        try:
            dl_dt = datetime.fromisoformat(dl)
        except Exception:
            # skip invalid deadlines
            continue
        months_left = max(0, _months_between(period_end_dt, dl_dt))
        target = _to_float_safe(m.get("target", 0.0))
        acc = _to_float_safe(m.get("accumulated", 0.0))
        percent = acc / (target + 1e-9)
        if percent < cfg["META_PERCENT_THRESHOLD"] and months_left <= cfg["META_MONTHS_THRESHOLD"]:
            res.append({
                "candidate_id": str(uuid.uuid4()),
                "type": "boost_meta",
                "meta_id": m.get("id"),
                "percent": round(percent, 3),
                "months_left": int(months_left),
                "score_base": 0.8,
                "template": "boost_meta"
            })
    return res

def generate_increase_savings_candidate(report: Dict[str, Any], cfg: Dict[str,Any]=None) -> List[Dict[str,Any]]:
    cfg = {**DEFAULT_CFG, **(cfg or {})}
    sr = _to_float_safe(report.get("saving_rate", 0.0))
    res = []
    if sr < cfg["SAVING_RATE_THRESHOLD"]:
        res.append({
            "candidate_id": str(uuid.uuid4()),
            "type": "increase_savings",
            "saving_rate": round(sr, 3),
            "score_base": 0.6,
            "template": "increase_savings"
        })
    return res

# ----------------- Aggregator -----------------
def generate_candidates_from_report(report: Dict[str,Any], cfg: Dict[str,Any]=None) -> List[Dict[str,Any]]:
    """
    Master generator: runs all rule functions and returns deduplicated list of candidates.
    """
    cfg = {**DEFAULT_CFG, **(cfg or {})}
    all_cands = []
    # run each rule
    try:
        all_cands.extend(generate_cut_category_candidates(report, cfg))
    except Exception as e:
        # swallow rule error, but keep generating others
        all_cands.append({"candidate_id": str(uuid.uuid4()), "type":"error", "error":"cut_category_failed", "msg": str(e)})

    try:
        all_cands.extend(generate_review_recurring_candidates(report, cfg))
    except Exception as e:
        all_cands.append({"candidate_id": str(uuid.uuid4()), "type":"error", "error":"review_recurring_failed", "msg": str(e)})

    try:
        all_cands.extend(generate_check_transaction_candidates(report, cfg))
    except Exception as e:
        all_cands.append({"candidate_id": str(uuid.uuid4()), "type":"error", "error":"check_transaction_failed", "msg": str(e)})

    try:
        all_cands.extend(generate_boost_meta_candidates(report, cfg))
    except Exception as e:
        all_cands.append({"candidate_id": str(uuid.uuid4()), "type":"error", "error":"boost_meta_failed", "msg": str(e)})

    try:
        all_cands.extend(generate_increase_savings_candidate(report, cfg))
    except Exception as e:
        all_cands.append({"candidate_id": str(uuid.uuid4()), "type":"error", "error":"increase_savings_failed", "msg": str(e)})

    # deduplicate
    final = _deduplicate_candidates(all_cands)
    return final

# allow module-level usage
__all__ = [
    "generate_candidates_from_report",
    "generate_cut_category_candidates",
    "generate_review_recurring_candidates",
    "generate_check_transaction_candidates",
    "generate_boost_meta_candidates",
    "generate_increase_savings_candidate",
    "DEFAULT_CFG"
]
