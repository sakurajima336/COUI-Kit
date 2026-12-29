package io.github.wfc35286.coui.demo

import android.app.Application
import io.github.wfc35286.coui.material3.CouiMaterial3Style
import io.github.wfc35286.coui.theme.Coui

class DemoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Coui.initialize(defaultStyle = CouiMaterial3Style())
    }
}
