"""Run the production history hook with a reused account slot."""
import shutil
import subprocess
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]


@pytest.fixture(scope="module")
def hook_classes(tmp_path_factory):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    output = tmp_path_factory.mktemp("ayu-history-hook")
    source = (ROOT / "TMessagesProj/src/main/java/com/radolyn/ayugram/proprietary/AyuHistoryHook.java").read_text(encoding="utf-8")
    production = source[source.index("    public static void doHookAsync("):source.index("    public static Pair<Integer, Integer> getMinAndMaxIds(")]
    harness = (ROOT / "tests/ayu/HistoryHookTest.java").read_text(encoding="utf-8")
    path = output / "HistoryHookTest.java"
    path.write_text(harness.replace("// PRODUCTION_HOOK", production).replace("AyuHistoryHook::doHook_compareMessages", "HistoryHookTest::doHook_compareMessages"), encoding="utf-8")
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(output), str(path)], check=True)
    return output


@pytest.mark.parametrize("scenario", ["active", "switched", "owner-before-query", "owner-before-ui"])
def test_history_hook_keeps_the_owner_captured_before_queueing(hook_classes, scenario):
    subprocess.run(["java", "-cp", str(hook_classes), "HistoryHookTest", scenario], check=True)
