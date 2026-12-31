package com.chronix

import com.chronix.domain.ForceMode
import com.chronix.domain.StopSubmode
import com.chronix.ui.AppMode
import com.chronix.ui.AppSettings
import com.chronix.ui.IconShape
import com.chronix.ui.KeyValueStore
import com.chronix.ui.PhoneSettings
import com.chronix.ui.RemoteOverrides
import com.chronix.ui.SettingsStore
import com.chronix.ui.Specs
import com.chronix.ui.Zone
import com.chronix.ui.forcePlan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PinModeTest {
    private class MemoryStore : KeyValueStore {
        val m = HashMap<String, Any>()
        override fun getString(key: String) = m[key] as String?
        override fun getBoolean(key: String, default: Boolean) = m[key] as Boolean? ?: default
        override fun getLong(key: String, default: Long) = m[key] as Long? ?: default
        override fun putString(key: String, value: String) { m[key] = value }
        override fun putBoolean(key: String, value: Boolean) { m[key] = value }
        override fun putLong(key: String, value: Long) { m[key] = value }
        override fun remove(key: String) { m.remove(key) }
    }

    private val stopwatch = AppSettings(forceMode = ForceMode.STOPWATCH)

    @Test fun twoDigitsPerLap() {
        assertEquals(listOf(3, 12, 92), AppSettings().forcePlan(pin = "031292").lapCs)
    }

    @Test fun looseDigitAndOneDigitPerLap() {
        assertEquals(listOf(3, 12, 9), AppSettings().forcePlan(pin = "03129").lapCs)
        assertEquals(listOf(0, 3, 1), AppSettings(pinDigitsPerLap = 1).forcePlan(pin = "031").lapCs)
    }

    @Test fun emptyPinKeepsSavedValues() {
        assertEquals(listOf(45, 96), AppSettings(forcedCs = listOf(45, 96)).forcePlan(pin = "").lapCs)
    }

    @Test fun stopwatchModeCentisAndFull() {
        assertEquals(92, stopwatch.forcePlan(pin = "1292").stopCentis)
        val full = stopwatch.copy(stopSubmode = StopSubmode.FULL).forcePlan(pin = "031292")
        assertEquals(3 * 6000L + 12 * 100 + 92, full.stopFullCs)
    }

    @Test fun remoteWinsOverPinAndPinOverLocal() {
        val plan = AppSettings(forcedCs = listOf(1)).forcePlan(RemoteOverrides(forcedCs = listOf(77)), pin = "0312")
        assertEquals(listOf(77), plan.lapCs)
        // Si el remoto solo cambia el modo, el PIN se interpreta según ese modo
        val stop = AppSettings().forcePlan(RemoteOverrides(forceMode = ForceMode.STOPWATCH), pin = "0342")
        assertEquals(42, stop.stopCentis)
    }

    @Test fun modeAndPhoneSettingsSurviveRoundTrip() {
        val store = SettingsStore(MemoryStore())
        assertEquals(AppMode.NORMAL, store.load().appMode)
        store.save(AppSettings(appMode = AppMode.PIN, pinDigitsPerLap = 1))
        assertEquals(AppMode.PIN, store.load().appMode)
        assertEquals(1, store.load().pinDigitsPerLap)

        val zone = Zone(0.1f, 0.2f, 0.3f, 0.1f)
        store.savePhone(PhoneSettings(iconShape = IconShape.NONE).withBox("homeIcon", zone).withBox("padDots", null))
        val phone = store.loadPhone()
        assertEquals(IconShape.NONE, phone.iconShape)
        assertEquals(zone, phone.box(Specs.homeIcon))
        assertNull(phone.box(Specs.padDots))

        // Volver a los valores por defecto borra lo guardado
        store.savePhone(PhoneSettings())
        assertEquals(Specs.homeIcon.default, store.loadPhone().box(Specs.homeIcon))
    }
}
