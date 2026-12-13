"""Regression checks for retained custom rows and release notes (JDK only)."""
import shutil
import re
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

    def test_apk_selection_rejects_incompatible_architectures(self):
        source = (JAVA / "app/exteraless/updater/GitHubUpdater.java").read_text(encoding="utf-8")
        start = source.index("    private static JSONObject pickAsset(")
        end = source.index("    private static int[] version(", start)
        constants = "\n".join(re.findall(r"    private static final Pattern \w+ = .*;", source))
        harness = (ROOT / "tests/updater/ReleaseAssetsTest.java").read_text(encoding="utf-8")
        self.run_java("ReleaseAssetsTest", harness.replace("// PRODUCTION_SELECTION", constants + "\n" + source[start:end]))

    def test_cancel_download_before_install(self):
        source = (JAVA / "app/exteraless/updater/GitHubUpdater.java").read_text(encoding="utf-8")
        start = source.index("    public static void download(Activity activity,")
        end = source.index("    private static void install(", start)
        harness = (ROOT / "tests/updater/UpdaterDownloadTest.java").read_text(encoding="utf-8")
        self.run_java("UpdaterDownloadTest", harness.replace("// PRODUCTION_DOWNLOAD", source[start:end]))

    def test_composer_actions_preserve_chat_context(self):
        source = (ROOT / "tests/updater/ComposerActionStateTest.java").read_text(encoding="utf-8")
        self.run_java("ComposerActionStateTest", source,
                      JAVA / "app/exteraless/components/ComposerActionState.java")

    def test_settings_search_resolves_resource_aliases(self):
        source = (JAVA / "tw/nekomimi/nekogram/helpers/SettingsHelper.java").read_text(encoding="utf-8")
        start = source.index("    private static String rowTitle(")
        end = source.index("    public interface Callback", start)
        harness = (ROOT / "tests/updater/SettingsSearchTest.java").read_text(encoding="utf-8")
        self.run_java("SettingsSearchTest", harness.replace("// PRODUCTION_TITLES", source[start:end]))

    def test_search_results_can_reopen_finished_settings(self):
        harness = (ROOT / "tests/updater/SettingsSearchNavigationTest.java").read_text(encoding="utf-8")
        fragment = (JAVA / "org/telegram/ui/ActionBar/BaseFragment.java").read_text(encoding="utf-8")
        start = fragment.index("    public void resetFragment()")
        end = fragment.index("    public void setResourceProvider(", start)
        harness = harness.replace("// PRODUCTION_RESET", fragment[start:end])
        for marker, name in (("DOCK", "FloatingDockSettingsActivity"), ("LIST", "MaterialSettingsListActivity")):
            source = (JAVA / f"app/exteraless/settings/{name}.java").read_text(encoding="utf-8")
            start = source.index("    public void addSearchResults(")
            end = source.index("\n    private ", start)
            method = source[start:end].replace("tw.nekomimi.nekogram.helpers.SettingsSearchResult", "SettingsSearchResult")
            method = method.replace("tw.nekomimi.nekogram.helpers.SettingsHelper.Callback", "Callback")
            harness = harness.replace(f"// PRODUCTION_{marker}", method)
        self.run_java("SettingsSearchNavigationTest", harness)

    def test_unified_settings_keep_routes_and_preferences(self):
        source = (JAVA / "app/exteraless/settings/MateriallessSettingsActivity.java").read_text(encoding="utf-8")
        start = source.index("    public static final int PAGE_MAIN")
        end = source.index("    private void changePlate(", start)
        rows = source[start:end]
        rows = rows.replace("getParentLayout()", "layout()")
        harness = (ROOT / "tests/updater/SettingsNavigationTest.java").read_text(encoding="utf-8")
        with tempfile.TemporaryDirectory() as directory:
            folder = Path(directory)
            stubs = {
                "org/telegram/messenger/R.java": "package org.telegram.messenger;public class R {public static class drawable {"
                    + "".join(f"public static final int {name}=1;" for name in sorted(set(re.findall(r"R\.drawable\.(\w+)", rows))))
                    + "}public static class string {public static int OpenExteraBadges=1;}}",
                "org/telegram/messenger/LocaleController.java": 'package org.telegram.messenger;public class LocaleController {public static String getString(int i){return "Badges";}}',
                "org/telegram/messenger/UserConfig.java": "package org.telegram.messenger;public class UserConfig {public static int MAX_ACCOUNT_COUNT=1;public static UserConfig getInstance(int a){return new UserConfig();}public boolean isClientActivated(){return false;}}",
                "org/telegram/messenger/MediaDataController.java": "package org.telegram.messenger;public class MediaDataController {public static MediaDataController getInstance(int a){return new MediaDataController();}public void buildShortcuts(){}}",
                "android/os/Build.java": 'package android.os;public class Build {public static String MANUFACTURER="Nothing";}',
            }
            # The real manager is outside this account-free JDK harness.
            rows = rows.replace("new app.exteraless.plugins.ui.PluginsActivity()", "new PluginManager()")
            harness = harness.replace("static class Fragment {", "static class PluginManager extends Fragment {}\n    static class Fragment {")
            harness = harness.replace("instanceof app.exteraless.plugins.ui.PluginsActivity", "instanceof PluginManager")
            rows = rows.replace("R.drawable", "org.telegram.messenger.R.drawable")
            files = []
            for name, content in stubs.items():
                path = folder / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(content, encoding="utf-8")
                files.append(path)
            self.run_java("SettingsNavigationTest", harness.replace("// PRODUCTION_ROWS", rows), *files)

    def test_about_identity_and_layout_follow_expressive_setting(self):
        source = (JAVA / "app/exteraless/settings/MateriallessAboutActivity.java").read_text(encoding="utf-8")
        start = source.index("        if (BuiltInFeatures.expressiveSettings())")
        end = source.index("        listView =", start)
        items_start = source.index("    private void fillItems(")
        items_end = source.index("    private void refreshVersions(", items_start)
        harness = (ROOT / "tests/updater/AboutModeTest.java").read_text(encoding="utf-8")
        self.run_java("AboutModeTest", harness.replace("// PRODUCTION_MODE", source[start:end])
                      .replace("// PRODUCTION_ITEMS", source[items_start:items_end]))


if __name__ == "__main__":
    unittest.main()
