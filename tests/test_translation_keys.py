"""Verify value semantics for the in-flight story and photo/message keys."""
import shutil
import subprocess
from pathlib import Path

import pytest

from java_source import java_block

ROOT = Path(__file__).resolve().parents[1]
CONTROLLER = ROOT / "TMessagesProj/src/main/java/org/telegram/messenger/TranslateController.java"
UTILS = ROOT / "TMessagesProj/src/main/java/app/exteraless/utils/text/TranslatorUtils.java"


@pytest.fixture(scope="module")
def key_classes(tmp_path_factory):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    source = CONTROLLER.read_text(encoding="utf-8")
    harness = (ROOT / "tests/ai/TranslationKeyTest.java").read_text(encoding="utf-8")
    harness = harness.replace("// STORY_KEY", java_block(source, "private static class StoryKey"))
    harness = harness.replace("// MESSAGE_KEY", java_block(source, "private static class MessageKey"))
    utils = UTILS.read_text(encoding="utf-8")
    harness = harness.replace("// RESOLVE", java_block(utils, "public static String getResolvedTargetLanguageCode()"))
    harness = harness.replace("// CONTROLLER", "\n".join(java_block(source, signature) for signature in (
        "public boolean canTranslateStory(", "public boolean canTranslatePhoto(", "public void translateStory(",
        "public void translatePhoto(", "public static String normalizeLanguage(", "public boolean isTranslatingStory(")))
    if "public static boolean matchesTargetLanguage(" in utils:
        harness = harness.replace("// MATCH", java_block(utils, "public static boolean matchesTargetLanguage("))
    output = tmp_path_factory.mktemp("translation-keys")
    (output / "TranslationKeyTest.java").write_text(harness, encoding="utf-8")
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", output, str(output / "TranslationKeyTest.java")], check=True)
    return output


def test_story_and_message_keys_deduplicate_by_owner_and_identifier(key_classes):
    subprocess.run(["java", "-ea", "-cp", key_classes, "TranslationKeyTest"], check=True)


@pytest.mark.parametrize("scenario", ["photo", "story", "telegram-photo", "telegram-story", "explicit", "restricted", "legacy", "null-entities"])
def test_media_translation(key_classes, scenario):
    subprocess.run(["java", "-ea", "-cp", key_classes, "TranslationKeyTest", scenario], check=True)


def test_translation_uses_transcription_text():
    source = CONTROLLER.read_text(encoding="utf-8")
    dispatch = java_block(source, "private void pushToTranslate(")
    assert "source.text = message.messageOwner.voiceTranscription;" in dispatch
    assert "MessageHelper.shouldSkipTranslation(source.text)" in dispatch
    assert "Translator.translateWithContext(TranslatorKt.getCode2Locale(language), source.text, sourceEntities" in dispatch
