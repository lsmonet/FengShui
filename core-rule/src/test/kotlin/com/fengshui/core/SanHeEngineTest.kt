package com.fengshui.core

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SanHeEngineTest {

    private val rules: RuleBook by lazy {
        RuleBook.fromJson(File("../rules/sanhe-rules.json").readText(Charsets.UTF_8))
    }

    // ---------- 拨砂生克 ----------

    @Test
    fun shaRelations() {
        // 坐山属水(子)
        assertEquals("same", SanHeEngine.relationOf("水", "水"))                 // 旺砂
        assertEquals("sandGrowsSitting", SanHeEngine.relationOf("水", "金"))     // 金生水 → 食神砂
        assertEquals("sittingGrowsSand", SanHeEngine.relationOf("水", "木"))     // 水生木 → 泄砂
        assertEquals("sandOvercomesSitting", SanHeEngine.relationOf("水", "土")) // 土克水 → 煞砂
        assertEquals("sittingOvercomesSand", SanHeEngine.relationOf("水", "火")) // 水克火 → 财砂
        // 坐山属金(乾)
        assertEquals("sandGrowsSitting", SanHeEngine.relationOf("金", "土"))
        assertEquals("sandOvercomesSitting", SanHeEngine.relationOf("金", "火"))
        // 坐山属土(坤)
        assertEquals("sittingOvercomesSand", SanHeEngine.relationOf("土", "水"))
    }

    // ---------- 空亡 ----------

    @Test
    fun majorEmptyWang_facing() {
        // 朝向 22.5°(癸|丑卦界) → 大空亡
        val r = SanHeEngine.analyze(GraveInput(facingAngle = 22.5), rules)
        val f = r.findings.firstOrNull { it.ruleId == "LQ-EMPTY-MAJOR" }
        assertNotNull(f)
        assertEquals(3, f.severity)
    }

    @Test
    fun minorEmptyWang_facing() {
        // 朝向 187.5°(午|丁山界) → 小空亡
        val r = SanHeEngine.analyze(GraveInput(facingAngle = 187.5), rules)
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-EMPTY-MINOR" })
        assertNull(r.findings.firstOrNull { it.ruleId == "LQ-EMPTY-MAJOR" })
    }

    @Test
    fun cleanFacing_noEmptyWang() {
        val r = SanHeEngine.analyze(GraveInput(facingAngle = 180.0), rules)
        assertNull(r.findings.firstOrNull { it.ruleId == "LQ-EMPTY-MAJOR" })
        assertNull(r.findings.firstOrNull { it.ruleId == "LQ-EMPTY-MINOR" })
        assertEquals("子山午向", r.sittingFacingLabel)
        assertEquals("坎", r.sittingTrigram)
    }

    // ---------- 兼向 ----------

    @Test
    fun inclination_bands() {
        // 偏 4° → 兼向(小忌)
        val jian = SanHeEngine.analyze(GraveInput(facingAngle = 184.0), rules)
        assertNotNull(jian.findings.firstOrNull { it.ruleId == "LQ-INCL-JIAN" })
        // 偏 6.5° → 兼线过度(凶)。不能用 187.0:距山界 187.5° 仅 0.5°,会先命中空亡
        val severe = SanHeEngine.analyze(GraveInput(facingAngle = 186.5), rules)
        assertNotNull(severe.findings.firstOrNull { it.ruleId == "LQ-INCL-SEVERE" })
        // 正中 → 立向纯正(加分)
        val clean = SanHeEngine.analyze(GraveInput(facingAngle = 180.0), rules)
        assertNotNull(clean.findings.firstOrNull { it.ruleId == "LQ-INCL-OK" })
    }

    // ---------- 四大局 ----------

    @Test
    fun waterExit_determinesJu() {
        // 坐乾向巽,水口丁未 → 木局,去水在墓宫 → 合法(加分)
        val r = SanHeEngine.analyze(
            GraveInput(facingAngle = 135.0, waterExitAngle = 210.0),
            rules,
        )
        assertEquals("乾山巽向", r.sittingFacingLabel)
        assertEquals("木局", r.juName)
        val good = r.findings.firstOrNull { it.ruleId == "LQ-OUT-GOOD" }
        assertNotNull(good)
        assertTrue(good.basis.contains("墓宫"))
    }

    @Test
    fun waterExit_flushesGrowth_isMajorBad() {
        // 坐乾向巽(乾金),水口乾亥 → 非四库?乾亥是木局长生宫,但不在 waterExitMapping(非四库)
        // → 非正库提示。改用:水口在壬子(水局帝旺宫)→ 壬子非四库 → 非正库。
        // 构造冲生旺需正库定局且去水在生旺宫,标准四大局中四库去水不落生旺,
        // 因此正库+冲生旺在 v1 规则中不可能同时发生,此处验证非正库分支。
        val r = SanHeEngine.analyze(
            GraveInput(facingAngle = 135.0, waterExitAngle = 0.0),
            rules,
        )
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-JU-NONSTANDARD" })
        assertNull(r.juName)
    }

    @Test
    fun waterIn_goodAndBad() {
        // 木局(水口丁未 210°):来水乾亥(325°) = 长生宫 → 加分
        val good = SanHeEngine.analyze(
            GraveInput(facingAngle = 135.0, waterExitAngle = 210.0, waterInAngle = 325.0),
            rules,
        )
        assertNotNull(good.findings.firstOrNull { it.ruleId == "LQ-IN-GOOD" })

        // 木局:来水巽巳(150°) = 病宫 → 凶
        val bad = SanHeEngine.analyze(
            GraveInput(facingAngle = 135.0, waterExitAngle = 210.0, waterInAngle = 150.0),
            rules,
        )
        val badF = bad.findings.firstOrNull { it.ruleId == "LQ-IN-BAD" }
        assertNotNull(badF)
        assertEquals(2, badF.severity)
        assertTrue(badF.basis.contains("病"))
    }

    // ---------- 黄泉 ----------

    @Test
    fun yellowSpring_triggered() {
        // 丙向(165°)忌巽方水;去水巽(135°) → 大凶
        val r = SanHeEngine.analyze(
            GraveInput(facingAngle = 165.0, waterExitAngle = 135.0),
            rules,
        )
        val f = r.findings.firstOrNull { it.ruleId == "LQ-YELLOW-SPRING" }
        assertNotNull(f)
        assertEquals(3, f.severity)
        assertTrue(f.title.contains("丙向"))
        assertTrue(f.title.contains("巽"))
    }

    @Test
    fun yellowSpring_notTriggeredWithoutWater() {
        val r = SanHeEngine.analyze(GraveInput(facingAngle = 165.0), rules)
        assertNull(r.findings.firstOrNull { it.ruleId == "LQ-YELLOW-SPRING" })
    }

    // ---------- 八煞 ----------

    @Test
    fun eightSha_waterAtForbidden() {
        // 坐坎(子山午向),坎忌辰;去水乙辰(120°) → 八煞
        val r = SanHeEngine.analyze(
            GraveInput(facingAngle = 180.0, waterExitAngle = 120.0),
            rules,
        )
        val f = r.findings.firstOrNull { it.ruleId == "LQ-EIGHT-SHA" }
        assertNotNull(f)
        assertEquals(2, f.severity)
        // 同时水口乙辰定水局
        assertEquals("水局", r.juName)
    }

    @Test
    fun eightSha_peakAtForbidden() {
        // 坐乾向巽,乾忌午;砂峰在午(180°)
        val r = SanHeEngine.analyze(
            GraveInput(facingAngle = 135.0, peaks = listOf(PeakAngle("高楼", 180.0))),
            rules,
        )
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-EIGHT-SHA" })
    }

    // ---------- 拨砂 ----------

    @Test
    fun sandAnalysis_verdicts() {
        // 坐乾向巽(乾金):午方火砂 → 煞砂;酉方金砂 → 旺砂;卯方木砂 → 财砂?金克木=坐克砂=财砂;
        // 壬子方水砂 → 金生水=泄砂
        val r = SanHeEngine.analyze(
            GraveInput(
                facingAngle = 135.0,
                peaks = listOf(
                    PeakAngle("午峰", 180.0),
                    PeakAngle("酉峰", 270.0),
                    PeakAngle("卯峰", 90.0),
                    PeakAngle("子峰", 0.0),
                ),
            ),
            rules,
        )
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-SHA-SAND" && it.basis.contains("午峰") })
        val wang = r.findings.firstOrNull { it.ruleId == "LQ-GOOD-SAND" && it.basis.contains("旺砂") }
        assertNotNull(wang)
        assertTrue(wang.isBonus)
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-GOOD-SAND" && it.basis.contains("财砂") })
        // 单处泄砂为信息项
        val xie = r.findings.firstOrNull { it.ruleId == "LQ-XIE-SAND-ONE" }
        assertNotNull(xie)
        assertTrue(xie.isInfo)
    }

    @Test
    fun sandAnalysis_manyXie_raisesAlert() {
        // 坐乾(金):壬子、亥、癸 三处水砂 → 泄砂 ≥3 → 汇总小忌
        val r = SanHeEngine.analyze(
            GraveInput(
                facingAngle = 135.0,
                peaks = listOf(
                    PeakAngle("子峰", 0.0),
                    PeakAngle("亥峰", 330.0),
                    PeakAngle("癸峰", 15.0),
                ),
            ),
            rules,
        )
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-XIE-SAND-MANY" })
    }

    // ---------- 峦头清单 ----------

    @Test
    fun formRules_triggered() {
        val r = SanHeEngine.analyze(
            GraveInput(checklist = mapOf("L4" to true, "S2" to true, "M1" to true)),
            rules,
        )
        assertEquals(3, r.findings.first { it.ruleId == "FORM-L4" }.severity)
        assertEquals(2, r.findings.first { it.ruleId == "FORM-S2" }.severity)
        assertEquals(2, r.findings.first { it.ruleId == "FORM-M1" }.severity)
        assertTrue(r.findings.first { it.ruleId == "FORM-L4" }.title.contains("积水"))
    }

    // ---------- 评分 ----------

    @Test
    fun scoring_penaltyAndBonus() {
        // 基础:100。一条大凶(-15)+ 一条凶(-8) = 77,乙
        val r = SanHeEngine.analyze(
            GraveInput(checklist = mapOf("L4" to true, "L5" to true)),
            rules,
        )
        assertEquals(77, r.score)
        assertEquals("乙", r.grade)

        // 加分封顶:规则库 clamp 为 [0,100],吉象只在有扣分时抵扣,满分情形仍为 100
        val r2 = SanHeEngine.analyze(
            GraveInput(
                facingAngle = 135.0,
                waterExitAngle = 210.0,
                waterInAngle = 325.0,
                peaks = listOf(PeakAngle("酉峰", 270.0), PeakAngle("戌峰", 300.0), PeakAngle("丑峰", 30.0)),
                checklist = emptyMap(),
            ),
            rules,
        )
        assertEquals(100, r2.score)
        // 同场景叠加小忌后,加分可以抵扣:加一条小忌 -3,应回到 100-3+bonus
        val r3 = SanHeEngine.analyze(
            GraveInput(
                facingAngle = 135.0,
                waterExitAngle = 210.0,
                waterInAngle = 325.0,
                peaks = listOf(PeakAngle("酉峰", 270.0)),
                checklist = mapOf("W6" to true),
            ),
            rules,
        )
        // W6(-3) 之后:99 + min(4条吉象*5, 10) = 100(钳制)
        assertEquals(100, r3.score)
    }

    @Test
    fun scoring_heavyPenalties_lowGrade() {
        // 大空亡(-15)+ L4(-15)+W1(-15)+S2/L5/L6/M1/M2(-8×5) = -85 → 15 分,丁
        val r = SanHeEngine.analyze(
            GraveInput(
                facingAngle = 22.5, // 大空亡 -15
                checklist = mapOf("L4" to true, "W1" to true, "S2" to true, "L5" to true, "L6" to true, "M1" to true, "M2" to true),
            ),
            rules,
        )
        assertEquals(15, r.score)
        assertEquals("丁", r.grade)
    }

    // ---------- 数据缺失 ----------

    @Test
    fun missingData_infoFindings() {
        val r = SanHeEngine.analyze(GraveInput(), rules)
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-NO-FACING" })
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-NO-EXIT" })
        assertTrue(r.findings.all { it.severity == 0 || !it.isInfo })
        // 全缺失 → 无扣分,满分
        assertEquals(100, r.score)
        assertEquals("甲", r.grade)
    }

    // ---------- 综合场景 ----------

    @Test
    fun fullScenario_typicalGrave() {
        // 子山午向,水口乙辰(水局,去水墓宫合法+八煞辰),来水乾亥(临官,加分),
        // 煞砂辰方土砂,峦头:积水大凶
        val r = SanHeEngine.analyze(
            GraveInput(
                facingAngle = 180.0,
                waterExitAngle = 120.0,
                waterInAngle = 325.0,
                peaks = listOf(PeakAngle("辰方土堆", 120.0)),
                checklist = mapOf("L4" to true),
            ),
            rules,
        )
        assertEquals("子山午向", r.sittingFacingLabel)
        assertEquals("水局", r.juName)
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-OUT-GOOD" })
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-IN-GOOD" })
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-EIGHT-SHA" })
        assertNotNull(r.findings.firstOrNull { it.ruleId == "LQ-SHA-SAND" })
        assertNotNull(r.findings.firstOrNull { it.ruleId == "FORM-L4" })
        // 分数:100 -15(八煞2级-8? 不,八煞 severity2=-8) -8(煞砂) -15(积水) + 10(加分cap) = 72
        // 精确计算:-8 -8 -15 + 10 = 79? 去水+来水两个 bonus → +10 cap
        // 100 - 8(eightSha) - 8(shaSand) - 15(L4) + 10 = 79
        assertEquals(79, r.score)
        assertEquals("乙", r.grade)
    }
}
