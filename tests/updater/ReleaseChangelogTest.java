import app.exteraless.updater.ReleaseChangelog;

public class ReleaseChangelogTest {
    private static void expect(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        String markdown = "\uFEFF## 1.7.10\r\n**Исправлено**\r\n- Newest fix\r\n\r\n"
                + "## v1.7.4\n**Исправлено**\n- Layout fix\n- Keep **formatting**\n\n"
                + "## 1.7.3\n- Previous fix\n\n## 1.7.1\n- Already installed\n";
        String notes = ReleaseChangelog.collect(markdown, "1.7.1", "v1.7.4-ci123");
        expect(notes.contains("Layout fix") && notes.contains("Previous fix"), "include every update since the installed version");
        expect(!notes.contains("Newest fix") && !notes.contains("Already installed"), "exclude future and installed versions");
        expect(notes.indexOf("1.7.4") < notes.indexOf("1.7.3"), "newest notes first");
        expect(notes.contains("**formatting**"), "preserve Markdown for rendering");
        String same = ReleaseChangelog.collect(markdown, "1.7.4", "1.7.4");
        expect(same.contains("Layout fix") && !same.contains("Previous fix"), "CI rebuilds of the same version still have notes");
        expect(ReleaseChangelog.collect(markdown, "1.7.9", "1.7.10").contains("Newest fix"), "numeric version comparison");
        expect(ReleaseChangelog.collect(null, "1.7.3", "1.7.4").isEmpty(), "missing file falls back to release notes");
        expect(ReleaseChangelog.collect("# Changelog\nNo versions", "1.7.3", "1.7.4").isEmpty(), "non-version headings are ignored");
        expect(ReleaseChangelog.collect("## 1.7.4\n```\n## 99.0.0\n```\n- Real fix", "1.7.3", "1.7.4").contains("Real fix"), "code fences do not start new releases");
        expect(ReleaseChangelog.collect(markdown, "1.7.10", "1.7.4").isEmpty(), "a downgrade is not described as a new update");
        expect(ReleaseChangelog.collect("## 999999999999999999.0.0\n- Invalid\n## 1.7.4\n- Real fix", "1.7.3", "1.7.4").contains("Real fix"), "invalid version numbers cannot break update checks");
        var revisions = ReleaseChangelog.revisions("## 1.8.2 v2\n- Second\n## 1.8.3 v1\n- New base\n"
                + "## 1.8.2 v10\n- Tenth\n## 1.8.2 v1\n- First\n");
        expect(revisions.size() == 4, "parse every recorded revision");
        expect(revisions.get(0).label.equals("1.8.3 v1"), "newest base first");
        expect(revisions.get(1).number == 10 && revisions.get(1).body.equals("- Tenth"), "sort revisions numerically and keep distinct notes");
        expect(revisions.get(3).body.equals("- First"), "later revision notes do not replace earlier notes");
        expect(ReleaseChangelog.base("1.8.2 v10").equals("1.8.2"), "revision selector base label");
        expect(ReleaseChangelog.isBeta("1.9.1-beta.2") && !ReleaseChangelog.isBeta("1.9.1"), "beta version detection");
        expect(ReleaseChangelog.betaNumber("1.9.1-beta.12") == 12, "beta number parsing");
        expect(ReleaseChangelog.base("1.9.1-beta.2").equals("1.9.1"), "beta base label");
        expect(ReleaseChangelog.base("1.9.1-beta.2 v3").equals("1.9.1"), "beta revision base label");
        expect(ReleaseChangelog.collect("## 1.9.1-beta.1\n- Beta fix", "1.9.0", "1.9.1-beta.1").contains("Beta fix"),
                "beta changelog sections");
        System.out.println("Release changelog: all checks passed");
    }
}
