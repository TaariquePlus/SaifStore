package bd.info.saif.store.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GetApp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import bd.info.saif.store.data.CatalogAppEntity
import bd.info.saif.store.data.jsonStrings
import bd.info.saif.store.design.AppCard
import bd.info.saif.store.design.AppIcon
import bd.info.saif.store.design.AppListRow
import bd.info.saif.store.design.DownloadProgress
import bd.info.saif.store.design.EmptyState
import bd.info.saif.store.design.GhostButton
import bd.info.saif.store.design.LoadingRow
import bd.info.saif.store.design.PrimaryButton
import bd.info.saif.store.design.RatingStars
import bd.info.saif.store.design.SecondaryButton
import bd.info.saif.store.design.SectionHeader
import bd.info.saif.store.design.StoreChip
import bd.info.saif.store.design.StoreTopBar
import bd.info.saif.store.design.StoreTokens
import bd.info.saif.store.design.formatCount
import bd.info.saif.store.design.formatDate
import bd.info.saif.store.design.formatSize
import bd.info.saif.store.ui.StoreViewModel

/** Bottom-nav tabs (S04 / S05 / S10 share one home shell). */
enum class HomeTab { APPS, GAMES, UPDATES }

// ------------------------------------------------------------- S04 / S05 home

@Composable
fun HomeScreen(
    viewModel: StoreViewModel,
    nav: NavController,
    tab: HomeTab,
    onTabChange: (HomeTab) -> Unit,
    onOpenDrawer: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(
            title = "SaifStore",
            onSearch = { nav.navigate("search") },
            actions = {
                IconButton(onClick = onOpenDrawer) {
                    Icon(Icons.Filled.Menu, contentDescription = "Menu")
                }
            }
        )
        when (tab) {
            HomeTab.APPS -> CatalogHome(viewModel, nav, games = false)
            HomeTab.GAMES -> CatalogHome(viewModel, nav, games = true)
            HomeTab.UPDATES -> UpdatesScreen(viewModel, nav)
        }
    }
}

@Composable
private fun CatalogHome(viewModel: StoreViewModel, nav: NavController, games: Boolean) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("For you", "Top charts", "Categories")
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = StoreTokens.Bg,
            contentColor = StoreTokens.Accent,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = StoreTokens.Accent
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            title,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (selectedTab == index) StoreTokens.Accent else StoreTokens.TextMuted
                        )
                    }
                )
            }
        }
        when (selectedTab) {
            0 -> ForYouContent(viewModel, nav, games)
            1 -> ChartsContent(viewModel, nav)
            2 -> CategoriesContent(viewModel, nav)
        }
    }
}

