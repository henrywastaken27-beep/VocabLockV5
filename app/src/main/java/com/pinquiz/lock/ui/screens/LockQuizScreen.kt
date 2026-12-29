package com.pinquiz.lock.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pinquiz.lock.data.model.CefrLevel
import com.pinquiz.lock.data.model.DataSourceType
import com.pinquiz.lock.data.model.QuizOption
import com.pinquiz.lock.data.model.QuizQuestion
import com.pinquiz.lock.data.model.TranslationDirection
import com.pinquiz.lock.ui.state.LockQuizUiState
import com.pinquiz.lock.ui.state.QuizContentState
import com.pinquiz.lock.ui.theme.PinQuizTheme

private val OuterPadding = 16.dp
private val ItemSpacing = 12.dp
private val MinTouchTarget = 48.dp

/**
 * Màn hình khóa ôn từ (Stateless Compose UI).
 * - Lưới 8dp, padding ngoài 16dp, khoảng cách item 12dp.
 * - Tối ưu thao tác 1 tay: câu hỏi ở vùng trên-giữa, toàn bộ đáp án + nút chính dồn xuống vùng ngón cái.
 * - Không dùng gradient, không shadow dày, không emoji làm icon.
 */
@Composable
fun LockQuizScreen(
    uiState: LockQuizUiState,
    onSelectOption: (String) -> Unit,
    onSubmitAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onUnlockDevice: () -> Unit,
    onDirectionChange: (TranslationDirection) -> Unit,
    onRetry: () -> Unit,
    onImportExcelClick: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = OuterPadding, vertical = OuterPadding)
        ) {
            QuizTopBar(
                uiState = uiState,
                onOpenSettings = onOpenSettings
            )

            Spacer(modifier = Modifier.height(ItemSpacing))

            when (val content = uiState.contentState) {
                QuizContentState.Loading -> {
                    LoadingStateView(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                is QuizContentState.Empty -> {
                    EmptyStateView(
                        message = content.message,
                        onImportExcelClick = onImportExcelClick,
                        onRetryInternet = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                is QuizContentState.Error -> {
                    ErrorStateView(
                        message = content.message,
                        onRetry = onRetry,
                        onImportExcelClick = onImportExcelClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                is QuizContentState.Ready -> {
                    ReadyQuizContent(
                        state = content,
                        uiState = uiState,
                        onSelectOption = onSelectOption,
                        onSubmitAnswer = onSubmitAnswer,
                        onNextQuestion = onNextQuestion,
                        onUnlockDevice = onUnlockDevice,
                        onDirectionChange = onDirectionChange,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizTopBar(
    uiState: LockQuizUiState,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (uiState.isLockMode) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = if (uiState.isLockMode) "Trả lời để mở khóa" else "Ôn từ mở khóa",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sourceLabel = if (uiState.dataSource == DataSourceType.EXCEL) {
                    uiState.excelFileName ?: "Excel"
                } else {
                    "CEFR ${uiState.cefrLevel.code}"
                }
                Text(
                    text = "${uiState.direction.shortLabel} • $sourceLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!uiState.isLockMode) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(MinTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Cài đặt",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun ReadyQuizContent(
    state: QuizContentState.Ready,
    uiState: LockQuizUiState,
    onSelectOption: (String) -> Unit,
    onSubmitAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onUnlockDevice: () -> Unit,
    onDirectionChange: (TranslationDirection) -> Unit,
    modifier: Modifier = Modifier
) {
    val question = state.question

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Vùng trên: thẻ câu hỏi (dễ đọc, cuộn được nếu từ/cụm tiếng Việt dài)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val meta = buildList {
                        add(question.direction.shortLabel)
                        question.level?.let { add(it.code) }
                        question.partOfSpeech?.let { add(it) }
                    }.joinToString(" • ")

                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(ItemSpacing))

                    Text(
                        text = question.prompt,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    if (!question.promptPhonetic.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = question.promptPhonetic,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontStyle = FontStyle.Italic
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (state.isSubmitted) {
                        Spacer(modifier = Modifier.height(ItemSpacing))
                        FeedbackBanner(isCorrect = state.isCorrect)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(ItemSpacing))

        // Vùng dưới (vùng ngón cái 1 tay): chọn nhanh hướng dịch + 4 đáp án + nút hành động chính
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing)
        ) {
            if (!uiState.isLockMode && uiState.dataSource == DataSourceType.INTERNET) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TranslationDirection.entries.forEach { dir ->
                        FilterChip(
                            selected = uiState.direction == dir,
                            onClick = { onDirectionChange(dir) },
                            label = {
                                Text(
                                    text = dir.shortLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = MinTouchTarget)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
                question.options.forEachIndexed { index, option ->
                    AnswerOptionButton(
                        labelLetter = ('A' + index).toString(),
                        option = option,
                        isSelected = state.selectedOptionId == option.id,
                        isSubmitted = state.isSubmitted,
                        enableEmergencyHold = uiState.isLockMode,
                        onClick = { onSelectOption(option.id) },
                        onEmergencyUnlock = onUnlockDevice
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            when {
                !state.isSubmitted -> {
                    Button(
                        onClick = onSubmitAnswer,
                        enabled = state.selectedOptionId != null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MinTouchTarget)
                    ) {
                        Text(
                            text = "Kiểm tra đáp án",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                state.isCorrect && uiState.isLockMode -> {
                    Button(
                        onClick = onUnlockDevice,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MinTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Mở khóa điện thoại",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                else -> {
                    Button(
                        onClick = onNextQuestion,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MinTouchTarget)
                    ) {
                        Text(
                            text = if (state.isCorrect) "Câu tiếp theo" else "Thử câu khác",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (uiState.isLockMode) {
                Text(
                    text = "Khẩn cấp: nhấn giữ bất kỳ đáp án nào trong 3 giây để mở khóa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun AnswerOptionButton(
    labelLetter: String,
    option: QuizOption,
    isSelected: Boolean,
    isSubmitted: Boolean,
    enableEmergencyHold: Boolean,
    onClick: () -> Unit,
    onEmergencyUnlock: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val backgroundColor = when {
        isSubmitted && option.isCorrect -> colorScheme.primaryContainer
        isSubmitted && isSelected && !option.isCorrect -> colorScheme.errorContainer
        isSelected -> colorScheme.secondaryContainer
        else -> colorScheme.surface
    }
    val contentColor = when {
        isSubmitted && option.isCorrect -> colorScheme.onPrimaryContainer
        isSubmitted && isSelected && !option.isCorrect -> colorScheme.onErrorContainer
        isSelected -> colorScheme.onSecondaryContainer
        else -> colorScheme.onSurface
    }
    val borderColor = when {
        isSubmitted && option.isCorrect -> colorScheme.primary
        isSubmitted && isSelected && !option.isCorrect -> colorScheme.error
        isSelected -> colorScheme.primary
        else -> colorScheme.outlineVariant
    }

    var isHolding by remember(option.id) { mutableStateOf(false) }
    var holdProgress by remember(option.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(isHolding, enableEmergencyHold) {
        if (isHolding && enableEmergencyHold) {
            val totalMs = 3000L
            val stepMs = 50L
            var elapsed = 0L
            while (elapsed < totalMs) {
                delay(stepMs)
                elapsed += stepMs
                holdProgress = (elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
            }
            isHolding = false
            holdProgress = 0f
            onEmergencyUnlock()
        } else {
            holdProgress = 0f
        }
    }

    val shape = RoundedCornerShape(12.dp)

    Surface(
        shape = shape,
        color = backgroundColor,
        contentColor = contentColor,
        border = BorderStroke(
            if (isSelected || (isSubmitted && option.isCorrect)) 1.5.dp else 1.dp,
            borderColor
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .pointerInput(option.id, isSubmitted, enableEmergencyHold) {
                detectTapGestures(
                    onPress = {
                        if (enableEmergencyHold) {
                            isHolding = true
                            val released = tryAwaitRelease()
                            isHolding = false
                            if (released && !isSubmitted && holdProgress < 0.99f) {
                                onClick()
                            }
                        } else if (!isSubmitted) {
                            if (tryAwaitRelease()) {
                                onClick()
                            }
                        }
                    }
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            color = contentColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelLetter,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = contentColor
                    )
                    if (!option.phonetic.isNullOrBlank()) {
                        Text(
                            text = option.phonetic,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontStyle = FontStyle.Italic
                            ),
                            color = contentColor.copy(alpha = 0.8f)
                        )
                    }
                }

                if (isSubmitted && option.isCorrect) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Đáp án đúng",
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                } else if (isSubmitted && isSelected && !option.isCorrect) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = "Đáp án sai",
                        tint = colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (enableEmergencyHold && holdProgress > 0f) {
                LinearProgressIndicator(
                    progress = { holdProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = colorScheme.primary,
                    trackColor = colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FeedbackBanner(isCorrect: Boolean) {
    val bg = if (isCorrect) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val fg = if (isCorrect) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    Row(
        modifier = Modifier
            .background(bg, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isCorrect) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = if (isCorrect) "Chính xác, bạn có thể tiếp tục." else "Chưa đúng, xem đáp án màu xanh nhé.",
            style = MaterialTheme.typography.bodyMedium,
            color = fg
        )
    }
}

@Composable
private fun LoadingStateView(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(strokeWidth = 3.dp)
        Spacer(modifier = Modifier.height(ItemSpacing))
        Text(
            text = "Đang tải câu hỏi và phiên âm...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EmptyStateView(
    message: String,
    onImportExcelClick: () -> Unit,
    onRetryInternet: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Inbox,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(ItemSpacing))
        Text(
            text = "Chưa có dữ liệu câu hỏi",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onImportExcelClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
        ) {
            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Chọn file Excel (.xlsx)")
        }
        Spacer(modifier = Modifier.height(ItemSpacing))
        OutlinedButton(
            onClick = onRetryInternet,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
        ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Dùng dữ liệu Internet / CEFR")
        }
    }
}

@Composable
private fun ErrorStateView(
    message: String,
    onRetry: () -> Unit,
    onImportExcelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(ItemSpacing))
        Text(
            text = "Không tải được câu hỏi",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
        ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Thử lại")
        }
        Spacer(modifier = Modifier.height(ItemSpacing))
        OutlinedButton(
            onClick = onImportExcelClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
        ) {
            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Nhập file Excel dự phòng")
        }
    }
}

// --- Previews (Light & Dark + đủ trạng thái) ---

private val SampleQuestionEnVi = QuizQuestion(
    id = "1",
    prompt = "adapt",
    promptPhonetic = "/əˈdæpt/",
    direction = TranslationDirection.EN_TO_VI,
    level = CefrLevel.B2,
    partOfSpeech = "động từ",
    options = listOf(
        QuizOption("a", "thích nghi", isCorrect = true),
        QuizOption("b", "nhận nuôi", isCorrect = false),
        QuizOption("c", "thành thạo", isCorrect = false),
        QuizOption("d", "áp dụng", isCorrect = false)
    )
)

private val SampleQuestionViEn = QuizQuestion(
    id = "2",
    prompt = "ngụ ý, ám chỉ",
    direction = TranslationDirection.VI_TO_EN,
    level = CefrLevel.C1,
    partOfSpeech = "động từ",
    options = listOf(
        QuizOption("a", "imply", "/ɪmˈplaɪ/", isCorrect = true),
        QuizOption("b", "infer", "/ɪnˈfɜːr/", isCorrect = false),
        QuizOption("c", "apply", "/əˈplaɪ/", isCorrect = false),
        QuizOption("d", "comply", "/kəmˈplaɪ/", isCorrect = false)
    )
)

@Preview(name = "Ready En->Vi (Light)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Ready En->Vi (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewLockQuizReadyEnVi() {
    PinQuizTheme {
        LockQuizScreen(
            uiState = LockQuizUiState(
                contentState = QuizContentState.Ready(
                    question = SampleQuestionEnVi,
                    selectedOptionId = "a"
                ),
                isLockMode = true
            ),
            onSelectOption = {},
            onSubmitAnswer = {},
            onNextQuestion = {},
            onUnlockDevice = {},
            onDirectionChange = {},
            onRetry = {},
            onImportExcelClick = {},
            onOpenSettings = {}
        )
    }
}

@Preview(name = "Ready Vi->En Submitted (Light)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Ready Vi->En Submitted (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewLockQuizViEnSubmitted() {
    PinQuizTheme {
        LockQuizScreen(
            uiState = LockQuizUiState(
                contentState = QuizContentState.Ready(
                    question = SampleQuestionViEn,
                    selectedOptionId = "b",
                    isSubmitted = true,
                    isCorrect = false
                ),
                direction = TranslationDirection.VI_TO_EN,
                cefrLevel = CefrLevel.C1
            ),
            onSelectOption = {},
            onSubmitAnswer = {},
            onNextQuestion = {},
            onUnlockDevice = {},
            onDirectionChange = {},
            onRetry = {},
            onImportExcelClick = {},
            onOpenSettings = {}
        )
    }
}

@Preview(name = "Loading (Light)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Loading (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewLockQuizLoading() {
    PinQuizTheme {
        LockQuizScreen(
            uiState = LockQuizUiState(contentState = QuizContentState.Loading),
            onSelectOption = {},
            onSubmitAnswer = {},
            onNextQuestion = {},
            onUnlockDevice = {},
            onDirectionChange = {},
            onRetry = {},
            onImportExcelClick = {},
            onOpenSettings = {}
        )
    }
}

@Preview(name = "Empty (Light)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Empty (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewLockQuizEmpty() {
    PinQuizTheme {
        LockQuizScreen(
            uiState = LockQuizUiState(contentState = QuizContentState.Empty()),
            onSelectOption = {},
            onSubmitAnswer = {},
            onNextQuestion = {},
            onUnlockDevice = {},
            onDirectionChange = {},
            onRetry = {},
            onImportExcelClick = {},
            onOpenSettings = {}
        )
    }
}

@Preview(name = "Error (Light)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Error (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewLockQuizError() {
    PinQuizTheme {
        LockQuizScreen(
            uiState = LockQuizUiState(
                contentState = QuizContentState.Error("Không đọc được file Excel. Vui lòng kiểm tra định dạng .xlsx.")
            ),
            onSelectOption = {},
            onSubmitAnswer = {},
            onNextQuestion = {},
            onUnlockDevice = {},
            onDirectionChange = {},
            onRetry = {},
            onImportExcelClick = {},
            onOpenSettings = {}
        )
    }
}
