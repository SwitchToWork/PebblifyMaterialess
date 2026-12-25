"""Regression checks for Stable/Beta release workflow helpers."""
import importlib.util
import sys
from pathlib import Path

import pytest
import yaml


ROOT = Path(__file__).resolve().parents[1]


def load_script(name):
    scripts = str(ROOT / ".github/scripts")
    if scripts not in sys.path:
        sys.path.insert(0, scripts)
    path = ROOT / ".github/scripts" / f"{name}.py"
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


release_channel = load_script("release_channel")
release_notes = load_script("release_notes")


def test_stable_tag_publishes_full_release():
    result = release_channel.resolve("push", "refs/tags/v1.9.1", "v1.9.1", "false", "true", "", "1.9.1", ["v1.9.1"])
    assert result == {
        "channel": "stable",
        "tag": "v1.9.1",
        "version_base": "1.9.1",
        "version_suffix": "",
        "publish": "true",
    }


def test_main_push_is_not_a_release_trigger():
    with pytest.raises(SystemExit):
        release_channel.resolve("push", "refs/heads/main", "main", "false", "true", "", "1.9.0", [])


def test_beta_starts_after_current_stable_version():
    result = release_channel.resolve("push", "refs/heads/beta", "beta", "false", "true", "", "1.9.0", ["v1.7.9"])
    assert result["channel"] == "beta"
    assert result["version_base"] == "1.9.1"
    assert result["tag"] == "1.9.1-beta.1"
    assert result["version_suffix"] == "-beta.1"
    assert result["publish"] == "true"


def test_beta_number_increments_after_current_stable():
    tags = ["v1.9.1", "1.9.2-beta.1", "1.9.2-beta.3"]
    result = release_channel.resolve("push", "refs/heads/beta", "beta", "false", "true", "", "1.9.1", tags)
    assert result["tag"] == "1.9.2-beta.4"
    result = release_channel.resolve("workflow_dispatch", "refs/heads/main", "main", "true", "true", "1.9.2", "1.9.1", tags)
    assert result["tag"] == "1.9.2-beta.4"


def test_pull_request_only_builds_preview_artifact():
    result = release_channel.resolve("pull_request", "refs/pull/1/merge", "1/merge", "false", "true", "", "1.9.0", [])
    assert result["channel"] == "beta"
    assert result["tag"] == ""
    assert result["publish"] == "false"


def test_manual_stable_and_beta_channels():
    stable = release_channel.resolve("workflow_dispatch", "refs/heads/main", "main", "false", "true", "", "1.9.1", [])
    assert stable["channel"] == "stable" and stable["tag"] == "v1.9.1"
    beta = release_channel.resolve("workflow_dispatch", "refs/heads/main", "main", "true", "false", "", "1.9.1", [])
    assert beta["channel"] == "beta" and beta["tag"] == "1.9.2-beta.1" and beta["publish"] == "false"


def test_stable_notes_accumulate_since_previous_stable(tmp_path, monkeypatch):
    changelog = tmp_path / "changelog"
    changelog.mkdir()
    (changelog / "ru.md").write_text("## 1.9.1\n- Новое\n\n## 1.9.0\n- Старое\n", encoding="utf-8")
    (changelog / "en.md").write_text("## 1.9.1\n- New\n\n## 1.9.0\n- Old\n", encoding="utf-8")
    monkeypatch.setattr(release_notes, "CHANGELOG_DIR", changelog)
    monkeypatch.setattr(release_notes, "curated_notes", lambda *_: "")
    notes = release_notes.render("1.9.1 v1", "abcdef0", [], "stable", "1.7.9")
    assert "1.9.1" in notes and "1.9.0" in notes and "Старое" in notes and "Old" in notes
    notes = release_notes.render("1.9.1 v2", "abcdef0", [], "stable", "1.9.0")
    assert "Новое" in notes and "Старое" not in notes


def test_beta_notes_do_not_mix_with_stable_changelog(monkeypatch):
    def fail(*_):
        raise AssertionError("beta notes must not read the stable changelog")
    monkeypatch.setattr(release_notes, "curated_notes", fail)
    monkeypatch.setattr(release_notes, "section_range", fail)
    notes = release_notes.render("1.9.1-beta.1", "abcdef0", ["Fix beta"], "beta")
    assert "1.9.1-beta.1" in notes and "Fix beta" in notes


def test_workflow_separates_stable_and_beta_triggers():
    workflow = yaml.safe_load((ROOT / ".github/workflows/release.yml").read_text(encoding="utf-8"))
    triggers = workflow[True] if True in workflow else workflow["on"]
    assert triggers["push"]["branches"] == ["beta"]
    assert triggers["push"]["tags"] == ["v*"]
    assert triggers["pull_request"]["branches"] == ["beta"]
    assert "main" not in triggers.get("push", {}).get("branches", [])
    inputs = triggers["workflow_dispatch"]["inputs"]
    assert inputs["beta"]["default"] is False
    text = (ROOT / ".github/workflows/release.yml").read_text(encoding="utf-8")
    assert "Send Stable APK to Telegram" in text
    assert "channel == 'stable'" in text
