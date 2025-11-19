# finance/services/templates.py

from typing import Dict, Any, List

def _fmt_money(v):
    try:
        return f"R$ {float(v):,.2f}"
    except Exception:
        return f"R$ {v}"

def _fmt_pct(v):
    try:
        return f"{float(v)*100:.1f}%"
    except Exception:
        try:
            return f"{float(v):.1f}%"
        except Exception:
            return str(v)

def _top_sign_str(top_features: List[Dict], limit=3):
    # returns short string like: "pct_category (+0.096), total_revenues (+0.030)"
    parts = []
    for tf in (top_features or [])[:limit]:
        name = tf.get("feature") or tf.get("feature_name") or ""
        val = tf.get("shap_value", tf.get("importance", 0.0))
        try:
            valf = float(val)
            parts.append(f"{name} ({valf:+.3f})")
        except Exception:
            parts.append(f"{name} ({val})")
    return ", ".join(parts)

def render_candidate(candidate: Dict[str, Any], top_features: List[Dict[str, Any]], report: Dict[str, Any], style: str = "short") -> Dict[str, str]:
    """
    Returns {'message_short': str, 'message_detail': str}
    Candidate is expected to already have category_display, meta_name_display etc when possible.
    This function is careful to not mutate external strings and avoids accidental concatenation loops.
    """
    ctype = candidate.get("type", "unknown")
    cat = candidate.get("category_display") or candidate.get("category_norm") or None
    pct = candidate.get("pct")
    cat_total = candidate.get("category_total") or candidate.get("category_amount") or None
    score_norm = candidate.get("score_norm", None)

    conf_str = ""
    if score_norm is not None:
        try:
            conf = float(score_norm)
            conf_str = f" Confiança: {int(round(conf))}/100."
        except Exception:
            conf_str = ""

    # common signals text
    signals = _top_sign_str(top_features, limit=3)
    if signals:
        signals_text = f" Principais sinais: {signals}"
    else:
        signals_text = ""

    # hand-crafted templates per type
    if ctype == "cut_category":
        cat_name = cat or (candidate.get("category_norm") or "").replace("_", " ").title()
        short = f"Reduzir gastos em {cat_name} ({(pct*100):.1f}%)" if pct is not None else f"Reduzir gastos em {cat_name}"
        # amount to display: try to get category_total from candidate or report
        amount_str = None
        if cat_total:
            amount_str = _fmt_money(cat_total)
        else:
            # try to deduce from report categories if possible
            for rc in report.get("categories", []):
                if rc.get("name") == (candidate.get("category_norm") or candidate.get("category")):
                    amount_str = _fmt_money(rc.get("total"))
                    break
        if amount_str:
            detail = (f"A categoria **{cat_name}** representa **{(pct*100):.1f}%** das suas despesas neste período ({amount_str}). "
                      "Recomendações: rever compras pontuais, negociar contratos ou reduzir recorrências." +
                      conf_str + signals_text)
        else:
            detail = (f"A categoria **{cat_name}** representa **{(pct*100):.1f}%** das suas despesas neste período. "
                      "Recomendações: rever compras pontuais, negociar contratos ou reduzir recorrências." +
                      conf_str + signals_text)
        return {"message_short": short, "message_detail": detail}

    if ctype == "review_recurring":
        tx = candidate.get("tx_snapshot") or {}
        amount = candidate.get("amount") or tx.get("amount")
        date = tx.get("date") or candidate.get("date")
        cat_name = cat or (tx.get("category") or "").replace("_", " ").title()
        short = f"Revisar assinatura: {cat_name} — { _fmt_money(amount) if amount is not None else '' }"
        detail = (f"Encontrada assinatura recorrente **{cat_name}** de { _fmt_money(amount) if amount is not None else 'valor desconhecido' } "
                  f"(transação em {date}). Verifique se ainda utiliza o serviço; alternativas: plano mais barato ou cancelar."
                  + conf_str + signals_text)
        return {"message_short": short, "message_detail": detail}

    if ctype == "boost_meta":
        mid = candidate.get("meta_id")
        meta_name = candidate.get("meta_name_display") or (candidate.get("meta_name") or mid)
        percent = candidate.get("percent") or candidate.get("meta_percent")
        months_left = candidate.get("months_left") or candidate.get("meta_months_left")
        short = f"Acelerar meta: {meta_name} — {((percent or 0.0)*100):.1f}% atingido"
        detail = (f"Meta **{meta_name}** com prazo em {months_left} meses está com **{((percent or 0.0)*100):.1f}%** atingida. "
                  "Sugestão: aumentar aporte mensal ou rever objetivo." + conf_str + signals_text)
        return {"message_short": short, "message_detail": detail}

    if ctype == "increase_savings":
        sr = candidate.get("saving_rate")
        short = f"Aumentar poupança — taxa atual {(sr*100) if sr is not None else 0:.1f}%"
        detail = (f"Sua taxa de poupança atual é {(sr*100) if sr is not None else 0:.1f}%. Para melhorar resiliência financeira, "
                  "considere rever gastos em categorias altas ou automatizar transferências mensais para poupança." + conf_str)
        return {"message_short": short, "message_detail": detail}

    # generic fallback
    short = candidate.get("title") or f"Sugestão: {candidate.get('type')}"
    detail = f"Detalhes: {candidate}. {conf_str} {signals_text}"
    return {"message_short": short, "message_detail": detail}
