"""Exercise release delivery without contacting Telegram."""
import runpy
import sys
from pathlib import Path
from types import SimpleNamespace

import pytest


SCRIPT = Path(__file__).resolve().parents[1] / '.github/scripts/send_apk.py'


@pytest.mark.parametrize('message,expected', [
    ('Fix the update screen [skip telegram]', 0),
    ('New build\n\n[SKIP TELEGRAM]', 0),
    ('Normal release', 1),
    ('', 1),
])
def test_ota_delivery(tmp_path, monkeypatch, message, expected):
    sent = []

    class TestClient:
        def __init__(self, *args, **kwargs):
            assert expected, 'The OTA-only build opened a Telegram client'

        async def __aenter__(self):
            return self

        async def __aexit__(self, *args):
            pass

        async def send_document(self, chat, apk, **kwargs):
            assert kwargs['file_name'] == Path(apk).name
            assert 'materialless' in kwargs['caption']
            sent.append((chat, Path(apk).name))
            return SimpleNamespace(id=1)

    monkeypatch.setitem(sys.modules, 'pyrogram', SimpleNamespace(Client=TestClient))
    monkeypatch.chdir(tmp_path)
    monkeypatch.setenv('COMMIT_MESSAGE', message)
    monkeypatch.delenv('GITHUB_EVENT_PATH', raising=False)
    monkeypatch.delenv('CI_COMMITS_FILE', raising=False)
    if expected:
        for key in ('TG_API_ID', 'TG_API_HASH', 'TG_BOT_TOKEN', 'TG_CHAT_ID'):
            monkeypatch.setenv(key, '1')
        folder = tmp_path / 'TMessagesProj/build/outputs/apk/release'
        folder.mkdir(parents=True)
        (folder / 'materialless-v1.7.9-abcdef0-1329.apk').write_bytes(b'test')
    runpy.run_path(str(SCRIPT))
    assert sent == [(1, 'materialless-v1.7.9-abcdef0-1329.apk')] * expected
