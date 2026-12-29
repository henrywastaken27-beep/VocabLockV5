package com.pinquiz.lock.data.local

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.pinquiz.lock.data.model.DataSourceType
import com.pinquiz.lock.data.model.QuizOption
import com.pinquiz.lock.data.model.QuizQuestion
import com.pinquiz.lock.data.model.TranslationDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * Đọc tệp Excel (.xlsx) thuần bằng ZipInputStream + XmlPullParser (có sẵn trong Android SDK).
 * Không cần thêm Apache POI nên APK rất nhẹ.
 *
 * Quy ước cột theo yêu cầu:
 * - Cột A: Từ / câu hỏi (có thể ghi dạng `word` hoặc `word /wɜːd/`)
 * - Cột B, C, D, E: 4 đáp án (mặc định cột B là đáp án đúng, sau đó trộn thứ tự khi hiển thị;
 *   hoặc bạn có thể thêm dấu `*` ở đầu một đáp án khác trong B..E để đánh dấu đáp án đúng).
 */
class ExcelQuizParser(private val context: Context) {

    suspend fun parse(uri: Uri): Result<List<QuizQuestion>> = withContext(Dispatchers.IO) {
        runCatching {
            val sharedStringsBytes: ByteArray?
            val sheetBytes: ByteArray?

            val entries = mutableMapOf<String, ByteArray>()
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory &&
                            (entry.name == "xl/sharedStrings.xml" ||
                                entry.name == "xl/worksheets/sheet1.xml")
                        ) {
                            entries[entry.name] = zip.readBytes()
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: error("Không thể mở tệp Excel đã chọn.")

            sharedStringsBytes = entries["xl/sharedStrings.xml"]
            sheetBytes = entries["xl/worksheets/sheet1.xml"]
                ?: error("Tệp không đúng định dạng .xlsx hoặc không có sheet1.xml.")

            val sharedStrings = sharedStringsBytes?.let(::parseSharedStrings).orEmpty()
            val rows = parseSheetRows(sheetBytes, sharedStrings)

            if (rows.isEmpty()) {
                return@runCatching emptyList()
            }

            val questions = mutableListOf<QuizQuestion>()
            rows.forEachIndexed { index, row ->
                val rawQuestion = row["A"].orEmpty().trim()
                val rawAnswers = listOf("B", "C", "D", "E").map { col -> row[col].orEmpty().trim() }

                // Bỏ qua hàng trống hoặc hàng tiêu đề đầu tiên
                if (rawQuestion.isEmpty()) return@forEachIndexed
                if (index == 0 && isHeaderRow(rawQuestion, rawAnswers)) return@forEachIndexed

                val nonEmptyAnswers = rawAnswers.filter { it.isNotEmpty() }
                if (nonEmptyAnswers.size < 2) return@forEachIndexed

                val (promptText, promptPhonetic) = splitWordAndPhonetic(rawQuestion)
                val hasExplicitStar = nonEmptyAnswers.any { it.startsWith("*") }

                val options = nonEmptyAnswers.mapIndexed { optIndex, raw ->
                    val isCorrect = if (hasExplicitStar) raw.startsWith("*") else optIndex == 0
                    val cleaned = raw.removePrefix("*").trim()
                    val (optText, optPhonetic) = splitWordAndPhonetic(cleaned)
                    QuizOption(
                        id = "${index}_$optIndex",
                        text = optText,
                        phonetic = optPhonetic,
                        isCorrect = isCorrect
                    )
                }.shuffled()

                val direction = if (promptPhonetic != null || looksLikeEnglish(promptText)) {
                    TranslationDirection.EN_TO_VI
                } else {
                    TranslationDirection.VI_TO_EN
                }

                questions.add(
                    QuizQuestion(
                        id = UUID.randomUUID().toString(),
                        prompt = promptText,
                        promptPhonetic = promptPhonetic,
                        direction = direction,
                        options = options,
                        source = DataSourceType.EXCEL
                    )
                )
            }

            questions
        }
    }

    private fun isHeaderRow(colA: String, answers: List<String>): Boolean {
        val normalized = colA.lowercase()
        val keywords = listOf("từ", "word", "question", "câu hỏi", "vocabulary", "từ vựng")
        return keywords.any { normalized.contains(it) } &&
            answers.any { it.lowercase().contains("đáp án") || it.lowercase().contains("answer") || it.lowercase().contains("option") }
    }

    private fun splitWordAndPhonetic(raw: String): Pair<String, String?> {
        // Hỗ trợ dạng "adapt /əˈdæpt/" hoặc "adapt (/əˈdæpt/)"
        val regex = Regex("""^(.+?)\s*\(?(/[^/]+/)\)?$""")
        val match = regex.find(raw.trim())
        return if (match != null) {
            match.groupValues[1].trim() to match.groupValues[2].trim()
        } else {
            raw.trim() to null
        }
    }

    private fun looksLikeEnglish(text: String): Boolean {
        val vietnameseChars = "ăâđêôơưáàảãạấầẩẫậắằẳẵặéèẻẽẹếềểễệíìỉĩịóòỏõọốồổỗộớờởỡợúùủũụứừửữựýỳỷỹỵ"
        return text.none { vietnameseChars.contains(it, ignoreCase = true) }
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var inSi = false
        var inT = false
        val current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> {
                        inSi = true
                        current.clear()
                    }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inT) current.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> {
                        inSi = false
                        result.add(current.toString())
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseSheetRows(bytes: ByteArray, sharedStrings: List<String>): List<Map<String, String>> {
        val rows = mutableListOf<Map<String, String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var currentRow: MutableMap<String, String>? = null
        var currentCol: String? = null
        var currentType: String? = null
        var inValue = false
        var inInlineText = false
        val textBuffer = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableMapOf()
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r").orEmpty()
                        currentCol = ref.takeWhile { it.isLetter() }.uppercase()
                        currentType = parser.getAttributeValue(null, "t")
                        textBuffer.clear()
                    }
                    "v" -> inValue = true
                    "t" -> if (currentType == "inlineStr") inInlineText = true
                }
                XmlPullParser.TEXT -> if (inValue || inInlineText) textBuffer.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inValue = false
                    "t" -> inInlineText = false
                    "c" -> {
                        val col = currentCol
                        if (col != null && currentRow != null) {
                            val raw = textBuffer.toString()
                            val resolved = when (currentType) {
                                "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                else -> raw
                            }
                            currentRow[col] = resolved
                        }
                        currentCol = null
                        currentType = null
                    }
                    "row" -> {
                        currentRow?.takeIf { it.isNotEmpty() }?.let(rows::add)
                        currentRow = null
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }
}
