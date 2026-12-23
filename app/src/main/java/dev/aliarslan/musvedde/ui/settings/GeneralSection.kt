package dev.aliarslan.musvedde.ui.settings

import android.app.LocaleManager
import android.content.Intent
import android.os.Build
import android.os.LocaleList
import android.provider.Settings as AndroidSettings
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.aliarslan.musvedde.R
import dev.aliarslan.musvedde.domain.Settings
import dev.aliarslan.musvedde.notification.hasNotificationPermission

@Composable
fun GeneralSection(s: Settings, update: ((Settings) -> Settings) -> Unit) {
    val context = LocalContext.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) LanguageRow()
    SectionHeader(stringResource(R.string.settings_header_notifications))
    SwitchRow(
        stringResource(R.string.settings_restore_dismissed),
        s.restoreDismissedPins,
        stringResource(R.string.settings_restore_dismissed_summary),
    ) { v -> update { it.copy(restoreDismissedPins = v) } }
    val granted = hasNotificationPermission(context)
    ActionRow(
        stringResource(R.string.settings_notification_permission),
        value = stringResource(if (granted) R.string.permission_granted else R.string.permission_denied),
    ) {
        context.startActivity(
            Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
}

@Composable
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun LanguageRow() {
    val context = LocalContext.current
    val localeManager = remember { context.getSystemService(LocaleManager::class.java) }
    var current by remember { mutableStateOf(localeManager.applicationLocales.toLanguageTags()) }
    val options = listOf("", "tr", "en")
    ChoiceRow(
        title = stringResource(R.string.settings_language),
        options = options,
        selected = options.firstOrNull { it.isNotEmpty() && current.startsWith(it) } ?: "",
        label = {
            when (it) {
                "tr" -> "Türkçe"
                "en" -> "English"
                else -> stringResource(R.string.language_system)
            }
        },
        onSelect = { tag ->
            current = tag
            localeManager.applicationLocales = if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        },
    )
}
