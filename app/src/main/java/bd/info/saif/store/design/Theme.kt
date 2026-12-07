package bd.info.saif.store.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * StoreTokens — Compose mapping of replica/design/tokens.json
 * (light) + tokens-dark.json (dark). Tokens only: components use
 * these roles, never raw hex.
 *
 * Brand: SaifStore indigo — light accent #4F46E5 / dark #818CF8,
 * logo gradient #4F46E5 → #0A2EB5 (SaifNote deep blue). The original's
 * green accent was measured during design and replaced, not shipped.
 * Contrast: 0 AA failures on both themes (see
 * replica/design/contrast-report.txt). Font: Android system sans
 * (Roboto). Icons: Material Symbols (Apache 2.0).
 *
 * Default theme is DARK (SaifNote convention) — one shared setting
 * (Dark / Light / Device-follow) for the whole app, held by ThemeState.
 */
object StoreTokens {
    var Bg = Color(0xFF141218)
    var Surface = Color(0xFF1D1B20)
    var SurfaceVariant = Color(0xFF211F26)
    var Border = Color(0xFF49454F)
    var BorderInput = Color(0xFF938F99)
    var Text = Color(0xFFE6E0E9)
    var TextMuted = Color(0xFFCAC4D0)
    var Accent = Color(0xFF818CF8)
    var OnAccent = Color(0xFF14171C)
    var Danger = Color(0xFFF2B8B5)
    var Success = Color(0xFF7DD8A6)
    var Warning = Color(0xFFF5C542)

    /** Logo/mark gradient (brand use only, not a token): indigo → deep blue. */
    val BrandGradientStart = Color(0xFF4F46E5)
    val BrandGradientEnd = Color(0xFF0A2EB5)

    /** Switch the whole palette. Called by MainActivity on theme change. */
    fun applyTheme(dark: Boolean) {
        if (dark) {
            Bg = Color(0xFF141218)
            Surface = Color(0xFF1D1B20)
            SurfaceVariant = Color(0xFF211F26)
            Border = Color(0xFF49454F)
            BorderInput = Color(0xFF938F99)
            Text = Color(0xFFE6E0E9)
            TextMuted = Color(0xFFCAC4D0)
            Accent = Color(0xFF818CF8)
            OnAccent = Color(0xFF14171C)
            Danger = Color(0xFFF2B8B5)
            Success = Color(0xFF7DD8A6)
            Warning = Color(0xFFF5C542)
        } else {
            Bg = Color(0xFFFFFBFF)
            Surface = Color(0xFFF1EFEE)
            SurfaceVariant = Color(0xFFDFDADC)
            Border = Color(0xFFCAC4D0)
            BorderInput = Color(0xFF79747E)
            Text = Color(0xFF1C1B1F)
            TextMuted = Color(0xFF49454F)
            Accent = Color(0xFF4F46E5)
            OnAccent = Color(0xFFFFFFFF)
            Danger = Color(0xFFC62F2F)
            Success = Color(0xFF1F7A4D)
            Warning = Color(0xFF8A5A00)
        }
    }
}

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF14171C),
    background = Color(0xFF141218),
    surface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFF211F26),
    onBackground = Color(0xFFE6E0E9),
    onSurface = Color(0xFFE6E0E9),
    onSurfaceVariant = Color(0xFFCAC4D0),
    error = Color(0xFFF2B8B5),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFBFF),
    surface = Color(0xFFF1EFEE),
    surfaceVariant = Color(0xFFDFDADC),
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    onSurfaceVariant = Color(0xFF49454F),
    error = Color(0xFFC62F2F),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0)
)

/** Type scale from tokens.json (xs 12 → display 36). */
private val StoreTypography = Typography(
    labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    bodySmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
    displaySmall = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold, lineHeight = 44.sp)
)

/** Radius from tokens.json (sm 4 / md 8 / lg 12 / xl 16 / dialog 28 / pill). */
private val StoreShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SaifStoreTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = StoreTypography,
        shapes = StoreShapes,
        content = content
    )
}
