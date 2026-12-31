package com.chronix.ui

import com.chronix.domain.ForceMode
import com.chronix.domain.StopSubmode

/** Cómo arranca el efecto: predicción escrita en los ajustes ([NORMAL]) o tecleada como PIN en el móvil falso ([PIN]). */
enum class AppMode { NORMAL, PIN }

/** Máximo de dígitos que admite el PIN; los que sobren se ignoran. */
const val PIN_MAX_DIGITS = 24

/**
 * Convierte el PIN tecleado en una capa de valores (misma forma que la remota de Magic Friends), según el modo de forzaje
 * vigente. Solo rellena los valores; el modo, «forzar en» y el submodo siguen siendo los de los ajustes.
 * - Por vueltas: [digitsPerLap] dígitos por vuelta (`031292` = 03, 12, 92; un dígito suelto al final vale como 0X).
 * - Cronómetro, solo centésimas: los dos últimos dígitos.
 * - Cronómetro, contador completo: `MMSScc` alineado a la derecha (`031292` = 03:12,92).
 * Un PIN vacío no cambia nada.
 */
fun pinOverrides(pin: String, mode: ForceMode, submode: StopSubmode, digitsPerLap: Int): RemoteOverrides {
    val digits = pin.filter { it in '0'..'9' }
    if (digits.isEmpty()) return RemoteOverrides()
    if (mode == ForceMode.LAPS) {
        return RemoteOverrides(forcedCs = digits.chunked(digitsPerLap.coerceIn(1, 2)).map { it.toInt() })
    }
    if (submode == StopSubmode.CENTIS) return RemoteOverrides(stopCentis = digits.takeLast(2).toInt())
    val full = digits.takeLast(6).padStart(6, '0')
    val cs = full.substring(0, 2).toLong() * 6000 + full.substring(2, 4).toLong() * 100 + full.substring(4).toLong()
    return RemoteOverrides(stopFullCs = cs.coerceAtMost(STOP_FULL_CS_MAX))
}
