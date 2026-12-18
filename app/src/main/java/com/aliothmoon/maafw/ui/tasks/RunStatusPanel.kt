package com.aliothmoon.maafw.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aliothmoon.maafw.R
import com.aliothmoon.maafw.domain.RunMode
import com.aliothmoon.maafw.i18n.asString
import com.aliothmoon.maafw.privileged.WatchdogState
import com.aliothmoon.maafw.session.SessionUiState
import com.aliothmoon.maafw.theme.MaaDesignTokens

/** 运行状况页：当前状态 / 配置 / 分辨率 / 运行模式 / 看门狗 */
@Composable
internal fun RunStatusPanel(
    state: SessionUiState,
    modifier: Modifier = Modifier,
) {
    val active = state.activeConfiguration
    val total = active?.tasks?.size ?: 0
    val enabled = active?.tasks?.count { it.effectiveEnabled } ?: 0
    val mode = when (state.runMode) {
        RunMode.FOREGROUND -> stringResource(R.string.run_status_mode_foreground)
        RunMode.BACKGROUND -> stringResource(R.string.run_status_mode_background)
    }
    val watchdog = when (state.watchdogState) {
        WatchdogState.IDLE -> "—"
        WatchdogState.WATCHING -> stringResource(R.string.run_status_watchdog_watching)
        WatchdogState.DISPLAY_DRIFT -> stringResource(R.string.run_status_watchdog_drift)
        WatchdogState.APP_DIED -> stringResource(R.string.run_status_watchdog_died)
        WatchdogState.READY -> stringResource(R.string.run_status_watchdog_ready)
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(MaaDesignTokens.Spacing.xs),
    ) {
        StatusLine(stringResource(R.string.run_status_phase), state.serviceStatus.text.asString())
        StatusLine(
            stringResource(R.string.run_status_config),
            active?.name ?: stringResource(R.string.run_status_none),
        )
        StatusLine(stringResource(R.string.run_status_tasks), "$enabled / $total")
        state.previewResolution?.let {
            StatusLine(stringResource(R.string.run_status_resolution), "${it.width} × ${it.height}")
        }
        StatusLine(stringResource(R.string.run_status_mode), mode)
        StatusLine(stringResource(R.string.run_status_watchdog), watchdog)
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
