"""Exercise history screen subscriptions and deferred production callbacks."""
import re
import shutil
import subprocess
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]
UI = ROOT / "TMessagesProj/src/main/java/com/radolyn/ayugram/ui"


def method(source, signature):
    start = source.index(signature)
    opening = source.index("{", start)
    depth = 1
    cursor = opening + 1
    while depth:
        if source[cursor] == "{":
            depth += 1
        elif source[cursor] == "}":
            depth -= 1
        cursor += 1
    return source[start:cursor]


@pytest.fixture(scope="module")
def screen_classes(tmp_path_factory):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    output = tmp_path_factory.mktemp("ayu-screens")
    harness = (ROOT / "tests/ayu/HistoryScreenTest.java").read_text(encoding="utf-8")
    for class_name, marker in (("AyuMessageHistory", "HISTORY"), ("AyuViewDeleted", "DELETED")):
        source = (UI / f"{class_name}.java").read_text(encoding="utf-8")
        declarations = source[source.index(f"public class {class_name}"):source.index(f"    public {class_name}(")]
        fields = "\n".join(re.findall(r"    private (?:final )?(?:long|int|boolean) \w+[^;]*;", declarations))
        methods = [method(source, "    public boolean onFragmentCreate("),
                   method(source, "    public void onFragmentDestroy(")]
        if marker == "HISTORY":
            methods.append(method(source, "    private void loadHistoryAsync("))
            constructor = method(source, "    public AyuMessageHistory(").replace("public AyuMessageHistory(", "History(")
        else:
            methods.append(method(source, "    private void reloadDeletedMessages("))
            if "    public AyuViewDeleted(int account," in source:
                constructor = method(source, "    public AyuViewDeleted(int account,").replace("public AyuViewDeleted(", "Deleted(")
            else:
                constructor = method(source, "    public AyuViewDeleted(long dialogId)").replace("public AyuViewDeleted(long dialogId)", "Deleted(int account, long dialogId)")
        if "    private boolean isCurrentOwner(" in source:
            methods.append(method(source, "    private boolean isCurrentOwner("))
        harness = harness.replace(f"// {marker}_FIELDS", fields)
        harness = harness.replace(f"// {marker}_METHODS", "\n".join(methods))
        harness = harness.replace(f"// {marker}_CONSTRUCTOR", constructor)
    path = output / "HistoryScreenTest.java"
    path.write_text(harness, encoding="utf-8")
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(output), str(path)], check=True)
    return output


@pytest.mark.parametrize("screen", ["history", "deleted"])
@pytest.mark.parametrize("scenario", ["subscriptions", "closed", "owner", "active", "switched", "superseded", "source-account"])
def test_history_screen_keeps_its_account_and_rejects_stale_results(screen_classes, screen, scenario):
    subprocess.run(["java", "-cp", str(screen_classes), "HistoryScreenTest", screen, scenario], check=True)
