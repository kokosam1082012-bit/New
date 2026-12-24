package com.midnightlock.app.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.midnightlock.app.LockService
import com.midnightlock.app.Permissions
import com.midnightlock.app.Prefs
import com.midnightlock.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppEntry(val label: String, val pkg: String, val icon: ImageBitmap)

suspend fun loadApps(ctx: Context): List<AppEntry> = withContext(Dispatchers.IO) {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != ctx.packageName }
        .distinctBy { it.activityInfo.packageName }
        .map {
            AppEntry(
                label = it.loadLabel(pm).toString(),
                pkg = it.activityInfo.packageName,
                icon = it.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
            )
        }
        .sortedBy { it.label.lowercase() }
}

@Composable
fun Root(prefs: Prefs, tick: Int, authed: Boolean, onAuthed: () -> Unit) {
    var hasPin by remember { mutableStateOf(prefs.hasPin()) }
    var changing by remember { mutableStateOf(false) }
    when {
        !hasPin -> SetupPinScreen(prefs) {
            hasPin = true
            onAuthed()
        }
        changing -> SetupPinScreen(prefs) { changing = false }
        !authed -> GateScreen(prefs, onAuthed)
        else -> HomeScreen(prefs, tick) { changing = true }
    }
}

@Composable
private fun PinLayout(
    title: String,
    message: String,
    filled: Int,
    error: Boolean,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        PinDots(Prefs.PIN_LENGTH, filled, error)
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.height(24.dp)
        )
        Spacer(Modifier.height(12.dp))
        PinPad(onDigit = onDigit, onDelete = onDelete)
    }
}

@Composable
fun SetupPinScreen(prefs: Prefs, onDone: () -> Unit) {
    var first by remember { mutableStateOf<String?>(null) }
    var entered by remember { mutableStateOf("") }
    var mismatch by remember { mutableStateOf(false) }

    PinLayout(
        title = stringResource(if (first == null) R.string.setup_title else R.string.setup_confirm),
        message = if (mismatch) stringResource(R.string.pin_mismatch) else "",
        filled = entered.length,
        error = mismatch,
        onDigit = { d ->
            if (entered.length < Prefs.PIN_LENGTH) {
                mismatch = false
                entered += d
                if (entered.length == Prefs.PIN_LENGTH) {
                    val firstPin = first
                    if (firstPin == null) {
                        first = entered
                        entered = ""
                    } else if (entered == firstPin) {
                        prefs.setPin(entered)
                        onDone()
                    } else {
                        mismatch = true
                        first = null
                        entered = ""
                    }
                }
            }
        },
        onDelete = { if (entered.isNotEmpty()) entered = entered.dropLast(1) }
    )
}

@Composable
fun GateScreen(prefs: Prefs, onAuthed: () -> Unit) {
    var entered by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    PinLayout(
        title = stringResource(R.string.enter_pin),
        message = if (wrong) stringResource(R.string.wrong_pin) else "",
        filled = entered.length,
        error = wrong,
        onDigit = { d ->
            if (entered.length < Prefs.PIN_LENGTH) {
                wrong = false
                entered += d
                if (entered.length == Prefs.PIN_LENGTH) {
                    if (prefs.verifyPin(entered)) {
                        onAuthed()
                    } else {
                        wrong = true
                        entered = ""
                    }
                }
            }
        },
        onDelete = { if (entered.isNotEmpty()) entered = entered.dropLast(1) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(prefs: Prefs, tick: Int, onChangePin: () -> Unit) {
    val ctx = LocalContext.current
    val usageOk = remember(tick) { Permissions.hasUsageAccess(ctx) }
    val overlayOk = remember(tick) { Permissions.hasOverlay(ctx) }
    val permsOk = usageOk && overlayOk
    val bioAvailable = remember(tick) { Permissions.biometricAvailable(ctx) }

    var protection by remember { mutableStateOf(prefs.protectionEnabled) }
    var bio by remember { mutableStateOf(prefs.biometricEnabled) }
    var locked by remember { mutableStateOf(prefs.lockedApps()) }
    var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { apps = loadApps(ctx) }

    val permMissingMsg = stringResource(R.string.perm_missing)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionCard {
                    SwitchRow(
                        title = stringResource(R.string.protection),
                        subtitle = stringResource(R.string.protection_desc),
                        checked = protection
                    ) { on ->
                        if (on && !permsOk) {
                            Toast.makeText(ctx, permMissingMsg, Toast.LENGTH_SHORT).show()
                        } else {
                            protection = on
                            prefs.protectionEnabled = on
                            if (on) LockService.start(ctx) else LockService.stop(ctx)
                        }
                    }
                }
            }

            if (!permsOk) {
                item {
                    SectionCard {
                        Text(
                            stringResource(R.string.perms_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!usageOk) {
                            PermissionRow(
                                stringResource(R.string.perm_usage),
                                stringResource(R.string.perm_usage_desc)
                            ) { Permissions.openUsageSettings(ctx) }
                        }
                        if (!overlayOk) {
                            PermissionRow(
                                stringResource(R.string.perm_overlay),
                                stringResource(R.string.perm_overlay_desc)
                            ) { Permissions.openOverlaySettings(ctx) }
                        }
                    }
                }
            }

            item {
                SectionCard {
                    if (bioAvailable) {
                        SwitchRow(
                            title = stringResource(R.string.biometric),
                            subtitle = null,
                            checked = bio
                        ) { on ->
                            bio = on
                            prefs.biometricEnabled = on
                        }
                    }
                    OutlinedButton(onClick = onChangePin, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.change_pin))
                    }
                }
            }

            item {
                SectionCard {
                    Text(
                        stringResource(R.string.battery_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        stringResource(R.string.battery_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { Permissions.openBatterySettings(ctx) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.battery_btn)) }
                }
            }

            item {
                Text(
                    stringResource(R.string.apps_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text(stringResource(R.string.search_apps)) }
                )
            }

            val list = apps
            if (list == null) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { CircularProgressIndicator() }
                }
            } else {
                val filtered = list.filter { it.label.contains(query.trim(), ignoreCase = true) }
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.no_apps),
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(filtered, key = { it.pkg }) { app ->
                        AppRow(app, app.pkg in locked) { on ->
                            prefs.setLocked(app.pkg, on)
                            locked = prefs.lockedApps()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) { content() }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PermissionRow(title: String, desc: String, onGrant: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Button(onClick = onGrant) { Text(stringResource(R.string.grant)) }
    }
}

@Composable
private fun AppRow(app: AppEntry, isLocked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        )
        Switch(checked = isLocked, onCheckedChange = onChange)
    }
}
