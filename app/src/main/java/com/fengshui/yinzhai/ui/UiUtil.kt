package com.fengshui.yinzhai.ui

import com.fengshui.core.LuopanMath
import com.fengshui.core.RuleBook
import com.fengshui.yinzhai.survey.StoredPeak
import kotlinx.serialization.json.Json

/** 由朝向角得出「×山×向」标签;未测返回 null */
fun sittingLabel(ruleBook: RuleBook, facingAngle: Double?): String? {
    val facing = facingAngle ?: return null
    val fm = ruleBook.mountainOf(facing) ?: return null
    val sm = ruleBook.mountainOf(LuopanMath.opposite(facing)) ?: return null
    return "${sm.name}山${fm.name}向"
}

private val peakJson = Json { ignoreUnknownKeys = true }

/** 解析 peaksJson 得砂峰数量 */
fun peaksCount(peaksJson: String): Int =
    runCatching { peakJson.decodeFromString<List<StoredPeak>>(peaksJson).size }.getOrDefault(0)

/** 严重度的展示色语义(供报告渲染) */
fun severityLabel(f: com.fengshui.core.Finding): String = when {
    f.isBonus -> "吉"
    f.isInfo -> "提示"
    f.severity >= 3 -> "大凶"
    f.severity == 2 -> "凶"
    f.severity == 1 -> "小忌"
    else -> "提示"
}
