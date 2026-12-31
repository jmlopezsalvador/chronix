package com.chronix.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.magicfriends.client.ClientEvent
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

private enum class Screen { STOPWATCH, SETTINGS, INSTRUCTIONS, MAGIC_FRIENDS, HELPER, PHONE, PHONE_SETTINGS }

/**
 * Raíz Compose común (Android e iOS). Muestra el cronómetro con el look and feel elegido y, con una pulsación larga
 * en una zona vacía, los ajustes. El cronómetro se conserva al entrar y salir de los ajustes. Al abrir la app sale la
 * guía de inicio si está activa.
 *
 * **Modo PIN:** una pulsación larga en la pestaña Cronómetro enseña el móvil falso ([FakePhone]). El PIN tecleado queda
 * en memoria como predicción; desbloquear no arma nada: se arma como siempre, en *Restablecer*.
 *
 * **Magic Friends:** con el interruptor de los ajustes activado (y la compilación configurada) se crea el
 * [MagicFriendsController], que abre la red y recibe los ajustes remotos; con él apagado no hay controlador ni red.
 */
@Composable
fun ChronixRoot(store: SettingsStore, blobs: BlobStore) {
    var settings by remember { mutableStateOf(store.load()) }
    var screen by remember { mutableStateOf(Screen.STOPWATCH) }
    var guideOpen by remember { mutableStateOf(settings.showGuide) }
    val stopwatch = remember { StopwatchState() }
    val vibrate = rememberVibrate()
    val softVibrate = rememberSoftVibrate()
    val appearance = rememberAppAppearance()
    val secretState = remember { SecretHoldState() }
    val scope = rememberCoroutineScope()
    val theme = ClockThemes.byId(settings.themeId)
    SystemBarsEffect(darkBackground = theme.dark && screen == Screen.STOPWATCH)

    val update: (AppSettings) -> Unit = { settings = it; store.save(it) }

    // Modo PIN: aspecto del móvil falso, sus capturas y el PIN tecleado (solo en memoria, hasta el siguiente bloqueo).
    var phone by remember { mutableStateOf(store.loadPhone()) }
    var pin by remember { mutableStateOf("") }
    val images = remember { mutableStateMapOf<ScreenId, ImageBitmap>() }
    val cleans = remember { mutableStateMapOf<ScreenId, ImageBitmap>() }
    var imagesLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        for (id in ScreenId.entries) {
            withContext(Dispatchers.Default) { blobs.read(id.file)?.let(::decodeImage) }?.let { images[id] = it }
            withContext(Dispatchers.Default) { blobs.read(id.cleanFile)?.let(::decodeImage) }?.let { cleans[id] = it }
        }
        imagesLoaded = true
    }
    val lockPhone: (() -> Unit)? = if (settings.appMode != AppMode.PIN) null else {
        {
            pin = ""
            stopwatch.reset()
            vibrate()
            screen = Screen.PHONE
        }
    }

    // Magic Friends: el controlador solo existe con el interruptor activado y la compilación configurada.
    var magic by remember { mutableStateOf<MagicFriendsController?>(null) }
    DisposableEffect(settings.magicFriendsEnabled) {
        val controller = if (settings.magicFriendsEnabled && MagicFriendsConfig.configured) {
            MagicFriendsController(store.prefs, scope).also { it.start() }
        } else null
        magic = controller
        onDispose {
            controller?.stop()
            magic = null
        }
    }
    // Aviso discreto (vibración suave) cuando cambia lo que va a pasar: llega un cambio del ayudante (RemotePatch) o un estado
    // nuevo de la sesión activa (SettingsChanged: al activarla con plantilla, al resincronizar o al salirse el ayudante)
    LaunchedEffect(magic) {
        magic?.client?.events?.collect { if (it is ClientEvent.RemotePatch || it is ClientEvent.SettingsChanged) softVibrate() }
    }

    MaterialTheme {
        when (screen) {
            Screen.STOPWATCH -> CompositionLocalProvider(LocalSecretHold provides secretState, LocalLockGesture provides lockPhone) {
                // Pulsación larga en cualquier zona vacía → ajustes (los controles la bloquean, ver blocksSecret)
                Box(Modifier.fillMaxSize().secretAccess(secretState, settings.secretHoldMs) { screen = Screen.SETTINGS }) {
                    StopwatchScreen(
                        state = stopwatch,
                        theme = theme,
                        showTotals = settings.totalsVisible(),
                        onArmForcing = {
                            // Plan vivo: se lee el ajuste efectivo (local + remoto) en cada vuelta y en cada Parar,
                            // no solo al armar, para que el ayudante pueda cambiarlo hasta el último instante.
                            stopwatch.resetAndArm {
                                settings.forcePlan(magic?.remoteOverrides(), if (settings.appMode == AppMode.PIN) pin else "")
                            }
                            vibrate()
                        },
                    )
                }
            }
            Screen.SETTINGS -> SecretSettingsScreen(
                settings = settings,
                onChange = update,
                onBack = { screen = Screen.STOPWATCH },
                appearance = appearance,
                onShowGuide = { guideOpen = true },
                onOpenInstructions = { screen = Screen.INSTRUCTIONS },
                onOpenMagicFriends = { screen = Screen.MAGIC_FRIENDS },
                onOpenHelper = { screen = Screen.HELPER },
                onOpenPhone = { screen = Screen.PHONE_SETTINGS },
            )
            Screen.PHONE -> FakePhone(
                phone = phone,
                images = images,
                cleans = cleans,
                imagesLoaded = imagesLoaded,
                iconId = settings.iconId,
                nameId = settings.nameId,
                settingsHoldMs = settings.secretHoldMs,
                onUnlock = { pin = it },
                onOpenApp = { screen = Screen.STOPWATCH },
                onOpenSettings = { screen = Screen.SETTINGS },
            )
            Screen.PHONE_SETTINGS -> PhoneSettingsScreen(
                phone = phone,
                iconId = settings.iconId,
                nameId = settings.nameId,
                images = images,
                cleans = cleans,
                onPhone = { phone = it; store.savePhone(it) },
                onPickImage = { id, clean, bytes ->
                    decodeImage(bytes)?.let { image ->
                        blobs.write(if (clean) id.cleanFile else id.file, bytes)
                        (if (clean) cleans else images)[id] = image
                    }
                },
                onRemoveImage = { id, clean ->
                    blobs.delete(if (clean) id.cleanFile else id.file)
                    (if (clean) cleans else images).remove(id)
                },
                onBack = { screen = Screen.SETTINGS },
            )
            Screen.INSTRUCTIONS -> InstructionsScreen(onBack = { screen = Screen.SETTINGS })
            Screen.MAGIC_FRIENDS -> MagicFriendsScreen(controller = magic, onBack = { screen = Screen.SETTINGS })
            // El ayudante crea su propia conexión al abrir la pantalla y la cierra al salir (sin pantalla no hay red)
            Screen.HELPER -> HelperScreen(prefs = store.prefs, onBack = { screen = Screen.SETTINGS })
        }

        if (guideOpen) {
            GuideDialog(
                onClose = { guideOpen = false },
                onNeverShow = { guideOpen = false; update(settings.copy(showGuide = false)) },
            )
        }
    }
}

/** Decodifica una imagen (PNG/JPEG…). Null si no se puede. */
@OptIn(ExperimentalResourceApi::class)
private fun decodeImage(bytes: ByteArray): ImageBitmap? =
    try {
        bytes.decodeToImageBitmap()
    } catch (e: Exception) {
        null
    }
