package com.pinquiz.lock.data.remote

import com.pinquiz.lock.data.model.CefrLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Lấy từ tiếng Anh ngẫu nhiên thực sự từ Internet (không cần API key):
 * 1) Ưu tiên Random Word API (random-word-api.herokuapp.com/word?number=25)
 * 2) Nếu bận/lỗi thì gọi Datamuse API với tiền tố chữ cái ngẫu nhiên + lọc tần suất theo CEFR
 * 3) Free Dictionary API: lấy phiên âm IPA & từ loại
 * 4) Datamuse API (ml=): lấy 3 từ gần nghĩa gây nhiễu
 * 5) MyMemory API: dịch nghĩa Anh -> Việt
 */
class InternetVocabularyClient {

    suspend fun fetchWordPool(level: CefrLevel, excludeWords: Set<String>): List<String> =
        withContext(Dispatchers.IO) {
            // Nguồn 1: Random Word API thực sự
            val trulyRandom = runCatching {
                val json = httpGet("https://random-word-api.herokuapp.com/word?number=30")
                val arr = JSONArray(json)
                val out = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val w = arr.optString(i).trim().lowercase()
                    if (w.length in 4..13 && w.all { it.isLetter() } && !excludeWords.contains(w)) {
                        out.add(w)
                    }
                }
                out.shuffled()
            }.getOrDefault(emptyList())

            if (trulyRandom.isNotEmpty()) {
                return@withContext trulyRandom
            }

            // Nguồn 2: Datamuse quét 2 ký tự ngẫu nhiên bất kỳ trong bảng chữ cái
            runCatching {
                val c1 = ('a'..'z').random()
                val c2 = listOf('a', 'e', 'i', 'o', 'u', 'r', 'n', 't', 'l', 's').random()
                val json = httpGet("https://api.datamuse.com/words?sp=$c1$c2*&md=pf&max=80")
                val array = JSONArray(json)
                val candidates = mutableListOf<String>()

                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val word = obj.optString("word").trim().lowercase()
                    if (word.length !in 4..13 || !word.all { it.isLetter() } || excludeWords.contains(word)) {
                        continue
                    }

                    val freq = parseFrequency(obj.optJSONArray("tags"))
                    val matchesLevel = when (level) {
                        CefrLevel.A1, CefrLevel.A2 -> freq >= 10.0 || freq == -1.0
                        CefrLevel.B1, CefrLevel.B2 -> freq in 1.0..45.0 || freq == -1.0
                        CefrLevel.C1, CefrLevel.C2 -> freq in 0.05..8.0 || freq == -1.0
                    }
                    if (matchesLevel) {
                        candidates.add(word)
                    }
                }
                candidates.shuffled()
            }.getOrDefault(emptyList())
        }

    suspend fun fetchDictionaryInfo(englishWord: String): Pair<String?, String?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = URLEncoder.encode(englishWord.trim().lowercase(), "UTF-8")
                val json = httpGet("https://api.dictionaryapi.dev/api/v2/entries/en/$encoded")
                val root = JSONArray(json)
                if (root.length() == 0) return@runCatching (null to null)

                val firstEntry = root.getJSONObject(0)
                var phonetic: String? = firstEntry.optString("phonetic").takeIf { it.isNotBlank() }
                if (phonetic == null) {
                    val phonetics = firstEntry.optJSONArray("phonetics")
                    if (phonetics != null) {
                        for (i in 0 until phonetics.length()) {
                            val text = phonetics.getJSONObject(i).optString("text")
                            if (text.isNotBlank()) {
                                phonetic = text
                                break
                            }
                        }
                    }
                }

                val meanings = firstEntry.optJSONArray("meanings")
                val rawPos = meanings?.optJSONObject(0)?.optString("partOfSpeech")
                val viPos = when (rawPos?.lowercase()) {
                    "noun" -> "danh từ"
                    "verb" -> "động từ"
                    "adjective" -> "tính từ"
                    "adverb" -> "trạng từ"
                    else -> null
                }
                phonetic to viPos
            }.getOrDefault(null to null)
        }

    suspend fun fetchPhonetic(englishWord: String): String? = fetchDictionaryInfo(englishWord).first

    suspend fun fetchSimilarWords(englishWord: String, maxCount: Int = 3): List<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = URLEncoder.encode(englishWord.trim().lowercase(), "UTF-8")
                val json = httpGet("https://api.datamuse.com/words?ml=$encoded&max=${maxCount + 10}")
                val array = JSONArray(json)
                val out = mutableListOf<String>()
                for (i in 0 until array.length()) {
                    val word = array.getJSONObject(i).optString("word").trim().lowercase()
                    if (word.isNotBlank() &&
                        word.all { it.isLetter() } &&
                        !word.equals(englishWord, ignoreCase = true)
                    ) {
                        out.add(word)
                    }
                    if (out.size >= maxCount) break
                }
                out
            }.getOrDefault(emptyList())
        }

    suspend fun translateEnToVi(englishWord: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(englishWord.trim(), "UTF-8")
            val json = httpGet("https://api.mymemory.translated.net/get?q=$encoded&langpair=en|vi")
            val root = JSONObject(json)
            val translated = root.optJSONObject("responseData")
                ?.optString("translatedText")
                ?.trim()
                ?.lowercase()
                .orEmpty()
            if (translated.isBlank() ||
                translated.equals(englishWord.trim(), ignoreCase = true) ||
                translated.contains("mymemory warning", ignoreCase = true)
            ) {
                null
            } else {
                translated
            }
        }.getOrNull()
    }

    private fun parseFrequency(tags: JSONArray?): Double {
        if (tags == null) return -1.0
        for (i in 0 until tags.length()) {
            val t = tags.optString(i)
            if (t.startsWith("f:")) {
                return t.removePrefix("f:").toDoubleOrNull() ?: -1.0
            }
        }
        return -1.0
    }

    private fun httpGet(urlString: String): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
