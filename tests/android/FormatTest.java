import android.graphics.Typeface;
import android.text.*;
import android.text.style.StyleSpan;
import android.text.style.URLSpan;
import java.util.*;

public class FormatTest extends android.app.Instrumentation {
    static int failed, total;
    static final StringBuilder output = new StringBuilder();
    static void test(String name, Runnable body) {
        total++;
        try {
            body.run();
        } catch (Throwable e) {
            failed++;
            output.append(name).append(" failed with ").append(e).append('\n');
        }
    }

    static void check(boolean success, Object actual) {
        if (!success) throw new AssertionError(actual);
    }

    static URLSpan[] links(Spanned text) { return text.getSpans(0, text.length(), URLSpan.class); }

    static TLRPC.MessageEntity range(TLRPC.MessageEntity e, int start, int length) {
        e.offset = start;
        e.length = length;
        return e;
    }

    static String html(String text, boolean includeLinks, TLRPC.MessageEntity... entities) {
        return HTMLKeeper.entitiesToHtml(text, new ArrayList<>(Arrays.asList(entities)), includeLinks);
    }

    @Override public void onCreate(android.os.Bundle args) { start(); }

    @Override public void onStart() {
        test("repeated links", () -> {
            CharSequence[] value = {"[a](x.com) [a](x.com)"};
            LocaleUtils.parseMarkdownLinks(value);
            Spanned text = (Spanned) value[0];
            check("a a".contentEquals(text), text);
            check(links(text).length == 2, links(text).length);
            for (int pos : new int[]{0, 2}) {
                URLSpan[] spans = text.getSpans(pos, pos + 1, URLSpan.class);
                check(spans.length == 1 && "https://x.com".equals(spans[0].getURL()), pos);
            }
        });
        test("label formatting", () -> {
            SpannableString input = new SpannableString("[hi](https://x.com)!");
            StyleSpan bold = new StyleSpan(Typeface.BOLD);
            input.setSpan(bold, 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            CharSequence[] holder = {new SpannedString(input)};
            LocaleUtils.parseMarkdownLinks(holder);
            Spanned text = (Spanned) holder[0];
            check(text.getSpanStart(bold) == 0 && text.getSpanEnd(bold) == 2, text.getSpanStart(bold));
        });
        test("one link on URL label", () -> {
            Spanned text = (Spanned) LocaleUtils.fullyFormatText("[x.com](https://y.com)");
            check(links(text).length == 1 && links(text)[0].getURL().equals("https://y.com"), links(text).length);
        });
        test("mention fragment", () -> {
            BaseFragment target = new BaseFragment();
            Spanned text = (Spanned) LocaleUtils.fullyFormatText("@alice", target, null);
            links(text)[0].onClick(null);
            check("alice".equals(target.opened), target.opened);
        });
        test("mention callback", () -> {
            int[] clicks = {0};
            Spanned text = (Spanned) LocaleUtils.fullyFormatText("@alice", null, () -> clicks[0]++);
            links(text)[0].onClick(null);
            check(clicks[0] == 1, clicks[0]);
        });
        test("mention boundaries", () -> {
            Spanned text = (Spanned) LocaleUtils.formatWithUsernames("@ hello @test_1! @");
            check(links(text).length == 1 && links(text)[0].getURL().equals("@test_1"), links(text).length);
        });
        test("adjacent links after emoji", () -> {
            int[] clicks = {0};
            CharSequence[] holder = {"😀[hi](a.com)[hi](b.com)!"};
            LocaleUtils.parseMarkdownLinks(holder, () -> clicks[0]++);
            Spanned text = (Spanned) holder[0];
            check("😀hihi!".contentEquals(text), text);
            for (int i = 0; i < 2; i++) {
                int start = 2 + i * 2;
                URLSpan[] spans = text.getSpans(start, start + 2, URLSpan.class);
                check(spans.length == 1 && text.getSpanStart(spans[0]) == start && text.getSpanEnd(spans[0]) == start + 2, start);
                check(spans[0].getURL().equals(i == 0 ? "https://a.com" : "https://b.com"), spans[0].getURL());
                spans[0].onClick(null);
            }
            check(clicks[0] == 2, clicks[0]);
        });
        test("URL around username", () -> {
            Spanned text = (Spanned) LocaleUtils.fullyFormatText("[@alice](https://x.com) and @bob");
            check(links(text).length == 2, links(text).length);
            check(text.getSpans(0, 6, URLSpan.class)[0].getURL().equals("https://x.com"), text);
        });
        test("inline code versus pre", () -> {
            String result = html("code pre", false, range(new TLRPC.TL_messageEntityCode(), 0, 4), range(new TLRPC.TL_messageEntityPre(), 5, 3));
            check(result.equals("<tt>code</tt> <tg-pre language=\"\">pre</tg-pre>"), result);
        });
        test("bold italic", () -> {
            String result = html("one", true, range(new TLRPC.TL_messageEntityBold(), 0, 3), range(new TLRPC.TL_messageEntityItalic(), 0, 3));
            check(result.equals("<b><i>one</i></b>"), result);
        });
        test("overlapping styles", () -> {
            String result = html("abc", false, range(new TLRPC.TL_messageEntityBlockquote(), 1, 2), range(new TLRPC.TL_messageEntityBold(), 0, 2));
            check(result.equals("<b>a</b><blockquote><b>b</b>c</blockquote>"), result);
        });
        test("invalid quote length", () -> {
            String result = html("abc", false, range(new TLRPC.TL_messageEntityBlockquote(), 1, Integer.MAX_VALUE));
            check(result.equals("abc"), result);
        });
        test("pre in middle", () -> {
            var pre = range(new TLRPC.TL_messageEntityPre(), 1, 2);
            pre.language = "kt";
            String result = html("wxyz", false, pre);
            check(result.equals("w<tg-pre language=\"kt\">xy</tg-pre>z"), result);
            var roundTrip = HTMLKeeper.htmlToEntities(result, null, false);
            check(roundTrip.first.equals("wxyz") && roundTrip.second.size() == 1, roundTrip.first);
            var entity = roundTrip.second.get(0);
            check(entity instanceof TLRPC.TL_messageEntityPre && entity.offset == 1 && entity.length == 2 && "kt".equals(entity.language), entity.language);
        });
        test("emoji id parse", () -> {
            var result = HTMLKeeper.htmlToEntities("<tg-emoji emoji-id=\"oops\">x</tg-emoji>", null, false);
            check(result.first.equals("x") && result.second.isEmpty(), result.first);
        });
        test("multiline spoiler", () -> {
            var result = HTMLKeeper.htmlToEntities("<q>first\nsecond</q>", null, false);
            check(result.first.equals("first\nsecond") && result.second.size() == 1 && result.second.get(0) instanceof TLRPC.TL_messageEntitySpoiler, result.second.size());
        });
        test("valid emoji", () -> {
            var result = HTMLKeeper.htmlToEntities("a<tg-emoji emoji-id=\"4500000000123456789\">😀</tg-emoji>b", null, false);
            check(result.first.equals("a😀b") && result.second.size() == 1, result);
            var e = result.second.get(0);
            check(e instanceof TLRPC.TL_messageEntityCustomEmoji && e.offset == 1 && e.length == 2 && e.document_id == 4500000000123456789L, e.document_id);
        });
        test("nested styles", () -> {
            var result = HTMLKeeper.htmlToEntities("<b>a<i>b</i>c</b>", null, false);
            check(result.first.equals("abc") && result.second.size() == 2, result);
            for (var e : result.second) {
                if (e instanceof TLRPC.TL_messageEntityItalic) check(e.offset == 1 && e.length == 1, e.length);
                else check(e instanceof TLRPC.TL_messageEntityBold && e.offset == 0 && e.length == 3, e.length);
            }
        });
        test("styled link", () -> {
            var link = range(new TLRPC.TL_messageEntityTextUrl(), 0, 5);
            link.url = "https://x.com/";
            var entities = new ArrayList<>(List.of(link, range(new TLRPC.TL_messageEntityBold(), 1, 2)));
            var text = HTMLKeeper.entitiesToHtml("hello", entities, false);
            var result = HTMLKeeper.htmlToEntities(text, entities, false);
            check(result.first.equals("hello"), result.first);
            for (var e : result.second) {
                if (e instanceof TLRPC.TL_messageEntityTextUrl) {
                    check(e.offset == 0 && e.length == 5 && link.url.equals(e.url), text + " -> " + e.length);
                    return;
                }
            }
            throw new AssertionError(text);
        });
        test("distinct links to the same page", () -> {
            var a = range(new TLRPC.TL_messageEntityTextUrl(), 0, 1);
            var b = range(new TLRPC.TL_messageEntityTextUrl(), 1, 1);
            a.url = b.url = "https://x.com/";
            var entities = new ArrayList<>(List.of(a, b));
            var text = HTMLKeeper.entitiesToHtml("ab", entities, false);
            var result = HTMLKeeper.htmlToEntities(text, entities, false);
            check(result.first.equals("ab") && result.second.size() == 2, text);
            check(result.second.get(0).length == 1 && result.second.get(1).length == 1, result.second);
        });
        android.os.Bundle result = new android.os.Bundle();
        result.putString("stream", output.toString() + (total - failed) + " / " + total + " Android formatting checks passed\n");
        finish(failed == 0 ? android.app.Activity.RESULT_OK : android.app.Activity.RESULT_CANCELED, result);
    }
}
