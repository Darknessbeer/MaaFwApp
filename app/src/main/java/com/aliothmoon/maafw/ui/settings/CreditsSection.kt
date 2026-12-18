package com.aliothmoon.maafw.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.aliothmoon.maafw.R
import com.aliothmoon.maafw.settings.search.SettingsSections
import com.aliothmoon.maafw.ui.components.MaaMarkdownSheet
import com.aliothmoon.maafw.ui.components.MaaSettingNavRow
import com.aliothmoon.maafw.ui.components.MaaSettingsSection
import com.aliothmoon.maafw.ui.settings.search.sectionRevealToken

/** 设置页的「鸣谢」：内置开源项目与致谢，点开看正文 */
@Composable
internal fun CreditsSection() {
    var visible by remember { mutableStateOf(false) }
    MaaSettingsSection(
        title = stringResource(R.string.settings_credits),
        revealToken = sectionRevealToken(SettingsSections.CREDITS),
    ) {
        MaaSettingNavRow(
            title = stringResource(R.string.credits_row_title),
            description = stringResource(R.string.credits_row_desc),
            onClick = { visible = true },
        )
    }
    if (visible) {
        MaaMarkdownSheet(
            title = stringResource(R.string.credits_sheet_title),
            body = stringResource(R.string.credits_content),
            onDismiss = { visible = false },
        )
    }
}
