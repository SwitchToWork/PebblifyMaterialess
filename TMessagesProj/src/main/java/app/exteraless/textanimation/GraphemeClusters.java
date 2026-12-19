package app.exteraless.textanimation;

import android.text.Spannable;
import android.text.style.ReplacementSpan;
import java.text.BreakIterator;

final class GraphemeClusters {
    private final BreakIterator clusterIterator = BreakIterator.getCharacterInstance();

    GraphemeClusters() {
    }

    void setText(String str) {
        this.clusterIterator.setText(str);
    }

    int floor(String str, int i) {
        if (i <= 0 || i >= str.length() || this.clusterIterator.isBoundary(i)) {
            return Math.max(0, i);
        }
        int iPreceding = this.clusterIterator.preceding(i);
        return iPreceding == -1 ? i : iPreceding;
    }

    int ceil(String str, int i) {
        if (i <= 0 || i >= str.length() || this.clusterIterator.isBoundary(i)) {
            return Math.min(str.length(), i);
        }
        int iFollowing = this.clusterIterator.following(i);
        return iFollowing == -1 ? i : iFollowing;
    }

    int next(int i, int i2) {
        int iFollowing = this.clusterIterator.following(i);
        return (iFollowing == -1 || iFollowing > i2) ? i2 : iFollowing;
    }

    boolean isEmojiLike(Spannable spannable, int i, int i2, String str) {
        int iCharCount = 0;
        while (iCharCount < str.length()) {
            int iCodePointAt = str.codePointAt(iCharCount);
            if (Character.charCount(iCodePointAt) > 1 || iCodePointAt == 8205 || iCodePointAt == 65039 || iCodePointAt == 8419 || (iCodePointAt >= 9728 && iCodePointAt <= 10175)) {
                return true;
            }
            iCharCount += Character.charCount(iCodePointAt);
        }
        if (spannable != null) {
            try {
                Object[] spans = spannable.getSpans(i, i2, ReplacementSpan.class);
                return spans != null && spans.length > 0;
            } catch (Throwable th) {
                AnimLog.report("isEmojiLike", th);
            }
        }
        return false;
    }
}
