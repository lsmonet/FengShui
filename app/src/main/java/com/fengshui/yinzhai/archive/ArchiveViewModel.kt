package com.fengshui.yinzhai.archive

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fengshui.core.AnalysisResult
import com.fengshui.core.GraveInput
import com.fengshui.core.PeakAngle
import com.fengshui.core.SanHeEngine
import com.fengshui.yinzhai.FengShuiApp
import com.fengshui.yinzhai.data.GraveSiteEntity
import com.fengshui.yinzhai.data.MeasurementEntity
import com.fengshui.yinzhai.data.ReportRecordEntity
import com.fengshui.yinzhai.survey.StoredPeak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class SiteDetail(
    val site: GraveSiteEntity,
    val measurements: List<MeasurementEntity>,
    val report: ReportRecordEntity?,
    val result: AnalysisResult?,
)

class ArchiveViewModel(app: Application) : AndroidViewModel(app) {

    private val fsApp = app as FengShuiApp
    private val dao = fsApp.db.dao()
    private val json = Json { ignoreUnknownKeys = true }

    val sites: StateFlow<List<GraveSiteEntity>> = dao.allSites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _detail = MutableStateFlow<SiteDetail?>(null)
    val detail: StateFlow<SiteDetail?> = _detail.asStateFlow()

    fun loadDetail(siteId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val site = dao.site(siteId) ?: return@launch
            val report = dao.latestReport(siteId)
            val measurements = dao.measurementsOnce(siteId)
            val result = report?.let {
                runCatching { json.decodeFromString<AnalysisResult>(it.findingsJson) }.getOrNull()
            }
            _detail.value = SiteDetail(site, measurements, report, result)
        }
    }

    fun reanalyze(siteId: Long, onDone: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val site = dao.site(siteId) ?: return@launch
            val peaks = runCatching { json.decodeFromString<List<StoredPeak>>(site.peaksJson) }.getOrDefault(emptyList())
            val checked = dao.checkedAnswers(siteId).associate { it.ruleId to true }
            val input = GraveInput(
                facingAngle = site.facingAngle,
                waterExitAngle = site.waterExitAngle,
                waterInAngle = site.waterInAngle,
                peaks = peaks.map { PeakAngle(it.label, it.angle) },
                checklist = checked,
            )
            val result = SanHeEngine.analyze(input, fsApp.ruleBook)
            dao.insertReport(
                ReportRecordEntity(
                    siteId = siteId,
                    score = result.score,
                    grade = result.grade,
                    gradeLabel = result.gradeLabel,
                    findingsJson = json.encodeToString(result),
                ),
            )
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun delete(siteId: Long, onDone: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val site = dao.site(siteId) ?: return@launch
            dao.deleteSite(site)
            withContext(Dispatchers.Main) { onDone() }
        }
    }
}
