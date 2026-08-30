package com.fengshui.yinzhai.compass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fengshui.yinzhai.FengShuiApp

/** 独立罗盘页(底部标签):实时读数 + 锁定查看 */
@Composable
fun CompassScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as FengShuiApp
    val sensor = remember { CompassSensor(context) }
    val state by sensor.state.collectAsState()
    var locked by remember { mutableStateOf<Double?>(null) }

    DisposableEffect(Unit) {
        sensor.start()
        onDispose { sensor.stop() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        if (!state.hasRotationSensor) {
            Card {
                Text(
                    "本机缺少旋转矢量传感器,无法测向。",
                    Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            CompassDial(
                bearingDeg = state.bearing,
                modifier = Modifier.fillMaxSize(),
                ruleBook = app.ruleBook,
                lockedDeg = locked,
            )
        }
        Spacer(Modifier.height(12.dp))
        // 传感器状态提示
        val warnings = buildList {
            if (!state.accurate) add("罗盘精度不足:请拿稳手机画 8 字校准")
            if (state.interference) add("检测到磁场异常:附近可能有金属/电线,读数不可信")
            if (!state.level) add("请尽量保持手机水平(当前倾斜 %.0f°)".format(state.tiltDeg))
        }
        warnings.forEach {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(2.dp))
        }
        Spacer(Modifier.height(8.dp))
        BearingInfoPanel(locked ?: state.bearing, app.ruleBook)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            Button(onClick = { locked = state.bearing }) { Text("锁定读数") }
            OutlinedButton(onClick = { locked = null }) { Text("继续测量") }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "使用提示:站在碑前约 1~2 米,手机背面对准碑面并保持水平,等盘面稳定后锁定。罗盘默认用磁北,与传统罗盘一致;真北切换见设置。",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
