package com.chronix.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.min
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Imagen del icono de la app elegido en los ajustes. */
@OptIn(ExperimentalEncodingApi::class, ExperimentalResourceApi::class)
@Composable
fun rememberIconBitmap(iconId: String): ImageBitmap = remember(iconId) {
    val icon = AppIconCatalog.icons.firstOrNull { it.id == iconId } ?: AppIconCatalog.icons.first()
    Base64.decode(icon.thumbB64).decodeToImageBitmap()
}

fun appNameLabel(nameId: String): String =
    (AppIconCatalog.names.firstOrNull { it.id == nameId } ?: AppIconCatalog.names.first()).label

/**
 * Icono del reloj (y su nombre) dentro de la caja `zone`: centrado y lo más grande que quepa. Con forma, el icono va
 * sobre un plato blanco y reducido, como lo pinta el lanzador.
 */
fun DrawScope.drawHomeIcon(
    measurer: TextMeasurer, zone: Zone, p: PhoneSettings, icon: ImageBitmap, label: String,
) {
    val left = zone.x * size.width
    val top = zone.y * size.height
    val w = zone.w * size.width
    val h = zone.h * size.height
    val text = if (p.iconLabel) {
        val px = p.iconLabelSize * size.height
        measurer.measure(
            label,
            TextStyle(
                color = Color(p.iconLabelColor.toInt()),
                fontSize = px.toSp(),
                shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 1f), px * 0.2f),
            ),
        )
    } else null
    val textH = text?.let { it.size.height * 1.15f } ?: 0f
    val side = min(w, h - textH).coerceAtLeast(1f)
    val x = left + (w - side) / 2f
    val y = top + (h - textH - side) / 2f

    fun image(inset: Float) {
        val d = (side * (1f - 2f * inset)).roundToInt()
        drawImage(
            icon,
            srcOffset = IntOffset.Zero, srcSize = IntSize(icon.width, icon.height),
            dstOffset = IntOffset((x + side * inset).roundToInt(), (y + side * inset).roundToInt()),
            dstSize = IntSize(d, d),
            filterQuality = FilterQuality.High,
        )
    }

    if (p.iconShape == IconShape.NONE) {
        image(0f)
    } else {
        val radius = if (p.iconShape == IconShape.CIRCLE) side / 2f else side * 0.24f
        val shape = Path().apply { addRoundRect(RoundRect(x, y, x + side, y + side, CornerRadius(radius))) }
        drawRoundRect(Color.White, Offset(x, y), Size(side, side), CornerRadius(radius))
        clipPath(shape) { image(0.12f) }
    }
    if (text != null) drawText(text, topLeft = Offset(left + (w - text.size.width) / 2f, y + side + textH - text.size.height))
}

/**
 * El móvil falso del modo PIN: bloqueo → teclado → escritorio de una sola página. Todo se compone con capturas y cajas
 * invisibles (portado de lokit). Cualquier PIN desbloquea: lo tecleado se entrega en [onUnlock] como predicción.
 */
