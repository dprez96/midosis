package cl.midosis.paciente.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.midosis.paciente.R

/**
 * Las piezas del diseño de la aplicación, con la paleta de la marca: el encabezado con el logo,
 * el nombre de un medicamento y las tarjetas. Están aquí para que todas las pantallas se vean
 * iguales.
 */

/**
 * «[logo] MiDosis» sobre una franja petróleo, con una línea verde debajo. La franja se extiende
 * detrás de la barra de estado del teléfono.
 */
@Composable
fun EncabezadoMiDosis() {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            // Un borde blanco fino separa el cuadrado petróleo del logo de la franja.
            Image(
                painter = painterResource(R.drawable.isotipo),
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(9.dp)),
            )
            Text(
                "MiDosis",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Box(Modifier.fillMaxWidth().height(4.dp).background(VERDE_DE_MARCA))
    }
}

/** El título de una pantalla, en petróleo y anunciado como encabezado al lector de pantalla. */
@Composable
fun TituloDePantalla(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
    )
}

/**
 * El nombre de un medicamento: una cápsula en un círculo verde claro y el nombre en negrita,
 * en petróleo. Así se reconoce de un vistazo qué es el medicamento y qué es lo demás.
 */
@Composable
fun NombreDeMedicamento(etiqueta: String, modifier: Modifier = Modifier, grande: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(if (grande) 52.dp else 44.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                .clearAndSetSemantics { },
        ) {
            Icon(
                painterResource(R.drawable.ic_capsula),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(if (grande) 30.dp else 26.dp),
            )
        }
        Text(
            etiqueta,
            style = if (grande) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Una tarjeta blanca con una franja verde a la izquierda: la de cada medicamento. Las demás
 * tarjetas no llevan franja, para que el medicamento destaque.
 */
@Composable
fun TarjetaConFranja(
    modifier: Modifier = Modifier,
    franja: Color = VERDE_DE_MARCA,
    contenido: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(franja))
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { contenido() }
        }
    }
}

/** Una etiqueta redondeada, para el estado de un medicamento («Te quedan 30 días»). */
@Composable
fun Etiqueta(texto: String, fondo: Color, color: Color) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier.background(fondo, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

/** Un dato con su rótulo arriba, en gris: «Tratamiento indicado» / «180 días». */
@Composable
fun Dato(rotulo: String, valor: String) {
    Column(Modifier.semantics(mergeDescendants = true) { }) {
        Text(rotulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Un ícono en un círculo verde claro, para acompañar un título (la próxima toma, por ejemplo). */
@Composable
fun RowScope.IconoEnCirculo(icono: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape).clearAndSetSemantics { },
    ) {
        Icon(painterResource(icono), contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(24.dp))
    }
}

/**
 * Las opciones de la pantalla principal en una tarjeta, una por fila, con una flecha a la
 * derecha. Cada fila mide al menos 56 dp de alto.
 */
@Composable
fun GrupoDeOpciones(titulo: String, opciones: List<Pair<String, () -> Unit>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Text(
            titulo,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 4.dp).semantics { heading() },
        )
        opciones.forEachIndexed { i, (texto, alTocar) ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button, onClick = alTocar)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    texto,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clearAndSetSemantics { })
            }
        }
    }
}
