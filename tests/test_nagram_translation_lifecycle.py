"""Deliver delayed text and poll callbacks to the real Nagram cell handlers."""
import shutil
import subprocess
from pathlib import Path

import pytest

from java_source import java_block

ROOT = Path(__file__).resolve().parents[1]
DELEGATE = ROOT / "TMessagesProj/src/main/java/tw/nekomimi/nekogram/ui/NekoDelegateFragment.java"


@pytest.fixture(scope="module")
def translation_classes(tmp_path_factory):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    source = DELEGATE.read_text(encoding="utf-8")
    harness = (ROOT / "tests/ai/NagramTranslationLifecycleTest.java").read_text(encoding="utf-8")
    start = source.index("    private boolean finishManualTranslation(")
    helpers = source[start:source.index("    protected void toggleOrTranslate(", start)]
    state = "\n".join(line for line in source.splitlines() if "manualTranslationRequests =" in line)
    harness = harness.replace("// HANDLERS", state + "\n" + helpers + java_block(source, "protected void toggleOrTranslate("))
    harness = harness.replace("// DESTROY", java_block(source, "public void onFragmentDestroy()"))
    output = tmp_path_factory.mktemp("nagram-translation")
    (output / "NagramTranslationLifecycleTest.java").write_text(harness, encoding="utf-8")
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", output,
                    str(output / "NagramTranslationLifecycleTest.java")], check=True)
    return output


@pytest.mark.parametrize("kind", ["text", "poll"])
@pytest.mark.parametrize("scenario", ["recycled", "destroy", "late-success", "late-failure", "retry", "late-retry", "toggle"])
def test_translation_callbacks(translation_classes, kind, scenario):
    subprocess.run(["java", "-ea", "-cp", translation_classes, "NagramTranslationLifecycleTest", kind, scenario], check=True)
