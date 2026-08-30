package com.fengshui.yinzhai.archive

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fengshui.yinzhai.FengShuiApp
import com.fengshui.yinzhai.report.ReportContent
import com.fengshui.yinzhai.ui.peaksCount
import com.fengshui.yinzhai.ui.sittingLabel

/** 首页:坟地档案列表 */
@Composable
fun SitesScreen(app: FengShuiApp, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val vm: ArchiveViewModel = viewModel()
    val sites by vm.sites.collectAsState()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("我的坟地", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.weight(1f))
            Button(onClick = onNew) { Text("+ 现场采集") }
        }
        Spacer(Modifier.height(12.dp))
        if (sites.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("还没有坟地档案", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "到现场后点「+ 现场采集」,按向导用罗盘测坐向、水口、砂峰,勾选峦头检查项,自动生成分析报告。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        LazyColumn {
            items(sites, key = { it.id }) { site ->
                ElevatedCard(onClick = { onOpen(site.id) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(site.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val label = sittingLabel(app.ruleBook, site.facingAngle)
                        Text(
                            listOfNotNull(
                                label ?: "未测坐向",
                                "水口${"%.0f".format(site.waterExitAngle)}°".takeIf { site.waterExitAngle != null },
                                site.buriedYear?.let { "$it 年葬" },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

/** 档案详情:基本信息 + 测量记录 + 最新报告 */
@Composable
fun SiteDetailScreen(
    app: FengShuiApp,
    siteId: Long,
    onBack: () -> Unit,
) {
    val vm: ArchiveViewModel = viewModel()
    val detail by vm.detail.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(siteId) { vm.loadDetail(siteId) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { confirmDelete = true }) { Text("删除", color = MaterialTheme.colorScheme.error) }
        }
        val d = detail ?: return
        Text(d.site.name, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            listOfNotNull(
                sittingLabel(app.ruleBook, d.site.facingAngle) ?: "未测坐向",
                d.site.waterExitAngle?.let { "去水 %.1f°".format(it) },
                d.site.waterInAngle?.let { "来水 %.1f°".format(it) },
                "${peaksCount(d.site.peaksJson)} 处砂峰",
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
        )
        if (d.site.notes.isNotBlank()) {
            Text(d.site.notes, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        if (d.result == null) {
            Text("还没有分析报告", style = MaterialTheme.typography.bodyMedium)
        } else {
            ReportContent(result = d.result, disclaimer = app.ruleBook.disclaimer ?: "")
        }
        Spacer(Modifier.weight(1f))
        Row {
            Button(onClick = { vm.reanalyze(siteId) { vm.loadDetail(siteId) } }, modifier = Modifier.weight(1f)) {
                Text("重新分析")
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "测量记录 ${d.measurements.size} 条 · 数据仅供传统文化研究参考",
            style = MaterialTheme.typography.bodySmall,
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除档案?") },
            text = { Text("将删除该坟地的测量数据与分析报告,不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete(siteId) { onBack() }
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
        )
    }
}
