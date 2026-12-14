"""Run the actual folder reorder, persistence and selection code with two account stores."""
import shutil
import subprocess
from pathlib import Path

import pytest

from java_source import java_block

ROOT = Path(__file__).resolve().parents[1]
UI = ROOT / 'TMessagesProj/src/main/java/org/telegram/ui'


@pytest.fixture(scope='module')
def folder_tabs(tmp_path_factory):
    if not shutil.which('javac'):
        pytest.skip('JDK required')
    code = (UI / 'Components/FilterTabsView.java').read_text(encoding='utf-8')
    dialogs = (UI / 'DialogsActivity.java').read_text(encoding='utf-8')
    template = (ROOT / 'tests/android/FolderTabsTest.java').read_text(encoding='utf-8')
    parts = ['public void setIsEditing(', 'public void removeTabs()', 'public int getStableId(',
             'public int getTabsCount()', 'public Tab getTab(', 'public int getCurrentTabId()',
             'public int getDefaultTabId()', 'public Tab findDefaultTab()', 'public void selectDefaultTab()',
             'public boolean hasTab(', 'public int getCurrentTabStableId()', 'public void resetTabId()',
             'public boolean selectTabWithStableId(', 'public int getFirstTabId()', 'public boolean isEmpty()',
             'private void addTab(Tab tab,', 'public int getCurrentFilterId()']
    source = template.replace('// VIEW', '\n'.join(java_block(code, signature) for signature in parts))
    source = source.replace('// ADAPTER', code[code.index('        public void swapElements('):code.index('\n    }\n\n    public class TouchHelperCallback')])
    source = source.replace('// OPEN', java_block(dialogs, 'public void scrollToFolder('))
    source = source.replace('// REORDER', java_block(dialogs, 'public void onPageReorder(int fromId,'))
    start = dialogs.index('                boolean updateCurrentTab = filterTabsView.isEmpty();')
    end = dialogs.index('                for (int a = 0; a < viewPages.length;', start)
    source = source.replace('// REBUILD', dialogs[start:end].replace('app.exteraless.chats.', ''))
    out = tmp_path_factory.mktemp('folder-tabs')
    path = out / 'FolderTabsTest.java'
    path.write_text(source, encoding='utf-8')
    subprocess.run(['javac', '-encoding', 'UTF-8', '-d', out, path], check=True)
    return out


@pytest.mark.parametrize('scenario', [
    'switch-account', 'save-after-switch', 'hidden', 'temporarily-visible', 'default-in-middle',
    'default-absent', 'list-shrank', 'folder-replaced', 'restore-default', 'restore-selected',
    'restore-previous', 'restore-other-account', 'reset-stable', 'open-hidden', 'open-visible',
    'open-default', 'open-already-selected', 'undo', 'owner-replaced',
    'owner-before-save', 'rebuild-remove-before', 'rebuild-reorder', 'rebuild-new-objects',
    'rebuild-removed', 'rebuild-hidden', 'rebuild-startup', 'rebuild-hidden-startup',
    'permutations',
])
def test_folder_tabs(folder_tabs, scenario):
    subprocess.run(['java', '-ea', '-cp', folder_tabs, 'FolderTabsTest', scenario], check=True, timeout=8)
