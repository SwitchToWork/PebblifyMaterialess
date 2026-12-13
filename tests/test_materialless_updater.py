"""Regression checks for retained custom rows and release notes (JDK only)."""
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "TMessagesProj/src/main/java"


@unittest.skipUnless(shutil.which("javac"), "JDK required")
class MateriallessUpdaterTests(unittest.TestCase):
    def run_java(self, name, source, *production_sources):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / f"{name}.java"
            path.write_text(source, encoding="utf-8")
            subprocess.run(
                ["javac", "-encoding", "UTF-8", "-d", directory,
                 *(str(p) for p in production_sources), str(path)], check=True
            )
            subprocess.run(["java", "-cp", directory, name], check=True)

    def test_custom_row_rebind_updates_size_without_detaching_content(self):
        source = (JAVA / "org/telegram/ui/Components/UniversalAdapter.java").read_text(encoding="utf-8")
        start = source.index("                FrameLayout frameLayout = (FrameLayout) holder.itemView;")
        end = source.index("                break;", start)
        binding = source[start:end]
        harness = (ROOT / "tests/updater/CustomRowBindingTest.java").read_text(encoding="utf-8")
        self.run_java("CustomRowBindingTest", harness.replace("// PRODUCTION_BINDING", binding))

    def test_release_changelog_selects_actual_versions(self):
        source = (ROOT / "tests/updater/ReleaseChangelogTest.java").read_text(encoding="utf-8")
        self.run_java("ReleaseChangelogTest", source,
                      JAVA / "app/exteraless/updater/ReleaseChangelog.java")

    def test_release_notes_format_multiple_links(self):
        source = (JAVA / "app/exteraless/updater/UpdateSheet.java").read_text(encoding="utf-8")
        start = source.index("    public static CharSequence format(String text)")
        methods = source[start:source.rfind("}")]
        pattern_start = source.index("    private static final Pattern LINK =")
        pattern = source[pattern_start:source.index("\n", pattern_start)]
        harness = (ROOT / "tests/updater/ReleaseNotesFormatTest.java").read_text(encoding="utf-8")
        self.run_java("ReleaseNotesFormatTest", harness.replace("// PRODUCTION_FORMAT", pattern + "\n" + methods))


if __name__ == "__main__":
    unittest.main()
