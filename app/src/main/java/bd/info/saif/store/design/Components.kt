package bd.info.saif.store.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import bd.info.saif.store.R
import bd.info.saif.store.data.CatalogAppEntity
import coil.compose.AsyncImage

/**
 * Shared primitives — one implementation for every screen, from
 * replica/design/components.md. Tokens only (StoreTokens), no raw
 * hex or pixel values. All copy is fresh, in the brand voice
 * (direct, calm, honest).
 */

// ------------------------------------------------------------------- top bar

/** The one top bar, used on every screen: back (if any), title, actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = StoreTokens.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onSearch != null) {
            IconButton(onClick = onSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search apps")
            }
        }
        actions()
    }
}

// ------------------------------------------------------------------- buttons

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = StoreTokens.Accent,
            contentColor = StoreTokens.OnAccent,
            disabledContainerColor = StoreTokens.SurfaceVariant,
            disabledContentColor = StoreTokens.TextMuted
        ),
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = StoreTokens.Text),
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun GhostButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = StoreTokens.Accent,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(text, color = color, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

// -------------------------------------------------------------- section head

/** Section header: 4dp accent bar + title + optional chevron action. */
@Composable
fun SectionHeader(
    title: String,
    onSeeAll: (() -> Unit)? = null,
    seeAllLabel: String = "See all"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 20.dp)
                .background(StoreTokens.Accent)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = StoreTokens.Text,
            modifier = Modifier.weight(1f)
        )
        if (onSeeAll != null) {
            GhostButton(text = seeAllLabel, onClick = onSeeAll)
        }
    }
}

// --------------------------------------------------------------- empty state

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = StoreTokens.TextMuted,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = StoreTokens.Text
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = StoreTokens.TextMuted
        )
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            SecondaryButton(text = actionText, onClick = onAction)
        }
    }
}

// ---------------------------------------------------------------- app visuals

/** App icon: Coil over iconUrl, placeholder glyph when there is none. */
@Composable
fun AppIcon(
    iconUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = iconUrl,
        contentDescription = contentDescription,
        placeholder = painterResource(R.drawable.ic_app_placeholder),
        error = painterResource(R.drawable.ic_app_placeholder),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(StoreTokens.SurfaceVariant)
    )
}

/** Rating stars (16dp) + number, per components.md. */
@Composable
fun RatingStars(rating: Float?, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        val full = (rating ?: 0f).toInt().coerceIn(0, 5)
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= full) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = null,
                tint = if (i <= full) StoreTokens.Accent else StoreTokens.Border,
                modifier = Modifier.size(16.dp)
            )
        }
        if (rating != null) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = String.format("%.1f", rating),
                style = MaterialTheme.typography.labelSmall,
                color = StoreTokens.Text
            )
        }
    }
}

/** Large home app card: icon + title (2 lines) + size meta. */
@Composable
fun AppCard(
    app: CatalogAppEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(120.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "${app.title}, tap for details" }
            .padding(4.dp)
    ) {
        AppIcon(
            iconUrl = app.iconUrl,
            contentDescription = app.title,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = app.title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = StoreTokens.Text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = formatSize(app.sizeBytes),
            style = MaterialTheme.typography.labelSmall,
            color = StoreTokens.TextMuted
        )
    }
}

/** 72dp app list row: icon, title, subtitle, trailing action. */
@Composable
fun AppListRow(
    app: CatalogAppEntity,
    subtitle: String,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(if (selected) StoreTokens.SurfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = StoreTokens.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** 4dp linear progress, pill radius (downloads). */
@Composable
fun DownloadProgress(
    progress: Float,
    modifier: Modifier = Modifier
) {
    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp),
        color = StoreTokens.Accent,
        trackColor = StoreTokens.SurfaceVariant
    )
}

/** Small pill chip (category / filter). */
@Composable
fun StoreChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(if (selected) StoreTokens.Accent else StoreTokens.SurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (selected) StoreTokens.OnAccent else StoreTokens.Text
        )
    }
}

/** Loading skeleton row (skeleton, not spinner, per the original). */
@Composable
fun LoadingRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(StoreTokens.SurfaceVariant)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(14.dp)
                    .background(StoreTokens.SurfaceVariant)
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(12.dp)
                    .background(StoreTokens.SurfaceVariant)
            )
        }
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            color = StoreTokens.Accent,
            strokeWidth = 2.dp
        )
    }
}

// ------------------------------------------------------------------- helpers

fun formatSize(bytes: Long?): String {
    if (bytes == null) return ""
    return when {
        bytes >= 1024 * 1024 -> String.format("%.0f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> String.format("%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}

fun formatCount(count: Int?): String {
    if (count == null) return ""
    return when {
        count >= 1_000_000 -> String.format("%.0fM", count / 1_000_000.0)
        count >= 1_000 -> String.format("%.0fK", count / 1_000.0)
        else -> count.toString()
    }
}

fun formatDate(epochMs: Long?): String {
    if (epochMs == null) return ""
    val date = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.US)
        .format(java.util.Date(epochMs))
    return date
}
