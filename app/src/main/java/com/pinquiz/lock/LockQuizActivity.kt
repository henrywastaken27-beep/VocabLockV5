package com.pinquiz.lock

import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.pinquiz.lock.service.LockQuizService
import com.pinquiz.lock.ui.screens.LockQuizScreen
import com.pinquiz.lock.ui.theme.PinQuizTheme
import com.pinquiz.lock.ui.viewmodel.QuizViewModel

/**
 * Màn hình khóa ôn từ hiển thị đè khi bật sáng/mở khóa điện thoại.
 * - Chặn nút Back bằng BackHandler.
 * - Nếu người dùng vuốt Home hoặc chuyển sang ứng dụng khác trước khi trả lời đúng,
 *   Activity sẽ tự động kéo lại lên trên cùng (qua onUserLeaveHint + onPause + LockQuizService).
 * - Chỉ khi trả lời đúng và bấm "Mở khóa điện thoại" mới đánh dấu unlocked = true và thoát.
 */
class LockQuizActivity : ComponentActivity() {
    private val viewModel: QuizViewModel by viewModels()
    private var isUnlocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureShowOnLockScreen()
        LockQuizService.isQuizCurrentlyLocked = true
        viewModel.setLockMode(true)

        // Thử bật Lock Task mode nếu máy đã cấu hình Device Owner / Screen Pinning
        runCatching { startLockTask() }

        setContent {
            PinQuizTheme {
                BackHandler(enabled = true) {
                    // Chặn nút Back cho tới khi trả lời đúng
                }
                val uiState by viewModel.uiState.collectAsState()

                LockQuizScreen(
                    uiState = uiState,
                    onSelectOption = viewModel::selectOption,
                    onSubmitAnswer = viewModel::submitAnswer,
                    onNextQuestion = viewModel::loadNextQuestion,
                    onUnlockDevice = {
                        isUnlocked = true
                        LockQuizService.isQuizCurrentlyLocked = false
                        runCatching { stopLockTask() }
                        finishAndRemoveTask()
                    },
                    onDirectionChange = viewModel::setDirection,
                    onRetry = viewModel::loadNextQuestion,
                    onImportExcelClick = { },
                    onOpenSettings = { }
                )
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isUnlocked) {
            bringSelfToFront()
        }
    }

    override fun onPause() {
        super.onPause()
        if (!isUnlocked) {
            bringSelfToFront()
        }
    }

    override fun onDestroy() {
        if (isUnlocked) {
            LockQuizService.isQuizCurrentlyLocked = false
        }
        super.onDestroy()
    }

    private fun bringSelfToFront() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.moveTaskToFront(taskId, ActivityManager.MOVE_TASK_WITH_HOME)

        val reopen = Intent(this, LockQuizActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        runCatching { startActivity(reopen) }
    }

    private fun configureShowOnLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguard.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
