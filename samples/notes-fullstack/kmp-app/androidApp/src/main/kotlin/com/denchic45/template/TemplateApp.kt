package com.denchic45.template

import android.app.Application
import android.content.pm.ApplicationInfo
import co.touchlab.kermit.Logger
import co.touchlab.kermit.koin.KermitKoinLogger
import com.denchic45.template.core.di.appModules
import com.denchic45.template.core.util.initLogging
import com.denchic45.template.data.sync.SyncManager
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TemplateApp : Application() {
    override fun onCreate() {
        super.onCreate()

        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        initLogging(isDebug = isDebug)

        val koinApp = startKoin {
            androidContext(this@TemplateApp)
            logger(KermitKoinLogger(Logger.withTag("koin")))
            modules(appModules)
        }

        koinApp.koin.get<SyncManager>()
    }
}
