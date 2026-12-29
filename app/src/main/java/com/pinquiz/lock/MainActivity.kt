package com.pinquiz.lock

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.pinquiz.lock.service.LockQuizService
import com.pinquiz.lock.ui.screens.LockQuizScreen
import com.pinquiz.lock.ui.screens.SettingsScreen
import com.pinquiz.lock.ui.theme.PinQuizTheme
import com.pinquiz.lock.ui.viewmodel.QuizViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: QuizViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PinQuizTheme {
                val uiState by viewModel.uiState.collectAsState()
                var showSettings by remember { mutableStateOf(false) }

                val excelPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    if (uri != null) {
                        viewModel.importExcel(uri)
                    }
                }

                val notifPermission = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { }

                val openExcelPicker = {
                    excelPicker.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/octet-stream"
                        )
                    )
                }

                if (showSettings) {
                    SettingsScreen(
                        uiState = uiState,
                        onBack = { showSettings = false },
                        onToggleLockScreen = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (ContextCompat.checkSelfPermission(
                                        this,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            viewModel.setLockScreenEnabled(enabled)
                            val serviceIntent = Intent(this, LockQuizService::class.java)
                            if (enabled) {
                                ContextCompat.startForegroundService(this, serviceIntent)
                            } else {
                                stopService(serviceIntent)
                            }
                        },
                        onRequestOverlayPermission = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        },
                        onDirectionChange = viewModel::setDirection,
                        onCefrLevelChange = viewModel::setCefrLevel,
                        onDataSourceChange = viewModel::setDataSource,
                        onImportExcelClick = openExcelPicker
                    )
                } else {
                    LockQuizScreen(
                        uiState = uiState,
                        onSelectOption = viewModel::selectOption,
                        onSubmitAnswer = viewModel::submitAnswer,
                        onNextQuestion = viewModel::loadNextQuestion,
                        onUnlockDevice = { finish() },
                        onDirectionChange = viewModel::setDirection,
                        onRetry = viewModel::loadNextQuestion,
                        onImportExcelClick = openExcelPicker,
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.updateOverlayPermission(Settings.canDrawOverlays(this))
    }
}
