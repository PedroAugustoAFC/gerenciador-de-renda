# finance/services/ranker_service.py
"""
FastAPI service to load a trained LGBMRanker, compute features for candidates,
predict scores and (optionally) compute top features per-candidate via SHAP.

Improvements in this version:
 - Robust SHAP handling with fallback to feature_importances_
 - Ensure category_display is human-friendly
 - Round numeric outputs for frontend
 - Add score_norm scaled 0-100 per report
 - Standardize top_features entries to have 'feature' and 'shap_value' floats
"""

from fastapi import FastAPI, HTTPException, Request
from pydantic import BaseModel
from typing import List, Dict, Any, Optional
import joblib
import os
import numpy as np
import pandas as pd
import traceback
import uuid
import math

# try to import shap, but make it optional
try:
    import shap
    SHAP_AVAILABLE = True
except Exception:
    SHAP_AVAILABLE = False

# import render templates
try:
    from finance.services.templates import render_candidate
except Exception:
    # fallback if running from project root
    from templates import render_candidate

# import your project's modules
try:
    from finance.services.report_builder import build_and_validate_report
except Exception:
    from report_builder import build_and_validate_report

try:
    from finance.services.candidate_generator import generate_candidates_from_report
except Exception:
    from candidate_generator import generate_candidates_from_report

# ---------- Config ----------
MODEL_PATHS = ['ranker_model_updated.joblib', 'ranker_model.joblib', 'ranker_model.joblib.gz']
DEFAULT_SHAP_TOP_K = 5    # smaller by default (adjustable by request)
EPS = 1e-9

# ---------- Load model ----------
def load_ranker_model():
    for p in MODEL_PATHS:
        if os.path.exists(p):
            try:
                m = joblib.load(p)
                return m, p
            except Exception:
                continue
    return None, None

RANKER_MODEL, RANKER_MODEL_PATH = load_ranker_model()
if RANKER_MODEL is None:
    print("Warning: ranker model not found. Put 'ranker_model_updated.joblib' or 'ranker_model.joblib' in the working dir.")
else:
    print("Loaded ranker model from:", RANKER_MODEL_PATH)

# ---------- FastAPI app ----------
app = FastAPI(title="Finance Ranker Service", version="0.2")

@app.get("/health")
def health():
    return {
        "status": "ok",
        "model_loaded": bool(RANKER_MODEL),
        "shap_available": SHAP_AVAILABLE
    }

# ---------- Pydantic input model (loose) ----------
class RankRequest(BaseModel):
    report: Dict[str, Any]
    shap_top_k: Optional[int] = DEFAULT_SHAP_TOP_K

# ---------- Helper functions ----------
def _safe_float(v):
    try:
        return float(v)
    except Exception:
        return 0.0

def _pretty_category_display(cat_norm: Optional[str]) -> Optional[str]:
    if not cat_norm:
        return None
    # replace underscores, strip, title-case
    s = str(cat_norm).strip().replace("_", " ")
    return s.title()

def _prepare_report(report: Dict[str,Any], generate_candidates_if_missing: bool=True) -> Dict[str,Any]:
    """
    Use report_builder to normalize report. If candidates empty and generate_candidates_if_missing True,
    call candidate_generator. Returns normalized report.
    """
    report_norm = build_and_validate_report(report=report, generate_candidates=False)
    if generate_candidates_if_missing and (not report_norm.get("candidates")):
        try:
            cands = generate_candidates_from_report(report_norm)
            report_norm['candidates'] = cands
        except Exception as e:
            report_norm['candidates'] = report_norm.get('candidates', [])
            report_norm['_candidate_generator_error'] = str(e)
    return report_norm

