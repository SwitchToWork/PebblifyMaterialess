package app.exteraless.textanimation;

final class GhostGlyph {
    final float baseline;
    final long startTime;
    final String text;
    final float width;
    final float x;

    GhostGlyph(String str, float f, float f2, float f3, long j) {
        this.text = str;
        this.x = f;
        this.baseline = f2;
        this.width = f3;
        this.startTime = j;
    }
}
