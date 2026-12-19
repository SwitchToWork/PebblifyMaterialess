"""Run the language picker and dialog coroutine with deterministic UI and transport."""
import os
import subprocess
from pathlib import Path

import pytest

from kotlin_harness import cached_jar, kotlin_toolchain

ROOT = Path(__file__).resolve().parents[1]
NEKO = ROOT / "TMessagesProj/src/main/java/tw/nekomimi/nekogram"


@pytest.fixture(scope="module")
def kotlin_translations(tmp_path_factory):
    cache, dependencies, stdlib = kotlin_toolchain()
    coroutines = cached_jar(cache, "org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm")
    if not coroutines:
        pytest.skip("Kotlin coroutines from the project Gradle cache required")
    output = tmp_path_factory.mktemp("nagram-translations")
    translator = (NEKO / "translate/Translator.kt").read_text(encoding="utf-8")
    langs = (NEKO / "utils/Langs.kt").read_text(encoding="utf-8")
    popup = (NEKO / "ui/PopupBuilder.kt").read_text(encoding="utf-8")
    dialog = (NEKO / "parts/DialogTrans.kt").read_text(encoding="utf-8")
    telegram = (NEKO / "translate/source/TelegramAPITranslator.kt").read_text(encoding="utf-8")
    template = (ROOT / "tests/nagram/TranslationTest.kt").read_text(encoding="utf-8")
    source = template.replace("// DELEGATE", langs[langs.index("fun <T, R> receive"):langs.index("operator fun <F>")])
    source = source.replace("// POPUP", popup[popup.index("class PopupBuilder"):])
    source = source.replace("// LOCALES", translator[translator.index("val String.code2Locale"):translator.index('@Suppress("ConstPropertyName")')])
    start = translator.index("private val availableLocaleList")
    source = source.replace("// LANGUAGES", translator[start:translator.index("data class ProviderInfo", start)])
    start = translator.index("@JvmOverloads", translator.index("fun showProviderSelect"))
    picker = translator[start:translator.index("interface TranslateCallBack", start)]
    source = source.replace("// PICKER", picker)
    source = source.replace("// CONVERSION", telegram[telegram.index("fun convertLanguageCode"):telegram.rindex("}")])
    source = source.replace("// DIALOG", dialog[dialog.index("@JvmOverloads"):])
    path = output / "TranslationTest.kt"
    path.write_text(source, encoding="utf-8")
    classpath = os.pathsep.join(map(str, [output, stdlib, coroutines]))
    subprocess.run(["java", "-cp", os.pathsep.join(map(str, dependencies)),
                    "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler", "-no-stdlib", "-no-reflect",
                    "-classpath", classpath, "-d", output, path], check=True)
    return classpath


@pytest.mark.parametrize("scenario", [
    "app-language", "region", "favorites", "only-default", "input", "more", "same-label",
    "dialog-error", "dialog-cancel", "dialog-success", "provider-change", "turkish", "settings-default",
])
def test_translation(kotlin_translations, scenario):
    subprocess.run(["java", "-ea", "-cp", kotlin_translations, "TranslationTestKt", scenario], check=True)
