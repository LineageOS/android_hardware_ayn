/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.ayn.joystick

import org.lineageos.settings.ayn.utils.NodeUtils

object JoystickUtils {
    val hasAnalogTriggers: Boolean by lazy {
        NodeUtils.read(JoystickConstants.SYSFS_TRIGGERS_TYPE_PATH)?.trim() == "analog"
    }
}
