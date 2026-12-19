"""Check LLM translation with a simulated preset switch during key selection."""
import os
import subprocess
from pathlib import Path

import pytest

from kotlin_harness import cached_jar, kotlin_toolchain

ROOT = Path(__file__).resolve().parents[1]
SOURCES = ROOT / "TMessagesProj/src/main/java/tw/nekomimi/nekogram/translate/source"


@pytest.fixture(scope="module")
def llm_translation(tmp_path_factory):
    cache, dependencies, stdlib = kotlin_toolchain()
    json = cached_jar(cache, "org.json", "json")
    if not json:
        pytest.skip("JSON-java required in the project Gradle cache")
    output = tmp_path_factory.mktemp("llm-translation")
    llm = (SOURCES / "LLMTranslator.kt").read_text(encoding="utf-8")
    template = (ROOT / "tests/nagram/LlmTranslationTest.kt").read_text(encoding="utf-8")
    keys = llm[llm.index("    private var apiKeys:"):llm.index("    override suspend fun doTranslate(")]
    request = llm[llm.index("    @Throws(IOException::class"):llm.index("    private fun backoffDelayMillis(")]
    prompts = llm[llm.index("    private fun generatePrompt("):llm.rindex("}")]
    path = output / "LlmTranslationTest.kt"
    path.write_text(template.replace("// PRODUCTION", keys + request + prompts), encoding="utf-8")
    classpath = os.pathsep.join(map(str, [output, stdlib, json]))
    subprocess.run(["java", "-cp", os.pathsep.join(map(str, dependencies)),
                    "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler", "-no-stdlib", "-no-reflect",
                    "-classpath", classpath, "-d", output, path], check=True)
    return classpath


@pytest.mark.parametrize("scenario", ["switch", "rotation", "prompt", "logs", "empty"])
def test_llm_translation(llm_translation, scenario):
    subprocess.run(["java", "-cp", llm_translation, "LlmTranslationTestKt", scenario], check=True)


@pytest.mark.parametrize("file", ["LingoTranslator.kt", "raw/BingTranslatorRaw.java", "GoogleTranslator.kt"])
def test_translation_logs_exclude_request_and_response_data(file):
    source = (SOURCES / file).read_text(encoding="utf-8")
    logs = [line.strip() for line in source.splitlines() if "FileLog." in line]
    for log in logs:
        assert all(name not in log for name in ("$query", "$requestJsonPayload", "$sourceJsonArray", "$target",
                                                "$bodyString", "+ token", "+ key", ", e)")), log