@Composable
fun FakePhone(
    phone: PhoneSettings,
    images: Map<ScreenId, ImageBitmap>,
    cleans: Map<ScreenId, ImageBitmap>,
    imagesLoaded: Boolean,
    iconId: String,
    nameId: String,
    settingsHoldMs: Long,
    onUnlock: (String) -> Unit,
    onOpenApp: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    ImmersiveEffect()
    BlockBack()

    var screen by remember { mutableStateOf(ScreenId.LOCK) }
    var entered by remember { mutableStateOf("") }
    var lockActive by remember { mutableStateOf(false) } // pantalla de bloqueo «despierta» (modo atenuado)
    var touchTick by remember { mutableIntStateOf(0) }
    val holdConsumed = remember { BooleanArray(1) }
    val feedback = remember { KeyFeedback() }
    val onUnlockNow by rememberUpdatedState(onUnlock)
    val onOpenAppNow by rememberUpdatedState(onOpenApp)
    val onOpenSettingsNow by rememberUpdatedState(onOpenSettings)
    val now = rememberNow()
    val measurer = rememberTextMeasurer()
    val icon = rememberIconBitmap(iconId)

    // Modo atenuado: tras X segundos sin tocar, la pantalla de bloqueo vuelve a apagarse.
    LaunchedEffect(screen, lockActive, touchTick, phone.dimEnabled, phone.dimSeconds) {
        if (screen == ScreenId.LOCK && phone.dimEnabled && lockActive) {
            delay(phone.dimSeconds * 1000L)
            lockActive = false
        }
    }

    val dimmed = screen == ScreenId.LOCK && phone.dimEnabled && !lockActive
    val dimAlpha by animateFloatAsState(if (dimmed) phone.dimLevel else 0f, tween(350))
    val blurDp by animateDpAsState(if (dimmed) phone.dimBlur.dp else 0.dp, tween(350))

    fun onTap(nx: Float, ny: Float) {
        when (screen) {
            ScreenId.LOCK -> when {
                phone.dimEnabled && !lockActive -> { lockActive = true; touchTick++ }
                phone.box(Specs.lockOpen)?.contains(nx, ny) == true -> {
                    entered = ""
                    screen = ScreenId.PAD
                }
                else -> touchTick++
            }
            ScreenId.PAD -> {
                if (phone.box(Specs.padBack)?.contains(nx, ny) == true) {
                    entered = ""
                    lockActive = false
                    screen = ScreenId.LOCK
                    return
                }
                when (val hit = hitKey(phone, nx, ny)?.first) {
                    is KeyHit.Digit -> if (entered.length < PIN_MAX_DIGITS) entered += hit.d
                    KeyHit.Delete -> entered = entered.dropLast(1)
                    KeyHit.Ok -> {
                        onUnlockNow(entered)
                        entered = ""
                        screen = ScreenId.HOME
                    }
                    null -> {}
                }
            }
            ScreenId.HOME -> if (phone.box(Specs.homeIcon)?.contains(nx, ny) == true) onOpenAppNow()
        }
    }

    Box(
        Modifier.fillMaxSize().background(Color.Black).pointerInput(screen, phone) {
            detectTapGestures(
                onPress = { o ->
                    holdConsumed[0] = false
                    val nx = o.x / size.width
                    val ny = o.y / size.height
                    if (phone.box(Specs.settingsBox)?.contains(nx, ny) == true) {
                        // Botón oculto: los ajustes, tras mantener la pulsación el tiempo configurado.
                        val released = withTimeoutOrNull(settingsHoldMs) { tryAwaitRelease() }
                        if (released == null) {
                            holdConsumed[0] = true
                            onOpenSettingsNow()
                            tryAwaitRelease()
                        }
                    } else if (screen == ScreenId.PAD) {
                        // Resalte de la tecla mientras se mantiene pulsada.
                        val key = hitKey(phone, nx, ny)
                        if (key != null) feedback.run(phone, key.second) { tryAwaitRelease() }
                    }
                },
                onTap = { o ->
                    if (holdConsumed[0]) holdConsumed[0] = false else onTap(o.x / size.width, o.y / size.height)
                },
            )
        },
    ) {
        // Mientras se cargan las capturas, negro (como una pantalla apagada).
        if (!imagesLoaded) return@Box
        val img = images[screen]
        if (img != null) {
            val blurMod = if (blurDp > 0.dp) Modifier.blur(blurDp, BlurredEdgeTreatment.Rectangle) else Modifier
            // La captura y los fondos de las máscaras se desenfocan juntos; el texto real queda nítido encima.
            Box(Modifier.fillMaxSize().then(blurMod)) {
                Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                for (m in phone.masksOf(screen)) {
                    key(m.id) { MaskLayer(m.zone, m.style, cleans[screen], null) }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().background(Color(0xFF14181F)).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Sin captura para «${screen.title}»", color = Color.White, textAlign = TextAlign.Center)
                Text(
                    "Elige una captura en los ajustes: «Móvil falso: capturas y cajas».",
                    color = Color(0xFF9AA4B2), fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                Button(onClick = onOpenSettings) { Text("Ajustes") }
            }
        }

        // Máscaras con la fecha y la hora reales (tapan las fijas de la captura).
        for (m in phone.masksOf(screen)) {
            key(m.id) { MaskLayer(m.zone, m.style, cleans[screen], maskLines(m.style.kind, now), showBg = false) }
        }

        if (screen == ScreenId.PAD) {
            Canvas(Modifier.fillMaxSize()) { feedback.draw(this, phone) }
            val dots = phone.box(Specs.padDots)
            if (dots != null) {
                MaskLayer(dots, phone.mask(Specs.padDots), cleans[screen], null)
                Canvas(Modifier.fillMaxSize()) { drawPinDots(dots, phone, entered.length, 0f) }
            }
        }

        if (screen == ScreenId.HOME) {
            val zone = phone.box(Specs.homeIcon) ?: Specs.homeIcon.default!!
            MaskLayer(zone, phone.mask(Specs.homeIcon), cleans[screen], null)
            Canvas(Modifier.fillMaxSize()) { drawHomeIcon(measurer, zone, phone, icon, appNameLabel(nameId)) }
        }

        // Modo atenuado: toda la escena baja de intensidad.
        if (dimAlpha > 0.001f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
    }
}
