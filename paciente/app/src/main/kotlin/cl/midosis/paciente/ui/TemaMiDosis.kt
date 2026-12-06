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
 * Los colores de la aplicación, con contraste WCAG 2.1 AAA (RNF-19, criterio 1.4.6): todo texto
 * llega al menos a 7:1 contra su fondo. Los de Material por omisión se quedan en 6,4:1 (primario
 * con blanco) y 6,4:1 (error sobre la superficie), suficientes para AA pero no para AAA.
 *
 * Solo se cambian los colores que llevan texto; el resto queda como en Material, que ya pasa
 * 7:1 (texto sobre la superficie, 9,1:1 el secundario y 7,2:1 sobre las tarjetas).
 */
private val COLORES = lightColorScheme(
    // El petróleo de la marca en su tono para texto (docs/marca/README.md). Con blanco encima:
    // 9,0:1. Sobre el contenedor secundario, un verde muy claro de la marca: 7,6:1.
    primary = Color(0xFF0B4F5E),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFDDEFE4),
    onSecondaryContainer = Color(0xFF0F3D22),
    // Sobre la superficie: 8,9:1; sobre su contenedor: 7,2:1.
    error = Color(0xFF8C1D18),
    onError = Color.White,
    onErrorContainer = Color(0xFF410E0B),
)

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
