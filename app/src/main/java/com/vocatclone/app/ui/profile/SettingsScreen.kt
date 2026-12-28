package com.vocatclone.app.ui.profile

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocatclone.app.ui.components.CatMascot
import com.vocatclone.app.ui.theme.VoCatCloneTheme

/**
 * Màn hình Settings (mở khi bấm biểu tượng bánh răng ở tab Của tôi / My).
 * Bám sát bố cục ảnh tham chiếu của VoCat:
 * - TopBar căn giữa `Settings`, nút Back bên trái, `CatMascot` bám mép phải dưới.
 * - 6 nhóm thiết lập (17 mục), giữ nguyên tên tiếng Anh và giá trị hiển thị theo yêu cầu.
 *
 * Chỉ vẽ giao diện (state hoisting) để chạy Preview ngay và dễ nối các màn con sau này.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    fontName: String = "Noto Sans",
    appLanguage: String = "English",
    startDayOfWeek: String = "Sunday",
    dictionaryMode: String = "External Browser",
    onBackClick: () -> Unit = {},
    onFontClick: () -> Unit = {},
    onAppLanguageClick: () -> Unit = {},
    onStartDayClick: () -> Unit = {},
    onMarkOrderClick: () -> Unit = {},
    onDictionaryClick: () -> Unit = {},
    onFsrsClick: () -> Unit = {},
    onVoiceClick: () -> Unit = {},
    onVoiceLanguageClick: () -> Unit = {},
    onCustomPronunciationClick: () -> Unit = {},
    onGoogleDriveSettingsClick: () -> Unit = {},
    onGoogleSheetClick: () -> Unit = {},
    onCsvClick: () -> Unit = {},
    onBackupRestoreClick: () -> Unit = {},
    onRestorePurchasesClick: () -> Unit = {},
    onUserGuideClick: () -> Unit = {},
    onFaqClick: () -> Unit = {},
    onContactDeveloperClick: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Back"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = colors.surface,
                            titleContentColor = colors.onSurface,
                            navigationIconContentColor = colors.onSurface
                        )
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                }

                // Mèo mascot bám góc phải giống ảnh tham chiếu
                CatMascot(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp)
                        .offset(y = 14.dp)
                        .size(52.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // ===== NHÓM 1: Cài đặt hiển thị và ngôn ngữ =====
            Spacer(Modifier.height(10.dp))
            SettingsItemRow(
                title = "Font",
                value = fontName,
                onClick = onFontClick
            )
            SettingsItemRow(
                title = "App Language",
                value = appLanguage,
                onClick = onAppLanguageClick
            )
            SettingsItemRow(
                title = "Start day of the week",
                value = startDayOfWeek,
                onClick = onStartDayClick
            )
            SettingsMarkOrderRow(
                title = "Mark Order",
                onClick = onMarkOrderClick
            )

            // ===== NHÓM 2: Learning =====
            SettingsSectionHeader("Learning")
            SettingsItemRow(
                title = "Dictionary",
                value = dictionaryMode,
                onClick = onDictionaryClick
            )
            SettingsItemRow(
                title = "FSRS",
                onClick = onFsrsClick
            )

            // ===== NHÓM 3: Speech Engine =====
            SettingsSectionHeader("Speech Engine")
            SettingsItemRow(
                title = "Voice",
                onClick = onVoiceClick
            )
            SettingsItemRow(
                title = "Voice Language",
                onClick = onVoiceLanguageClick
            )
            SettingsItemRow(
                title = "Custom Pronunciation",
                onClick = onCustomPronunciationClick
            )

            // ===== NHÓM 4: Backup =====
            SettingsSectionHeader("Backup")
            SettingsItemRow(
                title = "Google Drive Settings",
                onClick = onGoogleDriveSettingsClick
            )
            SettingsItemRow(
                title = "Google Spreadsheet Export & Import",
                onClick = onGoogleSheetClick
            )
            SettingsItemRow(
                title = "CSV Export & Import",
                onClick = onCsvClick
            )
            SettingsItemRow(
                title = "Backup & Restore",
                onClick = onBackupRestoreClick
            )

            // ===== NHÓM 5: Payment =====
            //SettingsSectionHeader("Payment")
            //SettingsItemRow(
            //    title = "Restore Purchases",
            //    leadingIcon = Icons.Outlined.Restore,
            //    onClick = onRestorePurchasesClick
            //)

            // ===== NHÓM 6: Inquiry =====
            SettingsSectionHeader("Inquiry")
            SettingsItemRow(
                title = "User Guide",
                onClick = onUserGuideClick
            )
            SettingsItemRow(
                title = "FAQ",
                onClick = onFaqClick
            )
            SettingsItemRow(
                title = "Contact the Developer",
                onClick = onContactDeveloperClick
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal
        ),
        color = colors.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 10.dp)
    )
    HorizontalDivider(color = colors.outlineVariant)
}

@Composable
private fun SettingsItemRow(
    title: String,
    value: String? = null,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(14.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal
            ),
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (!value.isNullOrEmpty()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = colors.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(22.dp)
        )
    }
    HorizontalDivider(color = colors.outlineVariant)
}

/** Dòng Mark Order hiển thị 3 dấu chân mèo lần lượt màu xám, xanh dương, hồng. */
@Composable
private fun SettingsMarkOrderRow(
    title: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal
            ),
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Pets,
                contentDescription = "Gray mark",
                tint = Color(0xFF9E9E9E),
                modifier = Modifier.size(18.dp)
            )
            Icon(
                imageVector = Icons.Filled.Pets,
                contentDescription = "Blue mark",
                tint = Color(0xFF2196F3),
                modifier = Modifier.size(18.dp)
            )
            Icon(
                imageVector = Icons.Filled.Pets,
                contentDescription = "Pink mark",
                tint = Color(0xFFE94F88),
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(22.dp)
        )
    }
    HorizontalDivider(color = colors.outlineVariant)
}

// -----------------------------------------------------------------------------
// Previews
// -----------------------------------------------------------------------------

@Preview(
    name = "Settings - Light (Full)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    widthDp = 400,
    heightDp = 1280
)
@Composable
private fun SettingsScreenLightPreview() {
    VoCatCloneTheme {
        SettingsScreen()
    }
}

@Preview(
    name = "Settings - Dark (Full)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    widthDp = 400,
    heightDp = 1280
)
@Composable
private fun SettingsScreenDarkPreview() {
    VoCatCloneTheme {
        SettingsScreen()
    }
}