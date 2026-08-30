package com.fengshui.core

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 引擎输出 ↔ JSON 往返:App 持久化 findingsJson 依赖此序列化稳定性 */
class SerializationTest {

    private val json = Json { ignoreUnknownKeys = true }

    private val rules by lazy { RuleBook.fromJson(File("../rules/sanhe-rules.json").readText(Charsets.UTF_8)) }

    @Test
    fun analysisResultRoundTrip() {
        val input = GraveInput(
            facingAngle = 180.0,
            waterExitAngle = 120.0,
            waterInAngle = 325.0,
            peaks = listOf(PeakAngle("辰方土堆", 120.0), PeakAngle("后山", 350.0)),
            checklist = mapOf("L4" to true, "S2" to false, "M1" to true),
        )
        val result = SanHeEngine.analyze(input, rules)

        val encoded = json.encodeToString(result)
        val decoded = json.decodeFromString<AnalysisResult>(encoded)

        assertEquals(result.score, decoded.score)
        assertEquals(result.grade, decoded.grade)
        assertEquals(result.gradeLabel, decoded.gradeLabel)
        assertEquals(result.sittingFacingLabel, decoded.sittingFacingLabel)
        assertEquals(result.juName, decoded.juName)
        assertEquals(result.findings.size, decoded.findings.size)
        // 逐条字段一致
        result.findings.zip(decoded.findings).forEach { (a, b) ->
            assertEquals(a.ruleId, b.ruleId)
            assertEquals(a.title, b.title)
            assertEquals(a.severity, b.severity)
            assertEquals(a.isBonus, b.isBonus)
            assertEquals(a.isInfo, b.isInfo)
            assertEquals(a.basis, b.basis)
            assertEquals(a.explanation, b.explanation)
            assertEquals(a.remedy, b.remedy)
        }
    }

    @Test
    fun graveInputChecklistOnlyWorkflow() {
        // 峦头-only 工作流(未测任何角度)也应产出可序列化结果
        val result = SanHeEngine.analyze(
            GraveInput(checklist = mapOf("W1" to true, "L4" to true, "S6" to true)),
            rules,
        )
        assertTrue(result.findings.any { it.ruleId == "FORM-W1" && it.severity == 3 })
        assertTrue(result.findings.any { it.ruleId == "LQ-NO-FACING" && it.isInfo })
        val decoded = json.decodeFromString<AnalysisResult>(json.encodeToString(result))
        assertEquals(result.findings.size, decoded.findings.size)
    }
}
