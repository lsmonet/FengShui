package com.fengshui.yinzhai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.fengshui.core.AnalysisResult
import com.fengshui.yinzhai.archive.SiteDetailScreen
import com.fengshui.yinzhai.archive.SitesScreen
import com.fengshui.yinzhai.compass.CompassScreen
import com.fengshui.yinzhai.learn.LearnScreen
import com.fengshui.yinzhai.report.ReportScreen
import com.fengshui.yinzhai.settings.SettingsScreen
import com.fengshui.yinzhai.survey.SurveyScreen
import com.fengshui.yinzhai.survey.SurveyViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

/** 简单状态导航 */
sealed interface Dest {
    data object Sites : Dest
    data object CompassTab : Dest
    data object Learn : Dest
    data object Settings : Dest
    data object Survey : Dest
    data class Detail(val siteId: Long) : Dest
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as FengShuiApp
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = androidx.compose.ui.graphics.Color(0xFF1B3A2F),
                    secondary = androidx.compose.ui.graphics.Color(0xFF8C6A3F),
                ),
            ) {
                FengShuiNavHost(app)
            }
        }
    }
}

@Composable
fun FengShuiNavHost(app: FengShuiApp) {
    var dest by remember { mutableStateOf<Dest>(Dest.Sites) }
    val isTab = dest is Dest.Sites || dest is Dest.CompassTab || dest is Dest.Learn || dest is Dest.Settings

    Scaffold(
        bottomBar = {
            if (isTab) {
                NavigationBar {
                    NavigationBarItem(
                        selected = dest is Dest.Sites,
                        onClick = { dest = Dest.Sites },
                        icon = { Icon(Icons.Filled.Home, null) },
                        label = { Text("坟地") },
                    )
                    NavigationBarItem(
                        selected = dest is Dest.CompassTab,
                        onClick = { dest = Dest.CompassTab },
                        icon = { Icon(Icons.Filled.LocationOn, null) },
                        label = { Text("罗盘") },
                    )
                    NavigationBarItem(
                        selected = dest is Dest.Learn,
                        onClick = { dest = Dest.Learn },
                        icon = { Icon(Icons.Filled.Info, null) },
                        label = { Text("百科") },
                    )
                    NavigationBarItem(
                        selected = dest is Dest.Settings,
                        onClick = { dest = Dest.Settings },
                        icon = { Icon(Icons.Filled.Settings, null) },
                        label = { Text("设置") },
                    )
                }
            }
        },
    ) { padding ->
        androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
            when (val d = dest) {
                Dest.Sites -> SitesScreen(app, onOpen = { dest = Dest.Detail(it) }, onNew = { dest = Dest.Survey })
                Dest.CompassTab -> CompassScreen()
                Dest.Learn -> LearnScreen(app)
                Dest.Settings -> SettingsScreen(app)
                Dest.Survey -> {
                    val vm: SurveyViewModel = viewModel()
                    SurveyScreen(vm, onDone = { siteId -> dest = Dest.Detail(siteId) })
                }
                is Dest.Detail -> SiteDetailScreen(app, d.siteId, onBack = { dest = Dest.Sites })
            }
        }
    }
}

/** 兼容报告页加载(独立报告入口暂走详情页,保留此助手) */
@Composable
fun ReportLoader(app: FengShuiApp, siteId: Long) {
    var result by remember { mutableStateOf<AnalysisResult?>(null) }
    LaunchedEffect(siteId) {
        val report = app.db.dao().latestReport(siteId)
        result = report?.let {
            runCatching {
                kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                    .decodeFromString<AnalysisResult>(it.findingsJson)
            }.getOrNull()
        }
    }
    ReportScreen(result, "", app.ruleBook.disclaimer ?: "")
}
