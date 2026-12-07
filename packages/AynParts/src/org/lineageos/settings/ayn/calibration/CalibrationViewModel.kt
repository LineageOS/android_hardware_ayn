/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.ayn.calibration

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CalibrationViewModel(application: Application) : AndroidViewModel(application) {
    private val sampler = CalibrationSampler()
    private var engine = CalibrationEngine()

    private val _uiState = MutableStateFlow(CalibrationUiState())
    val uiState: StateFlow<CalibrationUiState> = _uiState.asStateFlow()

    private var samplingJob: Job? = null
    private var readyCheckJob: Job? = null

    fun setMode(mode: CalibrationMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun startCalibration() {
        engine = CalibrationEngine()
        startPhase(
            when (_uiState.value.mode) {
                CalibrationMode.Joysticks -> CalibrationPhase.Center
                CalibrationMode.Triggers -> CalibrationPhase.TriggerLeft
            }
        )
    }

    fun advancePhase() {
        when (_uiState.value.phase) {
            CalibrationPhase.Center -> {
                engine.finalizeCenters()
                startPhase(CalibrationPhase.RangeLeft)
            }
            CalibrationPhase.RangeLeft -> startPhase(CalibrationPhase.RangeRight)
            CalibrationPhase.RangeRight -> startPhase(CalibrationPhase.DeadzoneLeft)
            CalibrationPhase.DeadzoneLeft -> startPhase(CalibrationPhase.DeadzoneRight)
            CalibrationPhase.DeadzoneRight -> finishCalibration()
            CalibrationPhase.TriggerLeft -> startPhase(CalibrationPhase.TriggerRight)
            CalibrationPhase.TriggerRight -> finishCalibration()
            else -> {}
        }
    }

    private fun finishCalibration() {
        stopJobs()
        val base = CalibrationPersistence.current(getApplication())
        val result =
            when (_uiState.value.mode) {
                CalibrationMode.Joysticks -> engine.buildJoystickResult(base)
                CalibrationMode.Triggers -> engine.buildTriggerResult(base)
            }
        _uiState.update { it.copy(phase = CalibrationPhase.Test, calibrationData = result) }
        startTestSampling()
    }

    fun acceptCalibration() {
        val data = _uiState.value.calibrationData ?: return
        CalibrationPersistence.save(getApplication(), data)
    }

    fun retryCalibration() {
        stopJobs()
        engine = CalibrationEngine()
        _uiState.value = CalibrationUiState(mode = _uiState.value.mode)
    }

    fun cancel() {
        stopJobs()
    }

    private fun startPhase(phase: CalibrationPhase) {
        stopJobs()

        val minDuration =
            when (phase) {
                CalibrationPhase.Center -> CalibrationConstants.PHASE_CENTER_MIN_DURATION_MS
                CalibrationPhase.RangeLeft,
                CalibrationPhase.RangeRight -> CalibrationConstants.PHASE_RANGE_MIN_DURATION_MS
                CalibrationPhase.DeadzoneLeft,
                CalibrationPhase.DeadzoneRight ->
                    CalibrationConstants.PHASE_DEADZONE_MIN_DURATION_MS
                CalibrationPhase.TriggerLeft,
                CalibrationPhase.TriggerRight -> CalibrationConstants.PHASE_RANGE_MIN_DURATION_MS
                else -> 0L
            }

        _uiState.update { it.copy(phase = phase, readyToAdvance = false) }

        if (minDuration > 0) {
            startSampling(phase)
            startReadyCheck(phase, minDuration)
        }
    }

    private fun startReadyCheck(phase: CalibrationPhase, minDurationMs: Long) {
        readyCheckJob =
            viewModelScope.launch {
                delay(minDurationMs) // let the user read the instructions first

                while (true) {
                    val ready =
                        when (phase) {
                            CalibrationPhase.Center -> engine.isCenterReady()
                            CalibrationPhase.RangeLeft -> engine.isRangeLeftReady()
                            CalibrationPhase.RangeRight -> engine.isRangeRightReady()
                            CalibrationPhase.DeadzoneLeft -> engine.isDeadzoneLeftReady()
                            CalibrationPhase.DeadzoneRight -> engine.isDeadzoneRightReady()
                            CalibrationPhase.TriggerLeft -> engine.isTriggerLeftReady()
                            CalibrationPhase.TriggerRight -> engine.isTriggerRightReady()
                            else -> false
                        }
                    if (ready) {
                        _uiState.update { it.copy(readyToAdvance = true) }
                        break
                    }
                    delay(200L)
                }
            }
    }

    private fun startSampling(phase: CalibrationPhase) {
        samplingJob =
            viewModelScope.launch {
                sampler.samples().collect { sample ->
                    _uiState.update { it.copy(currentSample = sample) }
                    when (phase) {
                        CalibrationPhase.Center -> engine.addCenterSample(sample)
                        CalibrationPhase.RangeLeft -> engine.addRangeLeftSample(sample)
                        CalibrationPhase.RangeRight -> engine.addRangeRightSample(sample)
                        CalibrationPhase.DeadzoneLeft -> engine.addDeadzoneLeftSample(sample)
                        CalibrationPhase.DeadzoneRight -> engine.addDeadzoneRightSample(sample)
                        CalibrationPhase.TriggerLeft -> engine.addTriggerLeftSample(sample)
                        CalibrationPhase.TriggerRight -> engine.addTriggerRightSample(sample)
                        else -> {}
                    }
                }
            }
    }

    private fun startTestSampling() {
        val data = _uiState.value.calibrationData ?: return
        samplingJob =
            viewModelScope.launch {
                sampler.samples().collect { sample ->
                    _uiState.update {
                        it.copy(
                            currentSample = sample,
                            mappedLeftX = CalibrationMapping.mapAxis(sample.leftX, data.leftX),
                            mappedLeftY = CalibrationMapping.mapAxis(sample.leftY, data.leftY),
                            mappedRightX = CalibrationMapping.mapAxis(sample.rightX, data.rightX),
                            mappedRightY = CalibrationMapping.mapAxis(sample.rightY, data.rightY),
                            mappedLeftTrigger =
                                CalibrationMapping.mapTrigger(sample.leftTrigger, data.leftTrigger),
                            mappedRightTrigger =
                                CalibrationMapping.mapTrigger(
                                    sample.rightTrigger,
                                    data.rightTrigger,
                                ),
                            rawLeftX = CalibrationMapping.normalizeAxis(sample.leftX),
                            rawLeftY = CalibrationMapping.normalizeAxis(sample.leftY),
                            rawRightX = CalibrationMapping.normalizeAxis(sample.rightX),
                            rawRightY = CalibrationMapping.normalizeAxis(sample.rightY),
                            rawLeftTrigger =
                                CalibrationMapping.normalizeTrigger(sample.leftTrigger),
                            rawRightTrigger =
                                CalibrationMapping.normalizeTrigger(sample.rightTrigger),
                        )
                    }
                }
            }
    }

    private fun stopJobs() {
        samplingJob?.cancel()
        readyCheckJob?.cancel()
        samplingJob = null
        readyCheckJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopJobs()
    }
}
