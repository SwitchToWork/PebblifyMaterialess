"""Check import staging, temporary files and callbacks after the screen closes."""
import shutil
import subprocess
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]


@pytest.fixture(scope="module")
def import_ui_classes(tmp_path_factory):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    output = tmp_path_factory.mktemp("ayu-import-ui")
    source = (ROOT / "TMessagesProj/src/main/java/app/exteraless/backup/AyuDatabaseImport.java").read_text(encoding="utf-8")
    methods = source[source.index("    public static void importFromUri("):source.index("    private static int merge(File file)")]
    harness = (ROOT / "tests/ayu/HistoryImportLifecycleTest.java").read_text(encoding="utf-8")
    path = output / "HistoryImportLifecycleTest.java"
    path.write_text(harness.replace("// PRODUCTION_UI", methods), encoding="utf-8")
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(output), str(path)], check=True)
    return output


@pytest.mark.parametrize("scenario", [
    "active", "cancel", "pause", "no-activity", "finished", "null-fragment",
    "closed-before-copy", "owner-before-prompt", "reject-confirm", "owner-after-prompt",
    "owner-before-merge", "closed-before-result", "merge-error", "copy-error",
    "null-stream", "reject-progress", "cached-cancel", "lost-activity",
    "owner-before-copy", "owner-before-result", "closed-before-merge", "selected-account",
    "fragment-account", "duplicate-confirm",
])
def test_import_cleans_staged_files_and_rejects_stale_screens(import_ui_classes, tmp_path, scenario):
    subprocess.run(["java", "-cp", str(import_ui_classes), "HistoryImportLifecycleTest", scenario, str(tmp_path)], check=True)