def _build_features_df(report: Dict[str,Any], candidates: List[Dict[str,Any]]) -> pd.DataFrame:
    """
    Build a DataFrame of features for each candidate. Mirrors training pipeline.
    """
    total_expenses = _safe_float(report.get('total_expenses', 0.0))
    total_revenues = _safe_float(report.get('total_revenues', 0.0))
    saving_rate = _safe_float(report.get('saving_rate', 0.0))
    n_transactions = len(report.get('transactions', []))
    cat_map = {c.get('name'): _safe_float(c.get('total', 0.0)) for c in report.get('categories', [])}

    rows = []
    for c in candidates:
        cand_id = c.get('candidate_id') or str(uuid.uuid4())
        cand_type = c.get('type') or 'unknown'
        pct = _safe_float(c.get('pct', 0.0))
        amount = _safe_float(c.get('amount', c.get('candidate_amount', 0.0)))
        score_base = _safe_float(c.get('score_base', 0.0))
        meta_percent = _safe_float(c.get('percent', c.get('meta_percent', 0.0)))
        months_left = c.get('months_left', c.get('meta_months_left', None))

        # normalize months_left
        try:
            if months_left is None:
                months_left_clean = np.nan
                months_left_missing = True
            else:
                ml = int(months_left)
                if ml < 0:
                    months_left_clean = np.nan
                    months_left_missing = True
                else:
                    months_left_clean = float(ml)
                    months_left_missing = False
        except Exception:
            months_left_clean = np.nan
            months_left_missing = True

        candidate_saving_rate = _safe_float(c.get('saving_rate', saving_rate))

        tx_snap = c.get('tx_snapshot') or {}
        tx_amount = _safe_float(tx_snap.get('amount', amount))
        tx_recurring = bool(tx_snap.get('recurring', c.get('tx_recurring', c.get('recurring', False))))
        tx_date = tx_snap.get('date') or None

        tx_age_days = 0.0
        if tx_date:
            try:
                from datetime import datetime
                dt = datetime.fromisoformat(tx_date)
                now = datetime.fromisoformat(report.get('period_end')) if report.get('period_end') else datetime.now()
                tx_age_days = (now - dt).days
            except Exception:
                tx_age_days = 0.0

        cat_norm = (c.get('category_norm') or c.get('category') or "").strip().lower()

        category_total = cat_map.get(cat_norm, None)
        if category_total is None or category_total == 0.0:
            if pct and pct > 0:
                category_total = total_expenses * pct
            else:
                category_total = amount if amount > 0 else 0.0

        candidate_amount_log1p = math.log1p(max(0.0, amount))
        candidate_amount_norm = amount / (total_expenses + EPS)
        candidate_over_category = amount / (category_total + EPS)
        avg_tx = total_expenses / max(1, n_transactions)
        candidate_over_avg_tx = amount / (avg_tx + EPS)

        row = {
            "candidate_id": cand_id,
            "candidate_type": cand_type,
            "score_base": score_base,
            "pct_category": round(pct, 6),
            "candidate_amount": round(amount, 2),
            "candidate_amount_log1p": candidate_amount_log1p,
            "candidate_amount_norm": candidate_amount_norm,
            "candidate_saving_rate": candidate_saving_rate,
            "meta_percent": round(meta_percent, 6),
            "meta_months_left_clean": months_left_clean if not math.isnan(months_left_clean or np.nan) else np.nan,
            "meta_months_left_missing": int(bool(months_left_missing)),
            "tx_amount": round(tx_amount, 2),
            "tx_recurring": int(bool(tx_recurring)),
            "tx_age_days": float(tx_age_days),
            "candidate_over_category": candidate_over_category,
            "candidate_over_avg_tx": candidate_over_avg_tx,
            "category_total": round(category_total, 2),
            "total_expenses": round(total_expenses, 2),
            "total_revenues": round(total_revenues, 2),
            "saving_rate": round(saving_rate, 6),
            "n_transactions": int(n_transactions)
        }
        rows.append(row)

    df_feat = pd.DataFrame(rows)
    if 'candidate_type' in df_feat.columns:
        df_feat['candidate_type_enc'] = pd.Categorical(df_feat['candidate_type']).codes
    df_feat['tx_age_days_clip'] = df_feat['tx_age_days'].clip(0, 365*5)
    df_feat['tx_age_log1p'] = np.log1p(df_feat['tx_age_days_clip'])
    df_feat = df_feat.fillna(0.0)
    return df_feat

