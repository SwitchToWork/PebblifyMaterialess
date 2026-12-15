"""Run the share sheet's send branches with a recording sender, without network access."""
import subprocess
from pathlib import Path

import pytest

from java_source import java_block

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'TMessagesProj/src/main/java/org/telegram'


@pytest.fixture(scope='module')
def share_classes(tmp_path_factory):
    folder = tmp_path_factory.mktemp('share-destinations')
    sheet = (JAVA / 'ui/Components/ShareAlert.java').read_text(encoding='utf-8')
    helper = (JAVA / 'messenger/SendMessagesHelper.java').read_text(encoding='utf-8')
    code = (ROOT / 'tests/android/ShareDestinationTest.java').read_text(encoding='utf-8')
    code = code.replace('// SEND', java_block(sheet, 'protected void sendInternal('))
    code = code.replace('// SHORT_FORWARD', java_block(helper, 'public int sendMessage(ArrayList<MessageObject> messages, final long peer, boolean forwardFromMyName, boolean hideCaption, boolean notify, int scheduleDate, MessageObject'))
    file = folder / 'ShareDestinationTest.java'
    file.write_text(code, encoding='utf-8')
    subprocess.run(['javac', '-encoding', 'UTF-8', file], check=True)
    return folder


@pytest.mark.parametrize('kind', ['message', 'link', 'story'])
@pytest.mark.parametrize('after', [True, False])
@pytest.mark.parametrize('topic', ['plain', 'group', 'direct'])
@pytest.mark.parametrize('scenario', ['comment', 'no-comment', 'multiple'])
def test_share_destinations(share_classes, kind, after, topic, scenario):
    subprocess.run(['java', '-ea', '-cp', share_classes, 'ShareDestinationTest', kind, str(after), topic, scenario], check=True)
