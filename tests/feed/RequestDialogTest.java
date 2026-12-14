import java.util.*;
import org.telegram.tgnet.TLRPC;
import app.exteraless.feed.FeedRequestNormalizer;

public class RequestDialogTest {
    public static void main(String[] args) {
        for (Integer[] ids : new Integer[][]{{100, 200, 300}, {100, 200, 900, 300}, {200, 100, 200}, {100, 200}}) {
            TLRPC.Request request = new TLRPC.Request();
            request.id.addAll(Arrays.asList(ids));
            FeedRequestNormalizer.normalize(0, request);
            if (request.peer.dialog != -99)
                throw new AssertionError("Mixed-channel message IDs changed destination to " + request.peer.dialog);
        }
        TLRPC.ScalarRequest mixed = new TLRPC.ScalarRequest();
        FeedRequestNormalizer.normalize(0, mixed);
        if (mixed.peer.dialog != -99) throw new AssertionError("Conflicting scalar fields changed destination");
        TLRPC.Request same = new TLRPC.Request();
        same.id.addAll(Arrays.asList(100, 300));
        FeedRequestNormalizer.normalize(0, same);
        if (same.peer.dialog != -10 || !same.id.equals(Arrays.asList(1, 3)))
            throw new AssertionError("Same-channel IDs lost their destination or original IDs");
        System.out.println("Feed request destinations: all checks passed");
    }
}
