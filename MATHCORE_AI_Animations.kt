package com.mathcore.ai.motion

import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* ───────────── 0. Настройки и токены ───────────── */

val MathCoreRed = Color(0xFFE5121B)

/** Единый источник правды: reduce motion + выключатель декоративных эффектов. */
@Stable
class MotionSettings(val reduceMotion: Boolean, val decorative: Boolean) {
    val effectsOn get() = !reduceMotion && decorative
}

val LocalMotion = staticCompositionLocalOf { MotionSettings(false, true) }

@Composable
fun ProvideMotion(decorativeEffects: Boolean = true, content: @Composable () -> Unit) {
    val cr = LocalContext.current.contentResolver
    // «Убрать анимации» в системе => animator_duration_scale == 0
    val reduce = remember {
        Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    CompositionLocalProvider(LocalMotion provides MotionSettings(reduce, decorativeEffects), content)
}

/** Индивидуальный характер каждого модуля. */
object Motion {
    val Cinematic = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)   // запуск, переходы
    val Tech = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)           // AI CORE, линии
    val Precise = CubicBezierEasing(0.3f, 0f, 0f, 1f)          // математика
    val Soft = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)          // Creative Studio

    fun <T> spec(ms: Int, easing: Easing, reduce: Boolean) =
        if (reduce) snap<T>() else tween<T>(ms, easing = easing)
}

/* ───────────── 1. Запуск приложения ───────────── */

@Composable
fun SplashSequence(onFinished: () -> Unit, logo: @Composable (Modifier) -> Unit) {
    val m = LocalMotion.current
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.92f) }
    val progress = remember { Animatable(0f) }
    val scan = rememberInfiniteTransition(label = "scan")
    val scanY by scan.animateFloat(0f, 1f,
        infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "y")

    LaunchedEffect(Unit) {
        if (m.reduceMotion) { logoAlpha.snapTo(1f); logoScale.snapTo(1f); progress.snapTo(1f) }
        else {
            // эффект «включения системы»: короткая вспышка, затем плавный выход
            logoAlpha.animateTo(0.35f, tween(120)); logoAlpha.animateTo(0.1f, tween(80))
            logoAlpha.animateTo(1f, tween(700, easing = Motion.Cinematic))
            logoScale.animateTo(1f, tween(900, easing = Motion.Cinematic))
            progress.animateTo(1f, tween(1400, easing = Motion.Tech))
        }
        onFinished()
    }
    Box(Modifier.fillMaxSize()) {
        logo(Modifier.align(Alignment.Center).alpha(logoAlpha.value).scale(logoScale.value))
        if (m.effectsOn) Canvas(Modifier.fillMaxSize()) {
            val y = size.height * scanY
            drawLine(MathCoreRed.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), 1.5f)
            drawLine(MathCoreRed.copy(alpha = 0.15f), Offset(0f, y - 6f), Offset(size.width, y - 6f), 6f)
        }
        Canvas(Modifier.align(Alignment.BottomCenter).padding(40.dp).fillMaxWidth().height(3.dp)) {
            drawRect(Color.White.copy(alpha = 0.12f))
            drawRect(MathCoreRed, size = size.copy(width = size.width * progress.value))
        }
    }
}

/* ───────────── 2. Переходы между экранами (NavHost) ───────────── */

object ScreenTransitions {
    private const val D = 380
    val enter: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
        fadeIn(tween(D, easing = Motion.Cinematic)) +
            scaleIn(tween(D, easing = Motion.Cinematic), initialScale = 0.96f) +
            slideInHorizontally(tween(D, easing = Motion.Cinematic)) { it / 12 }
    }
    val exit: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
        fadeOut(tween(D / 2, easing = Motion.Tech)) + scaleOut(tween(D), targetScale = 1.02f)
    }
}
// NavHost(enterTransition = ScreenTransitions.enter, exitTransition = ScreenTransitions.exit, ...)

/* ───────────── 3. Главный экран: карточки и реакция на нажатие ───────────── */

@Composable
fun StaggeredCard(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val m = LocalMotion.current
    var shown by remember { mutableStateOf(m.reduceMotion) }
    LaunchedEffect(Unit) { if (!m.reduceMotion) { kotlinx.coroutines.delay(index * 45L); shown = true } }
    AnimatedVisibility(
        visible = shown, modifier = modifier,
        enter = fadeIn(tween(420, easing = Motion.Cinematic)) +
            slideInVertically(tween(420, easing = Motion.Cinematic)) { it / 6 }
    ) { content() }
}

/** Микроанимация: кнопки, карточки, иконки. */
fun Modifier.pressScale(onTap: () -> Unit, pressed: Float = 0.96f): Modifier = composed {
    var down by remember { mutableStateOf(false) }
    val m = LocalMotion.current
    val s by animateFloatAsState(
        if (down) pressed else 1f,
        if (m.reduceMotion) snap() else spring(dampingRatio = 0.55f, stiffness = 600f), label = "press"
    )
    this.scale(s).pointerInput(Unit) {
        detectTapGestures(onPress = { down = true; tryAwaitRelease(); down = false }, onTap = { onTap() })
    }
}

/* ───────────── 4. AI CORE: индикатор обработки и этапы ───────────── */

@Composable
fun AiCoreThinking(stage: String, modifier: Modifier = Modifier) {
    val m = LocalMotion.current
    val t = rememberInfiniteTransition(label = "core")
    val pulse by t.animateFloat(0.35f, 1f,
        infiniteRepeatable(tween(1100, easing = Motion.Tech), RepeatMode.Reverse), label = "pulse")
    val sweep by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "sweep")

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(64.dp)) {
            val a = if (m.reduceMotion) 0.8f else pulse
            drawCircle(MathCoreRed.copy(alpha = 0.18f * a), radius = size.minDimension / 2)
            drawCircle(MathCoreRed.copy(alpha = a), radius = size.minDimension / 4)
            if (m.effectsOn) drawArc(MathCoreRed, sweep * 360f, 70f, false,
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
        // этапы: «Анализ → Вычисление → Проверка → Ответ»
        AnimatedContent(stage, transitionSpec = {
            (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 3 })
        }, label = "stage") { Text(it, color = Color.White.copy(alpha = 0.7f)) }
    }
}

