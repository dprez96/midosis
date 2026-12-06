package cl.midosis.paciente.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/**
 * Los colores de la aplicación, con la paleta de la marca (docs/marca/README.md) y contraste
 * WCAG 2.1 AAA (RNF-19, criterio 1.4.6): todo texto llega al menos a 7:1 contra su fondo.
 *
 * - Petróleo: lo principal, botones y nombres de medicamento. Con blanco encima, 9,0:1.
 * - Verde: lo secundario y la decoración. Para texto se usa su tono oscuro (7,6:1 sobre blanco);
 *   el verde de la marca (#2E9E5B) solo en franjas e íconos, nunca para texto.
 * - Fondo apenas teñido de petróleo, para que las tarjetas blancas se distingan.
 */
private val COLORES = lightColorScheme(
    primary = Color(0xFF0B4F5E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EBEF),
    onPrimaryContainer = Color(0xFF062F38),
    secondary = Color(0xFF1B5E38),
    onSecondary = Color.White,
    // Sobre el contenedor secundario, el verde muy oscuro: 10:1.
    secondaryContainer = Color(0xFFDDEFE4),
    onSecondaryContainer = Color(0xFF0F3D22),
    tertiary = Color(0xFF2E9E5B),
    background = Color(0xFFF4F8F8),
    onBackground = Color(0xFF161D1E),
    surface = Color(0xFFF4F8F8),
    onSurface = Color(0xFF161D1E),
    surfaceVariant = Color(0xFFDEE7E8),
    // Texto secundario: 7,2:1 sobre la variante más oscura de la superficie.
    onSurfaceVariant = Color(0xFF3F4A4C),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F5F5),
    surfaceContainer = Color(0xFFEAF1F2),
    surfaceContainerHigh = Color(0xFFE4ECED),
    surfaceContainerHighest = Color(0xFFDEE7E8),
    outline = Color(0xFF6F797B),
    outlineVariant = Color(0xFFBFC8CA),
    // Sobre la superficie: 8,9:1; sobre su contenedor: 7,2:1.
    error = Color(0xFF8C1D18),
    onError = Color.White,
    onErrorContainer = Color(0xFF410E0B),
)

/** El verde de la marca, para franjas e íconos: nunca para texto (3,3:1 con blanco). */
internal val VERDE_DE_MARCA = Color(0xFF2E9E5B)

/** Si la pantalla se dibuja en modo simple (HU-23): menos opciones y una cosa a la vez. */
internal val LocalModoSimple = staticCompositionLocalOf { false }

/**
 * Cuánto crece la letra en el modo simple. Se multiplica en sp, así que se suma al tamaño de
 * letra que el paciente eligió en el teléfono, no lo reemplaza.
 */
private const val AMPLIACION = 1.3f

private fun TextStyle.ampliado() = copy(fontSize = fontSize * AMPLIACION, lineHeight = lineHeight * AMPLIACION)

private fun Typography.ampliada() = Typography(
    displayLarge = displayLarge.ampliado(),
    displayMedium = displayMedium.ampliado(),
    displaySmall = displaySmall.ampliado(),
    headlineLarge = headlineLarge.ampliado(),
    headlineMedium = headlineMedium.ampliado(),
    headlineSmall = headlineSmall.ampliado(),
    titleLarge = titleLarge.ampliado(),
    titleMedium = titleMedium.ampliado(),
    titleSmall = titleSmall.ampliado(),
    bodyLarge = bodyLarge.ampliado(),
    bodyMedium = bodyMedium.ampliado(),
    bodySmall = bodySmall.ampliado(),
    labelLarge = labelLarge.ampliado(),
    labelMedium = labelMedium.ampliado(),
    labelSmall = labelSmall.ampliado(),
)

@Composable
fun TemaMiDosis(simple: Boolean = false, contenido: @Composable () -> Unit) {
    val tipografia = if (simple) Typography().ampliada() else Typography()
    CompositionLocalProvider(LocalModoSimple provides simple) {
        MaterialTheme(colorScheme = COLORES, typography = tipografia, content = contenido)
    }
}
