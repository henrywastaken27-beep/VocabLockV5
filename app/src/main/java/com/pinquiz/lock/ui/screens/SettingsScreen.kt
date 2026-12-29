package com.pinquiz.lock.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pinquiz.lock.data.model.CefrLevel
import com.pinquiz.lock.data.model.DataSourceType
import com.pinquiz.lock.data.model.TranslationDirection
import com.pinquiz.lock.ui.state.LockQuizUiState
import com.pinquiz.lock.ui.theme.PinQuizTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: LockQuizUiState,
    onBack: () -> Unit,
    onToggleLockScreen: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onDirectionChange: (TranslationDirection) -> Unit,
    onCefrLevelChange: (CefrLevel) -> Unit,
    onDataSourceChange: (DataSourceType) -> Unit,
    onImportExcelClick: () -> Unit,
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
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Quay lại"
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cài đặt màn hình khóa",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Kích hoạt màn hình khóa ôn từ
                SectionCard(title = "Hỏi câu trắc nghiệm khi mở điện thoại") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bật lớp khóa ôn từ",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Lưu ý: Android không cho app bên thứ ba thay PIN bảo mật hệ thống, app sẽ phủ câu hỏi ngay khi bạn mở máy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = uiState.isLockScreenEnabled,
                            onCheckedChange = onToggleLockScreen
                        )
                    }

                    if (!uiState.hasOverlayPermission) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onRequestOverlayPermission,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Cấp quyền hiển thị trên ứng dụng khác")
                        }
                    }
                }

                // Nguồn dữ liệu
                SectionCard(title = "Nguồn câu hỏi") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DataSourceType.entries.forEach { source ->
                            FilterChip(
                                selected = uiState.dataSource == source,
                                onClick = { onDataSourceChange(source) },
                                label = { Text(source.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onImportExcelClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tải file Excel (.xlsx)")
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (uiState.excelFileName != null) {
                            "Đã nạp: ${uiState.excelFileName} (${uiState.excelQuestionCount} câu)"
                        } else {
                            "Định dạng: Cột A = từ hỏi (vd: adapt /əˈdæpt/), Cột B–E = 4 đáp án (mặc định B đúng hoặc thêm dấu * đầu đáp án đúng)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Chế độ dịch & CEFR
                SectionCard(title = "Chiều dịch & cấp độ CEFR") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TranslationDirection.entries.forEach { dir ->
                            FilterChip(
                                selected = uiState.direction == dir,
                                onClick = { onDirectionChange(dir) },
                                label = { Text(dir.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Chọn cấp độ CEFR",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CefrLevel.entries.forEach { level ->
                            FilterChip(
                                selected = uiState.cefrLevel == level,
                                onClick = { onCefrLevelChange(level) },
                                label = { Text("${level.code} • ${level.description}") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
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
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Preview(name = "Settings (Light)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Settings (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewSettingsScreen() {
    PinQuizTheme {
        SettingsScreen(
            uiState = LockQuizUiState(
                isLockScreenEnabled = true,
                hasOverlayPermission = false,
                excelFileName = "mau_tu_vung_cefr.xlsx",
                excelQuestionCount = 12
            ),
            onBack = {},
            onToggleLockScreen = {},
            onRequestOverlayPermission = {},
            onDirectionChange = {},
            onCefrLevelChange = {},
            onDataSourceChange = {},
            onImportExcelClick = {}
        )
    }
}
