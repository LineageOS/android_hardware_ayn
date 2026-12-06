/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.ayn.joystick

import android.content.Context
import androidx.preference.PreferenceManager
import org.lineageos.settings.ayn.utils.NodeUtils

object CalibrationPersistence {
    fun save(context: Context, data: CalibrationData): Boolean {
        val str = data.toSysfsString()
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit().putString(JoystickConstants.PREF_KEY_CALIBRATION, str).apply()
        return NodeUtils.write(JoystickConstants.SYSFS_CALIBRATION_PATH, withKernelTriggers(str))
    }

    fun load(context: Context): CalibrationData? {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val str = prefs.getString(JoystickConstants.PREF_KEY_CALIBRATION, null) ?: return null
        return CalibrationData.fromSysfsString(str)
    }

    fun restoreOnBoot(context: Context) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val calStr = prefs.getString(JoystickConstants.PREF_KEY_CALIBRATION, null)

        if (calStr != null && CalibrationData.fromSysfsString(calStr) != null) {
            NodeUtils.write(JoystickConstants.SYSFS_CALIBRATION_PATH, withKernelTriggers(calStr))
        }
    }

    // Keep the kernel's trigger calibration, only the sticks are calibrated here
    private fun withKernelTriggers(cal: String): String {
        val kernel =
            NodeUtils.read(JoystickConstants.SYSFS_CALIBRATION_PATH)?.split(":") ?: return cal
        val fields = cal.trim().split(":")
        if (kernel.size != fields.size || fields.size != STICK_FIELDS + TRIGGER_FIELDS) return cal
        return (fields.take(STICK_FIELDS) + kernel.drop(STICK_FIELDS)).joinToString(":")
    }

    private const val STICK_FIELDS = 16
    private const val TRIGGER_FIELDS = 4
}
