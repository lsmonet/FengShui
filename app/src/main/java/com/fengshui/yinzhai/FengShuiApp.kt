package com.fengshui.yinzhai

import android.app.Application
import com.fengshui.core.RuleBook
import com.fengshui.yinzhai.data.AppDatabase

class FengShuiApp : Application() {

    val db: AppDatabase by lazy { AppDatabase.build(this) }

    val ruleBook: RuleBook by lazy {
        assets.open("sanhe-rules.json").bufferedReader(Charsets.UTF_8).use {
            RuleBook.fromJson(it.readText())
        }
    }
}
