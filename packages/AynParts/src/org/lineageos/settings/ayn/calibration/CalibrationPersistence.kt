/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.ayn.calibration

import android.content.Context
import androidx.preference.PreferenceManager
import org.lineageos.settings.ayn.utils.NodeUtils

object CalibrationPersistence {
    fun save(context: Context, data: CalibrationData): Boolean {
        val str = data.toSysfsString()
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit().putString(CalibrationConstants.PREF_KEY_CALIBRATION, str).apply()
        return NodeUtils.write(CalibrationConstants.SYSFS_CALIBRATION_PATH, str)
    }

    fun load(context: Context): CalibrationData? {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val str = prefs.getString(CalibrationConstants.PREF_KEY_CALIBRATION, null) ?: return null
        return CalibrationData.fromSysfsString(str)
    }

    fun current(context: Context): CalibrationData =
        load(context)
            ?: NodeUtils.read(CalibrationConstants.SYSFS_CALIBRATION_PATH)?.let {
                CalibrationData.fromSysfsString(it)
            }
            ?: CalibrationData.DEFAULT

    fun restoreOnBoot(context: Context) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val calStr = prefs.getString(CalibrationConstants.PREF_KEY_CALIBRATION, null)

        if (calStr != null && CalibrationData.fromSysfsString(calStr) != null) {
            NodeUtils.write(CalibrationConstants.SYSFS_CALIBRATION_PATH, calStr)
        }
    }
}
