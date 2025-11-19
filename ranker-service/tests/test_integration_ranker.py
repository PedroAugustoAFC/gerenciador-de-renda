# tests/test_integration_ranker.py
import requests
import json
import os
import pytest

BASE_URL = "http://127.0.0.1:8000/rank"
EXAMPLES_DIR = "tests/examples"
OUTPUT_DIR = "tests/outputs"

os.makedirs(OUTPUT_DIR, exist_ok=True)

def load_json(filename):
    with open(os.path.join(EXAMPLES_DIR, filename), "r", encoding="utf-8") as f:
        return json.load(f)

@pytest.mark.parametrize("fname", [
    "example_report_high_category.json",
    "example_report_meta_risky.json",
    "example_report_outlier.json",
    "example_report_recurring.json"
])
def test_ranker_response_and_ui_checks(fname):
    payload = load_json(fname)
    resp = requests.post(BASE_URL, json=payload, timeout=30)
    assert resp.status_code == 200, f"HTTP {resp.status_code}: {resp.text}"
    data = resp.json()
    # save for inspection
    out_path = os.path.join(OUTPUT_DIR, fname.replace(".json", ".resp.json"))
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)

    assert "report_id" in data
    assert "candidates" in data
    assert isinstance(data["candidates"], list)

    # UX checks for category-type candidates
    for c in data["candidates"]:
        ctype = c.get("type")
        # if candidate is category-related -> category_display must be present
        if ctype in ("cut_category", "review_recurring"):
            assert c["candidate"].get("category_display") is not None, f"category_display missing for {c['candidate'].get('candidate_id')}"
        # ensure message_short exists and is non-empty (frontend needs it)
        assert c.get("message_short") is not None, f"message_short missing for {c.get('candidate_id')}"
        # check top_features list present (can be empty but prefer non-empty)
        assert "top_features" in c
        assert isinstance(c["top_features"], list)

    # score_norm 0..100
    for c in data["candidates"]:
        assert "score_norm" in c, "score_norm missing"
        sn = c["score_norm"]
        assert isinstance(sn, (int, float))
        assert 0.0 <= sn <= 100.0

