class SearchLayoutBase {
    static final int VISIBLE = 0, GONE = 8;
    static class MeasureSpec {
        static final int EXACTLY = 1, AT_MOST = 2, UNSPECIFIED = 0;
        static int makeMeasureSpec(int size, int mode) { return size * 4 + mode; }
        static int getSize(int spec) { return spec / 4; }
    }
    static class LayoutParams {
        int leftMargin, rightMargin, topMargin;
    }
    static class TextUtils { enum TruncateAt { END } }
    static class AndroidUtilities { static int dp(int value) { return value; } }
    static class LocaleController { static boolean isRTL; }
    static class RecyclerListView {
        static boolean material = true;
        static boolean isMaterialSettingsRow(Object row) { return material; }
        static int settingsRowHeight(Object row, int height) { return 72; }
    }
    static class Label {
        final LayoutParams lp = new LayoutParams();
        int visibility = VISIBLE, height, maxLines = 1, length, lineHeight = 20;
        void setSingleLine(boolean value) { maxLines = value ? 1 : Integer.MAX_VALUE; }
        void setMaxLines(int value) { maxLines = value; }
        void setEllipsize(TextUtils.TruncateAt value) {}
        LayoutParams getLayoutParams() { return lp; }
        int getVisibility() { return visibility; }
        int getMeasuredHeight() { return height; }
        void measure(int width, int heightSpec) {
            int chars = Math.max(1, MeasureSpec.getSize(width) / 8);
            height = lineHeight * Math.max(1, Math.min(maxLines, (length + chars - 1) / chars));
        }
    }
    final Label textView = new Label(), valueTextView = new Label(), imageView = new Label();
    boolean needDivider, materialMultiline;
    int left = 69, height;
    int getPaddingLeft() { return 0; }
    int getPaddingRight() { return 0; }
    protected void onMeasure(int width, int height) { this.height = MeasureSpec.getSize(height); }
}

public class SettingsSearchLayoutTest extends SearchLayoutBase {
    // PRODUCTION_MEASURE

    void measureRow() {
        onMeasure(MeasureSpec.makeMeasureSpec(300, MeasureSpec.EXACTLY), 0);
    }
    static void expect(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
    public static void main(String[] args) {
        var row = new SettingsSearchLayoutTest();
        row.textView.length = 90;
        row.valueTextView.length = 120;
        row.measureRow();
        expect(row.height == 104, "Both text blocks must fit without overlapping");
        expect(row.textView.lp.topMargin == 10 && row.valueTextView.lp.topMargin == 54, "Vertical spacing");
        expect(row.textView.lp.leftMargin == 66 && row.textView.lp.rightMargin == 16, "Icon clearance");

        row.textView.lineHeight = row.valueTextView.lineHeight = 30;
        row.measureRow();
        expect(row.height == 144 && row.valueTextView.lp.topMargin == 74, "Large font fits both blocks");
        row.textView.lineHeight = row.valueTextView.lineHeight = 20;

        LocaleController.isRTL = true;
        row.measureRow();
        expect(row.textView.lp.leftMargin == 16 && row.textView.lp.rightMargin == 66, "RTL icon clearance");
        row.imageView.visibility = GONE;
        row.valueTextView.visibility = GONE;
        row.textView.length = 8;
        row.measureRow();
        expect(row.height == 72 && row.textView.lp.topMargin == 26, "Center a short title");
        expect(row.textView.lp.leftMargin == 16 && row.textView.lp.rightMargin == 16, "No phantom icon gap");

        RecyclerListView.material = false;
        row.measureRow();
        expect(row.height == 64 && row.textView.maxLines == 1, "Restore stock measurement");
        expect(row.textView.lp.topMargin == 21, "Restore stock margins");
    }
}
