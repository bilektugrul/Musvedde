package dev.aliarslan.musvedde.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.aliarslan.musvedde.R
import dev.aliarslan.musvedde.ui.lock.LockViewModel
import dev.aliarslan.musvedde.ui.lock.PinSetupDialog
import dev.aliarslan.musvedde.ui.lock.biometricAvailable

@Composable
fun SecuritySection(lock: LockViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val hasPin by lock.hasPin.collectAsStateWithLifecycle()
    val biometric by lock.biometricEnabled.collectAsStateWithLifecycle()
    var editingPin by rememberSaveable { mutableStateOf(false) }
    ActionRow(
        stringResource(R.string.lock_pin),
        stringResource(if (hasPin == true) R.string.security_pin_change else R.string.security_pin_set),
    ) { editingPin = true }
    if (hasPin == true && remember { biometricAvailable(context) }) {
        SwitchRow(stringResource(R.string.security_biometric), biometric, stringResource(R.string.security_biometric_summary)) {
            lock.setBiometricEnabled(it)
        }
    }
    Text(
        stringResource(R.string.security_explanation),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
    )
    if (editingPin) {
        PinSetupDialog(changing = hasPin == true, onDone = { editingPin = false }, onDismiss = { editingPin = false }, viewModel = lock)
    }
}
