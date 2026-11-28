package com.jarvispro.stark

import android.app.Application

class JarvisApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }
}
