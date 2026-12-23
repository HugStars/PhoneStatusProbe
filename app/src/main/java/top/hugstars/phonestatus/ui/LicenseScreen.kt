package top.hugstars.phonestatus.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.hugstars.phonestatus.BuildConfig

/** 第三方组件许可信息 */
private data class ThirdPartyComponent(
    val name: String,
    val owner: String,
    val license: String,
    val purpose: String,
    val url: String
)

private val THIRD_PARTY_COMPONENTS = listOf(
    ThirdPartyComponent(
        name = "AndroidX & Jetpack Compose",
        owner = "Android Open Source Project",
        license = "Apache-2.0",
        purpose = "界面、生命周期与基础组件",
        url = "https://cs.android.com/androidx/platform/frameworks/support"
    ),
    ThirdPartyComponent(
        name = "Kotlin & kotlinx.coroutines",
        owner = "JetBrains",
        license = "Apache-2.0",
        purpose = "Kotlin 运行时与协程",
        url = "https://github.com/JetBrains/kotlin"
    ),
    ThirdPartyComponent(
        name = "Shizuku API & Provider",
        owner = "RikkaW",
        license = "MIT",
        purpose = "以 shell 身份读取本地心率",
        url = "https://github.com/RikkaApps/Shizuku-API"
    ),
    ThirdPartyComponent(
        name = "Material Icons",
        owner = "Google",
        license = "Apache-2.0",
        purpose = "界面图标",
        url = "https://github.com/google/material-design-icons"
    )
)

/**
 * 开源许可证页面：展示本应用与第三方组件许可
 * @param onBack 返回上一页
 * @param onOpenUrl 使用浏览器打开链接
 */
@Composable
fun LicenseScreen(onBack: () -> Unit, onOpenUrl: (String) -> Unit) {
    val context = LocalContext.current
    val appLicense = remember { readAssetText(context, "licenses/mitnc-1.0.txt") }
    val apacheLicense = remember { readAssetText(context, "licenses/apache-2.0.txt") }
    val mitLicense = remember { readAssetText(context, "licenses/mit.txt") }
    BackHandler(onBack = onBack)
    WashPageScaffold(
        title = "开源许可证",
        onBack = onBack
    ) { topPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = topPadding,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { LicenseInfoCard(onOpenUrl = onOpenUrl) }
            item { ThirdPartyCard(onOpenUrl = onOpenUrl) }
            item {
                LicenseTextCard(
                    title = "本应用许可证 · MITNC-1.0",
                    text = appLicense
                )
            }
            item {
                LicenseTextCard(
                    title = "Apache License 2.0",
                    text = apacheLicense
                )
            }
            item {
                LicenseTextCard(
                    title = "MIT License",
                    text = mitLicense
                )
            }
        }
    }
}

/**
 * 读取 assets 中的许可证文本
 * @param context 应用上下文
 * @param path assets 内路径
 * @returns 文本内容，失败时返回错误提示
 */
private fun readAssetText(context: android.content.Context, path: String): String {
    return runCatching {
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrElse {
        "许可证文本加载失败：${it.message ?: it.javaClass.simpleName}"
    }
}

/**
 * 顶部摘要卡片
 * @param onOpenUrl 使用浏览器打开链接
 */
@Composable
private fun LicenseInfoCard(onOpenUrl: (String) -> Unit) {
    val colors = LocalAppColors.current
    val repositoryUrl = "https://github.com/HugStars/PhoneStatusProbe"
    val authorUrl = "https://hugstars.top"
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 18.dp)
        ) {
            Text(
                text = "手机状态探测",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "版本 ${BuildConfig.VERSION_NAME}",
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        WashDivider(Modifier.padding(horizontal = 18.dp))
        Spacer(Modifier.height(8.dp))
        KeyValueRow(
            "开源许可证",
            "MITNC-1.0（MIT + NO CLAUDE License）",
            horizontalPadding = 18.dp
        )
        KeyValueRow("SPDX", "LicenseRef-MITNC-1.0", horizontalPadding = 18.dp)
        KeyValueRow(
            label = "作者",
            value = "HugStars",
            valueColor = colors.accentText,
            onClick = { onOpenUrl(authorUrl) },
            horizontalPadding = 18.dp
        )
        KeyValueRow(
            label = "源码仓库",
            value = repositoryUrl,
            valueColor = colors.accentText,
            onClick = { onOpenUrl(repositoryUrl) },
            breakAll = true,
            horizontalPadding = 18.dp
        )
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * 第三方组件列表卡片
 * @param onOpenUrl 使用浏览器打开链接
 */
@Composable
private fun ThirdPartyCard(onOpenUrl: (String) -> Unit) {
    val colors = LocalAppColors.current
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        WashCardHeader(
            title = "第三方组件",
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp)
        )
        Spacer(Modifier.height(6.dp))
        THIRD_PARTY_COMPONENTS.forEachIndexed { index, component ->
            if (index > 0) {
                WashDivider(Modifier.padding(horizontal = 18.dp))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenUrl(component.url) }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = component.name,
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        text = component.license,
                        color = colors.accentText,
                        showDot = false
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${component.owner} · ${component.purpose}",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                    style = TextStyle(lineBreak = LineBreak.Simple)
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = component.url,
                        color = colors.accentText,
                        fontSize = 11.sp,
                        lineHeight = 17.sp,
                        style = TextStyle(lineBreak = LineBreak.Simple),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = "打开项目地址",
                        tint = colors.textFaint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * 许可证全文卡片
 * @param title 许可证标题
 * @param text 许可证全文
 */
@Composable
private fun LicenseTextCard(title: String, text: String) {
    val colors = LocalAppColors.current
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        WashCardHeader(title = title)
        Spacer(Modifier.height(12.dp))
        Text(
            text = text,
            color = colors.textSecondary,
            fontSize = 12.sp,
            lineHeight = 19.sp,
            style = TextStyle(lineBreak = LineBreak.Simple)
        )
    }
}
