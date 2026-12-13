package app.exteraless.textanimation;

public class CharAnimData {
    public static final int TRIGGER_BOUNCE = 1;
    public static final int TRIGGER_NONE = 0;
    public final float heat;
    public final int length;
    public final long startTime;
    public final String text;
    public final int trigger;

    public CharAnimData(long j, String str, int i, int i2, float f) {
        this.heat = f;
        this.startTime = j;
        this.text = str;
        this.length = i;
        this.trigger = i2;
    }
}
