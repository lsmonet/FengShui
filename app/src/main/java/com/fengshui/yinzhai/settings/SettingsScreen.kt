package com.fengshui.yinzhai.settings

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fengshui.yinzhai.FengShuiApp

@Composable
fun SettingsScreen(app: FengShuiApp) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("fengshui_settings", Context.MODE_PRIVATE) }
    var useTrueNorth by remember { mutableStateOf(prefs.getBoolean("useTrueNorth", false)) }
    var declination by remember { mutableStateOf(prefs.getFloat("declination", 0f).let { if (it == 0f) "" else it.toString() }) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("设置", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("使用真北", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "关闭时按磁北显示,与传统罗盘一致;开启后加磁偏角修正为真北。",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(checked = useTrueNorth, onCheckedChange = {
                        useTrueNorth = it
                        prefs.edit().putBoolean("useTrueNorth", it).apply()
                    })
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = declination,
                    onValueChange = { v ->
                        declination = v
                        v.toFloatOrNull()?.let { prefs.edit().putFloat("declination", it).apply() }
                    },
                    label = { Text("当地磁偏角(度,东偏为正)") },
                    enabled = useTrueNorth,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("规则库", style = MaterialTheme.typography.titleSmall)
                Text(
                    "版本 v${app.ruleBook.version} · 流派:${app.ruleBook.school} · 峦头规则 ${app.ruleBook.formRules.size} 条",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))
        Text("免责声明", style = MaterialTheme.typography.titleSmall)
        Text(
            app.ruleBook.disclaimer
                ?: "传统文化知识整理,仅供研究参考,不构成任何决策依据。",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
