package cat.paisoscatalans.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Una pestanya de la barra flotant. */
data class ElementBarra(
    val etiqueta: String,
    val actiu: ImageVector,
    val inactiu: ImageVector,
    val avis: Boolean = false,
)

/**
 * Barra de navegació flotant (M3 Expressive): una càpsula separada de les vores. La pestanya
 * triada s'eixampla amb rebot per mostrar-ne el nom, i la icona fa un bot quan la toques.
 */
@Composable
fun BarraFlotant(
    elements: List<ElementBarra>,
    triat: Int,
    onTria: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = cs.surfaceContainerHigh,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
        ) {
            Row(
                Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                elements.forEachIndexed { i, e ->
                    Pestanya(e, seleccionada = i == triat) { onTria(i) }
                }
            }
        }
    }
}

@Composable
private fun Pestanya(e: ElementBarra, seleccionada: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val fons by animateColorAsState(
        if (seleccionada) cs.secondaryContainer else cs.secondaryContainer.copy(alpha = 0f),
        Molla.suau(), label = "fons",
    )
    val color by animateColorAsState(
        if (seleccionada) cs.onSecondaryContainer else cs.onSurfaceVariant,
        Molla.suau(), label = "color",
    )
    // Bot de la icona en triar la pestanya
    val bot = remember { Animatable(1f) }
    LaunchedEffect(seleccionada) {
        if (seleccionada) {
            bot.snapTo(0.7f)
            bot.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMedium))
        }
    }

    Row(
        Modifier
            .rebot(0.88f)
            .clip(CircleShape)
            .background(fons)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            )
            .semantics { role = Role.Tab; this.selected = seleccionada }
            .height(52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Icon(
                if (seleccionada) e.actiu else e.inactiu,
                contentDescription = e.etiqueta,
                tint = color,
                modifier = Modifier.graphicsLayer { scaleX = bot.value; scaleY = bot.value },
            )
            if (e.avis) Badge(Modifier.align(Alignment.TopEnd))
        }
        AnimatedVisibility(
            visible = seleccionada,
            enter = expandHorizontally(Molla.rebot()) + fadeIn(),
            exit = shrinkHorizontally(Molla.suau()) + fadeOut(),
        ) {
            Text(
                e.etiqueta,
                color = color,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}
