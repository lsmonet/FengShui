package com.fengshui.yinzhai.survey

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fengshui.core.AnalysisResult
import com.fengshui.core.GraveInput
import com.fengshui.core.PeakAngle
import com.fengshui.core.SanHeEngine
import com.fengshui.yinzhai.FengShuiApp
import com.fengshui.yinzhai.compass.CompassSensor
import com.fengshui.yinzhai.data.ChecklistAnswerEntity
import com.fengshui.yinzhai.data.GraveSiteEntity
import com.fengshui.yinzhai.data.MeasurementEntity
import com.fengshui.yinzhai.data.ReportRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class StoredPeak(val label: String, val angle: Double)

data class SurveyState(
    val step: Int = 0,
    val name: String = "",
    val facingAngle: Double? = null,
    val waterExitAngle: Double? = null,
    val waterInAngle: Double? = null,
    val peaks: List<StoredPeak> = emptyList(),
    val checklist: Map<String, Boolean> = emptyMap(),
    val buriedYear: String = "",
    val deceasedName: String = "",
    val deceasedBirthYear: String = "",
    val notes: String = "",
    val saving: Boolean = false,
    val savedSiteId: Long? = null,
)

/** 采集向导:6 步现场数据录入 + 保存 + 引擎分析 */
class SurveyViewModel(app: Application) : AndroidViewModel(app) {

    private val fsApp = app as FengShuiApp
    val ruleBook = fsApp.ruleBook

    val compass = CompassSensor(app)

    private val _state = MutableStateFlow(SurveyState(checklist = ruleBook.formRules.associate { it.id to false }))
    val state: StateFlow<SurveyState> = _state.asStateFlow()

    init {
        compass.start()
    }

    fun update(transform: (SurveyState) -> SurveyState) {
        _state.value = transform(_state.value)
    }

    fun lockFacing() { update { it.copy(facingAngle = it.facingAngle ?: compass.state.value.bearing) } }
    fun clearFacing() { update { it.copy(facingAngle = null) } }

    fun lockWaterExit() { update { it.copy(waterExitAngle = it.waterExitAngle ?: compass.state.value.bearing) } }
    fun clearWaterExit() { update { it.copy(waterExitAngle = null) } }

    fun lockWaterIn() { update { it.copy(waterInAngle = it.waterInAngle ?: compass.state.value.bearing) } }
    fun clearWaterIn() { update { it.copy(waterInAngle = null) } }

    fun addPeak(label: String) {
        val angle = compass.state.value.bearing
        update { it.copy(peaks = it.peaks + StoredPeak(label.ifBlank { "砂峰${it.peaks.size + 1}" }, angle)) }
    }

    fun removePeak(index: Int) { update { it.copy(peaks = it.peaks.filterIndexed { i, _ -> i != index }) } }

    fun toggleCheck(ruleId: String) {
        update { it.copy(checklist = it.checklist + (ruleId to !(it.checklist[ruleId] ?: false))) }
    }

    fun next() { update { it.copy(step = (it.step + 1).coerceAtMost(5)) } }
    fun back() { update { it.copy(step = (it.step - 1).coerceAtLeast(0)) } }

    /** 保存全部数据并运行分析,完成后回调 (siteId, result) */
    fun saveAndAnalyze(onDone: (Long, AnalysisResult) -> Unit) {
        val s = _state.value
        _state.value = s.copy(saving = true)
        viewModelScope.launch(Dispatchers.IO) {
            val peaksJson = Json.encodeToString(s.peaks)
            val siteId = fsApp.db.dao().insertSite(
                GraveSiteEntity(
                    name = s.name.ifBlank { "未命名坟地" },
                    facingAngle = s.facingAngle,
                    waterExitAngle = s.waterExitAngle,
                    waterInAngle = s.waterInAngle,
                    peaksJson = peaksJson,
                    buriedYear = s.buriedYear.toIntOrNull(),
                    deceasedName = s.deceasedName.ifBlank { null },
                    deceasedBirthYear = s.deceasedBirthYear.toIntOrNull(),
                    notes = s.notes,
                ),
            )
            // 原始测量记录(留档)
            listOfNotNull(
                s.facingAngle?.let { MeasurementEntity(siteId = siteId, type = "FACING", angle = it) },
                s.waterExitAngle?.let { MeasurementEntity(siteId = siteId, type = "WATER_EXIT", angle = it) },
                s.waterInAngle?.let { MeasurementEntity(siteId = siteId, type = "WATER_IN", angle = it) },
            ).forEach { fsApp.db.dao().insertMeasurement(it) }
            s.peaks.forEach {
                fsApp.db.dao().insertMeasurement(MeasurementEntity(siteId = siteId, type = "PEAK", angle = it.angle, label = it.label))
            }
            fsApp.db.dao().insertAnswers(
                s.checklist.filterValues { it }.map { ChecklistAnswerEntity(siteId = siteId, ruleId = it.key, checked = true) },
            )

            val result = SanHeEngine.analyze(toGraveInput(s), ruleBook)
            fsApp.db.dao().insertReport(
                ReportRecordEntity(
                    siteId = siteId,
                    score = result.score,
                    grade = result.grade,
                    gradeLabel = result.gradeLabel,
                    findingsJson = Json.encodeToString(result),
                ),
            )
            _state.value = _state.value.copy(saving = false, savedSiteId = siteId)
            viewModelScope.launch(Dispatchers.Main) { onDone(siteId, result) }
        }
    }

    fun toGraveInput(s: SurveyState) = GraveInput(
        facingAngle = s.facingAngle,
        waterExitAngle = s.waterExitAngle,
        waterInAngle = s.waterInAngle,
        peaks = s.peaks.map { PeakAngle(it.label, it.angle) },
        checklist = s.checklist.filterValues { it },
    )

    override fun onCleared() {
        compass.stop()
        super.onCleared()
    }
}
