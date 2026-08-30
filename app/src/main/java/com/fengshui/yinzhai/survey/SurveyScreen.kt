package com.fengshui.yinzhai.survey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fengshui.core.FormRule
import com.fengshui.yinzhai.compass.BearingInfoPanel
import com.fengshui.yinzhai.compass.CompassDial

private val STEP_TITLES = listOf("① 测坐向", "② 测水口(去水)", "③ 测来水", "④ 测砂峰", "⑤ 峦头清单", "⑥ 档案信息")

@Composable
fun SurveyScreen(vm: SurveyViewModel, onDone: (Long) -> Unit) {
    val state by vm.state.collectAsState()
    val compassState by vm.compass.state.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(STEP_TITLES[state.step], style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.weight(1f))
            Text("第 ${state.step + 1}/6 步", style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(8.dp))

        Box(Modifier.weight(1f)) {
            when (state.step) {
                0 -> MeasureStep(
                    compassState = compassState,
                    ruleBook = vm.ruleBook,
                    locked = state.facingAngle,
                    hint = "站在碑前 1~2 米,手机背面对准碑面,保持水平,稳定后按「锁定」。",
                    onLock = vm::lockFacing,
                    onClear = vm::clearFacing,
                )
                1 -> MeasureStep(
                    compassState = compassState,
                    ruleBook = vm.ruleBook,
                    locked = state.waterExitAngle,
                    hint = "走到水流/道路离开坟地的方向测一次(水口定局的关键)。没有明显水路可跳过。",
                    onLock = vm::lockWaterExit,
                    onClear = vm::clearWaterExit,
                    optional = true,
                )
                2 -> MeasureStep(
                    compassState = compassState,
                    ruleBook = vm.ruleBook,
                    locked = state.waterInAngle,
                    hint = "回到坟前,测水流/道路「来」的方向。",
                    onLock = vm::lockWaterIn,
                    onClear = vm::clearWaterIn,
                    optional = true,
                )
                3 -> PeaksStep(vm, compassState)
                4 -> ChecklistStep(vm)
                5 -> ProfileStep(vm, state, onDone)
            }
        }

        Spacer(Modifier.weight(1f))
        Row {
            OutlinedButton(onClick = vm::back, enabled = state.step > 0) { Text("上一步") }
            Spacer(Modifier.width(8.dp))
            if (state.step < 5) {
                Button(onClick = vm::next) { Text("下一步") }
            }
        }
    }
}

@Composable
private fun MeasureStep(
    compassState: com.fengshui.yinzhai.compass.CompassSensor.State,
    ruleBook: com.fengshui.core.RuleBook,
    locked: Double?,
    hint: String,
    onLock: () -> Unit,
    onClear: () -> Unit,
    optional: Boolean = false,
) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(hint, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            CompassDial(
                bearingDeg = compassState.bearing,
                modifier = Modifier.fillMaxSize(),
                ruleBook = ruleBook,
                lockedDeg = locked,
            )
        }
        Spacer(Modifier.height(8.dp))
        BearingInfoPanel(locked ?: compassState.bearing, ruleBook)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (locked == null) {
                Button(onClick = onLock) { Text(if (optional) "锁定(可跳过)" else "锁定") }
            } else {
                OutlinedButton(onClick = onClear) { Text("重新测") }
                AssistChip(onClick = {}, label = { Text("已锁定") })
            }
        }
    }
}

@Composable
private fun PeaksStep(vm: SurveyViewModel, compassState: com.fengshui.yinzhai.compass.CompassSensor.State) {
    var label by remember { mutableStateOf("") }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Text("环顾四周,对每个明显的山峰/高地/高建筑:正对其方向后输入名称并锁定。", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().aspectRatio(1.4f), contentAlignment = Alignment.Center) {
            CompassDial(
                bearingDeg = compassState.bearing,
                modifier = Modifier.fillMaxSize(),
                ruleBook = vm.ruleBook,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("名称,如:后山") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                vm.addPeak(label)
                label = ""
            }) { Text("锁定\n添加") }
        }
        Spacer(Modifier.height(8.dp))
        val state by vm.state.collectAsState()
        state.peaks.forEachIndexed { i, p ->
            Card(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                    Text("${p.label}  %.1f°".format(p.angle), Modifier.weight(1f))
                    TextButton(onClick = { vm.removePeak(i) }) { Text("删除") }
                }
            }
        }
    }
}

private val CATEGORY_LABELS = mapOf(
    "dragon" to "龙与穴场",
    "point" to "龙与穴场",
    "sand" to "四象(砂)",
    "water" to "水与明堂",
    "mingtang" to "水与明堂",
    "modern" to "现代形煞",
)

@Composable
private fun ChecklistStep(vm: SurveyViewModel) {
    val state by vm.state.collectAsState()
    val grouped = vm.ruleBook.formRules.groupBy { CATEGORY_LABELS[it.category] ?: "其他" }
    LazyColumn {
        grouped.forEach { (cat, rules) ->
            item(key = "hdr-$cat") {
                Text(
                    cat,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
            }
            items(rules, key = { it.id }) { rule ->
                ChecklistRow(rule, state.checklist[rule.id] ?: false) { vm.toggleCheck(rule.id) }
            }
        }
    }
}

@Composable
private fun ChecklistRow(rule: FormRule, checked: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(rule.name, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.width(6.dp))
                FilterChip(
                    selected = false,
                    onClick = {},
                    label = { Text(if (rule.severity >= 3) "大凶" else if (rule.severity == 2) "凶" else "小忌") },
                )
            }
            Text(rule.question, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ProfileStep(vm: SurveyViewModel, state: SurveyState, onDone: (Long) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        OutlinedTextField(
            value = state.name,
            onValueChange = { v -> vm.update { it.copy(name = v) } },
            label = { Text("坟地名称") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = state.buriedYear,
            onValueChange = { v -> vm.update { it.copy(buriedYear = v) } },
            label = { Text("下葬/立碑年份(可选)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = state.deceasedName,
            onValueChange = { v -> vm.update { it.copy(deceasedName = v) } },
            label = { Text("先人名讳(可选)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = state.deceasedBirthYear,
            onValueChange = { v -> vm.update { it.copy(deceasedBirthYear = v) } },
            label = { Text("先人生年(仙命,可选)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = state.notes,
            onValueChange = { v -> vm.update { it.copy(notes = v) } },
            label = { Text("备注(可选)") },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { vm.saveAndAnalyze { siteId, _ -> onDone(siteId) } },
            enabled = !state.saving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.saving) {
                CircularProgressIndicator(Modifier.width(20.dp).height(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text("保存并生成分析报告")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "结论仅供传统文化研究参考,不构成任何决策依据。",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
