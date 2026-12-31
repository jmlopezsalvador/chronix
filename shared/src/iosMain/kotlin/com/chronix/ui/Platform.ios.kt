@file:OptIn(ExperimentalForeignApi::class)

package com.chronix.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

/** iOS: sin comportamiento especial (la barra de estado y el indicador de inicio se ocultan en ContentView.swift). */
@Composable
actual fun SystemBarsEffect(darkBackground: Boolean) {}

@Composable
actual fun rememberVibrate(): () -> Unit = remember {
    {
        val generator = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
        generator.prepare()
        generator.impactOccurred()
    }
}

@Composable
actual fun rememberSoftVibrate(): () -> Unit = remember {
    {
        val generator = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
        generator.prepare()
        generator.impactOccurred()
    }
}

@Composable
actual fun rememberAppAppearance(): AppAppearance = remember { IosAppearance() }

/**
 * iOS solo permite cambiar el icono (los iconos alternativos están en Assets.xcassets como `AppIcon-<id>`, generados por
 * tools/gen_icons.py), y siempre con su propio aviso del sistema. El nombre no se puede cambiar en ejecución.
 */
private class IosAppearance : AppAppearance {
    override val canChangeName = false
    override val restartsApp = false

    override fun apply(iconId: String, nameId: String) {
        // El icono por defecto es el principal («AppIcon»): se vuelve a él con nil
        val name = if (iconId == AppIconCatalog.DEFAULT_ICON) null else "AppIcon-$iconId"
        IosAppIconBridge.setter?.setIcon(name)
    }
}

/**
 * Kotlin/Native no expone `UIApplication.setAlternateIconName`, así que lo hace Swift (iOSApp.swift): implementa este
 * protocolo y se registra en [IosAppIconBridge] al arrancar.
 */
interface IosIconSetter {
    /** `null` = icono principal; si no, el nombre del icono alternativo (`AppIcon-<id>`). */
    fun setIcon(name: String?)
}

object IosAppIconBridge {
    var setter: IosIconSetter? = null
}

class UserDefaultsStore : KeyValueStore {
    private val d = NSUserDefaults.standardUserDefaults
    override fun getString(key: String): String? = d.stringForKey(key)
    override fun getBoolean(key: String, default: Boolean) =
        if (d.objectForKey(key) == null) default else d.boolForKey(key)
    override fun getLong(key: String, default: Long) =
        if (d.objectForKey(key) == null) default else d.integerForKey(key)
    override fun putString(key: String, value: String) = d.setObject(value, key)
    override fun putBoolean(key: String, value: Boolean) = d.setBool(value, key)
    override fun putLong(key: String, value: Long) = d.setInteger(value, key)
    override fun remove(key: String) = d.removeObjectForKey(key)
}

/** iOS: la barra de estado y el indicador de inicio ya se ocultan en ContentView.swift. */
@Composable
actual fun ImmersiveEffect() {}

/** iOS no tiene botón «atrás». */
@Composable
actual fun BlockBack() {}

private fun ByteArray.toNSData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

private fun NSData.toByteArray(): ByteArray {
    val out = ByteArray(length.toInt())
    if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return out
}

/** Delegado del selector de fotos. Se mantiene vivo desde `rememberImagePicker`. */
private class PickerDelegate(private val onPicked: (ByteArray) -> Unit) : NSObject(), PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, null)
        val result = didFinishPicking.firstOrNull() as? PHPickerResult ?: return
        // Se piden los datos crudos (puede ser HEIC/JPEG) y se pasan por UIImage a PNG, que Skia sabe decodificar.
        result.itemProvider.loadDataRepresentationForTypeIdentifier("public.image") { raw, _ ->
            val image = raw?.let { UIImage.imageWithData(it) }
            val data = image?.let { UIImagePNGRepresentation(it) }
            if (data != null) {
                val bytes = data.toByteArray()
                dispatch_async(dispatch_get_main_queue()) { onPicked(bytes) }
            }
        }
    }
}

private fun topViewController(): UIViewController? {
    var vc = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (vc?.presentedViewController != null) vc = vc.presentedViewController
    return vc
}

@Composable
actual fun rememberImagePicker(onPicked: (ByteArray) -> Unit): () -> Unit {
    val latest = rememberUpdatedState(onPicked)
    val delegate = remember { PickerDelegate { latest.value(it) } }
    return remember {
        {
            val config = PHPickerConfiguration()
            config.filter = PHPickerFilter.imagesFilter
            config.selectionLimit = 1
            val picker = PHPickerViewController(configuration = config)
            picker.delegate = delegate
            topViewController()?.presentViewController(picker, true, null)
        }
    }
}

class DocumentsBlobStore : BlobStore {
    private val dir: String = run {
        val base = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
        val d = "$base/capturas"
        NSFileManager.defaultManager.createDirectoryAtPath(d, withIntermediateDirectories = true, attributes = null, error = null)
        d
    }

    override fun read(name: String): ByteArray? = NSData.dataWithContentsOfFile("$dir/$name")?.toByteArray()
    override fun write(name: String, bytes: ByteArray) { bytes.toNSData().writeToFile("$dir/$name", atomically = true) }
    override fun delete(name: String) { NSFileManager.defaultManager.removeItemAtPath("$dir/$name", null) }
}
