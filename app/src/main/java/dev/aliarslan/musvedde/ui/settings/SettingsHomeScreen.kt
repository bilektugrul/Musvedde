package dev.aliarslan.musvedde.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.aliarslan.musvedde.BuildConfig
import dev.aliarslan.musvedde.R
import dev.aliarslan.musvedde.domain.Settings
import dev.aliarslan.musvedde.web.WebEditorStatus

@Composable
fun SettingsHomeScreen(
    onBack: () -> Unit,
    onOpen: (SettingsCategory) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    webEditor: WebEditorViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val webStatus by webEditor.status.collectAsStateWithLifecycle()
    SettingsHomeContent(settings, webEditorOn = webStatus != WebEditorStatus.Stopped && webStatus != WebEditorStatus.Failed, onBack, onOpen)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHomeContent(settings: Settings?, webEditorOn: Boolean, onBack: () -> Unit, onOpen: (SettingsCategory) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Categories(settings, webEditorOn, onOpen)
        }
    }
}

@Composable
private fun Categories(settings: Settings?, webEditorOn: Boolean, onOpen: (SettingsCategory) -> Unit) {
    SettingsGroup.entries.forEach { group ->
        if (group.title != null) {
            SectionHeader(stringResource(group.title))
        } else {
            HorizontalDivider(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        SettingsCategory.entries.filter { it.group == group && it.parent == null }.forEach { category ->
            ActionRow(
                stringResource(category.title),
                summary = category.summary(settings, webEditorOn),
                icon = category.icon,
                onClick = { onOpen(category) },
            )
        }
    }
}

@Composable
private fun SettingsCategory.summary(settings: Settings?, webEditorOn: Boolean): String? = when (this) {
    SettingsCategory.GENERAL -> stringResource(R.string.settings_summary_general)
    SettingsCategory.APPEARANCE -> stringResource(R.string.settings_summary_appearance)
    SettingsCategory.MONET -> stringResource(R.string.settings_summary_monet)
    SettingsCategory.EDITOR -> stringResource(R.string.settings_summary_editor)
    SettingsCategory.SECURITY -> stringResource(R.string.settings_summary_security)
    SettingsCategory.WEB_EDITOR -> stringResource(if (webEditorOn) R.string.web_editor_running else R.string.settings_summary_web_editor)
    SettingsCategory.BACKUP -> settings?.let { backupSummary(it) }
    SettingsCategory.STORAGE -> stringResource(R.string.settings_storage_summary)
    SettingsCategory.ERROR_LOG -> null
    SettingsCategory.ABOUT -> stringResource(R.string.about_version, BuildConfig.VERSION_NAME)
}
