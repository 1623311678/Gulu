package com.gulu.app

import android.app.Application
import com.facebook.react.PackageList
import com.facebook.react.ReactApplication
import com.facebook.react.ReactHost
import com.facebook.react.ReactNativeApplicationEntryPoint.loadReactNative
import com.facebook.react.defaults.DefaultReactHost.getDefaultReactHost
import com.gulu.app.audio.FakeAudioEngine
import com.gulu.app.bridge.GuluPackage
import com.gulu.app.session.FakeTransport
import com.gulu.app.session.SessionController
import com.gulu.app.session.SessionHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class GuluApplication : Application(), ReactApplication {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val reactHost: ReactHost by lazy {
        getDefaultReactHost(
            context = applicationContext,
            packageList = PackageList(this).packages.apply { add(GuluPackage()) },
        )
    }

    override fun onCreate() {
        super.onCreate()
        val controller = SessionController(FakeAudioEngine(), appScope)
        SessionHolder.install(controller)
        FakeTransport(controller, appScope).attach()
        loadReactNative(this)
    }
}
