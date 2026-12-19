public class ProfileTransitionMotionTest {
    static class ListView {
        float alpha, offset;
        void setAlpha(float value) { alpha = value; }
        void setTranslationX(float value) { offset = value; }
    }

    Object expressiveProfile = new Object();
    final ListView listView = new ListView();
    static int dp(int value) { return value; }

    void animate(float progress) {
        // PRODUCTION_TRANSITION
    }

    static void expect(boolean expression, String reason) {
        if (!expression) throw new AssertionError(reason);
    }
    public static void main(String[] args) {
        var test = new ProfileTransitionMotionTest();
        test.animate(0f);
        expect(test.listView.alpha == 0 && test.listView.offset == 18, "Expressive start");
        test.animate(.5f);
        expect(test.listView.alpha > 0 && test.listView.alpha < 1 && test.listView.offset == 9, "Mid transition");
        test.animate(1f);
        expect(test.listView.alpha == 1 && test.listView.offset == 0, "Resting position");
        test.expressiveProfile = null;
        test.animate(.5f);
        expect(test.listView.alpha == .5f && test.listView.offset == 24, "Stock transition is preserved");
    }
}
