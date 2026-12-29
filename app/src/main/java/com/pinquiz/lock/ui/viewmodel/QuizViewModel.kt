package com.pinquiz.lock.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pinquiz.lock.data.QuizRepository
import com.pinquiz.lock.data.model.CefrLevel
import com.pinquiz.lock.data.model.DataSourceType
import com.pinquiz.lock.data.model.QuizQuestion
import com.pinquiz.lock.data.model.TranslationDirection
import com.pinquiz.lock.ui.state.LockQuizUiState
import com.pinquiz.lock.ui.state.QuizContentState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class QuizViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = QuizRepository(application)
    private var excelQuestions: List<QuizQuestion> = emptyList()
    private var currentStreak = 0

    private val _uiState = MutableStateFlow(LockQuizUiState())
    val uiState: StateFlow<LockQuizUiState> = _uiState.asStateFlow()

    init {
        loadNextQuestion()
    }

    fun setLockMode(isLockMode: Boolean) {
        _uiState.update { it.copy(isLockMode = isLockMode) }
    }

    fun updateOverlayPermission(granted: Boolean) {
        _uiState.update { it.copy(hasOverlayPermission = granted) }
    }

    fun setLockScreenEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isLockScreenEnabled = enabled) }
    }

    fun setDirection(direction: TranslationDirection) {
        _uiState.update { it.copy(direction = direction) }
        if (_uiState.value.dataSource == DataSourceType.INTERNET) {
            loadNextQuestion()
        }
    }

    fun setCefrLevel(level: CefrLevel) {
        _uiState.update { it.copy(cefrLevel = level) }
        if (_uiState.value.dataSource == DataSourceType.INTERNET) {
            loadNextQuestion()
        }
    }

    fun setDataSource(source: DataSourceType) {
        _uiState.update { it.copy(dataSource = source) }
        loadNextQuestion()
    }

    fun importExcel(uri: Uri) {
        val fileName = resolveFileName(uri)
        viewModelScope.launch {
            _uiState.update { it.copy(contentState = QuizContentState.Loading) }
            repository.loadExcelQuestions(uri)
                .onSuccess { list ->
                    excelQuestions = list
                    _uiState.update {
                        it.copy(
                            dataSource = DataSourceType.EXCEL,
                            excelFileName = fileName,
                            excelQuestionCount = list.size
                        )
                    }
                    if (list.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                contentState = QuizContentState.Empty(
                                    "File Excel không có dòng dữ liệu hợp lệ. Hãy kiểm tra cột A là câu hỏi, cột B–E là đáp án."
                                )
                            )
                        }
                    } else {
                        showReadyQuestion(list.random())
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            contentState = QuizContentState.Error(
                                error.message ?: "Không thể đọc file Excel. Vui lòng dùng tệp .xlsx hợp lệ."
                            )
                        )
                    }
                }
        }
    }

    fun loadNextQuestion() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(contentState = QuizContentState.Loading) }
            if (state.dataSource == DataSourceType.EXCEL) {
                if (excelQuestions.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            contentState = QuizContentState.Empty(
                                "Bạn chưa tải file Excel nào. Hãy chọn file .xlsx với cột A là từ hỏi và cột B–E là đáp án."
                            )
                        )
                    }
                } else {
                    showReadyQuestion(excelQuestions.random())
                }
            } else {
                runCatching {
                    repository.generateCefrQuestion(state.cefrLevel, state.direction)
                }.onSuccess { q ->
                    showReadyQuestion(q)
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            contentState = QuizContentState.Error(
                                err.message ?: "Không tải được câu hỏi. Vui lòng thử lại."
                            )
                        )
                    }
                }
            }
        }
    }

    fun selectOption(optionId: String) {
        val current = _uiState.value.contentState as? QuizContentState.Ready ?: return
        if (current.isSubmitted) return
        _uiState.update {
            it.copy(contentState = current.copy(selectedOptionId = optionId))
        }
    }

    fun submitAnswer() {
        val current = _uiState.value.contentState as? QuizContentState.Ready ?: return
        val selectedId = current.selectedOptionId ?: return
        if (current.isSubmitted) return

        val isCorrect = current.question.options.firstOrNull { it.id == selectedId }?.isCorrect == true
        currentStreak = if (isCorrect) currentStreak + 1 else 0

        _uiState.update {
            it.copy(
                contentState = current.copy(
                    isSubmitted = true,
                    isCorrect = isCorrect,
                    streakCount = currentStreak
                )
            )
        }
    }

    private fun showReadyQuestion(question: QuizQuestion) {
        _uiState.update {
            it.copy(
                contentState = QuizContentState.Ready(
                    question = question,
                    streakCount = currentStreak
                )
            )
        }
    }

    private fun resolveFileName(uri: Uri): String {
        val resolver = getApplication<Application>().contentResolver
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getString(0) ?: "du_lieu.xlsx"
            }
        }
        return "du_lieu.xlsx"
    }
}
