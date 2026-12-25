package app.exteraless.updater;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Selects human-written release notes from the repository's versioned Markdown file. */
public final class ReleaseChangelog {
    private static final Pattern VERSION = Pattern.compile("(?<![\\d.])(\\d+)\\.(\\d+)\\.(\\d+)(?![\\d.])");
    private static final Pattern BETA = Pattern.compile("(?i)(\\d+\\.\\d+\\.\\d+)-beta\\.(\\d+)");
    private static final Pattern HEADING = Pattern.compile("^#{1,2}\\s+(?:(?:Версия|Version)\\s+)?[vV]?(\\d+\\.\\d+\\.\\d+(?:-beta\\.\\d+)?)\\s*#*\\s*$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private ReleaseChangelog() {
    }

    public static String collect(String markdown, String installed, String target) {
        final int[] current = version(installed);
        final int[] latest = version(target);
        if (markdown == null || latest == null || current != null && compare(current, latest) > 0) {
            return "";
        }
        final List<Section> sections = new ArrayList<>();
        Section section = null;
        String fence = null;
        for (String raw : markdown.replace("\uFEFF", "").replace("\r", "").split("\n")) {
            final String line = raw.trim();
            final boolean codeFence = line.startsWith("```") || line.startsWith("~~~");
            if (codeFence) {
                final String marker = line.substring(0, 3);
                if (fence == null) {
                    fence = marker;
                } else if (fence.equals(marker)) {
                    fence = null;
                }
            }
            final Matcher heading = HEADING.matcher(line);
            if (!codeFence && fence == null && heading.matches() && version(heading.group(1)) != null) {
                section = new Section(heading.group(1));
                sections.add(section);
            } else if (section != null) {
                section.body.append(raw).append('\n');
            }
        }
        sections.sort((a, b) -> compare(b.version, a.version));
        final StringBuilder result = new StringBuilder();
        final boolean sameVersion = current != null && compare(current, latest) == 0;
        for (Section entry : sections) {
            if (compare(entry.version, latest) > 0
                    || current != null && (sameVersion ? compare(entry.version, latest) != 0 : compare(entry.version, current) <= 0)) {
                continue;
            }
            final String body = entry.body.toString().trim();
            if (body.isEmpty()) {
                continue;
            }
            if (result.length() > 0) {
                result.append("\n\n");
            }
            result.append("## ").append(entry.name).append('\n').append(body);
        }
        return result.toString();
    }

    private static final Pattern REVISION = Pattern.compile("^##\\s+(\\d+\\.\\d+\\.\\d+(?:-beta\\.\\d+)?)\\s+v(\\d+)\\s*$");

    public static final class Revision {
        public final String base, label, body;
        public final int number;

        private Revision(String base, int number, String body) {
            this.base = base;
            this.number = number;
            this.label = base + " v" + number;
            this.body = body;
        }
    }

    public static List<Revision> revisions(String markdown) {
        List<Revision> result = new ArrayList<>();
        if (markdown == null) return result;
        String base = null;
        int number = 0;
        StringBuilder body = new StringBuilder();
        for (String line : markdown.replace("\r", "").split("\n")) {
            Matcher heading = REVISION.matcher(line.trim());
            if (heading.matches()) {
                if (base != null) result.add(new Revision(base, number, body.toString().trim()));
                base = null;
                body.setLength(0);
                try {
                    number = Integer.parseInt(heading.group(2));
                    if (number > 0 && version(heading.group(1)) != null) base = heading.group(1);
                } catch (NumberFormatException ignored) {
                    // Invalid revision headings cannot make the rest of the archive unavailable.
                }
            } else if (base != null) {
                body.append(line).append('\n');
            }
        }
        if (base != null) result.add(new Revision(base, number, body.toString().trim()));
        result.sort((a, b) -> {
            int order = compare(version(b.base), version(a.base));
            return order != 0 ? order : Integer.compare(b.number, a.number);
        });
        return result;
    }

    public static boolean isBeta(String version) {
        return version != null && BETA.matcher(version).find();
    }

    public static int betaNumber(String version) {
        if (version == null) return 0;
        Matcher matcher = BETA.matcher(version);
        if (!matcher.find()) return 0;
        try {
            return Integer.parseInt(matcher.group(2));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static String base(String label) {
        if (label == null) return "";
        int suffix = label.indexOf(" v");
        String value = suffix < 0 ? label : label.substring(0, suffix);
        Matcher beta = BETA.matcher(value);
        if (beta.find()) value = beta.group(1);
        return value;
    }

    private static int[] version(String text) {
        if (text == null) {
            return null;
        }
        final Matcher matcher = VERSION.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3))};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int compare(int[] a, int[] b) {
        for (int i = 0; i < 3; i++) {
            final int order = Integer.compare(a[i], b[i]);
            if (order != 0) {
                return order;
            }
        }
        return 0;
    }

    private static final class Section {
        final String name;
        final int[] version;
        final StringBuilder body = new StringBuilder();

        Section(String name) {
            this.name = name;
            this.version = version(name);
        }
    }
}
