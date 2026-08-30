package com.fengshui.core

import kotlinx.serialization.Serializable

/** 一次砂峰测量:label 为现场标注(如"后山"、"右前方高楼") */
data class PeakAngle(val label: String, val angle: Double)

/** 引擎输入:现场采集的全部数据 */
data class GraveInput(
    val facingAngle: Double? = null,      // 碑面朝向(向)
    val waterExitAngle: Double? = null,   // 去水/去路方向(水口)
    val waterInAngle: Double? = null,     // 来水/来路方向
    val peaks: List<PeakAngle> = emptyList(),
    val checklist: Map<String, Boolean> = emptyMap(),  // formRules[].id -> 是否命中
)

/** 单条结论。severity: 3=大凶 2=凶 1=小忌; isBonus=吉象加分; isInfo=数据缺失/提示,不影响评分 */
@Serializable
data class Finding(
    val ruleId: String,
    val title: String,
    val severity: Int = 0,
    val isBonus: Boolean = false,
    val isInfo: Boolean = false,
    val basis: String,
    val explanation: String,
    val remedy: String? = null,
)

@Serializable
data class AnalysisResult(
    val facingMountain: String? = null,
    val sittingMountain: String? = null,
    val sittingFacingLabel: String? = null,  // 如 "子山午向"
    val sittingTrigram: String? = null,
    val juName: String? = null,              // 四大局局名
    val findings: List<Finding> = emptyList(),
    val score: Int = 0,
    val grade: String = "",
    val gradeLabel: String = "",
)

/**
 * 三合理气 + 峦头清单分析引擎。
 * 纯 Kotlin,无任何 Android 依赖,全部判定可单元测试。
 */
object SanHeEngine {

