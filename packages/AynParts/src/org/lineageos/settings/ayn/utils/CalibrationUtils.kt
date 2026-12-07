/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.ayn.utils

object CalibrationUtils {
    private const val SYSFS_TRIGGERS_TYPE_PATH =
        "/sys/class/moorechip-joystick/joystick/triggers_type"

    val hasAnalogTriggers: Boolean = NodeUtils.read(SYSFS_TRIGGERS_TYPE_PATH)?.trim() == "analog"
}
