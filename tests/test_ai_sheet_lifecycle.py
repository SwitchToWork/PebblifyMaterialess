"""Execute the production AiResponseSheet callback against a small UI harness."""
import shutil
import subprocess
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]
SHEET = ROOT / "TMessagesProj/src/main/java/app/exteraless/ai/ui/AiResponseSheet.java"


def callback_source():
    source = SHEET.read_text(encoding="utf-8")
    start = source.index("new GenerationCallback()", source.index("private void start()"))
    brace = source.index("{", start)
    depth = 0
    for index in range(brace, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                return source[start:index + 1]
    raise AssertionError("Generation callback was not closed")


def dismiss_source():
    source = SHEET.read_text(encoding="utf-8")
    start = source.index("    public void dismiss()")
    brace = source.index("{", start)
    depth = 0
    for index in range(brace, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                return "@Override\n" + source[start:index + 1]
    raise AssertionError("Sheet dismiss method was not closed")


@pytest.fixture(scope="module")
def sheet_classes(tmp_path_factory):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    output = tmp_path_factory.mktemp("ai-sheet-lifecycle")
    harness = (ROOT / "tests/ai/AiResponseSheetLifecycleTest.java").read_text(encoding="utf-8")
    (output / "AiResponseSheetLifecycleTest.java").write_text(
        harness.replace("// PRODUCTION_CALLBACK", callback_source())
        .replace("// PRODUCTION_DISMISS", dismiss_source()), encoding="utf-8")
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(output),
                    str(output / "AiResponseSheetLifecycleTest.java")], check=True)
    return output


@pytest.mark.parametrize("scenario", ["success", "stopped", "dismissed", "stopped-partial", "error-then-response"])
def test_ai_sheet_ignores_callbacks_after_stop_or_dismiss(sheet_classes, scenario):
    subprocess.run(["java", "-cp", str(sheet_classes), "AiResponseSheetLifecycleTest", scenario], check=True)
