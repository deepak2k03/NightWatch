import json
import re
from dataclasses import dataclass
from pathlib import Path

import yaml

SAFE_ID_RE = re.compile(r"^[a-zA-Z0-9_-]{1,64}$")
FRONTMATTER_RE = re.compile(r"^---\s*\n(.*?)\n---\s*\n(.*)$", re.DOTALL)


@dataclass(frozen=True)
class PlaybookDocument:
    playbook_id: str
    version: str
    title: str
    description: str
    supported_incident_types: tuple[str, ...]
    content: str
    last_updated: str


class PlaybookNotFoundError(Exception):
    pass


class PlaybookLoader:
    """Deterministic playbook registry loader without vector search for MVP."""

    def __init__(self, playbooks_dir: str | Path) -> None:
        self.base_dir = Path(playbooks_dir).resolve()
        self.registry_path = self.base_dir / "registry.json"
        self._registry = self._load_and_validate_registry()

    def _load_and_validate_registry(self) -> dict:
        if not self.registry_path.exists():
            raise FileNotFoundError(f"Playbook registry not found at {self.registry_path}")
        data = json.loads(self.registry_path.read_text(encoding="utf-8"))
        for entry in data.get("playbooks", []):
            pb_path = (self.base_dir / entry["path"]).resolve()
            if not pb_path.is_relative_to(self.base_dir) or not pb_path.exists():
                raise FileNotFoundError(f"Registered playbook missing: {entry['path']}")
            meta, _ = self._parse_markdown(pb_path)
            if meta.get("id") != entry["id"] or str(meta.get("version")) != str(entry["version"]):
                raise ValueError(
                    f"Playbook metadata mismatch in {entry['path']}: "
                    f"expected {entry['id']}@{entry['version']}, "
                    f"found {meta.get('id')}@{meta.get('version')}"
                )
        return data

    def _parse_markdown(self, path: Path) -> tuple[dict, str]:
        raw = path.read_text(encoding="utf-8")
        match = FRONTMATTER_RE.match(raw)
        if not match:
            raise ValueError(f"Missing YAML frontmatter in playbook {path}")
        meta = yaml.safe_load(match.group(1)) or {}
        body = match.group(2).strip()
        return meta, body

    def resolve_for_incident(
        self, incident_type: str, requested_playbook_id: str
    ) -> PlaybookDocument:
        normalized_type = incident_type.strip().upper()
        mappings: dict[str, str] = self._registry.get("incident_type_mappings", {})
        if normalized_type in mappings:
            return self.get_by_id(mappings[normalized_type])
        if SAFE_ID_RE.match(requested_playbook_id):
            try:
                return self.get_by_id(requested_playbook_id)
            except PlaybookNotFoundError:
                pass
        default_id = self._registry.get("default_playbook_id")
        if default_id:
            return self.get_by_id(default_id)
        raise PlaybookNotFoundError(f"No playbook found for incident_type={incident_type}")

    def get_by_id(self, playbook_id: str) -> PlaybookDocument:
        if not SAFE_ID_RE.match(playbook_id):
            raise PlaybookNotFoundError(f"Invalid playbook_id format: {playbook_id}")
        for entry in self._registry.get("playbooks", []):
            if entry["id"] == playbook_id:
                pb_path = (self.base_dir / entry["path"]).resolve()
                meta, body = self._parse_markdown(pb_path)
                return PlaybookDocument(
                    playbook_id=str(meta["id"]),
                    version=str(meta["version"]),
                    title=str(meta.get("title", entry.get("title", playbook_id))),
                    description=str(meta.get("description", "")),
                    supported_incident_types=tuple(meta.get("supported_incident_types", [])),
                    content=body,
                    last_updated=str(meta.get("last_updated", "")),
                )
        raise PlaybookNotFoundError(f"Playbook not registered: {playbook_id}")
