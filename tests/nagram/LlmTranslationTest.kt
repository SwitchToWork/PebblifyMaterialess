import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

object FileLog {
    val records = mutableListOf<String>()
    fun d(message: String) { records.add(message) }
}
object R { object string { const val ApiKeyNotSet = 1; const val UnknownError = 2 } }
fun getString(id: Int) = "error-$id"
object PresetRegistry { const val GOOGLE_AGENT_PLATFORM = 10 }
class Config(var raw: String = "") {
    fun Int() = raw.toInt()
    fun String() = raw
    fun Bool() = true
}
object NaConfig {
    val llmProviderPreset = Config("1")
    val llmSystemPrompt = Config()
    val llmUserPrompt = Config()
    val llmUseContext = Config()
}
object LlmConfig {
    var switch = false
    val primary = Config("  a-ZZ, , a-ZZ,b-YY ")
    fun getApiKeyConfigItem(provider: Int): Config {
        if (switch) NaConfig.llmProviderPreset.raw = "10"
        return if (provider == 1) primary else Config("other")
    }
    fun getEffectiveBaseUrl(provider: Int) = "endpoint-$provider"
    fun getEffectiveModelName(provider: Int) = "model-$provider"
}
class Result {
    val isSuccess = true
    fun httpCode() = 200
    fun error(): String? = null
    fun data(): String? = "translated"
}
object OpenAICompatClient {
    val calls = mutableListOf<List<String>>()
    lateinit var payload: JSONArray
    fun chatCompletions(url: String, key: String, model: String, messages: JSONArray): Result {
        calls.add(listOf(url, key, model))
        payload = messages
        return Result()
    }
}
object VertexGeminiClient {
    fun generateContent(url: String, key: String, model: String, messages: JSONArray) =
        OpenAICompatClient.chatCompletions(url, key, model, messages)
}
object LLMTranslator {
    private fun currentTranslationContext(): String? = "private-thread"
    // PRODUCTION
    fun translate() = doLLMTranslate("French", "private-message @toLang")
}

fun main(args: Array<String>) {
    val calls = OpenAICompatClient.calls
    when (args.single()) {
        "switch" -> {
            LlmConfig.switch = true
            LLMTranslator.translate()
            LLMTranslator.translate()
            check(calls[0] == listOf("endpoint-1", "a-ZZ", "model-1"))
            check(calls[1] == listOf("endpoint-10", "other", "model-10"))
        }
        "rotation" -> {
            repeat(5) { LLMTranslator.translate() }
            LlmConfig.primary.raw = "changed"
            LLMTranslator.translate()
            check(calls.map { it[1] } == listOf("a-ZZ", "b-YY", "a-ZZ", "b-YY", "a-ZZ", "changed"))
        }
        "prompt" -> {
            NaConfig.llmUserPrompt.raw = "@toLang / @text / @toLang"
            LLMTranslator.translate()
            val messages = OpenAICompatClient.payload
            check(messages.getJSONObject(1).getString("content").contains("private-thread"))
            check(messages.getJSONObject(2).getString("content") == "French / <TEXT>private-message @toLang</TEXT> / French")
        }
        "logs" -> {
            check(LLMTranslator.translate() == "translated")
            check(FileLog.records.none { it.contains("private-") || it.contains("ZZ") })
        }
        "empty" -> {
            LlmConfig.primary.raw = " , , "
            check(runCatching { LLMTranslator.translate() }.exceptionOrNull() is UnsupportedOperationException)
            check(calls.isEmpty())
        }
        else -> error("Unknown scenario")
    }
}
