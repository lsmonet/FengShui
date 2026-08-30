package com.fengshui.yinzhai.report

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fengshui.core.AnalysisResult
import com.fengshui.core.Finding
import com.fengshui.yinzhai.ui.severityLabel

/** 报告渲染(详情页与独立报告页共用) */
@Composable
fun ReportContent(result: AnalysisResult, disclaimer: String) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("总分 ${result.score}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    listOfNotNull(
                        result.sittingFacingLabel,
                        result.juName?.let { "$it" },
                        "评级 ${result.grade}(${result.gradeLabel})",
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))

        result.findings.forEach { f -> FindingCard(f) }

        if (result.findings.isEmpty()) {
            Text("无触发项(数据不足时请补充测量)", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        Text(disclaimer, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun FindingCard(f: Finding) {
    val (container, content) = when {
        f.isBonus -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        f.isInfo -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        f.severity >= 3 -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        f.severity == 2 -> Color(0xFFFFF0DC) to Color(0xFF6B3E10)
        else -> Color(0xFFFFF8E1) to Color(0xFF6B5D10)
    }
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = {}, label = { Text(severityLabel(f)) })
                Spacer(Modifier.padding(2.dp))
                Text(f.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text("依据:${f.basis}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(2.dp))
            Text(f.explanation, style = MaterialTheme.typography.bodyMedium)
            f.remedy?.let {
                Spacer(Modifier.height(2.dp))
                Text("化解参考:$it", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** 独立报告页(带分享) */
@Composable
fun ReportScreen(result: AnalysisResult?, siteName: String, disclaimer: String) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        if (result == null) {
            Text("报告生成中…")
            return
        }
        ReportContent(result, disclaimer)
        Spacer(Modifier.height(12.dp))
        val context = LocalContext.current
        Button(
            onClick = {
                val text = buildString {
                    appendLine("【阴宅分析报告】$siteName")
                    appendLine("总分 ${result.score} · 评级 ${result.grade}(${result.gradeLabel})")
                    result.sittingFacingLabel?.let { appendLine("坐向:$it") }
                    result.juName?.let { appendLine("水局:$it") }
                    appendLine()
                    result.findings.forEach { f ->
                        appendLine("[${severityLabel(f)}] ${f.title}")
                        appendLine("  依据:${f.basis}")
                        appendLine("  ${f.explanation}")
                        f.remedy?.let { appendLine("  化解:$it") }
                        appendLine()
                    }
                    appendLine(disclaimer)
                }
                context.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text.toString())
                        },
                        "分享报告",
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("导出/分享报告")
        }
    }
}
