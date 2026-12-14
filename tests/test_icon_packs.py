"""Check icon-pack edits and sharing against real files and archives in temporary directories."""
import os
import shutil
import subprocess
from pathlib import Path

import pytest

from java_source import java_block

ROOT = Path(__file__).resolve().parents[1]
ICONS = ROOT / 'TMessagesProj/src/main/java/app/exteraless/icons'


@pytest.fixture(scope='module')
def icon_classes(tmp_path_factory):
    if not shutil.which('javac'):
        pytest.skip('JDK required')
    cache = Path(os.environ.get('GRADLE_USER_HOME', Path.home() / '.gradle'))
    jars = sorted((cache / 'caches/modules-2/files-2.1/org.json/json').glob('*/*/json-*.jar'))
    if not jars:
        pytest.skip('JSON-java from the project Gradle cache required')
    out = tmp_path_factory.mktemp('icon-packs')
    stubs = {
        'android/system/Os.java': '''package android.system;
import java.io.IOException;
import java.nio.file.*;
public class Os {
    public static boolean rejectRename;
    public static int moves, failAt;
    public static void rename(String from, String to) throws IOException {
        if (rejectRename || ++moves == failAt) throw new IOException("simulated write failure");
        Files.move(Path.of(from), Path.of(to), StandardCopyOption.REPLACE_EXISTING);
    }
}''',
        'androidx/annotation/NonNull.java': 'package androidx.annotation; public @interface NonNull {}',
        'android/text/TextUtils.java': '''package android.text;
public class TextUtils { public static boolean isEmpty(CharSequence s) { return s == null || s.length() == 0; }}''',
        'org/telegram/messenger/ApplicationLoader.java': '''package org.telegram.messenger;
import java.io.File;
public class ApplicationLoader {
    public static final ApplicationLoader applicationContext = new ApplicationLoader();
    public File getFilesDir() { return new File("files"); }
    public File getCacheDir() { return new File("cache"); }
}''',
        'org/telegram/messenger/FileLog.java': '''package org.telegram.messenger;
public class FileLog { public static void e(Object... args) {} }''',
    }
    for name, contents in stubs.items():
        path = out / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(contents, encoding='utf-8')
    errors = (ICONS / 'IconPackStorageError.java').read_text(encoding='utf-8')
    (out / 'IconPackStorageError.java').write_text('package app.exteraless.icons;\n' +
        errors[errors.index('public enum'):errors.index('    public String getLocalizedMessage')] + '}', encoding='utf-8')
    manager = (ICONS / 'IconPackManager.java').read_text(encoding='utf-8')
    edits = manager[manager.index('    public boolean saveCustomIcon('):manager.index('    public void invalidateIconCaches(')]
    edits += java_block(manager, 'private static String extensionOf(') + '\n' + java_block(manager, 'private static void copy(')
    sheet = (ICONS / 'ui/NewIconPackBottomSheet.java').read_text(encoding='utf-8')
    edits += '\n' + java_block(sheet, 'private void save(')
    edits += '\n' + manager[manager.index('    public void deletePack('):manager.index('    public interface InstallCallback')]
    activity = (ICONS / 'IconPacksActivity.java').read_text(encoding='utf-8')
    removal = java_block(activity, 'private void showDeleteDialog(')
    removal = removal[removal.index('builder.setPositiveButton'):removal.index('builder.setNegativeButton')]
    edits += '\n    private void delete(IconPack pack) {\n' + removal + '    }'
    test = (ROOT / 'tests/android/IconPackFileTest.java').read_text(encoding='utf-8')
    (out / 'IconPackFileTest.java').write_text(test.replace('// EDITS', edits), encoding='utf-8')
    editor = (ICONS / 'IconPacksEditorActivity.java').read_text(encoding='utf-8')
    lifecycle = editor[editor.index('    private static final ArrayList<IconEntry> cachedIcons'):editor.index('    private final String packId;')]
    lifecycle += java_block(editor, 'private static class IconEntry') + '\n' + java_block(editor, 'private void loadIconsAsync(')
    if 'public void onFragmentDestroy()' in editor:
        lifecycle += '\n' + java_block(editor, 'public void onFragmentDestroy()')
    template = (ROOT / 'tests/android/IconEditorTest.java').read_text(encoding='utf-8')
    (out / 'IconEditorTest.java').write_text(template.replace('// EDITOR', lifecycle), encoding='utf-8')
    subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', jars[-1], '-d', out, *out.rglob('*.java'),
                    ICONS / 'IconPack.java', ICONS / 'IconPackStorage.java'], check=True)
    return os.pathsep.join((str(out), str(jars[-1])))


@pytest.mark.parametrize('scenario', [
    'shared-reset', 'shared-replace', 'shared-overwrite', 'source-is-target', 'reset-last',
    'replace', 'failed-edit', 'large-metadata', 'empty-name', 'two-shares', 'same-name',
    'nested', 'same-folder-name', 'bad-reinstall', 'replace-pack', 'roundtrip',
    'failed-staging', 'failed-install', 'failed-reset', 'stale-export',
    'legacy-icons', 'legacy-modern-first', 'legacy-modern-last', 'legacy-reset',
    'rename-after-edit', 'rename-after-delete', 'delete-active', 'delete-inactive', 'delete-closed',
])
def test_icon_pack_files(icon_classes, tmp_path, scenario):
    subprocess.run(['java', '-ea', '-cp', icon_classes, 'app.exteraless.icons.IconPackFileTest', scenario],
                   cwd=tmp_path, check=True, timeout=12)


@pytest.mark.parametrize('scenario', ['shared', 'closed', 'reopen', 'failure', 'late', 'cached'])
def test_icon_pack_editor(icon_classes, scenario):
    subprocess.run(['java', '-ea', '-cp', icon_classes, 'IconEditorTest', scenario], check=True, timeout=10)
