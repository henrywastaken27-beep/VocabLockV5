package com.pinquiz.lock.ui.state

import com.pinquiz.lock.data.model.CefrLevel
import com.pinquiz.lock.data.model.DataSourceType
import com.pinquiz.lock.data.model.QuizQuestion
import com.pinquiz.lock.data.model.TranslationDirection

sealed interface QuizContentState {
    data object Loading : QuizContentState
    data class Empty(
        val message: String = "Chưa có câu hỏi nào. Hãy tải từ Internet hoặc nhập file Excel (.xlsx)."
    ) : QuizContentState
    data class Error(
        val message: String
    ) : QuizContentState
    data class Ready(
        val question: QuizQuestion,
        val selectedOptionId: String? = null,
        val isSubmitted: Boolean = false,
        val isCorrect: Boolean = false,
        val streakCount: Int = 0
    ) : QuizContentState
}

data class LockQuizUiState(
    val contentState: QuizContentState = QuizContentState.Loading,
    val direction: TranslationDirection = TranslationDirection.EN_TO_VI,
    val cefrLevel: CefrLevel = CefrLevel.B1,
    val dataSource: DataSourceType = DataSourceType.INTERNET,
    val excelFileName: String? = null,
    val excelQuestionCount: Int = 0,
    val isLockScreenEnabled: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val isLockMode: Boolean = false
)
