package com.fengshui.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * 规则库数据模型,与 rules/sanhe-rules.json 对应。
 * 二十四山/四大局/黄泉/八煞/拨砂/峦头清单/评分权重全部由此驱动。
 */
@Serializable
data class RuleBook(
    val version: String = "",
    val school: String = "",
    val disclaimer: String? = null,
    @SerialName("mountains24") val mountains: List<MountainSpec> = emptyList(),
    @SerialName("emptyWang") val emptyWang: EmptyWang = EmptyWang(),
    val inclination: Inclination = Inclination(),
    @SerialName("threeHarmony") val threeHarmony: ThreeHarmony = ThreeHarmony(),
    @SerialName("yellowSprings") val yellowSprings: YellowSprings = YellowSprings(),
    @SerialName("eightSha") val eightSha: EightSha = EightSha(),
    @SerialName("shaAnalysis") val shaAnalysis: ShaAnalysis = ShaAnalysis(),
    @SerialName("formRules") val formRules: List<FormRule> = emptyList(),
    val scoring: Scoring = Scoring(),
    val todo: List<String> = emptyList(),
) {

    // ---------- 查询 ----------

    private val byName: Map<String, MountainSpec> by lazy { mountains.associateBy { it.name } }

    /** 度数 → 所在之山(处理子山跨 0°) */
    fun mountainOf(deg: Double): MountainSpec? {
        val d = LuopanMath.norm(deg)
        return mountains.firstOrNull { m ->
            val f = LuopanMath.norm(m.from)
            val t = LuopanMath.norm(m.to)
            if (f < t) d >= f && d < t else d >= f || d < t
        }
    }

    fun mountainNamed(name: String): MountainSpec? = byName[name]

    fun elementOf(mountainName: String): String? = byName[mountainName]?.element

    /**
     * 水口所在之山 → 四大局。waterExitMapping 的键为两字宫位名(如"乙辰"),
     * 单山命中其一即定局(水口在乙或辰 → 水局)。
     */
    fun waterExitJu(mountainName: String): String? =
        threeHarmony.waterExitMapping.entries.firstOrNull { mountainName in it.key }?.value

    fun trigramOfMountain(mountainName: String): String? = byName[mountainName]?.trigram

    /**
     * 坐向是否压在山界线上(空亡)。
     * 返回 (界线度数, 界线标注, 是否大空亡/卦界),不压线返回 null。
     */
    fun boundaryHit(deg: Double): BoundaryHit? {
        val tol = emptyWang.boundaryToleranceDeg
        var best: BoundaryHit? = null
        var bestDiff = tol
        for (b in boundaries) {
            val diff = LuopanMath.angularDiff(deg, b.degree)
            if (diff <= bestDiff) {
                bestDiff = diff
                best = b
            }
        }
        return best
    }

    private val boundaries: List<BoundaryHit> by lazy {
        val majorByDeg = emptyWang.majorLines.lines
            .zip(emptyWang.majorLines.pairs) { deg, label -> LuopanMath.norm(deg) to label }
            .toMap()
        mountains.map { m ->
            val deg = LuopanMath.norm(m.from)
            val major = majorByDeg.keys.any { LuopanMath.angularDiff(it, deg) < 0.01 }
            val label = if (major) majorByDeg.entries
                .first { LuopanMath.angularDiff(it.key, deg) < 0.01 }.value
            else {
                // 相邻两山:本山的起点界,邻山为"上一山|本山"
                val idx = mountains.indexOf(m)
                val prev = mountains[(idx - 1 + mountains.size) % mountains.size]
                "${prev.name}|${m.name}"
            }
            BoundaryHit(deg, label, major)
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun fromJson(text: String): RuleBook = json.decodeFromString(serializer(), text)
    }
}

@Serializable
data class BoundaryHit(
    val degree: Double,
    val label: String,      // 如 "癸|丑"
    val isMajor: Boolean,   // true=卦界(大空亡)
)

@Serializable
data class MountainSpec(
    val name: String,
    val from: Double,
    val to: Double,
    val center: Double,
    val trigram: String,
    val element: String,
)

@Serializable
data class MajorLines(
    val comment: String? = null,
    val lines: List<Double> = emptyList(),
    val pairs: List<String> = emptyList(),
)

@Serializable
data class EmptyWang(
    @SerialName("boundaryToleranceDeg") val boundaryToleranceDeg: Double = 0.5,
    @SerialName("majorLines") val majorLines: MajorLines = MajorLines(),
    @SerialName("minorLines") val minorLines: String? = null,
)

@Serializable
data class Inclination(
    val comment: String? = null,
    @SerialName("zhengDeg") val zhengDeg: Double = 3.0,
    @SerialName("jianDeg") val jianDeg: Double = 6.0,
    @SerialName("keJianTable") val keJianTable: JsonElement? = null,
)

/** 一局的长生十二宫,每宫辖两山 */
@Serializable
data class JuPalace(
    val sanHe: String = "",
    val growth: String = "",
    @SerialName("长生") val changSheng: List<String> = emptyList(),
    @SerialName("沐浴") val muYu: List<String> = emptyList(),
    @SerialName("冠带") val guanDai: List<String> = emptyList(),
    @SerialName("临官") val linGuan: List<String> = emptyList(),
    @SerialName("帝旺") val diWang: List<String> = emptyList(),
    @SerialName("衰") val shuai: List<String> = emptyList(),
    @SerialName("病") val bing: List<String> = emptyList(),
    @SerialName("死") val si: List<String> = emptyList(),
    @SerialName("墓") val mu: List<String> = emptyList(),
    @SerialName("绝") val jue: List<String> = emptyList(),
    @SerialName("胎") val tai: List<String> = emptyList(),
    @SerialName("养") val yang: List<String> = emptyList(),
) {
    val ordered: List<Pair<String, List<String>>>
        get() = listOf(
            "长生" to changSheng, "沐浴" to muYu, "冠带" to guanDai, "临官" to linGuan,
            "帝旺" to diWang, "衰" to shuai, "病" to bing, "死" to si,
            "墓" to mu, "绝" to jue, "胎" to tai, "养" to yang,
        )

    fun palaceOf(mountain: String): String? = ordered.firstOrNull { mountain in it.second }?.first
}

@Serializable
data class ThreeHarmony(
    val comment: String? = null,
    @SerialName("waterExitMapping") val waterExitMapping: Map<String, String> = emptyMap(),
    @SerialName("palaces") val palaces: Map<String, JuPalace> = emptyMap(),
    @SerialName("waterJudgment") val waterJudgment: WaterJudgment = WaterJudgment(),
)

@Serializable
data class WaterJudgment(
    @SerialName("goodInPalaces") val goodIn: List<String> = emptyList(),
    @SerialName("goodOutPalaces") val goodOut: List<String> = emptyList(),
    @SerialName("badOutPalaces") val badOut: List<String> = emptyList(),
    @SerialName("badInPalaces") val badIn: List<String> = emptyList(),
)

@Serializable
data class YellowSprings(
    val comment: String? = null,
    val verse: String? = null,
    val rules: List<YellowSpringRule> = emptyList(),
)

@Serializable
data class YellowSpringRule(
    val facings: List<String> = emptyList(),
    @SerialName("forbiddenWaterMountain") val forbiddenWaterMountain: String = "",
)

@Serializable
data class EightSha(
    val comment: String? = null,
    val rules: List<EightShaRule> = emptyList(),
)

@Serializable
data class EightShaRule(
    @SerialName("sittingTrigram") val sittingTrigram: String = "",
    @SerialName("forbiddenMountain") val forbiddenMountain: String = "",
)

@Serializable
data class ShaAnalysis(
    val comment: String? = null,
    @SerialName("elementSystem") val elementSystem: String = "zheng",
    val relations: List<ShaRelation> = emptyList(),
    val aggregate: ShaAggregate = ShaAggregate(),
)

@Serializable
data class ShaRelation(val relation: String = "", val name: String = "", val verdict: String = "")

@Serializable
data class ShaAggregate(
    @SerialName("shaSandAlert") val shaSandAlert: Int = 1,
    @SerialName("xieSandAlert") val xieSandAlert: Int = 3,
)

@Serializable
data class FormRule(
    val id: String,
    val category: String,
    val name: String,
    val severity: Int,
    val question: String,
    val explanation: String,
    val remedy: String? = null,
)

@Serializable
data class Scoring(
    val base: Int = 100,
    val penalty: Map<String, Int> = emptyMap(),
    @SerialName("bonusPerGoodFinding") val bonusPerGoodFinding: Int = 5,
    @SerialName("bonusCap") val bonusCap: Int = 10,
    val clamp: List<Int> = listOf(0, 100),
    val grades: List<Grade> = emptyList(),
)

@Serializable
data class Grade(val min: Int, val grade: String, val label: String)
