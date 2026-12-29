package com.pinquiz.lock.data.model

enum class TranslationDirection(val label: String, val shortLabel: String) {
    EN_TO_VI("Anh sang Việt", "Anh → Việt"),
    VI_TO_EN("Việt sang Anh", "Việt → Anh"),
    MIXED("Trộn cả hai", "Trộn")
}

enum class CefrLevel(val code: String, val description: String) {
    A1("A1", "Cơ bản"),
    A2("A2", "Sơ cấp"),
    B1("B1", "Trung cấp"),
    B2("B2", "Trên trung cấp"),
    C1("C1", "Nâng cao"),
    C2("C2", "Thành thạo")
}

enum class DataSourceType(val label: String) {
    INTERNET("Dữ liệu Internet"),
    EXCEL("File Excel (.xlsx)")
}

data class QuizOption(
    val id: String,
    val text: String,
    /** Chỉ hiển thị khi đáp án là tiếng Anh (ví dụ chế độ Việt -> Anh) */
    val phonetic: String? = null,
    val isCorrect: Boolean = false
)

data class QuizQuestion(
    val id: String,
    val prompt: String,
    /** Chỉ hiển thị khi câu hỏi là tiếng Anh (ví dụ chế độ Anh -> Việt) */
    val promptPhonetic: String? = null,
    val direction: TranslationDirection,
    val level: CefrLevel? = null,
    val partOfSpeech: String? = null,
    val options: List<QuizOption>,
    val source: DataSourceType = DataSourceType.INTERNET,
    val note: String? = null
)

data class VocabEntry(
    val english: String,
    val phonetic: String,
    val vietnamese: String,
    val level: CefrLevel,
    val partOfSpeech: String,
    /** Các từ tiếng Anh tương đồng để tạo đáp án nhiễu có độ khó */
    val similarEnglish: List<String>,
    /** Các nghĩa tiếng Việt gần giống để tăng độ khó */
    val similarVietnamese: List<String>
)
