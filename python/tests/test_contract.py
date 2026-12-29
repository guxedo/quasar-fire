"""Runs the cases shared by the three implementations (contract/cases.json)."""

import json
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

from quasar.api import create_app
from quasar.errors import UndeterminedError
from quasar.location import get_location
from quasar.message import get_message

CASES = json.loads(
    (Path(__file__).parents[2] / "contract" / "cases.json").read_text("utf-8")
)


def cases(section: str):
    return pytest.mark.parametrize("case", CASES[section], ids=lambda c: c["name"])


@cases("location")
def test_location(case):
    if case["expected"] is None:
        with pytest.raises(UndeterminedError):
            get_location(*case["distances"])
        return
    expected = (case["expected"]["x"], case["expected"]["y"])
    tolerance = case.get("tolerance", 0.01)
    assert get_location(*case["distances"]) == pytest.approx(expected, abs=tolerance)


@cases("message")
def test_message(case):
    if case["expected"] is None:
        with pytest.raises(UndeterminedError):
            get_message(*case["messages"])
    else:
        assert get_message(*case["messages"]) == case["expected"]


@cases("http")
def test_http(case):
    client = TestClient(create_app())
    for step in case["steps"]:
        response = client.request(step["method"], step["path"], json=step.get("body"))
        assert response.status_code == step["status"], response.text
        if step["status"] >= 400:
            assert response.json()["error"]
        if "expected" in step:
            assert response.json() == step["expected"]


def test_invalid_json():
    response = TestClient(create_app()).post(
        "/topsecret/", content="{", headers={"content-type": "application/json"}
    )
    assert response.status_code == 400
    assert response.json()["error"]
