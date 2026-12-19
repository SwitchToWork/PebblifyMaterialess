import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

public class ReleaseAssetsTest {
    static class Build { static String[] SUPPORTED_ABIS = {"x86_64", "x86"}; }
    static class JSONObject {
        final String name;
        JSONObject(String name) { this.name = name; }
        String optString(String key) { return name; }
    }
    static class JSONArray {
        final List<JSONObject> assets = new ArrayList<>();
        JSONArray(String... names) { for (String name : names) assets.add(new JSONObject(name)); }
        int length() { return assets.size(); }
        JSONObject optJSONObject(int index) { return assets.get(index); }
    }

    // PRODUCTION_SELECTION

    static void expect(String abi, String expected, String... names) {
        Build.SUPPORTED_ABIS = new String[]{abi};
        JSONObject asset = pickAsset(new JSONArray(names));
        String actual = asset == null ? null : asset.name;
        if (!Objects.equals(expected, actual)) throw new AssertionError(abi + ": expected " + expected + ", got " + actual);
    }

    static void checkArchive(boolean compatible) throws Exception {
        File dir = Files.createTempDirectory("release-assets-").toFile();
        File zip = new File(dir, "release.zip");
        File apk = null;
        try {
            try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
                for (String name : compatible ? new String[]{"arm64-v8a.apk", "nested/x86_64.apk"} : new String[]{"arm64-v8a.apk"}) {
                    out.putNextEntry(new ZipEntry(name));
                    out.write(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    out.closeEntry();
                }
            }
            Build.SUPPORTED_ABIS = new String[]{"x86_64"};
            try {
                apk = extractApk(zip, dir);
                if (!compatible) throw new AssertionError("An incompatible APK must not be extracted for installation");
                if (!"x86_64.apk".equals(apk.getName())) throw new AssertionError("Wrong archive member: " + apk);
            } catch (IllegalStateException error) {
                if (compatible) throw error;
            }
        } finally {
            if (apk != null) apk.delete();
            zip.delete();
            dir.delete();
        }
    }

    public static void main(String[] args) throws Exception {
        expect("x86_64", null, "client-arm64-v8a.apk");
        expect("arm64-v8a", null, "client-x86_64.apk");
        expect("x86", null, "client-x86_64.apk");
        expect("x86_64", "client-universal.apk", "client-arm64-v8a.apk", "client-universal.apk");
        expect("arm64-v8a", "client-arm64-v8a.zip", "client-universal.apk", "client-arm64-v8a.zip");
        expect("x86_64", "client-x86_64.apk", "client-x86_64.zip", "client-x86_64.apk");
        expect("arm64-v8a", "client.apk", "client.apk");
        expect("arm64-v8a", null, "mapping.zip", "source.zip", "symbols.zip");
        checkArchive(false);
        checkArchive(true);
        System.out.println("Release APK selection: all checks passed");
    }
}
