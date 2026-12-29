package com.pinquiz.lock.data

import android.content.Context
import android.net.Uri
import com.pinquiz.lock.data.local.DefaultVocabularyBank
import com.pinquiz.lock.data.local.ExcelQuizParser
import com.pinquiz.lock.data.model.CefrLevel
import com.pinquiz.lock.data.model.DataSourceType
import com.pinquiz.lock.data.model.QuizOption
import com.pinquiz.lock.data.model.QuizQuestion
import com.pinquiz.lock.data.model.TranslationDirection
import com.pinquiz.lock.data.model.VocabEntry
import com.pinquiz.lock.data.remote.InternetVocabularyClient
import java.util.UUID

class QuizRepository(context: Context) {
    private val excelParser = ExcelQuizParser(context)
    private val internetClient = InternetVocabularyClient()
    private val phoneticCache = mutableMapOf<String, String>()
    private val recentWords = ArrayDeque<String>()
    private val maxRecent = 30
    private val remotePools = mutableMapOf<CefrLevel, MutableList<String>>()

    suspend fun loadExcelQuestions(uri: Uri): Result<List<QuizQuestion>> = excelParser.parse(uri)

    suspend fun generateCefrQuestion(
        level: CefrLevel,
        direction: TranslationDirection
    ): QuizQuestion {
        val effectiveDirection = when (direction) {
            TranslationDirection.MIXED -> if (listOf(true, false).random()) {
                TranslationDirection.EN_TO_VI
            } else {
                TranslationDirection.VI_TO_EN
            }
            else -> direction
        }

        // Thử tối đa 4 từ ngẫu nhiên từ Internet để đảm bảo lấy được từ có nghĩa tiếng Việt + 3 đáp án nhiễu
        repeat(4) {
            val liveQuestion = runCatching {
                tryBuildLiveInternetQuestion(level, effectiveDirection)
            }.getOrNull()
            if (liveQuestion != null) return liveQuestion
        }

        // Fallback offline (72 từ CEFR, vẫn tránh lặp 30 từ gần nhất)
        val allInLevel = DefaultVocabularyBank.entries.filter { it.level == level }
            .ifEmpty { DefaultVocabularyBank.entries }
        val nonRecent = allInLevel.filterNot { recentWords.contains(it.english.lowercase()) }
        val entry = (if (nonRecent.isNotEmpty()) nonRecent else allInLevel).random()
        markRecent(entry.english)

        val resolvedPhonetic = phoneticCache[entry.english]
            ?: internetClient.fetchPhonetic(entry.english)?.also { phoneticCache[entry.english] = it }
            ?: entry.phonetic

        return when (effectiveDirection) {
            TranslationDirection.EN_TO_VI -> buildEnToViFromEntry(entry, resolvedPhonetic)
            else -> buildViToEnFromEntry(entry, resolvedPhonetic)
        }
    }

    private suspend fun tryBuildLiveInternetQuestion(
        level: CefrLevel,
        direction: TranslationDirection
    ): QuizQuestion? {
        val pool = remotePools.getOrPut(level) { mutableListOf() }
        if (pool.size < 6) {
            pool.addAll(internetClient.fetchWordPool(level, recentWords.toSet()))
        }
        val word = pool.removeFirstOrNull() ?: return null
        val (phonetic, pos) = internetClient.fetchDictionaryInfo(word)
        val viMeaning = internetClient.translateEnToVi(word) ?: return null
        val similarWords = internetClient.fetchSimilarWords(word, maxCount = 3)
        if (similarWords.size < 3) return null

        markRecent(word)
        phonetic?.let { phoneticCache[word] = it }

        return if (direction == TranslationDirection.EN_TO_VI) {
            val distractorMeanings = similarWords.mapNotNull { sim ->
                internetClient.translateEnToVi(sim)
            }.distinctBy { it.lowercase() }
                .filterNot { it.equals(viMeaning, ignoreCase = true) }

            if (distractorMeanings.size < 3) return null

            val options = buildList {
                add(QuizOption(id = "ok", text = viMeaning, isCorrect = true))
                distractorMeanings.take(3).forEachIndexed { idx, vi ->
                    add(QuizOption(id = "d_$idx", text = vi, isCorrect = false))
                }
            }.shuffled()

            QuizQuestion(
                id = UUID.randomUUID().toString(),
                prompt = word,
                promptPhonetic = phonetic,
                direction = TranslationDirection.EN_TO_VI,
                level = level,
                partOfSpeech = pos,
                options = options,
                source = DataSourceType.INTERNET
            )
        } else {
            val options = buildList {
                add(QuizOption(id = "ok", text = word, phonetic = phonetic, isCorrect = true))
                similarWords.take(3).forEachIndexed { idx, sim ->
                    val simPhonetic = phoneticCache[sim]
                        ?: internetClient.fetchPhonetic(sim)?.also { phoneticCache[sim] = it }
                    add(QuizOption(id = "d_$idx", text = sim, phonetic = simPhonetic, isCorrect = false))
                }
            }.shuffled()

            QuizQuestion(
                id = UUID.randomUUID().toString(),
                prompt = viMeaning,
                promptPhonetic = null,
                direction = TranslationDirection.VI_TO_EN,
                level = level,
                partOfSpeech = pos,
                options = options,
                source = DataSourceType.INTERNET
            )
        }
    }

    private fun buildEnToViFromEntry(entry: VocabEntry, phonetic: String): QuizQuestion {
        val options = buildList {
            add(QuizOption(id = "ok", text = entry.vietnamese, isCorrect = true))
            entry.similarVietnamese.take(3).forEachIndexed { idx, vi ->
                add(QuizOption(id = "d_$idx", text = vi, isCorrect = false))
            }
        }.shuffled()

        return QuizQuestion(
            id = UUID.randomUUID().toString(),
            prompt = entry.english,
            promptPhonetic = phonetic,
            direction = TranslationDirection.EN_TO_VI,
            level = entry.level,
            partOfSpeech = entry.partOfSpeech,
            options = options,
            source = DataSourceType.INTERNET
        )
    }

    private suspend fun buildViToEnFromEntry(entry: VocabEntry, phonetic: String): QuizQuestion {
        val remoteSimilar = internetClient.fetchSimilarWords(entry.english, maxCount = 3)
        val distractors = (entry.similarEnglish + remoteSimilar)
            .distinctBy { it.lowercase() }
            .filterNot { it.equals(entry.english, ignoreCase = true) }
            .take(3)

        val options = buildList {
            add(QuizOption(id = "ok", text = entry.english, phonetic = phonetic, isCorrect = true))
            distractors.forEachIndexed { idx, en ->
                val knownPhonetic = phoneticCache[en]
                    ?: DefaultVocabularyBank.entries.firstOrNull {
                        it.english.equals(en, ignoreCase = true)
                    }?.phonetic
                    ?: internetClient.fetchPhonetic(en)?.also { phoneticCache[en] = it }

                add(QuizOption(id = "d_$idx", text = en, phonetic = knownPhonetic, isCorrect = false))
            }
        }.shuffled()

        return QuizQuestion(
            id = UUID.randomUUID().toString(),
            prompt = entry.vietnamese,
            promptPhonetic = null,
            direction = TranslationDirection.VI_TO_EN,
            level = entry.level,
            partOfSpeech = entry.partOfSpeech,
            options = options,
            source = DataSourceType.INTERNET
        )
    }

    private fun markRecent(word: String) {
        val key = word.lowercase()
        recentWords.remove(key)
        recentWords.addLast(key)
        while (recentWords.size > maxRecent) {
            recentWords.removeFirst()
        }
    }
}
