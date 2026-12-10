package com.serick.trainerdiary

import android.app.Application

class TrainerDiaryApplication : Application() {
    val container: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppContainer(applicationContext)
    }
}