    fun analyze(input: GraveInput, rules: RuleBook): AnalysisResult {
        val findings = mutableListOf<Finding>()
        var facingName: String? = null
        var sittingName: String? = null
        var trigram: String? = null

        // ---------- 1. 坐向:空亡 + 兼向 ----------
        val facing = input.facingAngle
        if (facing == null) {
            findings += Finding(
                "LQ-NO-FACING", "未测坐向", isInfo = true,
                basis = "缺少坐向数据",
                explanation = "理气部分(空亡/兼向/黄泉/八煞/四大局/拨砂)都需要坐向才能推算,请到现场用罗盘测量碑面朝向。",
            )
        } else {
            val fm = rules.mountainOf(facing)
            val sm = rules.mountainOf(LuopanMath.opposite(facing))
            facingName = fm?.name
            sittingName = sm?.name
            trigram = sm?.trigram

            val hit = rules.boundaryHit(facing)
            if (hit != null) {
                findings += if (hit.isMajor) Finding(
                    "LQ-EMPTY-MAJOR", "坐向犯大空亡(出卦)", 3,
                    basis = "朝向 ${fmt(facing)}° 恰在卦界线 ${fmt(hit.degree)}°(${hit.label})上",
                    explanation = "两卦交界为「大空亡」,气落界缝,立向大忌。",
                    remedy = "调整碑向,避开卦界线。",
                ) else Finding(
                    "LQ-EMPTY-MINOR", "坐向犯小空亡(骑缝)", 3,
                    basis = "朝向 ${fmt(facing)}° 恰在两山界线 ${fmt(hit.degree)}°(${hit.label})上",
                    explanation = "同卦两山交界为「小空亡(龟甲空亡)」,骑缝无气。",
                    remedy = "调整碑向,避开山界线。",
                )
            } else if (fm != null) {
                val offset = LuopanMath.angularDiff(facing, fm.center)
                findings += if (offset > rules.inclination.jianDeg) Finding(
                    "LQ-INCL-SEVERE", "兼线过度", 2,
                    basis = "朝向偏离${fm.name}山中心 ${fmt(offset)}°,超过 ${rules.inclination.jianDeg}°",
                    explanation = "兼线过度则阴阳差错,渐近出卦,为立向之忌。",
                    remedy = "回正至本山中心 ±${fmt(rules.inclination.zhengDeg)}° 以内。",
                ) else if (offset > rules.inclination.zhengDeg) Finding(
                    "LQ-INCL-JIAN", "立向兼线", 1,
                    basis = "朝向偏离${fm.name}山中心 ${fmt(offset)}°(${fmt(rules.inclination.zhengDeg)}°~${fmt(rules.inclination.jianDeg)}°)",
                    explanation = "属兼向。可兼与否需查「可兼不可兼表」,各派版本不一,建议复核。",
                    remedy = null,
                ) else Finding(
                    "LQ-INCL-OK", "立向纯正", isBonus = true,
                    basis = "朝向居${fm.name}山正中 ±${fmt(offset)}°",
                    explanation = "正向不兼,气脉清纯。",
                )
            }
        }

        // ---------- 2. 黄泉煞(以向论,需有水) ----------
        if (facingName != null && (input.waterInAngle != null || input.waterExitAngle != null)) {
            for (ys in rules.yellowSprings.rules) {
                if (facingName in ys.facings) {
                    val forbid = ys.forbiddenWaterMountain
                    val hitIn = input.waterInAngle?.let { rules.mountainOf(it)?.name == forbid } == true
                    val hitOut = input.waterExitAngle?.let { rules.mountainOf(it)?.name == forbid } == true
                    if (hitIn || hitOut) {
                        val which = listOfNotNull(
                            if (hitIn) "来水" else null,
                            if (hitOut) "去水" else null,
                        ).joinToString("、")
                        findings += Finding(
                            "LQ-YELLOW-SPRING", "犯杀人黄泉(${facingName}向见${forbid}方水)", 3,
                            basis = "${facingName}向忌${forbid}方水,实测${which}在${forbid}方",
                            explanation = "口诀:「${rules.yellowSprings.verse ?: ""}」。黄泉方见水为大凶。(同组合另有救贫黄泉之说,去水反吉,派系分歧,请复核)",
                            remedy = "调整立向或改水路,避开${forbid}方见水。",
                        )
                    }
                }
            }
        }

        // ---------- 3. 八煞(坐卦忌方:水或砂冲射) ----------
        if (trigram != null) {
            val forbid = rules.eightSha.rules.firstOrNull { it.sittingTrigram == trigram }?.forbiddenMountain
            if (forbid != null) {
                val hits = mutableListOf<String>()
                input.waterInAngle?.let { if (rules.mountainOf(it)?.name == forbid) hits += "来水" }
                input.waterExitAngle?.let { if (rules.mountainOf(it)?.name == forbid) hits += "去水" }
                input.peaks.forEach { p ->
                    if (rules.mountainOf(p.angle)?.name == forbid) hits += "砂峰[${p.label}]"
                }
                if (hits.isNotEmpty()) {
                    findings += Finding(
                        "LQ-EIGHT-SHA", "坐${trigram}卦犯八煞(${forbid}方)", 2,
                        basis = "坐${trigram}卦忌${forbid}方;命中:${hits.joinToString("、")}",
                        explanation = "「坎龙坤兔震山猴,巽鸡乾马兑蛇头,艮虎离猪为八煞。」煞方见水或砂冲为凶。",
                        remedy = "规避煞方冲射,或调向。",
                    )
                }
            }
        }

        // ---------- 4. 四大局(水口定局 + 长生十二宫) ----------
        var juName: String? = null
        val exit = input.waterExitAngle
        if (exit == null) {
            findings += Finding(
                "LQ-NO-EXIT", "未测水口", isInfo = true,
                basis = "缺少去水方向",
                explanation = "三合四大局以水口(去水)定局,建议到现场测水流或道路走离的方向。",
            )
        } else {
            val exitM = rules.mountainOf(exit)
            juName = exitM?.name?.let { rules.waterExitJu(it) }
            val wj = rules.threeHarmony.waterJudgment
            if (juName == null) {
                findings += Finding(
                    "LQ-JU-NONSTANDARD", "水口不在四正库", isInfo = true,
                    basis = "去水在${exitM?.name ?: "?"}山,非乙辰/辛戌/癸丑/丁未四库",
                    explanation = "非正库水口涉及借库、绝位去水等变格,本引擎按标准四大局判定,请人工复核。",
                )
            } else {
                val ju = rules.threeHarmony.palaces[juName]!!
                val exitPalace = exitM?.name?.let { ju.palaceOf(it) }
                val inPalace = input.waterInAngle?.let { w ->
                    rules.mountainOf(w)?.name?.let { ju.palaceOf(it) }
                }
                if (exitPalace != null) {
                    when {
                        wj.badOut.contains(exitPalace) -> findings += Finding(
                            "LQ-OUT-BAD", "去水冲生旺(${exitPalace}宫)", 3,
                            basis = "水口${exitM?.name}→定$juName;去水落在${exitPalace}宫(生旺之位)",
                            explanation = "水从长生/临官/帝旺方去,冲破旺气,为大凶。",
                            remedy = "复核水口方位,或调整收水方式。",
                        )
                        wj.goodOut.contains(exitPalace) -> findings += Finding(
                            "LQ-OUT-GOOD", "去水合法(${exitPalace}宫)", isBonus = true,
                            basis = "水口${exitM?.name}→定$juName;去水落在${exitPalace}宫(吉去之位)",
                            explanation = "水从衰病死墓绝胎方去,合法度,气有所收。",
                        )
                    }
                }
                if (inPalace != null) {
                    val inM = rules.mountainOf(input.waterInAngle!!)?.name
                    when {
                        wj.badIn.contains(inPalace) -> findings += Finding(
                            "LQ-IN-BAD", "死绝水来(${inPalace}宫)", 2,
                            basis = "来水${inM}落在$juName 的${inPalace}宫",
                            explanation = "病死亡绝之方来水为凶水入堂。",
                            remedy = null,
                        )
                        wj.goodIn.contains(inPalace) -> findings += Finding(
                            "LQ-IN-GOOD", "生旺水来(${inPalace}宫)", isBonus = true,
                            basis = "来水${inM}落在$juName 的${inPalace}宫",
                            explanation = "长生临官帝旺方来水,旺气入堂。",
                        )
                    }
                }
            }
        }

        // ---------- 5. 拨砂(坐山五行 vs 砂峰五行) ----------
        val sitElem = sittingName?.let { rules.elementOf(it) }
        if (sitElem != null) {
            if (input.peaks.isEmpty()) {
                findings += Finding(
                    "LQ-NO-PEAKS", "未测砂峰", isInfo = true,
                    basis = "周围无砂峰数据",
                    explanation = "四周如有明显山峰/高地/高建筑,建议逐个测方位以验砂法生克。",
                )
            } else {
                var xieCount = 0
                for (p in input.peaks) {
                    val pm = rules.mountainOf(p.angle) ?: continue
                    val pe = pm.element
                    val rel = relationOf(sitElem, pe)
                    val relSpec = rules.shaAnalysis.relations.firstOrNull { it.relation == rel }
                    val relName = relSpec?.name ?: "?"
                    val verdict = relSpec?.verdict ?: ""
                    when {
                        verdict == "凶" -> findings += Finding(
                            "LQ-SHA-SAND", "煞砂:[${p.label}]${pm.name}方", 2,
                            basis = "${pm.name}方砂峰[${p.label}]五行属$pe,克坐山$sittingName(属$sitElem) → $relName",
                            explanation = "砂克坐山为煞砂,主凶。",
                            remedy = "宜培土植树化解,或复核该砂方位。",
                        )
                        verdict == "半吉" -> {
                            xieCount++
                            findings += Finding(
                                "LQ-XIE-SAND-ONE", "泄砂:[${p.label}]${pm.name}方", isBonus = false, isInfo = true,
                                basis = "${pm.name}方砂峰[${p.label}]五行属$pe,受坐山(属$sitElem)所生 → $relName",
                                explanation = "我生者为泄,单处尚可,多处则泄气太过。",
                            )
                        }
                        else -> findings += Finding(
                            "LQ-GOOD-SAND", "$relName:[${p.label}]${pm.name}方", isBonus = true,
                            basis = "${pm.name}方砂峰[${p.label}]五行属$pe vs 坐山$sittingName(属$sitElem) → $relName($verdict)",
                            explanation = "${relName}为吉砂。",
                        )
                    }
                }
                if (xieCount >= rules.shaAnalysis.aggregate.xieSandAlert) {
                    findings += Finding(
                        "LQ-XIE-SAND-MANY", "泄砂过多($xieCount 处)", 1,
                        basis = "坐山所生之砂达 $xieCount 处",
                        explanation = "泄气太过,主消耗。",
                    )
                }
            }
        }

        // ---------- 6. 峦头检查清单 ----------
        for (r in rules.formRules) {
            if (input.checklist[r.id] == true) {
                findings += Finding(
                    "FORM-${r.id}", r.name, r.severity,
                    basis = r.question,
                    explanation = r.explanation,
                    remedy = r.remedy,
                )
            }
        }

        // ---------- 7. 评分 ----------
        val sc = rules.scoring
        var score = sc.base
        findings.forEach { f ->
            if (!f.isBonus && !f.isInfo) score -= sc.penalty[f.severity.toString()] ?: 0
        }
        val bonusCount = findings.count { it.isBonus }
        score += minOf(bonusCount * sc.bonusPerGoodFinding, sc.bonusCap)
        score = score.coerceIn(sc.clamp.first(), sc.clamp.last())
        val grade = sc.grades.firstOrNull { score >= it.min } ?: sc.grades.last()

        return AnalysisResult(
            facingMountain = facingName,
            sittingMountain = sittingName,
            sittingFacingLabel = if (sittingName != null && facingName != null) "${sittingName}山${facingName}向" else null,
            sittingTrigram = trigram,
            juName = juName,
            findings = findings,
            score = score,
            grade = grade.grade,
            gradeLabel = grade.label,
        )
    }

