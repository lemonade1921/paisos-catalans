package cat.paisoscatalans.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Molles de l'app: totes les animacions «amb rebot» surten d'aquí perquè vagin a joc. */
object Molla {
    /** Rebot clar: per a botons, pestanyes i elements que apareixen. */
    fun <T> rebot(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)

    /** Rebot suau: per a mides, posicions i llistes. */
    fun <T> suau(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)

    /** Ràpida i sense rebot: per a l'enfonsament en prémer. */
    fun <T> premer(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = Spring.StiffnessHigh)

    /** Lenta amb una mica de rebot: per a barres de progrés i comptadors. */
    fun <T> lenta(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessVeryLow)

    val posicio: FiniteAnimationSpec<IntOffset> = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)
}

/**
 * L'element s'enfonsa una mica en prémer-lo i torna a la seva mida amb rebot en deixar-lo anar.
 * No consumeix els tocs, així que es pot posar al costat de qualsevol `clickable`.
 */
fun Modifier.rebot(escala: Float = 0.94f): Modifier = composed {
    val mida = remember { Animatable(1f) }
    val ambit = rememberCoroutineScope()
    this
        .graphicsLayer { scaleX = mida.value; scaleY = mida.value }
        .pointerInput(escala) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                val baixa = ambit.launch { mida.animateTo(escala, Molla.premer()) }
                waitForUpOrCancellation(PointerEventPass.Final)
                ambit.launch {
                    baixa.join()
                    mida.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
                }
            }
        }
}

/**
 * Entrada amb rebot: l'element creix, puja i s'esvaeix cap a dins la primera vegada que surt.
 * `ordre` escalona l'entrada d'elements consecutius.
 */
fun Modifier.apareix(ordre: Int = 0): Modifier = composed {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(ordre.coerceIn(0, 10) * 40L)
        p.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
    }
    graphicsLayer {
        val v = p.value
        alpha = v.coerceIn(0f, 1f)
        val e = 0.86f + 0.14f * v
        scaleX = e; scaleY = e
        translationY = (1f - v) * 28.dp_px(density)
    }
}

private fun Int.dp_px(densitat: Float): Float = this * densitat

/** Un nombre que compta fins al valor nou amb una molla. */
@Composable
fun comptador(n: Int): Int {
    val a = remember { Animatable(0f) }
    LaunchedEffect(n) { a.animateTo(n.toFloat(), spring(dampingRatio = 1f, stiffness = Spring.StiffnessVeryLow)) }
    return a.value.roundToInt().coerceAtLeast(0)
}

/** Una fracció (0–1) que hi arriba amb un petit rebot, començant des de zero. */
@Composable
fun fraccioAnimada(f: Float): Float {
    val a = remember { Animatable(0f) }
    LaunchedEffect(f) { a.animateTo(f, Molla.lenta()) }
    return a.value.coerceIn(0f, 1f)
}
