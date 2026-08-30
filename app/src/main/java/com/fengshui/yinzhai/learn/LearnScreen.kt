package com.fengshui.yinzhai.learn

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fengshui.yinzhai.FengShuiApp

private val TERMS = listOf(
    "峦头(形势)" to "看得见的山形水势:龙、穴、砂、水、向五要素的形态吉凶。",
    "理气" to "用阴阳五行、八卦、二十四山、元运等推算方位吉凶的体系。",
    "龙" to "蜿蜒而来的山脉地势,是「气」的运行通道;坟后方为来龙方向(玄武)。",
    "穴" to "真龙气脉凝聚之点,即坟位所在;忌低洼积水、童断石过独。",
    "砂" to "穴场周围的山丘高地。左为青龙,右为白虎,前为朱雀(案山),后为玄武。",
    "四象" to "青龙、白虎、朱雀、玄武四方的护砂格局,宜环抱有情、高低相称。",
    "水口" to "水流(或道路)离开穴场的去处。三合四大局以水口定局。",
    "明堂" to "坟前的平缓空间,宜宽窄适中、能聚气;忌旷荡无收或逼窄。",
    "二十四山" to "罗盘把周天 360° 分为 24 山,每山 15°,由十二地支、八干、四维卦组成。",
    "坐向" to "碑面朝向为「向」,其正反为「坐」,如坐北向南称「子山午向」。",
    "空亡" to "坐向压在两卦交界(大空亡)或两山交界(小空亡)上,气落界缝,立向大忌。",
    "兼向" to "立向偏向本山一侧。兼多少度各派不一,过度则犯阴阳差错。",
    "三合四大局" to "申子辰水局、亥卯未木局、寅午戌火局、巳酉丑金局,以水口所在定局。",
    "长生十二宫" to "长生、沐浴、冠带、临官、帝旺、衰、病、死、墓、绝、胎、养,描述气之盛衰周期。",
    "拨砂" to "用罗盘人盘中针测砂峰方位,以坐山五行与砂峰五行论生克定吉凶。",
    "食神砂/旺砂/财砂" to "砂生坐山为食神砂,砂同坐山为旺砂,坐山克砂为财砂,三者皆吉。",
    "泄砂/煞砂" to "坐山生砂为泄砂(耗),砂克坐山为煞砂(凶)。",
    "黄泉" to "特定立向忌特定方见水,如丙向忌巽方水;口诀「庚丁坤上是黄泉…」。",
    "八煞" to "坐山所属卦各有忌方:「坎龙坤兔震山猴,巽鸡乾马兑蛇头,艮虎离猪为八煞」。",
    "分金" to "每山 15° 再细分(如 120 分金,每份 3°),用于立向的精细刻度。",
)

@Composable
fun LearnScreen(app: FengShuiApp) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("术语", "二十四山", "四大局十二宫", "流派与分歧")
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("百科", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        TabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
        }
        Spacer(Modifier.height(8.dp))
        when (tab) {
            0 -> TermsTab()
            1 -> MountainsTab(app)
            2 -> PalacesTab(app)
            3 -> SchoolsTab(app)
        }
    }
}

@Composable
private fun TermsTab() {
    LazyColumn {
        items(TERMS.size) { i ->
            val (term, desc) = TERMS[i]
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text(term, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Text(desc, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun MountainsTab(app: FengShuiApp) {
    LazyColumn {
        item {
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("山", Modifier.width(44.dp), fontWeight = FontWeight.Bold)
                Text("角度", Modifier.width(120.dp), fontWeight = FontWeight.Bold)
                Text("卦", Modifier.width(44.dp), fontWeight = FontWeight.Bold)
                Text("五行", fontWeight = FontWeight.Bold)
            }
        }
        items(app.ruleBook.mountains.size) { i ->
            val m = app.ruleBook.mountains[i]
            Row(Modifier.padding(vertical = 2.dp)) {
                Text(m.name, Modifier.width(44.dp))
                Text(String.format("%.1f–%.1f", m.from, m.to), Modifier.width(120.dp))
                Text(m.trigram, Modifier.width(44.dp))
                Text(m.element)
            }
        }
    }
}

@Composable
private fun PalacesTab(app: FengShuiApp) {
    val juNames = app.ruleBook.threeHarmony.palaces.keys.toList()
    val pal12 = listOf("长生", "沐浴", "冠带", "临官", "帝旺", "衰", "病", "死", "墓", "绝", "胎", "养")
    LazyColumn(Modifier.horizontalScroll(rememberScrollState())) {
        item {
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("宫位", Modifier.width(52.dp), fontWeight = FontWeight.Bold)
                juNames.forEach { ju ->
                    Text(ju, Modifier.width(64.dp), fontWeight = FontWeight.Bold)
                }
            }
        }
        items(pal12.size) { i ->
            val palace = pal12[i]
            Row(Modifier.padding(vertical = 2.dp)) {
                Text(palace, Modifier.width(52.dp))
                juNames.forEach { ju ->
                    val ju = app.ruleBook.threeHarmony.palaces[ju]!!
                    Text(ju.ordered.first { it.first == palace }.second.joinToString(""), Modifier.width(64.dp))
                }
            }
        }
    }
}

@Composable
private fun SchoolsTab(app: FengShuiApp) {
    LazyColumn {
        item {
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("派系分歧说明", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "本 App 采用「峦头 + 三合」主流简化规则:拨砂默认正五行,四大局以水口正库定局,水法用阳局顺布。同一名目各派细则不一(如宿度五行拨砂、阴阳顺逆水法、可兼表、分金对宫),结论若有出入属正常,重要事项请线下列位复核。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("规则库待扩展项", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    app.ruleBook.todo.forEach { Text("· $it", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}
