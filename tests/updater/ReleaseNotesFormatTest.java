import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReleaseNotesFormatTest {
    // Only the Android text container is replaced: regex and formatter methods come from UpdateSheet.
    static class SpannableStringBuilder implements CharSequence {
        private final StringBuilder text;
        SpannableStringBuilder(String value) { text = new StringBuilder(value); }
        public int length() { return text.length(); }
        public char charAt(int index) { return text.charAt(index); }
        public CharSequence subSequence(int start, int end) { return text.substring(start, end); }
        public String toString() { return text.toString(); }
        void replace(int start, int end, String replacement) { text.replace(start, end, replacement); }
        void delete(int start, int end) { text.delete(start, end); }
        void setSpan(Object span, int start, int end, int flags) {
            if (start < 0 || end > length() || end < start) throw new AssertionError("Invalid span range");
        }
    }
    static class Spanned { static final int SPAN_EXCLUSIVE_EXCLUSIVE = 33; }
    static class Typeface { static final int BOLD = 1; }
    static class StyleSpan { StyleSpan(int value) {} }
    static class TypefaceSpan { TypefaceSpan(Object value) {} }
    static class URLSpanNoUnderline { URLSpanNoUnderline(String url) {} }
    static class AndroidUtilities { static Object mono() { return null; } }

    // PRODUCTION_FORMAT

    private static void expect(String source, String expected) {
        String actual = format(source).toString();
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + ", got " + actual);
    }

    public static void main(String[] args) {
        expect("[First](https://one.test) and [Second](https://two.test)", "First and Second");
        expect("[A](https://one.test)[B](https://two.test)[C](https://three.test)", "ABC");
        expect("## 1.7.4\n- **Fixed** [layout](https://one.test)\n- See [details](https://two.test)",
                "1.7.4\n\u2022 Fixed layout\n\u2022 See details");
        expect("An unmatched [link and **marker", "An unmatched [link and **marker");
        expect("Use `code` and **bold**", "Use code and bold");
        expect(null, "");
        System.out.println("Release notes formatting: all checks passed");
    }
}
