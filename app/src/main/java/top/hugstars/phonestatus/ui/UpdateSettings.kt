package top.hugstars.phonestatus.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.hugstars.phonestatus.net.UpdateState

/**
 * 更新检查结果区域
 * @param updateState 更新检查状态
 * @param onOpenUrl 使用浏览器打开链接
 */
@Composable
fun UpdateStatusBlock(updateState: UpdateState, onOpenUrl: (String) -> Unit) {
    val colors = LocalAppColors.current
    when (updateState) {
        UpdateState.Idle -> UpdateHintText(
            text = "点击刷新图标检查更新",
            color = colors.textSecondary
        )
        UpdateState.Checking -> UpdateHintText(
            text = "正在检查更新…",
            color = colors.textSecondary
        )
        is UpdateState.UpToDate -> UpdateHintText(
            text = "当前已是最新版本 ${updateState.currentVersion}",
            color = colors.successText
        )
        is UpdateState.Failed -> UpdateHintText(
            text = updateState.message,
            color = colors.dangerText
        )
        is UpdateState.Available -> AvailableUpdateBlock(
            state = updateState,
            onOpenUrl = onOpenUrl
        )
    }
}

/**
 * 单行状态提示
 * @param text 提示文案
 * @param color 文字颜色
 */
@Composable
private fun UpdateHintText(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        lineHeight = 18.sp
    )
}

/**
 * 发现新版本时的说明与下载按钮
 * @param state 发现新版本状态
 * @param onOpenUrl 使用浏览器打开链接
 */
@Composable
private fun AvailableUpdateBlock(
    state: UpdateState.Available,
    onOpenUrl: (String) -> Unit
) {
    val colors = LocalAppColors.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "发现新版本 ${state.latestVersion}",
                color = colors.accentText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(8.dp))
            StatusPill(
                text = "当前 ${state.currentVersion}",
                color = colors.textSecondary,
                showDot = false
            )
        }
        if (state.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = state.notes,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        val url = state.downloadUrl
        if (url.isNullOrBlank()) {
            UpdateHintText(
                text = "未获取到下载地址，请在 UpdateConfig 中配置固定下载地址",
                color = colors.warningText
            )
        } else {
            WashButton(
                text = "浏览器下载",
                onClick = { onOpenUrl(url) },
                modifier = Modifier.fillMaxWidth(),
                variant = WashButtonVariant.PRIMARY,
                icon = Icons.AutoMirrored.Outlined.OpenInNew
            )
        }
    }
}
