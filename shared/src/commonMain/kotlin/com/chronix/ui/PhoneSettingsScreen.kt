package com.chronix.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private fun pct(v: Float) = "${(v * 100).roundToInt()} %"
private fun sizePct(v: Float) = "${(v * 1000).roundToInt() / 10f} %"

/**
 * Ajustes del móvil falso (modo PIN): captura y fondo limpio de cada pantalla, editor de cajas y modo atenuado.
 */
@Composable
fun PhoneSettingsScreen(
    phone: PhoneSettings,
    iconId: String,
    nameId: String,
    images: Map<ScreenId, ImageBitmap>,
    cleans: Map<ScreenId, ImageBitmap>,
    onPhone: (PhoneSettings) -> Unit,
    /** `clean`: si la imagen es el fondo limpio de la pantalla. */
    onPickImage: (ScreenId, clean: Boolean, ByteArray) -> Unit,
    onRemoveImage: (ScreenId, clean: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var target by remember { mutableStateOf(ScreenId.LOCK) }
    var targetClean by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ScreenId?>(null) }
    var editingHidden by remember { mutableStateOf(false) }
    val pick = rememberImagePicker { bytes -> onPickImage(target, targetClean, bytes) }
    val scroll = rememberScrollState() // se conserva al entrar y salir del editor de cajas

    val editId = editing
    if (editId != null || editingHidden) {
        MaterialTheme(colorScheme = darkColorScheme()) {
            BoxEditor(
                title = editId?.title ?: "Botón oculto",
                image = images[editId ?: ScreenId.LOCK],
                clean = editId?.let { cleans[it] },
                specs = if (editId != null) Specs.forScreen(editId) else Specs.hidden,
                screenId = editId,
                phone = phone,
                iconId = iconId,
                nameId = nameId,
                onDone = { new ->
                    if (new != null) onPhone(new)
                    editing = null
                    editingHidden = false
                },
            )
        }
        return
    }

    Box(Modifier.fillMaxSize().background(Color.White).windowInsetsPadding(WindowInsets.safeDrawing)) {
    Column(
        Modifier.fillMaxSize().scrollBar(scroll, Color.Black).verticalScroll(scroll).padding(20.dp),
    ) {
        TextButton(onClick = onBack) { Text("‹ Volver", fontSize = 18.sp) }
        Text("Móvil falso", fontSize = 28.sp, color = Color.Black)
        Text(
            "Haz las capturas con el mismo móvil que usarás: se ven estiradas a pantalla completa. El «fondo limpio» es la misma " +
                "pantalla sin hora, fecha ni iconos, y sirve para que las máscaras tapen lo que trae la captura.",
            fontSize = 13.sp, color = Color.Gray,
        )

        for (id in ScreenId.entries) {
            Section(id.title)
            Text(if (images[id] != null) "Captura cargada" else "Sin captura", fontSize = 13.sp, color = Color.Black)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { target = id; targetClean = false; pick() }) { Text("Captura") }
                OutlinedButton(onClick = { onRemoveImage(id, false) }, enabled = images[id] != null) { Text("Quitar") }
                OutlinedButton(onClick = { editing = id }) { Text("Cajas") }
            }
            Text(if (cleans[id] != null) "Fondo limpio cargado" else "Sin fondo limpio", fontSize = 13.sp, color = Color.Gray)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { target = id; targetClean = true; pick() }) { Text("Fondo limpio") }
                OutlinedButton(onClick = { onRemoveImage(id, true) }, enabled = cleans[id] != null) { Text("Quitar fondo") }
            }
        }

        Section("Modo atenuado en el bloqueo")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("El bloqueo arranca oscuro y un toque lo despierta", color = Color.Black, modifier = Modifier.weight(1f))
            Switch(checked = phone.dimEnabled, onCheckedChange = { onPhone(phone.copy(dimEnabled = it)) })
        }
        if (phone.dimEnabled) {
            SliderRow("Se apaga tras", phone.dimSeconds.toFloat(), 1f..60f, "${phone.dimSeconds} s", Color.Black) {
                onPhone(phone.copy(dimSeconds = it.roundToInt()))
            }
            SliderRow("Oscuridad", phone.dimLevel, 0f..0.95f, pct(phone.dimLevel), Color.Black) { onPhone(phone.copy(dimLevel = it)) }
            SliderRow("Desenfoque", phone.dimBlur.toFloat(), 0f..40f, "${phone.dimBlur}", Color.Black) {
                onPhone(phone.copy(dimBlur = it.roundToInt()))
            }
            Text("El desenfoque solo se ve en Android 12 o posterior y en iOS.", fontSize = 12.sp, color = Color.Gray)
        }

        Section("Botón oculto de ajustes")
        Text(
            "Pulsación larga en cualquier pantalla del móvil falso (por defecto, esquina superior derecha).",
            fontSize = 13.sp, color = Color.Gray,
        )
        OutlinedButton(onClick = { editingHidden = true }) { Text("Posición y tamaño") }
        Spacer(Modifier.height(32.dp))
    }
    MoreBelow(scroll, Modifier.align(Alignment.BottomCenter))
    }
}