@Composable
private fun ForYouContent(viewModel: StoreViewModel, nav: NavController, games: Boolean) {
    val forYou by viewModel.forYou.collectAsState()
    val topFree by viewModel.topFree.collectAsState()
    val gamesList by viewModel.games.collectAsState()
    val apps = if (games) gamesList else forYou
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            SectionHeader(
                title = if (games) "Games for you" else "Recommended for you",
                onSeeAll = { nav.navigate("charts") }
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(apps) { app ->
                    AppCard(app = app, onClick = { nav.navigate("details/${app.packageName}") })
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        item {
            SectionHeader(title = "Top free", onSeeAll = { nav.navigate("charts") })
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(topFree) { app ->
                    AppCard(app = app, onClick = { nav.navigate("details/${app.packageName}") })
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        item {
            SectionHeader(title = "Editor's choice")
            Column {
                forYou.take(5).forEach { app ->
                    AppListRow(
                        app = app,
                        subtitle = "${app.author ?: ""} • ${formatSize(app.sizeBytes)}",
                        onClick = { nav.navigate("details/${app.packageName}") }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ---------------------------------------------------------- S06 top charts

@Composable
fun ChartsScreen(viewModel: StoreViewModel, nav: NavController) {
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Top charts", onBack = { nav.popBackStack() })
        ChartsContent(viewModel, nav)
    }
}

@Composable
private fun ChartsContent(viewModel: StoreViewModel, nav: NavController) {
    val topFree by viewModel.topFree.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            SectionHeader(title = "Top free")
            Column {
                topFree.forEachIndexed { index, app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { nav.navigate("details/${app.packageName}") }
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            color = StoreTokens.TextMuted,
                            modifier = Modifier.width(32.dp)
                        )
                        AppIcon(
                            iconUrl = app.iconUrl,
                            contentDescription = app.title,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = StoreTokens.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${app.author ?: ""} • ${formatCount(app.ratingsCount)} ratings",
                                style = MaterialTheme.typography.labelSmall,
                                color = StoreTokens.TextMuted
                            )
                        }
                        RatingStars(rating = app.rating)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        item {
            SectionHeader(title = "Top grossing")
            Text(
                text = "Top grossing and trending lists need the live Play connection. Top free is shown from the seed catalog.",
                style = MaterialTheme.typography.bodySmall,
                color = StoreTokens.TextMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ---------------------------------------------------------- S07 categories

@Composable
fun CategoriesScreen(viewModel: StoreViewModel, nav: NavController) {
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Categories", onBack = { nav.popBackStack() })
        CategoriesContent(viewModel, nav)
    }
}

@Composable
private fun CategoriesContent(viewModel: StoreViewModel, nav: NavController) {
    val categories by viewModel.categories.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(categories.chunked(2)) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { category ->
                    StoreChip(
                        label = category,
                        selected = false,
                        onClick = { nav.navigate("category/$category") },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun CategoryListScreen(viewModel: StoreViewModel, nav: NavController, category: String) {
    val apps by viewModel.categoryApps.collectAsState()
    val name by viewModel.categoryName.collectAsState()
    LaunchedEffect(category) { viewModel.loadCategory(category) }
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = name.ifEmpty { category }, onBack = { nav.popBackStack() })
        if (apps.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Search,
                title = "Nothing here yet",
                body = "No apps in this category in the seed catalog. The live Play connection will fill this in."
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(apps) { app ->
                    AppListRow(
                        app = app,
                        subtitle = "${app.author ?: ""} • ${formatSize(app.sizeBytes)}",
                        onClick = { nav.navigate("details/${app.packageName}") }
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------- S08 search

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(viewModel: StoreViewModel, nav: NavController) {
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val loading by viewModel.searchLoading.collectAsState()
    val recent by viewModel.recentSearches.collectAsState()
    var sortMode by remember { mutableStateOf("Relevance") }
    val sorted = remember(results, sortMode) {
        when (sortMode) {
            "Rating" -> results.sortedByDescending { it.rating ?: 0f }
            "Size" -> results.sortedBy { it.sizeBytes ?: Long.MAX_VALUE }
            else -> results
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Search", onBack = { nav.popBackStack() })
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.searchQuery.value = it },
            label = { Text("Search apps") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.search(query) }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = StoreTokens.Accent,
                unfocusedBorderColor = StoreTokens.BorderInput,
                focusedLabelColor = StoreTokens.Accent,
                unfocusedLabelColor = StoreTokens.TextMuted,
                cursorColor = StoreTokens.Accent,
                focusedTextColor = StoreTokens.Text,
                unfocusedTextColor = StoreTokens.Text
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Relevance", "Rating", "Size").forEach { mode ->
                StoreChip(
                    label = mode,
                    selected = sortMode == mode,
                    onClick = { sortMode = mode }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            loading -> {
                LoadingRow()
                LoadingRow()
                LoadingRow()
            }
            query.isBlank() -> {
                if (recent.isNotEmpty()) {
                    SectionHeader(title = "Recent searches")
                    Column {
                        recent.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.search(row.query) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = StoreTokens.TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    row.query,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoreTokens.Text,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        GhostButton(
                            text = "Clear history",
                            onClick = { viewModel.clearSearchHistory() },
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                } else {
                    EmptyState(
                        icon = Icons.Filled.Search,
                        title = "Search Play apps",
                        body = "Try an app name, a developer, or a keyword. v1 searches the seed catalog — the live Play connection will search everything."
                    )
                }
            }
            sorted.isEmpty() -> {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = "No results for \"$query\"",
                    body = "Nothing in the seed catalog matches. Check the spelling, or try a shorter word."
                )
            }
            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(sorted) { app ->
                        AppListRow(
                            app = app,
                            subtitle = "${app.author ?: ""} • ${formatSize(app.sizeBytes)}",
                            onClick = { nav.navigate("details/${app.packageName}") }
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------- S09 app details

@Composable
fun AppDetailsScreen(viewModel: StoreViewModel, nav: NavController, pkg: String) {
    val details by viewModel.details.collectAsState()
    val loading by viewModel.detailsLoading.collectAsState()
    val blocked by viewModel.downloadBlockedMessage.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(pkg) { viewModel.loadDetails(pkg) }
    fun openApp() {
        context.packageManager.getLaunchIntentForPackage(pkg)?.let {
            context.startActivity(it)
        }
    }
    fun uninstallApp() {
        context.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
        )
    }
    var showManualDownload by remember { mutableStateOf(false) }
    var showUninstallConfirm by remember { mutableStateOf(false) }

    val blockedMsg = blocked
    if (blockedMsg != null) {
        AlertDialog(
            onDismissRequest = { viewModel.downloadBlockedMessage.value = null },
            title = { Text("Can't download yet", color = StoreTokens.Text) },
            text = { Text(blockedMsg, color = StoreTokens.TextMuted) },
            confirmButton = {
                TextButton(onClick = { viewModel.downloadBlockedMessage.value = null }) {
                    Text("Got it", color = StoreTokens.Accent)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(
            title = details?.app?.title ?: "",
            onBack = { nav.popBackStack() },
            actions = {
                if (details != null) {
                    IconButton(onClick = { viewModel.toggleWishlist(pkg) }) {
                        Icon(
                            imageVector = if (details!!.isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Save to wishlist",
                            tint = if (details!!.isWishlisted) StoreTokens.Accent else StoreTokens.Text
                        )
                    }
                    IconButton(onClick = { /* share: opens the system sheet later */ }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share this app")
                    }
                }
            }
        )
        when {
            loading -> {
                LoadingRow()
                LoadingRow()
                LoadingRow()
            }
            details == null -> {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = "App not found",
                    body = "This app isn't in the seed catalog. The live Play connection will list it."
                )
            }
            else -> {
                val d = details!!
                val app = d.app
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIcon(
                                iconUrl = app.iconUrl,
                                contentDescription = app.title,
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    app.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = StoreTokens.Text
                                )
                                Text(
                                    app.author ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoreTokens.Accent
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RatingStars(rating = app.rating)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "${formatCount(app.ratingsCount)} ratings",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StoreTokens.TextMuted
                                    )
                                }
                            }
                        }
                        // Install / Update / Open / Uninstall.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val installed = d.installed
                            val latest = d.versions.firstOrNull()
                            val updateAvailable = installed != null && latest != null &&
                                latest.versionCode > installed.versionCode
                            when {
                                installed == null -> {
                                    PrimaryButton(
                                        text = "Install",
                                        onClick = { viewModel.installApp(pkg) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                updateAvailable -> {
                                    PrimaryButton(
                                        text = "Update",
                                        onClick = { viewModel.installApp(pkg) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SecondaryButton(
                                        text = "Open",
                                        onClick = { openApp() },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                else -> {
                                    SecondaryButton(
                                        text = "Open",
                                        onClick = { openApp() },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SecondaryButton(
                                        text = "Uninstall",
                                        onClick = { showUninstallConfirm = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        if (showUninstallConfirm) {
                            AlertDialog(
                                onDismissRequest = { showUninstallConfirm = false },
                                title = { Text("Uninstall ${app.title}?", color = StoreTokens.Text) },
                                text = { Text("This removes the app from your phone.", color = StoreTokens.TextMuted) },
                                confirmButton = {
                                    TextButton(onClick = {
                                        showUninstallConfirm = false
                                        uninstallApp()
                                    }) {
                                        Text("Uninstall", color = StoreTokens.Danger)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showUninstallConfirm = false }) {
                                        Text("Keep it", color = StoreTokens.Accent)
                                    }
                                }
                            )
                        }
                        // Facts row.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            DetailFact("Size", formatSize(app.sizeBytes))
                            DetailFact("Version", d.versions.firstOrNull()?.versionName ?: "—")
                            DetailFact("Rated", app.contentRating ?: "—")
                            DetailFact("Ads", if (app.containsAds) "Yes" else "No")
                        }
                        // Description.
                        SectionHeader(title = "About this app")
                        Text(
                            text = app.description.ifBlank { app.summary },
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.Text,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        // What's new.
                        if (!app.changelog.isNullOrBlank()) {
                            SectionHeader(title = "What's new")
                            Text(
                                text = app.changelog,
                                style = MaterialTheme.typography.bodySmall,
                                color = StoreTokens.Text,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                        // Screenshots (placeholder — no URLs until the Play client).
                        SectionHeader(title = "Screenshots")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(3) { index ->
                                Column(
                                    modifier = Modifier
                                        .size(width = 160.dp, height = 240.dp)
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        "Screenshot ${index + 1}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StoreTokens.TextMuted
                                    )
                                    Text(
                                        "Arrives with the Play connection.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StoreTokens.TextMuted
                                    )
                                }
                            }
                        }
                        // Permissions (grouped).
                        SectionHeader(title = "Permissions")
                        val perms = d.versions.firstOrNull()?.let { jsonStrings(it.permissionsJson) }.orEmpty()
                        if (perms.isEmpty()) {
                            Text(
                                "No permissions requested.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StoreTokens.TextMuted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        } else {
                            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                perms.forEach { perm ->
                                    Text(
                                        "• ${perm.substringAfterLast('.')}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StoreTokens.Text,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        // Trackers (Exodus data is third-party — not available in v1).
                        SectionHeader(title = "Trackers in this app")
                        Text(
                            "Tracker data isn't available yet — it comes from a third-party list SaifStore doesn't have.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTokens.TextMuted,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        // Reviews.
                        SectionHeader(title = "Rating and reviews")
                        if (d.reviews.isEmpty()) {
                            Text(
                                "No reviews yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StoreTokens.TextMuted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        } else {
                            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                d.reviews.forEach { review ->
                                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                review.author,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = StoreTokens.Text,
                                                modifier = Modifier.weight(1f)
                                            )
                                            RatingStars(rating = review.rating.toFloat())
                                        }
                                        Text(
                                            review.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StoreTokens.Text
                                        )
                                        if (!review.developerReply.isNullOrBlank()) {
                                            Text(
                                                "Developer reply: ${review.developerReply}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StoreTokens.TextMuted,
                                                modifier = Modifier.padding(top = 4.dp, start = 8.dp)
                                            )
                                        }
                                        Text(
                                            formatDate(review.reviewedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StoreTokens.TextMuted
                                        )
                                    }
                                }
                            }
                        }
                        // Manual download.
                        SectionHeader(title = "Manual download")
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Download an older version by version code.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StoreTokens.TextMuted,
                                modifier = Modifier.weight(1f)
                            )
                            GhostButton(text = "Download", onClick = { showManualDownload = true })
                        }
                        if (showManualDownload) {
                            ManualDownloadDialog(
                                onDismiss = { showManualDownload = false },
                                onDownload = { versionCode ->
                                    showManualDownload = false
                                    viewModel.installApp(pkg, downloadOnly = true)
                                }
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailFact(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = StoreTokens.Text
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = StoreTokens.TextMuted
        )
    }
}

@Composable
private fun ManualDownloadDialog(onDismiss: () -> Unit, onDownload: (Int) -> Unit) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual download", color = StoreTokens.Text) },
        text = {
            Column {
                Text(
                    "Enter the version code of the version you want. The APK is saved, not installed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoreTokens.TextMuted
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.filter { c -> c.isDigit() } },
                    label = { Text("Version code") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it, color = StoreTokens.Danger) } },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StoreTokens.Accent,
                        unfocusedBorderColor = StoreTokens.BorderInput,
                        focusedLabelColor = StoreTokens.Accent,
                        focusedTextColor = StoreTokens.Text,
                        unfocusedTextColor = StoreTokens.Text
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = code.toIntOrNull()
                if (parsed == null) {
                    error = "Enter a version code, like 48002."
                } else {
                    onDownload(parsed)
                }
            }) {
                Text("Download", color = StoreTokens.Accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = StoreTokens.TextMuted)
            }
        }
    )
}

// ---------------------------------------------------------- S10 updates

@Composable
fun UpdatesScreen(viewModel: StoreViewModel, nav: NavController) {
    val updates by viewModel.updates.collectAsState()
    val checking by viewModel.checkingUpdates.collectAsState()
    val installed by viewModel.installedApps.collectAsState()
    var showUpdateAll by remember { mutableStateOf(false) }
    val available = updates.filter { !it.heldBack }

    if (showUpdateAll) {
        AlertDialog(
            onDismissRequest = { showUpdateAll = false },
            title = { Text("Update ${available.size} apps?", color = StoreTokens.Text) },
            text = { Text("Each one will ask you to confirm on this phone.", color = StoreTokens.TextMuted) },
            confirmButton = {
                TextButton(onClick = { showUpdateAll = false; viewModel.updateAll() }) {
                    Text("Update all", color = StoreTokens.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateAll = false }) {
                    Text("Cancel", color = StoreTokens.TextMuted)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Updates",
                style = MaterialTheme.typography.titleLarge,
                color = StoreTokens.Text,
                modifier = Modifier.weight(1f)
            )
            if (checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = StoreTokens.Accent,
                    strokeWidth = 2.dp
                )
            } else {
                IconButton(onClick = { viewModel.checkUpdates() }) {
                    Icon(Icons.Filled.Update, contentDescription = "Check for updates", tint = StoreTokens.Accent)
                }
            }
        }
        if (available.isNotEmpty()) {
            PrimaryButton(
                text = "Update all (${available.size})",
                onClick = { showUpdateAll = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        if (updates.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Check,
                title = "You're all up to date",
                body = "No updates right now. SaifStore checks again in 6 hours.",
                actionText = "Check now",
                onAction = { viewModel.checkUpdates() }
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(updates) { update ->
                    val installedApp = installed.firstOrNull { it.packageName == update.packageName }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { nav.navigate("details/${update.packageName}") }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    update.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = StoreTokens.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${installedApp?.versionName ?: "?"} → ${update.availableVersionName} • ${formatDate(update.addedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StoreTokens.TextMuted
                                )
                                if (update.heldBack) {
                                    Text(
                                        "Update held back — this version asks for new permissions.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StoreTokens.Warning
                                    )
                                }
                            }
                            if (!update.heldBack) {
                                GhostButton(text = "Update", onClick = { viewModel.installApp(update.packageName) })
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------- S11 downloads

@Composable
fun DownloadsScreen(viewModel: StoreViewModel, nav: NavController) {
    val downloads by viewModel.downloads.collectAsState()
    val context = LocalContext.current
    val freeSpace = remember {
        android.os.StatFs(context.cacheDir.path).availableBytes
    }
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "Downloads", onBack = { nav.popBackStack() })
        Text(
            "Free space: ${formatSize(freeSpace)}",
            style = MaterialTheme.typography.labelSmall,
            color = StoreTokens.TextMuted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        if (downloads.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Download,
                title = "No downloads yet",
                body = "Nothing downloading. Find an app and tap Install — it will show up here."
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(downloads) { download ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.GetApp,
                                contentDescription = null,
                                tint = StoreTokens.TextMuted,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    download.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = StoreTokens.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    when (download.state) {
                                        "queued" -> "Waiting"
                                        "downloading" -> "${(download.progressBytes * 100 / (download.totalBytes.coerceAtLeast(1)))}% • ${formatSize(download.progressBytes)} of ${formatSize(download.totalBytes)}"
                                        "paused" -> "Paused"
                                        "failed" -> download.error ?: "Failed — tap to retry"
                                        "completed" -> "Downloaded"
                                        "installing" -> "Installing…"
                                        else -> download.state
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (download.state == "failed") StoreTokens.Danger else StoreTokens.TextMuted
                                )
                            }
                            when (download.state) {
                                "downloading", "queued" -> IconButton(onClick = { viewModel.cancelDownload(download.id) }) {
                                    Icon(Icons.Filled.Pause, contentDescription = "Cancel download", tint = StoreTokens.Text)
                                }
                                "failed" -> IconButton(onClick = { viewModel.deleteDownload(download.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = StoreTokens.TextMuted)
                                }
                                "completed" -> Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Downloaded",
                                    tint = StoreTokens.Success
                                )
                            }
                        }
                        if (download.state == "downloading" || download.state == "installing") {
                            Spacer(Modifier.height(8.dp))
                            DownloadProgress(
                                progress = if (download.totalBytes > 0) {
                                    download.progressBytes.toFloat() / download.totalBytes
                                } else {
                                    0f
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------- S12 library

@Composable
fun LibraryScreen(viewModel: StoreViewModel, nav: NavController) {
    val installed by viewModel.installedApps.collectAsState()
    val wishlist by viewModel.wishlist.collectAsState()
    val context = LocalContext.current
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    Column(modifier = Modifier.fillMaxSize()) {
        StoreTopBar(title = "My apps & games", onBack = { nav.popBackStack() })
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                SectionHeader(title = "Installed (${installed.size})")
            }
            items(installed) { app ->
                val label = remember(app.packageName) {
                    try {
                        val info = context.packageManager.getApplicationInfo(app.packageName, 0)
                        context.packageManager.getApplicationLabel(info).toString()
                    } catch (_: Exception) {
                        app.packageName
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (selected.isNotEmpty()) {
                                selected = if (app.packageName in selected) {
                                    selected - app.packageName
                                } else {
                                    selected + app.packageName
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selected.isNotEmpty()) {
                        Icon(
                            if (app.packageName in selected) Icons.Filled.Check else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = StoreTokens.Accent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = StoreTokens.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${app.packageName} • v${app.versionName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StoreTokens.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { viewModel.setFavourite(app.packageName, !app.favourite) }) {
                        Icon(
                            if (app.favourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (app.favourite) StoreTokens.Accent else StoreTokens.TextMuted
                        )
                    }
                }
            }
            item {
                if (selected.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryButton(
                            text = "Clear selection",
                            onClick = { selected = emptySet() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                SectionHeader(title = "Wishlist (${wishlist.size})")
                if (wishlist.isEmpty()) {
                    Text(
                        "Your wishlist is empty. Tap the heart on any app to save it here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StoreTokens.TextMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else {
                    Column {
                        wishlist.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { nav.navigate("details/${item.packageName}") }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = StoreTokens.Accent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    item.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoreTokens.Text,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { viewModel.toggleWishlist(item.packageName) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove from wishlist", tint = StoreTokens.TextMuted)
                                }
                            }
                        }
                    }
                }
                SectionHeader(title = "Apps on sale")
                Text(
                    "No apps on sale right now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoreTokens.TextMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
