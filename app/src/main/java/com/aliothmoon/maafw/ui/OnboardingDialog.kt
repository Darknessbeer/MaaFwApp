package com.aliothmoon.maafw.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aliothmoon.maafw.R
import com.aliothmoon.maafw.theme.MaaDesignTokens
import com.aliothmoon.maafw.ui.components.MaaMarkdown
import kotlinx.coroutines.delay

/**
 * 首次启动的「使用声明 + 教程」
 *
 * 必须滚动到底部并停留 [HOLD_SECONDS] 秒，才允许勾选「不再显示」与关闭；
 * 中途滚离底部会重置计时。
 */
@Composable
fun OnboardingDialog(onClose: (dontShowAgain: Boolean) -> Unit) {
    val scroll = rememberScrollState()
    val atBottom by remember {
        derivedStateOf { scroll.maxValue > 0 && scroll.value >= scroll.maxValue - 2 }
    }
    var remaining by remember { mutableIntStateOf(HOLD_SECONDS) }
    LaunchedEffect(atBottom) {
        if (!atBottom) {
            remaining = HOLD_SECONDS
            return@LaunchedEffect
        }
        while (remaining > 0) {
            delay(1_000L)
            remaining -= 1
        }
    }
    val ready = remaining <= 0
    var dontShowAgain by remember { mutableStateOf(false) }

    Dialog(
        // 必须滚动到底部并停留 5 秒后才允许关闭：外部点击与返回键一律忽略
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(MaaDesignTokens.Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(MaaDesignTokens.Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scroll),
                ) {
                    MaaMarkdown(
                        text = stringResource(R.string.onboarding_content),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = dontShowAgain,
                        onCheckedChange = { dontShowAgain = it },
                        enabled = ready,
                    )
                    Text(
                        text = stringResource(R.string.onboarding_dont_show),
                        modifier = Modifier.padding(start = MaaDesignTokens.Spacing.xs),
                    )
                }
                Text(
                    text = if (ready) {
                        stringResource(R.string.onboarding_ready)
                    } else {
                        stringResource(R.string.onboarding_gate, remaining)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { onClose(dontShowAgain) },
                    enabled = ready,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.onboarding_close))
                }
            }
        }
    }
}

private const val HOLD_SECONDS = 5
