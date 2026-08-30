package com.fengshui.core

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 加载真实规则库文件 rules/sanhe-rules.json 做校验,
 * 保证数据文件、文档与引擎三者一致。
 */
class RuleBookTest {

    private val rules: RuleBook by lazy {
        RuleBook.fromJson(File("../rules/sanhe-rules.json").readText(Charsets.UTF_8))
    }

    @Test
    fun loadsRealRuleFile() {
        assertTrue(rules.mountains.size == 24)
        assertTrue(rules.formRules.size >= 27)
        assertEquals(4, rules.threeHarmony.palaces.size)
        assertEquals(4, rules.yellowSprings.rules.size)
        assertEquals(8, rules.eightSha.rules.size)
    }

    @Test
    fun mountainLookup_cardinals() {
        assertEquals("子", rules.mountainOf(0.0)?.name)
        assertEquals("卯", rules.mountainOf(90.0)?.name)
        assertEquals("午", rules.mountainOf(180.0)?.name)
        assertEquals("酉", rules.mountainOf(270.0)?.name)
    }

    @Test
    fun mountainLookup_diagonalsAndEdges() {
        assertEquals("艮", rules.mountainOf(45.0)?.name)
        assertEquals("巽", rules.mountainOf(135.0)?.name)
        assertEquals("坤", rules.mountainOf(225.0)?.name)
        assertEquals("乾", rules.mountainOf(315.0)?.name)
        // 边界内
        assertEquals("壬", rules.mountainOf(345.0)?.name)
        assertEquals("癸", rules.mountainOf(15.0)?.name)
        // 跨 0° 环绕
        assertEquals("子", rules.mountainOf(359.9)?.name)
        assertEquals("子", rules.mountainOf(0.1)?.name)
        assertEquals("子", rules.mountainOf(352.6)?.name)
        assertEquals("壬", rules.mountainOf(352.4)?.name)
        // 7.4° 在子山区间 [352.5, 7.5) 内,山界线在 7.5°
        assertEquals("子", rules.mountainOf(7.4)?.name)
        assertEquals("癸", rules.mountainOf(7.6)?.name)
        // 负角度归一化
        assertEquals("子", rules.mountainOf(-1.0)?.name)
        assertEquals("亥", rules.mountainOf(-30.0)?.name)
    }

    @Test
    fun trigramSectors() {
        // 坎=壬子癸, 艮=丑艮寅, 震=甲卯乙, 巽=辰巽巳, 离=丙午丁, 坤=未坤申, 兑=庚酉辛, 乾=戌乾亥
        assertEquals("坎", rules.trigramOfMountain("壬"))
        assertEquals("坎", rules.trigramOfMountain("癸"))
        assertEquals("艮", rules.trigramOfMountain("丑"))
        assertEquals("艮", rules.trigramOfMountain("寅"))
        assertEquals("震", rules.trigramOfMountain("乙"))
        assertEquals("巽", rules.trigramOfMountain("辰"))
        assertEquals("离", rules.trigramOfMountain("丙"))
        assertEquals("坤", rules.trigramOfMountain("未"))
        assertEquals("兑", rules.trigramOfMountain("辛"))
        assertEquals("乾", rules.trigramOfMountain("亥"))
    }

    @Test
    fun elementSpotChecks() {
        assertEquals("水", rules.elementOf("子"))
        assertEquals("土", rules.elementOf("艮"))
        assertEquals("木", rules.elementOf("巽"))
        assertEquals("金", rules.elementOf("乾"))
        assertEquals("火", rules.elementOf("午"))
        assertEquals("土", rules.elementOf("辰"))
        assertEquals("木", rules.elementOf("甲"))
        assertEquals("金", rules.elementOf("酉"))
    }

    @Test
    fun majorBoundaryLines_areTrigramJoints() {
        // 8 条卦界线
        val majors = listOf(22.5, 67.5, 112.5, 157.5, 202.5, 247.5, 292.5, 337.5)
        for (deg in majors) {
            val hit = rules.boundaryHit(deg)
            assertNotNull(hit, "卦界 $deg 应命中")
            assertTrue(hit.isMajor, "$deg 应为大空亡")
        }
        // 卦界标签:如 22.5 = 癸|丑
        assertEquals("癸|丑", rules.boundaryHit(22.5)?.label)
        assertEquals("亥|壬", rules.boundaryHit(337.5)?.label)
    }

    @Test
    fun minorBoundaryLines_areMountainJoints() {
        // 187.5 = 午|丁,同属离卦 → 小空亡
        val hit = rules.boundaryHit(187.5)
        assertNotNull(hit)
        assertTrue(!hit.isMajor)
        assertEquals("午|丁", hit.label)
        // 7.5 = 子|癸
        val hit2 = rules.boundaryHit(7.5)
        assertNotNull(hit2)
        assertTrue(!hit2.isMajor)
    }

    @Test
    fun notBoundary_whenCentered() {
        assertNull(rules.boundaryHit(0.0))
        assertNull(rules.boundaryHit(90.0))
        assertNull(rules.boundaryHit(180.0))
        assertNull(rules.boundaryHit(45.0))
    }

    @Test
    fun waterExitMapping() {
        assertEquals("水局", rules.threeHarmony.waterExitMapping["乙辰"])
        assertEquals("火局", rules.threeHarmony.waterExitMapping["辛戌"])
        assertEquals("金局", rules.threeHarmony.waterExitMapping["癸丑"])
        assertEquals("木局", rules.threeHarmony.waterExitMapping["丁未"])
        assertNull(rules.threeHarmony.waterExitMapping["午"])
    }

    @Test
    fun palaceTables_coverAll24MountainsPerJu() {
        for ((juName, ju) in rules.threeHarmony.palaces) {
            val covered = ju.ordered.flatMap { it.second }
            assertEquals(24, covered.size, "$juName 应覆盖24山")
            assertEquals(24, covered.toSet().size, "$juName 山不应重复")
            // 长生宫必须含 growth 山
            assertTrue(ju.changSheng.contains(ju.growth), "$juName 长生宫应含长生山${ju.growth}")
        }
    }

    @Test
    fun waterJuPalace_growthSequence() {
        // 水局:长生坤申 → 沐浴庚酉 → … → 墓乙辰,顺时针每宫推进两山
        val ju = rules.threeHarmony.palaces["水局"]!!
        assertEquals(listOf("坤", "申"), ju.changSheng)
        assertEquals(listOf("庚", "酉"), ju.muYu)
        assertEquals(listOf("壬", "子"), ju.diWang)
        assertEquals(listOf("乙", "辰"), ju.mu)
        assertEquals("申", ju.growth)
        // 火局墓在辛戌
        assertEquals(listOf("辛", "戌"), rules.threeHarmony.palaces["火局"]!!.mu)
        // 木局墓在丁未
        assertEquals(listOf("丁", "未"), rules.threeHarmony.palaces["木局"]!!.mu)
        // 金局墓在癸丑
        assertEquals(listOf("癸", "丑"), rules.threeHarmony.palaces["金局"]!!.mu)
    }
}
