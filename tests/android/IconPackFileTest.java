package app.exteraless.icons;

import org.telegram.messenger.FileLog;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public class IconPackFileTest {
    private String getResourceName(int id) {return id == 1 ? "first" : id == 2 ? "second" : "outline_header_search";}
    private boolean isBlacklisted(String name) {return false;}
    private void invalidateIconCaches(int id) {}
    private void reloadInternal() {}
    private IconPack packToEdit;
    private boolean isFinished, failed;
    private boolean isFinishing() {return isFinished;}
    private void showStorageError() {failed = true;}
    private void notifyDone() {}
    private void dismiss() {}
    private final List<String> seen = new ArrayList<>();
    private void updateRows() {seen.add(IconPackStorage.findPackById("original") == null ? "removed" : "present");}
    private void updateRowsAndNotify() {updateRows();}
    static class Adapter {void notifyDataSetChanged() {}}
    private final Adapter listAdapter = new Adapter();
    static class Queue extends ArrayDeque<Runnable> {
        void postRunnable(Runnable r) {add(r);}
        void drain() {while (!isEmpty()) remove().run();}
    }
    static class Utilities {static final Queue globalQueue = new Queue();}
    static class AndroidUtilities {
        static final Queue ui = new Queue();
        static void runOnUIThread(Runnable r) {ui.add(r);}
    }
    static class IconPacksConfig {
        static String editing;
        static String currentEditingPackId() {return editing;}
        static void forgetPack(String id) {}
    }
    static class IconPickerController {static void finishEditing() {IconPacksConfig.editing = null;}}
    class IconPackManager {static IconPackFileTest getInstance() {return instance;}}
    static IconPackFileTest instance;
    static class R {static class string {static int Delete;}}
    String getString(int id) {return "remove";}
    static class Button {
        void setPositiveButton(String label, java.util.function.BiConsumer<Object,Integer> cb) {cb.accept(null, 1);}
    }
    private final Button builder = new Button();
    // EDITS

    private final File folder = new File(IconPackStorage.getIconPacksDirectory(), "original");
    private IconPack pack(String id, String name, Map<String, String> icons) {
        return new IconPack(id, name, "author", "1", icons, new File(IconPackStorage.getIconPacksDirectory(), id));
    }
    private static void write(File f, String s) throws Exception { Files.writeString(f.toPath(), s); }
    private static String read(File f) throws Exception {return Files.readString(f.toPath());}
    private static IconPack current() {
        IconPackStorage.invalidateCache();
        return Objects.requireNonNull(IconPackStorage.findPackById("original"));
    }
    private static File icon(String resource) {
        IconPack p = current();
        return IconPackStorage.resolveIconFile(p, p.getIcons().get(resource));
    }
    private File archive(String prefix, String folder, boolean metadata) throws Exception {
        File zip = new File("test.icons");
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
            if (metadata) {
                out.putNextEntry(new ZipEntry(prefix + "metadata.json"));
                out.write(pack("original", "Imported", Map.of("first", folder + "one.png")).toJson().toString().getBytes(UTF_8));
                out.closeEntry();
            }
            out.putNextEntry(new ZipEntry(prefix + folder + "one.png"));
            out.write("imported".getBytes(UTF_8));
            out.closeEntry();
        }
        return zip;
    }
    private void run(String scenario) throws Exception {
        instance = this;
        assert new File("cache").mkdir();
        Map<String,String> icons = new LinkedHashMap<>();
        icons.put("first", "first.png");
        if (scenario.startsWith("shared-")) icons.put("second", "first.png");
        assert IconPackStorage.saveIconPackMetadata(pack("original", "Example", icons));
        File old = new File(folder, "first.png");
        write(old, "previous");
        File next = new File(scenario.equals("shared-replace") ? "new.webp" : "new.png");
        write(next, "replacement");
        switch (scenario) {
            case "rename-after-edit", "rename-after-delete" -> {
                packToEdit = current();
                if (scenario.equals("rename-after-edit")) assert saveCustomIcon("original", 1, next);
                else IconPackStorage.deletePack("original");
                save("New", "author", "2");
                AndroidUtilities.ui.drain();
                if (scenario.equals("rename-after-edit")) {
                    assert !failed && current().getName().equals("New");
                    assert read(icon("first")).equals("replacement");
                } else {
                    assert failed && IconPackStorage.findPackById("original") == null;
                }
            }
            case "delete-active", "delete-inactive", "delete-closed" -> {
                IconPacksConfig.editing = scenario.equals("delete-inactive") ? "another" : "original";
                delete(current());
                assert seen.isEmpty() : seen;
                isFinished = scenario.equals("delete-closed");
                Utilities.globalQueue.drain();
                assert seen.isEmpty();
                AndroidUtilities.ui.drain();
                assert seen.equals(isFinished ? List.of() : List.of("removed"));
                assert Objects.equals(IconPacksConfig.editing, scenario.equals("delete-inactive") ? "another" : null);
            }
            case "legacy-icons", "legacy-modern-first", "legacy-modern-last", "legacy-reset" -> {
                String[] legacy = {"ic_ab_search", "message", "mute", "unmute", "video", "block", "join", "story", "msg_bots"};
                String[] modern = {"outline_header_search", "filled_profile_message_24", "filled_profile_mute_24",
                        "filled_profile_unmute_24", "filled_profile_video_24", "filled_profile_stop_24",
                        "filled_profile_member_24", "filled_profile_story", "msg_bot"};
                if (scenario.equals("legacy-modern-first")) icons.put(modern[0], "native.png");
                for (String key : legacy) icons.put(key, "old.png");
                if (scenario.equals("legacy-modern-last")) icons.put(modern[0], "native.png");
                write(new File(folder, "old.png"), "legacy");
                write(new File(folder, "native.png"), "modern");
                write(new File(folder, "metadata.json"), pack("original", "Example", icons).toJson().toString());
                IconPack p = current();
                assert p.getIcons().size() == 10 : p.getIcons();
                for (int i = 0; i < modern.length; i++) {
                    String expected = i == 0 && scenario.startsWith("legacy-modern") ? "modern" : "legacy";
                    assert read(icon(modern[i])).equals(expected);
                }
                if (scenario.equals("legacy-reset")) {
                    assert resetCustomIcon("original", 3);
                    assert !current().getIcons().containsKey(modern[0]);
                    assert read(icon(modern[1])).equals("legacy");
                }
            }
            case "failed-staging", "failed-install" -> {
                File input = archive("pack/", "icons/", true);
                android.system.Os.failAt = android.system.Os.moves + (scenario.equals("failed-staging") ? 1 : 2);
                assert IconPackStorage.installPack(input) == IconPackStorageError.STORAGE_ERROR;
                assert current().getName().equals("Example");
                assert read(icon("first")).equals("previous");
                assert new File("files").list().length == 1;
            }
            case "failed-reset" -> {
                android.system.Os.rejectRename = true;
                assert !resetCustomIcon("original", 1);
                assert read(icon("first")).equals("previous");
                assert folder.list().length == 2;
            }
            case "stale-export" -> {
                File first = IconPackStorage.bundlePack("original");
                assert first.getParentFile().setLastModified(System.currentTimeMillis() - 2 * 86_400_000L);
                File second = IconPackStorage.bundlePack("original");
                assert !first.exists() && second.isFile();
            }
            case "shared-reset", "reset-last" -> {
                assert resetCustomIcon("original", 1);
                assert !current().getIcons().containsKey("first");
                if (scenario.equals("shared-reset")) assert read(icon("second")).equals("previous");
                else assert !old.exists();
            }
            case "shared-replace", "shared-overwrite", "replace" -> {
                assert saveCustomIcon("original", 1, next);
                assert read(icon("first")).equals("replacement");
                if (scenario.startsWith("shared-")) assert read(icon("second")).equals("previous");
                else assert !old.exists() || old.getCanonicalFile().equals(icon("first"));
            }
            case "source-is-target" -> {
                assert saveCustomIcon("original", 1, old);
                assert read(icon("first")).equals("previous");
            }
            case "failed-edit" -> {
                android.system.Os.rejectRename = true;
                assert !saveCustomIcon("original", 1, next);
                assert read(icon("first")).equals("previous");
                assert folder.list().length == 2 : Arrays.toString(folder.list());
            }
            case "large-metadata", "empty-name" -> {
                String name = scenario.equals("empty-name") ? "" : "я".repeat(140000);
                assert !IconPackStorage.saveIconPackMetadata(pack("original", name, icons));
                assert current().getName().equals("Example");
                assert read(icon("first")).equals("previous");
            }
            case "two-shares", "same-name" -> {
                File first = IconPackStorage.bundlePack("original");
                String name = scenario.equals("same-name") ? "Example" : "Another";
                assert IconPackStorage.saveIconPackMetadata(pack("other", name, Map.of()));
                File second = IconPackStorage.bundlePack("other");
                assert first.isFile() && second.isFile() && !first.equals(second);
                assert IconPackStorage.parsePackFromArchive(first).getId().equals("original");
                assert IconPackStorage.parsePackFromArchive(second).getId().equals("other");
            }
            case "roundtrip" -> {
                File exported = IconPackStorage.bundlePack("original");
                IconPackStorage.deletePack("original");
                assert IconPackStorage.installPack(exported) == null;
                assert read(icon("first")).equals("previous");
            }
            case "nested", "same-folder-name", "bad-reinstall", "replace-pack" -> {
                boolean bad = scenario.equals("bad-reinstall");
                String prefix = scenario.equals("replace-pack") ? "" : scenario.equals("same-folder-name") ? "icons/" : "pack/";
                File input = archive(prefix, "icons/", !bad);
                IconPackStorageError result = IconPackStorage.installPack(input);
                if (bad) {
                    assert result == IconPackStorageError.MISSING_METADATA;
                    assert read(icon("first")).equals("previous");
                } else {
                    assert result == null : result;
                    assert current().getName().equals("Imported");
                    assert read(icon("first")).equals("imported");
                    assert !old.exists();
                }
            }
            default -> throw new AssertionError(scenario);
        }
    }
    public static void main(String[] args) throws Exception {new IconPackFileTest().run(args[0]);}
}
