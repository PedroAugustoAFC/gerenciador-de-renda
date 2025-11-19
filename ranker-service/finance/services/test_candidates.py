# test_candidates.py
from report_builder import build_and_validate_report
from candidate_generator import generate_candidates_from_report
import json

raw_report = {
    "user_id": 1,
    "period_start": "2025-03-11",
    "period_end": "2025-04-09",
    "transactions": [
        {"id":"1-0-0", "date":"2025-03-11", "amount":46.30, "category":"Outros", "description":"Pequena compra"},
        {"id":"1-0-1", "date":"2025-03-18", "amount":249.54, "category":"Saude", "description":"Plano mensal", "recurring": True},
        {"id":"1-0-2", "date":"2025-04-03", "amount":1863.77, "category":"Saude", "description":"Procedimento caro"}
    ],
    "revenues": [
        {"id":"r1", "date":"2025-03-25", "amount":990.66, "source":"Investimentos"},
        {"id":"r2", "date":"2025-03-19", "amount":980.50, "source":"Salario"}
    ],
    "metas": [
        {"id":"m1", "name":"Curso", "target":1894.03, "accumulated":211.96, "deadline":"2026-02-07"}
    ],
}

report = build_and_validate_report(report=raw_report, generate_candidates=False)
cands = generate_candidates_from_report(report)
print(json.dumps(cands, indent=2, ensure_ascii=False))
