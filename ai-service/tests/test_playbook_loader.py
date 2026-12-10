import json
from pathlib import Path

import jsonschema
import pytest

from app.retrieval.playbook_loader import PlaybookLoader, PlaybookNotFoundError

ROOT_DIR = Path(__file__).resolve().parents[2]
PLAYBOOKS_DIR = ROOT_DIR / "playbooks"
CONTRACTS_DIR = ROOT_DIR / "contracts"


def test_registry_and_all_playbooks_validate_cleanly() -> None:
    loader = PlaybookLoader(PLAYBOOKS_DIR)
    cpu = loader.resolve_for_incident("HIGH_CPU", "unknown")
    disk = loader.resolve_for_incident("HIGH_DISK", "unknown")
    svc = loader.resolve_for_incident("SERVICE_DOWN", "unknown")

    assert cpu.playbook_id == "high_cpu"
    assert cpu.version == "1.0.0"
    assert disk.playbook_id == "disk_full"
    assert svc.playbook_id == "service_down"


def test_rejects_path_traversal_playbook_id() -> None:
    loader = PlaybookLoader(PLAYBOOKS_DIR)
    with pytest.raises(PlaybookNotFoundError):
        loader.get_by_id("../../etc/passwd")


def test_contract_examples_match_json_schemas() -> None:
    if not CONTRACTS_DIR.exists():
        pytest.skip("contracts/ directory not mounted inside container test context")
    req_schema = json.loads(
        (CONTRACTS_DIR / "schemas" / "analyze-request.schema.json").read_text(encoding="utf-8")
    )
    resp_schema = json.loads(
        (CONTRACTS_DIR / "schemas" / "analyze-response.schema.json").read_text(encoding="utf-8")
    )
    req_ex = json.loads(
        (CONTRACTS_DIR / "examples" / "analyze-request.json").read_text(encoding="utf-8")
    )
    resp_ex = json.loads(
        (CONTRACTS_DIR / "examples" / "analyze-response.json").read_text(encoding="utf-8")
    )
    jsonschema.validate(instance=req_ex, schema=req_schema)
    jsonschema.validate(instance=resp_ex, schema=resp_schema)