def _predict_scores_and_rank(df_feat: pd.DataFrame, top_n: Optional[int]=None):
    """
    Predict using the loaded RANKER_MODEL, return DataFrame with 'score' column.
    """
    if RANKER_MODEL is None:
        raise RuntimeError("Ranker model not loaded in the service.")
    possible_features = [
        'score_base', 'pct_category', 'candidate_amount', 'candidate_amount_log1p',
        'candidate_amount_norm', 'candidate_saving_rate', 'meta_percent',
        'meta_months_left_clean', 'meta_months_left_missing', 'tx_age_log1p',
        'candidate_over_category', 'candidate_over_avg_tx', 'category_total',
        'total_expenses', 'total_revenues', 'saving_rate', 'n_transactions',
        'candidate_type_enc'
    ]
    feat_cols = [c for c in possible_features if c in df_feat.columns]
    X = df_feat[feat_cols].astype(float).values
    try:
        preds = RANKER_MODEL.predict(X)
    except Exception:
        preds = RANKER_MODEL.predict(pd.DataFrame(X, columns=feat_cols))
    df_out = df_feat.copy()
    df_out['score'] = preds.astype(float)
    # compute normalized score 0-100 (min-max per report)
    min_s = float(df_out['score'].min())
    max_s = float(df_out['score'].max())
    if max_s > min_s:
        df_out['score_norm'] = ((df_out['score'] - min_s) / (max_s - min_s)) * 100.0
    else:
        df_out['score_norm'] = 100.0  # all equal -> full
    # rounding
    df_out['score'] = df_out['score'].astype(float)
    df_out['score_norm'] = df_out['score_norm'].astype(float)
    df_out = df_out.sort_values('score', ascending=False).reset_index(drop=True)
    if top_n:
        df_out = df_out.head(top_n).copy()
    return df_out, feat_cols

def _compute_shap_top_features(df_out: pd.DataFrame, feat_cols: List[str], top_k:int=5) -> Dict[str, List[Dict[str,Any]]]:
    """
    Compute SHAP values for the top candidates (limited).
    Returns mapping candidate_id -> list of {"feature":..., "shap_value":...}
    """
    result = {}
    # prepare default fallback (feature_importances_)
    importances = getattr(RANKER_MODEL, 'feature_importances_', None)

    if not SHAP_AVAILABLE:
        # fallback: return top features by importance (as shap_value surrogate)
        if importances is None:
            for _, r in df_out.iterrows():
                result[r['candidate_id']] = []
            return result
        # map importances to features
        idx_sorted = np.argsort(importances)[::-1][:top_k]
        for _, r in df_out.iterrows():
            feats = []
            for i in idx_sorted:
                feats.append({"feature": feat_cols[i], "shap_value": round(float(importances[i]), 6)})
            result[r['candidate_id']] = feats
        return result

    # SHAP available: try to compute, but guard for errors
    try:
        expl = shap.TreeExplainer(RANKER_MODEL)
        X_mat = df_out[feat_cols].astype(float)
        shap_vals = expl.shap_values(X_mat)
        # shap_values can be list (for multiclass) or array. For trees often returns array.
        if isinstance(shap_vals, list):
            shap_vals = shap_vals[0]
        shap_vals = np.array(shap_vals)
        # safety: shape checks
        if shap_vals.shape[0] != X_mat.shape[0]:
            # unexpected shape -> fallback to importances
            raise RuntimeError("unexpected shap_values shape")
        for i, row in df_out.iterrows():
            vals = shap_vals[i]
            pairs = list(zip(feat_cols, vals))
            pairs_sorted = sorted(pairs, key=lambda x: abs(x[1]), reverse=True)[:top_k]
            feats = []
            for f, v in pairs_sorted:
                # round shap values for display
                feats.append({"feature": f, "shap_value": round(float(v), 6)})
            result[row['candidate_id']] = feats
        return result
    except Exception:
        # fallback to importances if SHAP compute fails
        if importances is None:
            for _, r in df_out.iterrows():
                result[r['candidate_id']] = []
            return result
        idx_sorted = np.argsort(importances)[::-1][:top_k]
        for _, r in df_out.iterrows():
            feats = []
            for i in idx_sorted:
                feats.append({"feature": feat_cols[i], "shap_value": round(float(importances[i]), 6)})
            result[r['candidate_id']] = feats
        return result

