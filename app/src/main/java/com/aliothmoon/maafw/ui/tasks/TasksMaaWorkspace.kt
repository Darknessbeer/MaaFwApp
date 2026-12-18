package com.aliothmoon.maafw.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import com.aliothmoon.maafw.R
import com.aliothmoon.maafw.domain.ResolvedConfiguredTask
import com.aliothmoon.maafw.domain.ResolvedRunConfiguration
import com.aliothmoon.maafw.domain.uniqueCopyLabel
import com.aliothmoon.maafw.session.SessionIntent
import com.aliothmoon.maafw.session.SessionUiState
import com.aliothmoon.maafw.theme.MaaDesignTokens
import com.aliothmoon.maafw.theme.OpaqueTheme
import com.aliothmoon.maafw.ui.components.MaaCheckbox
import com.aliothmoon.maafw.ui.components.MaaEmptyState

/**
 * MAA 风格任务页：上方配置行，下面左任务勾选列表、右所选任务设置（内联，不弹 sheet）
 */
@Composable
internal fun TaskWorkspaceMaa(
    state: SessionUiState,
    onIntent: (SessionIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locked = state.configurationLocked
    val active = state.activeConfiguration

    var showConfigSheet by rememberSaveable { mutableStateOf(false) }
    var showAddTasks by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = active?.tasks?.firstOrNull { it.instanceId == selectedId } ?: active?.tasks?.firstOrNull()

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(MaaDesignTokens.Spacing.sm),
    ) {
        ConfigurationSelectorRow(
            active = active,
            locked = locked,
            logOpen = false,
            onSelectConfig = { showConfigSheet = true },
            onAddTasks = { showAddTasks = true },
            onToggleLog = {},
            showLogToggle = false,
        )
        when {
            active == null -> MaaEmptyState(
                icon = Icons.Outlined.AddTask,
                title = stringResource(R.string.tasks_empty_config_title),
                hint = stringResource(R.string.tasks_empty_config_hint),
                modifier = Modifier.fillMaxSize(),
            )

            active.tasks.isEmpty() -> MaaEmptyState(
                icon = Icons.Outlined.AddTask,
                title = stringResource(R.string.tasks_empty_task_title),
                hint = stringResource(R.string.tasks_empty_task_hint),
                modifier = Modifier.fillMaxSize(),
                action = {
                    FilledTonalButton(onClick = { showAddTasks = true }, enabled = !locked) {
                        Text(stringResource(R.string.tasks_add_task))
                    }
                },
            )

            else -> Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(MaaDesignTokens.Spacing.sm),
            ) {
                MaaTaskPickList(
                    active = active,
                    locked = locked,
                    selectedId = selected?.instanceId,
                    onSelect = { selectedId = it },
                    onIntent = onIntent,
                    modifier = Modifier.weight(0.42f).fillMaxHeight(),
                )
                MaaTaskDetailPane(
                    active = active,
                    task = selected,
                    locked = locked,
                    onIntent = onIntent,
                    modifier = Modifier.weight(0.58f).fillMaxHeight(),
                )
            }
        }
    }

    if (showAddTasks && active != null) {
        AddTasksSheet(
            catalog = state.taskCatalog,
            locked = locked,
            onConfirm = { orderedNames ->
                onIntent(SessionIntent.ConfirmAddTasks(active.id, orderedNames))
                showAddTasks = false
            },
            onDismiss = { showAddTasks = false },
        )
    }
    if (showConfigSheet) {
        ConfigurationSheet(
            state = state,
            templates = state.templates,
            locked = locked,
            onSelect = { id ->
                showConfigSheet = false
                onIntent(SessionIntent.SelectConfiguration(id))
            },
            onDuplicate = { id, name -> onIntent(SessionIntent.DuplicateConfiguration(id, name)) },
            onRename = { id, name -> onIntent(SessionIntent.RenameConfiguration(id, name)) },
            onDelete = { id -> onIntent(SessionIntent.DeleteConfiguration(id)) },
            onCreateEmpty = { name ->
                showConfigSheet = false
                onIntent(SessionIntent.CreateConfiguration(name))
            },
            onCreateFromTemplate = { templateName, configurationName, taskNames ->
                showConfigSheet = false
                onIntent(SessionIntent.CreateFromTemplate(templateName, configurationName, taskNames))
            },
            onDismiss = { showConfigSheet = false },
        )
    }
}

@Composable
private fun MaaTaskPickList(
    active: ResolvedRunConfiguration,
    locked: Boolean,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onIntent: (SessionIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MaaDesignTokens.Spacing.xxs),
        contentPadding = PaddingValues(bottom = MaaDesignTokens.Spacing.sm),
    ) {
        items(active.tasks, key = { it.instanceId }) { task ->
            MaaTaskPickRow(
                task = task,
                selected = task.instanceId == selectedId,
                locked = locked,
                onClick = { onSelect(task.instanceId) },
                onToggle = { enabled ->
                    onIntent(SessionIntent.ToggleTask(active.id, task.instanceId, enabled))
                },
            )
        }
    }
}

@Composable
private fun MaaTaskPickRow(
    task: ResolvedConfiguredTask,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = MaaDesignTokens.Spacing.xs, vertical = MaaDesignTokens.Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MaaCheckbox(
            checked = task.checkedForDisplay,
            onCheckedChange = onToggle,
            enabled = !locked && task.toggleable,
            skipped = task.skipped,
        )
        Text(
            text = task.label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (task.effectiveEnabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = MaaDesignTokens.Spacing.xs),
        )
    }
}

@Composable
private fun MaaTaskDetailPane(
    active: ResolvedRunConfiguration,
    task: ResolvedConfiguredTask?,
    locked: Boolean,
    onIntent: (SessionIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (task == null) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.tasks_maatab_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val copySuffix = stringResource(R.string.tasks_copy_suffix)
    var renaming by remember { mutableStateOf(false) }

    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { renaming = true }, enabled = !locked) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.tasks_rename),
                    modifier = Modifier.size(MaaDesignTokens.IconSize.md),
                )
            }
            IconButton(
                onClick = {
                    val copyName = uniqueCopyLabel(task.label, copySuffix, active.tasks.map { it.label })
                    onIntent(SessionIntent.DuplicateTask(active.id, task.instanceId, copyName))
                },
                enabled = !locked,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.tasks_duplicate),
                    modifier = Modifier.size(MaaDesignTokens.IconSize.md),
                )
            }
            IconButton(
                onClick = { onIntent(SessionIntent.RemoveTask(active.id, task.instanceId)) },
                enabled = !locked,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.tasks_remove),
                    modifier = Modifier.size(MaaDesignTokens.IconSize.md),
                )
            }
        }
        TaskOptionContent(
            task = task,
            locked = locked,
            onSetOption = { optionName, value ->
                onIntent(SessionIntent.SetTaskOption(active.id, task.instanceId, optionName, value))
            },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }

    if (renaming) {
        var name by remember(task.instanceId) {
            mutableStateOf(TextFieldValue(task.label, TextRange(0, task.label.length)))
        }
        OpaqueTheme {
            AlertDialog(
                onDismissRequest = { renaming = false },
                title = { Text(stringResource(R.string.tasks_rename_dialog_title)) },
                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.tasks_rename_label)) },
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onIntent(SessionIntent.RenameTask(active.id, task.instanceId, name.text.trim()))
                        renaming = false
                    }) { Text(stringResource(R.string.common_save)) }
                },
                dismissButton = {
                    TextButton(onClick = { renaming = false }) {
                        Text(stringResource(R.string.dialog_cancel))
                    }
                },
            )
        }
    }
}
