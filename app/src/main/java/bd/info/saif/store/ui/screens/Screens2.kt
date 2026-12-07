package bd.info.saif.store.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import bd.info.saif.store.BuildConfig
import bd.info.saif.store.data.StoreSettings
import bd.info.saif.store.design.EmptyState
import bd.info.saif.store.design.GhostButton
import bd.info.saif.store.design.PrimaryButton
import bd.info.saif.store.design.SecondaryButton
import bd.info.saif.store.design.StoreTopBar
import bd.info.saif.store.design.StoreTokens
import bd.info.saif.store.ui.StoreViewModel
import bd.info.saif.store.ui.ThemeState
import kotlinx.coroutines.launch

// -------------------------------------------------------- S01 onboarding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pages = listOf(
        Triple(
            "Play apps, without the Play Store app.",
            "Browse, install and update free Play apps — no Play Store app needed.",
            Icons.Filled.ShoppingBag
        ),
        Triple(
            "Your account, your choice.",
            "v1 signs in with your own Google account. Anonymous sign-in comes later, with its own setup.",
            Icons.Filled.AccountCircle
        ),
        Triple(
            "No ads, no tracking.",
            "Everything stays on this phone. SaifStore uploads nothing, anywhere.",
            Icons.Filled.Security
        )
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            val (title, body, icon) = pages[page]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(StoreTokens.Accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = StoreTokens.OnAccent,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(Modifier.height(32.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = StoreTokens.Text
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StoreTokens.TextMuted
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 16.dp)
        ) {
            repeat(pages.size) { index ->
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (index == pagerState.currentPage) StoreTokens.Accent
                            else StoreTokens.Border
                        )
                )
            }
        }
        if (pagerState.currentPage < pages.size - 1) {
            PrimaryButton(
                text = "Next",
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            PrimaryButton(
                text = "Continue",
                onClick = onDone,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

// -------------------------------------------------------- S02 login choice

@Composable
fun LoginScreen(viewModel: StoreViewModel, nav: NavController) {
    var showRiskDialog by remember { mutableStateOf(false) }
    var signInUnavailable by remember { mutableStateOf(false) }

    if (showRiskDialog) {
        AlertDialog(
            onDismissRequest = { showRiskDialog = false },
            title = { Text("Before you sign in", color = StoreTokens.Text) },
            text = {
                Text(
                    "Google may act against accounts used with other clients. " +
                        "Use an account you can afford to lose — or wait for anonymous sign-in. " +
                        "SaifStore never sees your password — only the sign-in token, kept on this phone.",
                    color = StoreTokens.TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRiskDialog = false
                    signInUnavailable = true
                }) {
                    Text("I understand", color = StoreTokens.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRiskDialog = false }) {
                    Text("Cancel", color = StoreTokens.TextMuted)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Sign in", onBack = { nav.popBackStack() })
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            item {
                Text(
                    "SaifStore reaches Play through your Google account in v1. " +
                        "Anonymous sign-in needs a token dispenser SaifStore doesn't have yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoreTokens.TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Spacer(Modifier.height(8.dp))
                PrimaryButton(
                    text = "Sign in with Google",
                    onClick = { showRiskDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
                if (signInUnavailable) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Google sign-in isn't connected yet — the Play connection is the remaining work. " +
                            "You can browse the seed catalog without signing in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StoreTokens.Warning,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                SecondaryButton(
                    text = "Anonymous sign-in",
                    onClick = { },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Coming later — it needs a token dispenser (M5).",
                    style = MaterialTheme.typography.labelSmall,
                    color = StoreTokens.TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = "Insecure anonymous sign-in",
                    onClick = { },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Coming later with anonymous sign-in.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StoreTokens.TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(24.dp))
                GhostButton(
                    text = "Browse without signing in",
                    onClick = { nav.navigate("permissions") }
                )
            }
        }
    }
}

// -------------------------------------------------------- S03 permissions

@Composable
fun PermissionsScreen(nav: NavController, onDone: () -> Unit) {
    val context = LocalContext.current
    val canInstall = remember {
        context.packageManager.canRequestPackageInstalls()
    }
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Permissions", onBack = { nav.popBackStack() })
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            item {
                Text(
                    "SaifStore needs two things to work. Nothing else.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoreTokens.TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Spacer(Modifier.height(8.dp))
                SettingRow(
                    title = "Install apps",
                    body = if (canInstall) {
                        "Allowed — SaifStore can install the apps it downloads."
                    } else {
                        "Not allowed yet — SaifStore can't install anything until you allow it."
                    },
                    trailing = {
                        if (!canInstall) {
                            GhostButton(text = "Allow") {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            }
                        } else {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = StoreTokens.Success)
                        }
                    }
                )
                SettingRow(
                    title = "Notifications",
                    body = "SaifStore tells you when updates are ready. You can turn this off in Settings.",
                    trailing = {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = StoreTokens.TextMuted)
                    }
                )
                Spacer(Modifier.height(24.dp))
                PrimaryButton(
                    text = "Continue",
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Downloads live in the app's own folder, and your files stay yours.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StoreTokens.TextMuted
                )
            }
        }
    }
}

// -------------------------------------------------------- S13 accounts

@Composable
fun AccountsScreen(viewModel: StoreViewModel, nav: NavController) {
    val account by viewModel.currentAccount.collectAsState()
    var showRiskDialog by remember { mutableStateOf(false) }
    var signInUnavailable by remember { mutableStateOf(false) }

    if (showRiskDialog) {
        AlertDialog(
            onDismissRequest = { showRiskDialog = false },
            title = { Text("Before you sign in", color = StoreTokens.Text) },
            text = {
                Text(
                    "Google may act against accounts used with other clients. " +
                        "Use an account you can afford to lose — or wait for anonymous sign-in.",
                    color = StoreTokens.TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRiskDialog = false
                    signInUnavailable = true
                }) {
                    Text("I understand", color = StoreTokens.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRiskDialog = false }) {
                    Text("Cancel", color = StoreTokens.TextMuted)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Accounts", onBack = { nav.popBackStack() })
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            item {
                if (account == null) {
                    Text(
                        "Not signed in. Without an account you can browse the seed catalog, " +
                            "but Play downloads and the wishlist need one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StoreTokens.TextMuted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    PrimaryButton(
                        text = "Sign in with Google",
                        onClick = { showRiskDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (signInUnavailable) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Google sign-in isn't connected yet — the Play connection is the remaining work.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.Warning
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = StoreTokens.Accent,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                account!!.email ?: "Google account",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = StoreTokens.Text
                            )
                            Text(
                                "Signed in • ${account!!.type}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StoreTokens.TextMuted
                            )
                        }
                    }
                    SecondaryButton(
                        text = "Sign out",
                        onClick = { viewModel.signOut() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Anonymous sign-in needs a token dispenser SaifStore doesn't have yet (M5). " +
                        "It stays unavailable rather than faked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoreTokens.TextMuted
                )
            }
        }
    }
}

// -------------------------------------------------------- S14 blacklist

@Composable
fun BlacklistScreen(viewModel: StoreViewModel, nav: NavController) {
    val blacklist by viewModel.blacklist.collectAsState()
    var newPackage by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Blacklist manager", onBack = { nav.popBackStack() })
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newPackage,
                onValueChange = { newPackage = it },
                label = { Text("Package name") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StoreTokens.Accent,
                    unfocusedBorderColor = StoreTokens.BorderInput,
                    focusedLabelColor = StoreTokens.Accent,
                    focusedTextColor = StoreTokens.Text,
                    unfocusedTextColor = StoreTokens.Text
                )
            )
            Spacer(Modifier.width(8.dp))
            GhostButton(text = "Add") {
                val pkg = newPackage.trim()
                if (pkg.isNotEmpty() && blacklist.none { it.packageName == pkg }) {
                    viewModel.toggleBlacklist(pkg)
                    newPackage = ""
                }
            }
        }
        if (blacklist.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Block,
                title = "No apps blacklisted",
                body = "No apps blacklisted. Blacklisted apps never update."
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(blacklist) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Block,
                            contentDescription = null,
                            tint = StoreTokens.TextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            entry.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.Text,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.toggleBlacklist(entry.packageName) }) {
                            Text("Remove", color = StoreTokens.Danger)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------- S15 spoof manager

@Composable
fun SpoofScreen(viewModel: StoreViewModel, nav: NavController) {
    val profiles by viewModel.spoofProfiles.collectAsState()
    val spoofEnabled = viewModel.settingsMap.collectAsState().value[StoreSettings.SPOOF_ENABLED] == "1"
    val deviceProfiles = listOf(
        "Pixel 8 Pro" to "husky",
        "Pixel 7" to "panther",
        "Galaxy S24 Ultra" to "s24ultra",
        "OnePlus 12" to "oneplus12"
    )
    val locales = listOf("en-US", "en-GB", "de-DE", "fr-FR", "ja-JP", "bn-BD")
    var pickedDevice by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pickedLocale by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Spoof manager", onBack = { nav.popBackStack() })
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            item {
                Text(
                    "Pretend to be another device or locale to reach apps that are hidden from yours. " +
                        "Spoofing applies when the Play connection is live (M3) — saving a profile now does nothing on its own.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoreTokens.TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                SettingRow(
                    title = "Spoofing",
                    body = "Turn on to use the active profile for Play requests.",
                    trailing = {
                        Switch(
                            checked = spoofEnabled,
                            onCheckedChange = {
                                viewModel.setSetting(StoreSettings.SPOOF_ENABLED, if (it) "1" else "0")
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StoreTokens.OnAccent,
                                checkedTrackColor = StoreTokens.Accent
                            )
                        )
                    }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Device profile",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = StoreTokens.Text,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            items(deviceProfiles) { (model, profileId) ->
                val active = profiles.any { it.deviceProfileId == profileId && it.isActive }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Devices,
                        contentDescription = null,
                        tint = StoreTokens.TextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        model,
                        style = MaterialTheme.typography.bodySmall,
                        color = StoreTokens.Text,
                        modifier = Modifier.weight(1f)
                    )
                    if (active) {
                        Icon(Icons.Filled.Check, contentDescription = "Active", tint = StoreTokens.Success)
                    } else {
                        GhostButton(text = "Use") {
                            pickedDevice = model to profileId
                            viewModel.addSpoofProfile(
                                model, profileId,
                                pickedLocale ?: "en-US", pickedLocale ?: "en-US"
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    "Locale",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = StoreTokens.Text,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    locales.forEach { locale ->
                        bd.info.saif.store.design.StoreChip(
                            label = locale,
                            selected = pickedLocale == locale,
                            onClick = { pickedLocale = locale }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                GhostButton(text = "Reset to my real device") {
                    viewModel.clearActiveSpoof()
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

// -------------------------------------------------------- S16 settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: StoreViewModel, nav: NavController) {
    val settings by viewModel.settingsMap.collectAsState()
    val theme by ThemeState.theme.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun setting(key: String): String =
        settings[key] ?: bd.info.saif.store.data.StoreSettings.DEFAULTS[key].orEmpty()

    fun switchRow(
        key: String,
        title: String,
        body: String,
        enabled: Boolean = true
    ): @Composable () -> Unit = {
        SettingRow(
            title = title,
            body = body,
            trailing = {
                Switch(
                    checked = setting(key) == "1",
                    enabled = enabled,
                    onCheckedChange = {
                        viewModel.setSetting(key, if (it) "1" else "0")
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StoreTokens.OnAccent,
                        checkedTrackColor = StoreTokens.Accent
                    )
                )
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Settings", onBack = { nav.popBackStack() })
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                SectionHeaderText("Customization")
                SettingRow(
                    title = "Theme",
                    body = when (theme) {
                        "light" -> "Light"
                        "system" -> "Device-follow"
                        else -> "Dark"
                    },
                    trailing = {
                        GhostButton(text = "Change") {
                            scope.launch { ThemeState.next(context) }
                        }
                    }
                )
                SectionHeaderText("Installation")
                SettingRow(
                    title = "Install method",
                    body = "Session installer (the official path). Root and Shizuku aren't ready yet.",
                    trailing = {
                        Text(
                            "Session",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.TextMuted
                        )
                    }
                )
                switchRow(
                    StoreSettings.DELETE_APK_AFTER_INSTALL,
                    "Delete APK after install",
                    "Free the space once an app is installed."
                )()
                SectionHeaderText("Downloads")
                switchRow(
                    StoreSettings.WIFI_ONLY_DOWNLOADS,
                    "Wi-Fi only",
                    "Never download on mobile data."
                )()
                switchRow(
                    StoreSettings.NOTIFICATIONS,
                    "Notifications",
                    "Tell me when updates are ready."
                )()
                switchRow(
                    StoreSettings.DOWNLOAD_HISTORY_ENABLED,
                    "Keep download history",
                    "Remember what was downloaded."
                )()
                SectionHeaderText("Updates")
                SettingRow(
                    title = "Check frequency",
                    body = "Every ${setting(StoreSettings.UPDATE_CHECK_FREQUENCY_HOURS)} hours.",
                    trailing = {
                        GhostButton(text = "Change") {
                            val next = when (setting(StoreSettings.UPDATE_CHECK_FREQUENCY_HOURS)) {
                                "6" -> "12"
                                "12" -> "24"
                                else -> "6"
                            }
                            viewModel.setSetting(StoreSettings.UPDATE_CHECK_FREQUENCY_HOURS, next)
                        }
                    }
                )
                switchRow(
                    StoreSettings.AUTO_UPDATE,
                    "Auto-update",
                    "Update apps without asking (still one system confirm per app)."
                )()
                SettingRow(
                    title = "Silent updates",
                    body = "Android 17+ only — not available yet, and unverified.",
                    trailing = {
                        Text(
                            "Later",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.TextMuted
                        )
                    }
                )
                SectionHeaderText("Filters")
                switchRow(
                    StoreSettings.SEARCH_HISTORY_ENABLED,
                    "Keep search history",
                    "Remember recent searches."
                )()
                SectionHeaderText("Networking")
                SettingRow(
                    title = "Proxy",
                    body = "Not available in v1.",
                    trailing = {
                        Text(
                            "None",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.TextMuted
                        )
                    }
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SectionHeaderText(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = StoreTokens.Accent,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

/** One settings row: title + body + trailing control. */
@Composable
fun SettingRow(
    title: String,
    body: String,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = StoreTokens.Text
            )
            Text(
                body,
                style = MaterialTheme.typography.labelSmall,
                color = StoreTokens.TextMuted
            )
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

// -------------------------------------------------------- S17 about

@Composable
fun AboutScreen(viewModel: StoreViewModel, nav: NavController) {
    val uriHandler = LocalUriHandler.current
    val selfUpdate by viewModel.selfUpdateState.collectAsState()
    val checking by viewModel.selfUpdateChecking.collectAsState()
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "About", onBack = { nav.popBackStack() })
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            item {
                // Header: logo mark, name, version chip, tagline.
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(StoreTokens.Accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.ShoppingBag,
                            contentDescription = "SaifStore logo",
                            tint = StoreTokens.OnAccent,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "SaifStore",
                        style = MaterialTheme.typography.headlineSmall,
                        color = StoreTokens.Text
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StoreTokens.OnAccent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StoreTokens.Accent)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Play apps, without the Play Store app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StoreTokens.TextMuted
                    )
                }
                // Developer card.
                Text(
                    "Developer",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = StoreTokens.Accent,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Text(
                    "Saif Al-Islam",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = StoreTokens.Text
                )
                Text(
                    "Full-Stack Software Engineer & Digital Solutions Developer, Bangladesh",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoreTokens.TextMuted
                )
                Text(
                    "Web • Software • APIs • Automation — English • বাংলা",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoreTokens.TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                GhostButton(text = "saif.info.bd") {
                    uriHandler.openUri("https://saif.info.bd")
                }
                Spacer(Modifier.height(16.dp))
                // App info rows.
                InfoRow("Version", BuildConfig.VERSION_NAME)
                InfoRow("Developer", "saif.info.bd")
                InfoRow("Application ID", "bd.info.saif.store")
                InfoRow("Platform", "Android 8.0+")
                InfoRow("Licence", "GPLv3")
                Spacer(Modifier.height(16.dp))
                // Self-update.
                PrimaryButton(
                    text = if (checking) "Checking…" else "Check for updates",
                    onClick = { viewModel.checkSelfUpdate(BuildConfig.VERSION_NAME) },
                    modifier = Modifier.fillMaxWidth()
                )
                when (val state = selfUpdate) {
                    is bd.info.saif.store.data.StoreRepository.SelfUpdateResult.UpToDate -> {
                        Text(
                            "You're on the latest version.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.Success,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    is bd.info.saif.store.data.StoreRepository.SelfUpdateResult.Available -> {
                        Text(
                            "SaifStore ${state.version} is out — tap the release on GitHub to update.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.Accent,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        GhostButton(text = "Open the release") {
                            uriHandler.openUri(
                                "https://github.com/TaariquePlus/SaifStore/releases/tag/v${state.version}"
                            )
                        }
                    }
                    is bd.info.saif.store.data.StoreRepository.SelfUpdateResult.Unavailable -> {
                        Text(
                            "Couldn't check for updates: ${state.reason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.Warning,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    null -> {}
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "SaifStore reaches Play through an unofficial API, with no approval " +
                        "or authorization from Google. If Play stops answering, the app shows " +
                        "what it has saved and waits — it never pretends otherwise.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoreTokens.TextMuted
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton(text = "Source on GitHub") {
                        uriHandler.openUri("https://github.com/TaariquePlus/SaifStore")
                    }
                    GhostButton(text = "Website") {
                        uriHandler.openUri("https://saif.info.bd")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = StoreTokens.TextMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = StoreTokens.Text
        )
    }
}
