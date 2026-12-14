"""Run Instant View translation with manually dispatched IO, UI and provider responses."""
import os
import subprocess
from pathlib import Path

import pytest

from java_source import java_block
from kotlin_harness import cached_jar, kotlin_toolchain

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "TMessagesProj/src/main/java"
NEKO = JAVA / "tw/nekomimi/nekogram"


@pytest.fixture(scope="module")
def articles(tmp_path_factory):
    cache, dependencies, stdlib = kotlin_toolchain()
    coroutines = cached_jar(cache, "org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm", "1.11.0")
    if not coroutines:
        pytest.skip("Kotlin coroutines required in the Gradle cache")
    output = tmp_path_factory.mktemp("article-translation")
    template = (ROOT / "tests/nagram/ArticleTranslationTest.kt").read_text(encoding="utf-8")
    article = (NEKO / "parts/ArticleTrans.kt").read_text(encoding="utf-8")
    translator = (NEKO / "translate/Translator.kt").read_text(encoding="utf-8")
    start = translator.index("        @Throws(Exception::class)\n        suspend fun translateArticle(")
    functions = translator[start:translator.index("        @Throws(Exception::class)\n        private suspend fun translateBase", start)]
    body = article[article.index("private fun extractTextPlainLeaves"):]
    path = output / "ArticleTranslationTest.kt"
    path.write_text(template.replace("// TRANSLATOR", functions).replace("// PRODUCTION", body), encoding="utf-8")
    classpath = os.pathsep.join(map(str, [output, stdlib, coroutines]))
    subprocess.run(["java", "-cp", os.pathsep.join(map(str, dependencies)),
                    "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler", "-no-stdlib", "-no-reflect",
                    "-classpath", classpath, "-d", output, path], check=True)
    return classpath


@pytest.mark.parametrize("scenario", [
    "success", "progress", "reuse", "language", "provider", "separate", "same-page", "switch", "retry",
    "spoiler", "cancel", "cancel-delivery", "partial", "small-error", "parallelism", "pinned", "owner",
    "dismiss", "retry-page", "retry-replaced", "closed-same-adapter",
])
def test_article(articles, scenario):
    subprocess.run(["java", "-ea", "-cp", articles, "ArticleTranslationTestKt", scenario], check=True, timeout=8)


def test_plain_text_ignores_other_viewers(tmp_path):
    kotlin_toolchain()
    viewer = (JAVA / "org/telegram/ui/ArticleViewer.java").read_text(encoding="utf-8")
    body = java_block(viewer, "public static CharSequence getPlainText(")
    plain = java_block(body, "if (richText instanceof TL_iv.textPlain)")
    path = tmp_path / "ArticleText.java"
    path.write_text('''import java.util.HashMap;
class ArticleText {
    static class TL_iv { static class textPlain { String text = "Cocoon AI Summary"; } }
    static ArticleText Instance = new ArticleText();
    ArticleText[] pages = {this};
    ArticleText adapter = this;
    boolean trans = true;
    HashMap<String,String> translatedTextCache = new HashMap<>();
    static CharSequence read(Object richText) {
        // PLAIN
        return "";
    }
    public static void main(String[] args) {
        Instance.translatedTextCache.put("Cocoon AI Summary", "Translated elsewhere");
        assert "Cocoon AI Summary".equals(read(new TL_iv.textPlain()));
    }
}'''.replace("// PLAIN", plain), encoding="utf-8")
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", tmp_path, path], check=True)
    subprocess.run(["java", "-ea", "-cp", tmp_path, "ArticleText"], check=True)


def test_precompiled_article_cache_reader(tmp_path):
    """Compile a reader against the public 1.7.4 field, then replace just its provider."""
    kotlin_toolchain()
    viewer = (JAVA / "org/telegram/ui/ArticleViewer.java").read_text(encoding="utf-8")
    field = next(line for line in viewer.splitlines() if " translatedTextCache = " in line)
    adapter = tmp_path / "WebpageAdapter.java"
    source = "import java.util.*; import java.util.concurrent.*; class WebpageAdapter { %s }"
    adapter.write_text(source % "public final HashMap<String, String> translatedTextCache = new HashMap<>();", encoding="utf-8")
    reader = tmp_path / "Reader.java"
    reader.write_text('''class Reader {
        public static void main(String[] args) {
            WebpageAdapter adapter = new WebpageAdapter();
            adapter.translatedTextCache.put("key", "value");
            assert "value".equals(adapter.translatedTextCache.get("key"));
        }
    }''', encoding="utf-8")
    subprocess.run(["javac", "-d", tmp_path, adapter, reader], check=True)
    adapter.write_text(source % field, encoding="utf-8")
    subprocess.run(["javac", "-d", tmp_path, adapter], check=True)
    subprocess.run(["java", "-ea", "-cp", tmp_path, "Reader"], check=True)