/** Fila «etiqueta  deslizador». */
@Composable
private fun SliderRow(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, shown: String, textColor: Color = Color.White,
    onChange: (Float) -> Unit,
) {
    Column {
        Text("$label: $shown", fontSize = 12.sp, color = textColor)
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

/** Fila de controles que salta de línea cuando no caben: en estas pantallas solo se desliza en vertical. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Wrap(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** Barra de desplazamiento siempre visible cuando no cabe todo. Va antes de `verticalScroll` en la cadena. */
private fun Modifier.scrollBar(state: ScrollState, color: Color) = drawWithContent {
    drawContent()
    val max = state.maxValue
    if (max <= 0 || max == Int.MAX_VALUE) return@drawWithContent
    val w = 4.dp.toPx()
    val x = size.width - w - 2.dp.toPx()
    val thumb = maxOf(32.dp.toPx(), size.height * size.height / (size.height + max))
    val y = (size.height - thumb) * state.value / max
    val corner = CornerRadius(w / 2f)
    drawRoundRect(color.copy(alpha = 0.18f), Offset(x, 0f), Size(w, size.height), corner)
    drawRoundRect(color.copy(alpha = 0.75f), Offset(x, y), Size(w, thumb), corner)
}

/** Aviso de que quedan opciones por debajo; tocarlo baja. */
@Composable
private fun MoreBelow(state: ScrollState, modifier: Modifier = Modifier) {
    if (!state.canScrollForward) return
    val scope = rememberCoroutineScope()
    Box(
        modifier.fillMaxWidth().background(Color(0xF02B3A55))
            .clickable { scope.launch { state.animateScrollTo(state.value + state.viewportSize * 3 / 4) } }
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) { Text("▼ Más opciones", fontSize = 12.sp, color = Color.White) }
}

/** Opciones excluyentes. */
@Composable
private fun <T> Chips(options: List<Pair<String, T>>, selected: T, onPick: (T) -> Unit) {
    Wrap {
        for ((name, value) in options) {
            FilterChip(selected = selected == value, onClick = { onPick(value) }, label = { Text(name) })
        }
    }
}

@Composable
private fun Label(text: String) = Text(text, fontSize = 12.sp, color = Color.White)

@Composable
private fun Help(text: String) = Text(text, fontSize = 11.sp, color = Color(0xFFB0B8C4))

private val boxColors = listOf(Color(0xFF4FC3F7), Color(0xFFFFB74D), Color(0xFF81C784), Color(0xFFE57373))
private val maskColors = listOf(Color(0xFFBA68C8), Color(0xFFFF8A65), Color(0xFF4DB6AC), Color(0xFFFFD54F))
private val tints = listOf(
    "Automático" to 0L,
    "Verde Pixel" to 0xFFC5E48AL,
    "Azul" to 0xFFA8C7FAL,
    "Rosa" to 0xFFF2B8D0L,
    "Gris" to 0xFF9E9E9EL,
)
private val aligns = listOf("Izquierda" to 0, "Centro" to 1, "Derecha" to 2)
private val weights = listOf("Fina" to 0, "Normal" to 1, "Negrita" to 2)
private val fontNames = listOf("Sistema" to 0, "Serif" to 1, "Monoespaciada" to 2, "Cursiva" to 3)

/** Una caja editable: caja fija o máscara añadida por el usuario. */
private class Ent(val key: String, val zone: Zone, val tag: String, val color: Color)

/**
 * Editor de cajas invisibles sobre la captura: tocar una caja para seleccionarla, arrastrar para moverla y la esquina
 * inferior derecha para redimensionarla. Las máscaras de hora/fecha se añaden y se quitan libremente.
 */
@Composable
private fun BoxEditor(
    title: String,
    image: ImageBitmap?,
    clean: ImageBitmap?,
    specs: List<BoxSpec>,
    screenId: ScreenId?,
    phone: PhoneSettings,
    iconId: String,
    nameId: String,
    onDone: (PhoneSettings?) -> Unit,
) {
    var current by remember { mutableStateOf(phone) }
    var selected by remember { mutableStateOf(specs.first().key) }
    var panelTop by remember { mutableStateOf(false) }
    var panelHidden by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    val feedback = remember { KeyFeedback() }
    val measurer = rememberTextMeasurer()
    val now = rememberNow()
    val icon = rememberIconBitmap(iconId)
    val masks = if (screenId != null) current.masksOf(screenId) else emptyList()
    val selMask = masks.firstOrNull { "m${it.id}" == selected }
    val spec = specs.firstOrNull { it.key == selected } ?: if (selMask == null) specs.first() else null
    val isPad = screenId == ScreenId.PAD

    fun ents(): List<Ent> {
        val out = ArrayList<Ent>()
        specs.forEachIndexed { i, sp -> current.box(sp)?.let { out += Ent(sp.key, it, sp.tag, boxColors[i % boxColors.size]) } }
        if (screenId != null) {
            current.masksOf(screenId).forEachIndexed { i, m ->
                out += Ent("m${m.id}", m.zone, if (m.style.kind.date) "Fecha" else "Hora", maskColors[i % maskColors.size])
            }
        }
        return out
    }

    fun setZone(key: String, z: Zone) {
        current = if (key.startsWith("m") && screenId != null) {
            val m = current.masksOf(screenId).first { "m${it.id}" == key }
            current.updateMask(screenId, m.copy(zone = z))
        } else current.withBox(key, z)
    }

    fun updMask(f: (MaskStyle) -> MaskStyle) {
        val m = selMask ?: return
        current = current.updateMask(screenId!!, m.copy(style = f(m.style)))
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF222222))) {
        if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)

        // Vista previa real de las máscaras de hora/fecha, los puntos del PIN y el icono del reloj.
        if (!testing) {
            for (m in masks) key(m.id) { MaskLayer(m.zone, m.style, clean, maskLines(m.style.kind, now)) }
            if (isPad) {
                current.box(Specs.padDots)?.let { z ->
                    MaskLayer(z, current.mask(Specs.padDots), clean, null)
                    Canvas(Modifier.fillMaxSize()) { drawPinDots(z, current, 4, 0f) }
                }
            }
            if (screenId == ScreenId.HOME) {
                current.box(Specs.homeIcon)?.let { z ->
                    MaskLayer(z, current.mask(Specs.homeIcon), clean, null)
                    Canvas(Modifier.fillMaxSize()) { drawHomeIcon(measurer, z, current, icon, appNameLabel(nameId)) }
                }
            }
        }

        Canvas(
            Modifier.fillMaxSize()
                .pointerInput(testing) {
                    // Un toque selecciona la caja más pequeña que haya bajo el dedo.
                    if (!testing) {
                        detectTapGestures(onTap = { o ->
                            val nx = o.x / size.width
                            val ny = o.y / size.height
                            val hit = ents().filter { it.zone.contains(nx, ny) }.minByOrNull { it.zone.w * it.zone.h }
                            if (hit != null) selected = hit.key
                        })
                    }
                }
                .pointerInput(testing) {
                    if (testing) {
                        // Modo prueba: tocar una tecla enseña el resalte tal y como se verá.
                        detectTapGestures(onPress = { o ->
                            val key = hitKey(current, o.x / size.width, o.y / size.height)
                            if (key != null) feedback.run(current, key.second) { tryAwaitRelease() }
                        })
                    } else {
                        var mode = 0 // 0 nada, 1 mover, 2 redimensionar
                        detectDragGestures(
                            onDragStart = { o ->
                                val all = ents()
                                val sel = all.firstOrNull { it.key == selected }?.zone
                                val nx = o.x / size.width
                                val ny = o.y / size.height
                                mode = when {
                                    sel != null && abs(o.x - (sel.x + sel.w) * size.width) < 72f &&
                                        abs(o.y - (sel.y + sel.h) * size.height) < 72f -> 2
                                    sel != null && sel.contains(nx, ny) -> 1
                                    else -> {
                                        val hit = all.filter { it.zone.contains(nx, ny) }.minByOrNull { it.zone.w * it.zone.h }
                                        if (hit != null) { selected = hit.key; 1 } else 0
                                    }
                                }
                            },
                            onDrag = { change, delta ->
                                change.consume()
                                val b = ents().firstOrNull { it.key == selected }?.zone
                                if (b != null && mode != 0) {
                                    val dx = delta.x / size.width
                                    val dy = delta.y / size.height
                                    val nb = if (mode == 1) {
                                        b.copy(x = (b.x + dx).coerceIn(0f, 1f - b.w), y = (b.y + dy).coerceIn(0f, 1f - b.h))
                                    } else {
                                        b.copy(
                                            w = (b.w + dx).coerceIn(0.02f, maxOf(0.02f, 1f - b.x)),
                                            h = (b.h + dy).coerceIn(0.02f, maxOf(0.02f, 1f - b.y)),
                                        )
                                    }
                                    setZone(selected, nb)
                                }
                            },
                        )
                    }
                },
        ) {
            for (e in ents()) {
                val b = e.zone
                val isSel = e.key == selected
                val topLeft = Offset(b.x * size.width, b.y * size.height)
                val sz = Size(b.w * size.width, b.h * size.height)
                if (!testing) {
                    drawRect(e.color.copy(alpha = if (isSel) 0.30f else 0.12f), topLeft, sz)
                    drawRect(e.color, topLeft, sz, style = Stroke(width = if (isSel) 5f else 2f))
                    if (e.tag.isNotEmpty()) {
                        val layout = measurer.measure(e.tag, TextStyle(color = Color.White, fontSize = 12.sp))
                        drawText(
                            layout,
                            topLeft = Offset(
                                topLeft.x + (sz.width - layout.size.width) / 2f,
                                topLeft.y + (sz.height - layout.size.height) / 2f,
                            ),
                        )
                    }
                    if (isSel) drawCircle(e.color, 22f, Offset(topLeft.x + sz.width, topLeft.y + sz.height))
                }
            }
            if (testing) feedback.draw(this, current)
        }

        if (panelHidden) {
            OutlinedButton(
                onClick = { panelHidden = false },
                modifier = Modifier.align(if (panelTop) Alignment.TopEnd else Alignment.BottomEnd).safeDrawingPadding().padding(12.dp),
            ) { Text("Mostrar panel") }
        } else {
            Column(
                Modifier.align(if (panelTop) Alignment.TopCenter else Alignment.BottomCenter).fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.88f))
                    // Solo el margen del borde en el que está pegado; el otro sería una franja vacía.
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal + if (panelTop) WindowInsetsSides.Top else WindowInsetsSides.Bottom,
                        ),
                    )
                    .heightIn(max = 340.dp),
            ) {
            val panelScroll = rememberScrollState()
            Box(Modifier.weight(1f, fill = false)) {
            Column(
                Modifier.fillMaxWidth().scrollBar(panelScroll, Color.White).verticalScroll(panelScroll).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Cajas de «$title» (toca una caja para seleccionarla)", fontSize = 14.sp, color = Color.White)
                if (image == null) Text("Sin captura: las cajas se colocan sobre fondo gris.", fontSize = 11.sp, color = Color(0xFFFFB74D))

                Wrap {
                    for (sp in specs) {
                        FilterChip(selected = sp.key == selected, onClick = { selected = sp.key; testing = false }, label = { Text(sp.label) })
                    }
                    for (m in masks) {
                        FilterChip(
                            selected = "m${m.id}" == selected,
                            onClick = { selected = "m${m.id}"; testing = false },
                            label = { Text("▣ ${m.style.kind.label.substringBefore(" (")}") },
                        )
                    }
                    if (screenId != null) {
                        OutlinedButton(onClick = {
                            val (new, item) = current.addMask(
                                screenId, Zone(0.25f, 0.08f, 0.5f, 0.06f),
                                MaskStyle(kind = MaskKind.TIME_NOZERO, weight = 1, size = MaskKind.TIME_NOZERO.defaultSize),
                            )
                            current = new
                            selected = "m${item.id}"
                            testing = false
                        }) { Text("＋ Añadir máscara") }
                    }
                }

                if (selMask != null) {
                    val st = selMask.style
                    Help("Máscara de hora o fecha: tapa lo que trae la captura y dibuja el valor real. La caja marca dónde se coloca; el tamaño del texto se cambia aquí, no con la caja.")
                    Label("Valor")
                    Chips(listOf("Hora" to false, "Fecha" to true), st.kind.date) { date ->
                        if (st.kind.date != date) updMask {
                            val kind = if (date) MaskKind.DATE else MaskKind.TIME_NOZERO
                            it.copy(kind = kind, size = if (it.size == it.kind.defaultSize) kind.defaultSize else it.size)
                        }
                    }
                    Label("Formato")
                    Chips(MaskKind.entries.filter { it.date == st.kind.date }.map { it.label to it }, st.kind) { kind ->
                        updMask { it.copy(kind = kind, size = if (it.size == it.kind.defaultSize) kind.defaultSize else it.size) }
                    }
                    Label("Posición del texto en la caja")
                    Chips(aligns, st.align) { v -> updMask { it.copy(align = v) } }
                    Label("Tipo de letra y grosor")
                    Chips(fontNames, st.font) { v -> updMask { it.copy(font = v) } }
                    Chips(weights, st.weight) { v -> updMask { it.copy(weight = v) } }
                    SliderRow("Tamaño del texto", st.size, 0.008f..0.16f, sizePct(st.size)) { v -> updMask { it.copy(size = v) } }
                    SliderRow("Separación entre caracteres", st.spacing, -0.1f..0.6f, pct(st.spacing)) { v -> updMask { it.copy(spacing = v) } }
                    Label("Color del texto")
                    Chips(Palette.text, st.textColor) { v -> updMask { it.copy(textColor = v) } }
                    Label("Fondo de la máscara")
                    Chips(BgMode.entries.map { it.label to it }, st.bgMode) { v -> updMask { it.copy(bgMode = v) } }
                    if (st.bgMode == BgMode.IMAGE && clean == null) Help("Falta el fondo limpio de esta pantalla: cárgalo con «Fondo limpio».")
                }

                if (spec != null) {
                    Help(spec.help)
                    if (spec.optional) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(
                                checked = current.box(spec) != null,
                                onCheckedChange = { on ->
                                    current = current.withBox(spec.key, if (on) (spec.default ?: Zone(0.3f, 0.4f, 0.4f, 0.1f)) else null)
                                },
                            )
                            Text("Activa", fontSize = 13.sp, color = Color.White)
                        }
                    }
                    if (spec.key == Specs.padDots.key && current.box(spec) != null) {
                        SliderRow("Tamaño de los círculos", current.dotSize, 0.2f..1.5f, pct(current.dotSize)) { current = current.copy(dotSize = it) }
                        SliderRow("Separación", current.dotGap, 0f..3f, pct(current.dotGap)) { current = current.copy(dotGap = it) }
                    }
                    if (spec.key == Specs.homeIcon.key) {
                        Label("Forma del icono")
                        Chips(IconShape.entries.map { it.label to it }, current.iconShape) { current = current.copy(iconShape = it) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(checked = current.iconLabel, onCheckedChange = { current = current.copy(iconLabel = it) })
                            Text("Nombre bajo el icono", fontSize = 13.sp, color = Color.White)
                        }
                        if (current.iconLabel) {
                            SliderRow("Tamaño del nombre", current.iconLabelSize, 0.008f..0.04f, sizePct(current.iconLabelSize)) {
                                current = current.copy(iconLabelSize = it)
                            }
                            Chips(Palette.text, current.iconLabelColor) { current = current.copy(iconLabelColor = it) }
                        }
                    }
                    val maskDefault = spec.maskDefault
                    if (maskDefault != null && current.box(spec) != null) {
                        val st = current.mask(spec)
                        Help("Máscara: tapa lo que la captura traiga en esa zona. Con «Imagen de fondo limpia» hace falta cargarla para esta pantalla.")
                        Chips(BgMode.entries.map { (if (it == BgMode.NONE) "Sin máscara" else it.label) to it }, st.bgMode) {
                            current = current.withMask(spec.key, st.copy(bgMode = it))
                        }
                    }
                }

                if (isPad) {
                    Wrap {
                        OutlinedButton(onClick = {
                            val b = spec?.let { current.box(it) }
                            if (b != null && Specs.hitOf(spec) != null) {
                                // Copia el tamaño de la tecla elegida a todas las demás, manteniendo su posición.
                                var new = current
                                for (k in Specs.keys) {
                                    val z = new.box(k) ?: continue
                                    new = new.withBox(k.key, Zone(z.x.coerceAtMost(1f - b.w), z.y.coerceAtMost(1f - b.h), b.w, b.h))
                                }
                                current = new
                            }
                        }) { Text("Mismo tamaño para todas") }
                        OutlinedButton(onClick = { current = current.resetBoxes(Specs.keys.map { it.key }) }) { Text("Rejilla por defecto") }
                    }
                    Label("Resalte al pulsar una tecla")
                    Chips(FeedbackStyle.entries.map { it.label to it }, current.fbStyle) { current = current.copy(fbStyle = it) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Switch(checked = current.fbLight, onCheckedChange = { current = current.copy(fbLight = it) })
                        Label(if (current.fbLight) "Resalte claro (teclado oscuro)" else "Resalte oscuro (teclado claro)")
                    }
                    Chips(tints, current.fbTint) { current = current.copy(fbTint = it) }
                    SliderRow("Intensidad", current.fbIntensity, 0.05f..0.9f, pct(current.fbIntensity)) { current = current.copy(fbIntensity = it) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Switch(checked = testing, onCheckedChange = { testing = it })
                        Label("Probar resalte (toca las teclas)")
                    }
                }

                if (selMask != null) {
                    OutlinedButton(onClick = {
                        current = current.removeMask(screenId!!, selMask.id)
                        selected = specs.first().key
                    }) { Text("Eliminar máscara") }
                } else if (spec != null) {
                    OutlinedButton(onClick = { current = current.resetBox(spec.key) }) { Text("Restablecer caja") }
                }
            }
            MoreBelow(panelScroll, Modifier.align(Alignment.BottomCenter))
            }
            // Acciones siempre a la vista, fuera del desplazamiento.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val slim = PaddingValues(horizontal = 4.dp)
                Button(onClick = { onDone(current) }, Modifier.weight(1f), contentPadding = slim) { Text("Guardar", maxLines = 1) }
                OutlinedButton(onClick = { onDone(null) }, Modifier.weight(1f), contentPadding = slim) { Text("Cancelar", maxLines = 1) }
                OutlinedButton(onClick = { panelTop = !panelTop }, Modifier.weight(1f), contentPadding = slim) {
                    Text(if (panelTop) "▼ Bajar" else "▲ Subir", maxLines = 1)
                }
                OutlinedButton(onClick = { panelHidden = true }, Modifier.weight(1f), contentPadding = slim) { Text("Ocultar", maxLines = 1) }
            }
            }
        }
    }
}
