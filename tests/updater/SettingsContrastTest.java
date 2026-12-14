public class SettingsContrastTest {
    static class ColorUtils {
        static double linear(int component) {
            double value=component/255.0;
            return value<=0.04045?value/12.92:Math.pow((value+0.055)/1.055,2.4);
        }
        static double calculateLuminance(int color) {
            return 0.2126*linear(color>>16&255)+0.7152*linear(color>>8&255)+0.0722*linear(color&255);
        }
        static double calculateContrast(int foreground,int background) {
            double first=calculateLuminance(foreground),second=calculateLuminance(background);
            return (Math.max(first,second)+0.05)/(Math.min(first,second)+0.05);
        }
    }
    // PROFILE_CONTRAST
    // ABOUT_CONTRAST
    // UPDATE_CONTRAST
    public static void main(String[] args) {
        for(int background:new int[]{0xffba9473,0xff7e9a69,0xff9fb68c,0xff777777,0xff111111,0xffffffff}) {
            for(int foreground:new int[]{onProfile(background),onAbout(background),onUpdate(background)}) {
                double contrast=ColorUtils.calculateContrast(foreground,background);
                if(contrast<4.5)throw new AssertionError(String.format("Unreadable text: %08x on %08x = %.2f",foreground,background,contrast));
            }
        }
        System.out.println("Settings foreground contrast: all checks passed");
    }
}
