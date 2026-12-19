import java.util.*;
import java.util.regex.*;

public class ReleaseVersionTest {
    // PRODUCTION_VERSION

    static void expect(int[] expected,String... sources) {
        int[] actual=version(sources);
        if(!Arrays.equals(expected,actual))throw new AssertionError(Arrays.toString(sources)+": "+Arrays.toString(actual));
    }
    public static void main(String[] args) {
        expect(new int[]{1,7,4},"v1.7.4");
        expect(new int[]{1,7,4},"materialless-1.7.4-x86_64.apk");
        expect(null,(String)null,"ci-123abcd");
        expect(new int[]{1,7,5},"9999999999999999999.1.2","release-1.7.5.apk");
        expect(new int[]{1,7,5},"9999999999999999999.1.2 then 1.7.5");
        expect(null,"1.7.4.2");
        System.out.println("Release version parsing: all checks passed");
    }
}