    /**
     * 拨砂生克关系。默认正五行:
     * 相生:木→火→土→金→水→木;相克:木克土,土克水,水克火,火克金,金克木。
     */
    fun relationOf(sitting: String, sand: String): String = when {
        sitting == sand -> "same"
        generates(sand, sitting) -> "sandGrowsSitting"        // 砂生坐 → 食神砂
        generates(sitting, sand) -> "sittingGrowsSand"        // 坐生砂 → 泄砂
        overcomes(sand, sitting) -> "sandOvercomesSitting"    // 砂克坐 → 煞砂
        else -> "sittingOvercomesSand"                        // 坐克砂 → 财砂
    }

    private fun generates(a: String, b: String) =
        (a == "木" && b == "火") || (a == "火" && b == "土") || (a == "土" && b == "金") ||
            (a == "金" && b == "水") || (a == "水" && b == "木")

    private fun overcomes(a: String, b: String) =
        (a == "木" && b == "土") || (a == "土" && b == "水") || (a == "水" && b == "火") ||
            (a == "火" && b == "金") || (a == "金" && b == "木")

    private fun fmt(d: Double): String {
        val n = LuopanMath.norm(d)
        return if (n == n.toLong().toDouble()) n.toLong().toString() else String.format("%.1f", n)
    }
}
