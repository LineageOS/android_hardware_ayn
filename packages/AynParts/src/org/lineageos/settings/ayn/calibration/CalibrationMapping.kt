/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.ayn.calibration

object CalibrationMapping {
    /**
     * Applies calibration to a raw axis value, returning -1.0..1.0. Anything inside the deadzone
     * snaps to 0; outside it ramps linearly, saturating over the outermost 10% like the kernel.
     * Hardware axes run opposite to screen, so the value is negated.
     */
    fun mapAxis(raw: Int, cal: AxisCalibration): Float {
        val centered = -(raw - cal.center)
        if (kotlin.math.abs(centered) <= cal.deadzone) return 0f

        return if (centered < 0) {
            val range = (cal.max - cal.center - cal.deadzone).coerceAtLeast(1)
            val adjusted = centered + cal.deadzone
            (adjusted.toFloat() / outer(range)).coerceIn(-1f, 0f)
        } else {
            val range = (cal.center - cal.min - cal.deadzone).coerceAtLeast(1)
            val adjusted = centered - cal.deadzone
            (adjusted.toFloat() / outer(range)).coerceIn(0f, 1f)
        }
    }

    private fun outer(range: Int): Int = (range - range / 10).coerceAtLeast(1)

    fun mapTrigger(raw: Int, cal: TriggerCalibration): Float {
        val range = (cal.max - cal.min).coerceAtLeast(1)
        return ((cal.max - raw).toFloat() / range).coerceIn(0f, 1f)
    }

    /** Quick normalization using kernel defaults, for the live visualizer. */
    fun normalizeAxis(raw: Int): Float {
        return (-raw.toFloat() / CalibrationConstants.DEFAULT_STICK_MAX).coerceIn(-1f, 1f)
    }

    fun normalizeTrigger(raw: Int): Float {
        val range = CalibrationConstants.DEFAULT_HAT_MAX - CalibrationConstants.DEFAULT_HAT_MIN
        return ((CalibrationConstants.DEFAULT_HAT_MAX - raw).toFloat() / range).coerceIn(0f, 1f)
    }
}