/** Плавное появление ответа по мере поступления токенов. */
@Composable
fun StreamingText(text: String) {
    AnimatedContent(text, transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(0)) },
        label = "stream") { Text(it, color = Color.White) }
}

/* ───────────── 5. Математика: формулы, шаги, график ───────────── */

/** Пошаговое решение: каждый шаг появляется с задержкой. */
@Composable
fun SolutionSteps(steps: List<String>, stepDelayMs: Int = 450) {
    val m = LocalMotion.current
    var visibleCount by remember(steps) { mutableIntStateOf(if (m.reduceMotion) steps.size else 0) }
    LaunchedEffect(steps) {
        while (visibleCount < steps.size) { kotlinx.coroutines.delay(stepDelayMs.toLong()); visibleCount++ }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.forEachIndexed { i, s ->
            AnimatedVisibility(i < visibleCount,
                enter = fadeIn(tween(350, easing = Motion.Precise)) +
                    expandVertically(tween(350, easing = Motion.Precise))) {
                Text(s, color = Color.White)
            }
        }
    }
}

/** Анимированное построение графика функции (рисуется вдоль кривой). */
@Composable
fun AnimatedGraph(points: List<Offset>, modifier: Modifier = Modifier, durationMs: Int = 1200) {
    val m = LocalMotion.current
    val p = remember(points) { Animatable(if (m.reduceMotion) 1f else 0f) }
    LaunchedEffect(points) { if (!m.reduceMotion) p.animateTo(1f, tween(durationMs, easing = Motion.Precise)) }
    Canvas(modifier) {
        val path = Path().apply {
            points.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
        }
        val out = Path()
        PathMeasure().apply { setPath(path, false) }.let { it.getSegment(0f, it.length * p.value, out, true) }
        drawPath(out, MathCoreRed, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Плавное выделение важного (ответ, корни). */
@Composable
fun highlightColor(active: Boolean): Color {
    val c by animateColorAsState(if (active) MathCoreRed.copy(alpha = 0.25f) else Color.Transparent,
        tween(500, easing = Motion.Precise), label = "hl")
    return c
}

/* ───────────── 6. CREATIVE STUDIO ───────────── */

/** Сгенерированное изображение: проявляется из размытия. */
@Composable
fun RevealImage(loaded: Boolean, modifier: Modifier = Modifier, content: @Composable (Modifier) -> Unit) {
    val m = LocalMotion.current
    val tr = updateTransition(loaded, label = "reveal")
    val a by tr.animateFloat({ if (m.reduceMotion) snap() else tween(700, easing = Motion.Soft) }, "a") { if (it) 1f else 0f }
    val blur by tr.animateDp({ if (m.reduceMotion) snap() else tween(900, easing = Motion.Soft) }, "b") { if (it) 0.dp else 24.dp }
    val s by tr.animateFloat({ tween(900, easing = Motion.Soft) }, "s") { if (it) 1f else 1.04f }
    content(modifier.alpha(a).scale(if (m.reduceMotion) 1f else s).blur(blur))
}

/** Индикатор генерации видео: бегущие сегменты. */
@Composable
fun VideoGenIndicator(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "vid")
    val ph by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "ph")
    Canvas(modifier.fillMaxWidth().height(4.dp)) {
        val seg = size.width / 6
        repeat(6) { i ->
            val a = ((ph * 6 - i) % 6).let { if (it < 0) it + 6 else it }.let { 1f - (it / 6f) }
            drawRect(MathCoreRed.copy(alpha = 0.15f + 0.85f * a), Offset(i * seg + 2, 0f),
                size.copy(width = seg - 4))
        }
    }
}

/* ───────────── 7. Микроанимации: переключатель, иконка ───────────── */

@Composable
fun MathCoreSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val tr = updateTransition(checked, label = "sw")
    val x by tr.animateDp({ spring(0.7f, 500f) }, "x") { if (it) 22.dp else 2.dp }
    val bg by tr.animateColor({ tween(250) }, "bg") { if (it) MathCoreRed else Color(0xFF2A2A2A) }
    Box(Modifier.size(48.dp, 28.dp).background(bg, androidx.compose.foundation.shape.CircleShape)
        .pressScale({ onChange(!checked) }, 0.94f)) {
        Box(Modifier.offset(x, 2.dp).size(24.dp).background(Color.White, androidx.compose.foundation.shape.CircleShape))
    }
}

private fun Modifier.background(c: Color, s: androidx.compose.ui.graphics.Shape) =
    this.then(Modifier.drawBehind { drawOutline(s.createOutline(size, layoutDirection, this), c) })

/* ───────────── 8. Нижняя навигация: красный индикатор ───────────── */

@Composable
fun NavIndicator(selected: Int, count: Int, modifier: Modifier = Modifier) {
    val m = LocalMotion.current
    BoxWithConstraints(modifier.fillMaxWidth().height(3.dp)) {
        val w: Dp = maxWidth / count
        val x by animateDpAsState(w * selected,
            if (m.reduceMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 380f), label = "nav")
        Box(Modifier.offset(x + w / 4).width(w / 2).fillMaxHeight().drawBehind { drawRect(MathCoreRed) })
    }
}
// Вкладки: rememberSaveableStateHolder + AnimatedContent — без перезагрузки всего UI.