# ---------- API endpoint ----------
@app.post("/rank")
async def rank(request: Request):
    """
    Endpoint tolerante: aceita tanto {"report": {...}, "shap_top_k": N} quanto o report cru {...}.
    Também aceita shap_top_k via query string.
    """
    try:
        payload = await request.json()

        # Detect payload shape
        if isinstance(payload, dict) and "report" in payload:
            raw_report = payload.get("report") or {}
            shap_top_k = int(payload.get("shap_top_k", DEFAULT_SHAP_TOP_K) or DEFAULT_SHAP_TOP_K)
        else:
            # payload is the report itself (or something else)
            raw_report = payload or {}
            # try shap_top_k inside payload (if user put it there), else from query param, else default
            if isinstance(payload, dict) and "shap_top_k" in payload:
                shap_top_k = int(payload.get("shap_top_k", DEFAULT_SHAP_TOP_K) or DEFAULT_SHAP_TOP_K)
            else:
                # try query param fallback
                q_stk = request.query_params.get("shap_top_k")
                shap_top_k = int(q_stk) if q_stk is not None else DEFAULT_SHAP_TOP_K

        # normalize + generate candidates if missing
        report = _prepare_report(raw_report, generate_candidates_if_missing=True)
        candidates = report.get('candidates', []) or []

        if not candidates:
            return {"report_id": report.get('report_id'), "candidates": [], "warning": "no candidates generated"}

        # Ensure each candidate has readable category_display and rounded core numeric fields
        for c in candidates:
            # category_display (never leave None for category-type candidates later; best-effort here)
            cat_display = c.get('category_display') or _pretty_category_display(c.get('category_norm') or c.get('category'))
            c['category_display'] = cat_display
            # round numeric fields (if present)
            if 'amount' in c:
                try:
                    c['amount'] = round(float(c['amount']), 2)
                except Exception:
                    c['amount'] = c.get('amount')
            if 'pct' in c:
                try:
                    c['pct'] = round(float(c['pct']), 6)
                except Exception:
                    pass
            if 'percent' in c:
                try:
                    c['percent'] = round(float(c['percent']), 6)
                except Exception:
                    pass

        # 2) build features df
        df_feat = _build_features_df(report, candidates)

        # 3) predict & rank
        df_all_scored, feat_cols = _predict_scores_and_rank(df_feat, top_n=None)

        # compute SHAP for top candidates only (limit)
        top_n_for_shap = min(max(10, int(shap_top_k) * 2), 200)
        top_for_shap_df = df_all_scored.head(top_n_for_shap)
        shap_map = _compute_shap_top_features(top_for_shap_df, feat_cols, top_k=int(shap_top_k))

        # build output: include original candidate fields and friendly messages
        out = []
        for rank_idx, row in df_all_scored.reset_index(drop=True).iterrows():
            cid = row['candidate_id']
            orig = next((c for c in candidates if c.get('candidate_id') == cid), {})

            # shape top_features for this candidate
            top_features = shap_map.get(cid, []) or []
            tf_clean = []
            for tf in top_features:
                feat_name = tf.get('feature') or tf.get('feature_name') or str(tf.get('feature_name', ''))
                shap_val = tf.get('shap_value', tf.get('importance', 0.0))
                try:
                    shap_val = float(shap_val)
                except Exception:
                    shap_val = 0.0
                tf_clean.append({"feature": feat_name, "shap_value": round(shap_val, 6)})

            score = float(row.get('score', 0.0))
            score_norm = float(row.get('score_norm', 0.0))

            # attach score_norm also to candidate object for frontend use (rounded)
            orig_with_norm = dict(orig) if isinstance(orig, dict) else {}
            orig_with_norm['score_norm'] = round(score_norm, 2)

            # message rendering (uses finance/services/templates.render_candidate)
            try:
                messages = render_candidate(orig_with_norm, tf_clean, report, style='short')
                msg_short = messages.get('message_short')
                msg_detail = messages.get('message_detail')
            except Exception:
                msg_short = None
                msg_detail = None

            item = {
                "candidate_id": cid,
                "type": row.get('candidate_type', orig.get('type')),
                "score": round(score, 6),
                "score_norm": round(score_norm, 2),
                "rank": int(rank_idx) + 1,
                "top_features": tf_clean,
                "candidate": orig_with_norm,
                "message_short": msg_short,
                "message_detail": msg_detail
            }
            out.append(item)

        return {"report_id": report.get('report_id'), "n_candidates": len(out), "candidates": out}
    except Exception as e:
        traceback_str = traceback.format_exc()
        raise HTTPException(status_code=500, detail={"error": str(e), "trace": traceback_str})
