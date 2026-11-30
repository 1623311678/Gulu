package com.gulu.app.bridge

import com.facebook.react.BaseReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.model.ReactModuleInfo
import com.facebook.react.module.model.ReactModuleInfoProvider
import com.gulu.app.specs.NativeGuluSpec

class GuluPackage : BaseReactPackage() {

    override fun getModule(
        name: String,
        reactApplicationContext: ReactApplicationContext,
    ): NativeModule? =
        if (name == NativeGuluSpec.NAME) GuluModule(reactApplicationContext) else null

    override fun getReactModuleInfoProvider(): ReactModuleInfoProvider = ReactModuleInfoProvider {
        mapOf(
            NativeGuluSpec.NAME to ReactModuleInfo(
                /* name = */ NativeGuluSpec.NAME,
                /* className = */ GuluModule::class.java.name,
                /* canOverrideExistingModule = */ false,
                /* needsEagerInit = */ false,
                /* isCxxModule = */ false,
                /* isTurboModule = */ true,
            ),
        )
    }
}
