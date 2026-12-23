package dev.aliarslan.musvedde.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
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
    onOpen: (SettingsCategory, SettingsItem?) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    webEditor: WebEditorViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val webStatus by webEditor.status.collectAsStateWithLifecycle()
    SettingsHomeContent(settings, webEditorOn = webStatus != WebEditorStatus.Stopped && webStatus != WebEditorStatus.Failed, onBack, onOpen)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHomeContent(settings: Settings?, webEditorOn: Boolean, onBack: () -> Unit, onOpen: (SettingsCategory, SettingsItem?) -> Unit) {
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
        var query by rememberSaveable { mutableStateOf("") }
        val searchable = searchableSettings()
        val hits = remember(query, searchable) { searchSettings(query, searchable) }
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            SearchField(query, onQueryChange = { query = it }, onSearch = { hits.firstOrNull()?.let { onOpen(it.category, it.item) } })
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                when {
                    query.isBlank() -> Categories(settings, webEditorOn, onOpen)
                    hits.isEmpty() -> Text(
                        stringResource(R.string.settings_search_none),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                    )
                    else -> hits.forEach { Hit(it, query, onOpen) }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.settings_search)) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_clear_search))
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        shape = MaterialTheme.shapes.extraLarge,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun searchableSettings(): List<SearchableSetting> {
    val categories = SettingsCategory.entries.map { SearchableSetting(SettingsHit(it, item = null, stringResource(it.title)), it.keywords()) }
    val items = SettingsItem.entries.filter { it.available }.map {
        SearchableSetting(SettingsHit(it.category, it, stringResource(it.title)), it.keywords)
    }
    val all = categories + items
    return remember(all) { all }
}

@Composable
private fun Hit(hit: SettingsHit, query: String, onOpen: (SettingsCategory, SettingsItem?) -> Unit) {
    val match = SpanStyle(MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    val title = remember(hit, query, match) {
        buildAnnotatedString {
            append(hit.title)
            matchedRanges(hit.title, query).forEach { addStyle(match, it.first, it.last + 1) }
        }
    }
    val path = listOfNotNull(
        hit.category.group.title.takeIf { hit.category.parent == null },
        hit.category.parent?.title,
        hit.category.title.takeIf { hit.item != null },
    ).map { stringResource(it) }
    ActionRow(
        title,
        summary = path.joinToString(" › ").ifEmpty { null },
        icon = hit.category.icon,
        onClick = { onOpen(hit.category, hit.item) },
    )
}

@Composable
private fun Categories(settings: Settings?, webEditorOn: Boolean, onOpen: (SettingsCategory, SettingsItem?) -> Unit) {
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
                onClick = { onOpen(category, null) },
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
