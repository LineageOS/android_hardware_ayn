/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.ayn.calibration

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import org.lineageos.settings.ayn.utils.NodeUtils

class CalibrationSampler {
    fun samples(): Flow<CalibrationSample> = flow {
        while (currentCoroutineContext().isActive) {
            val sample = poll()
            if (sample != null) {
                emit(sample)
            }
            delay(CalibrationConstants.POLL_INTERVAL_MS)
        }
    }

    private fun poll(): CalibrationSample? {
        val raw = NodeUtils.read(CalibrationConstants.SYSFS_RAW_PATH) ?: return null
        return CalibrationSample.fromRawString(raw)
    }
}
