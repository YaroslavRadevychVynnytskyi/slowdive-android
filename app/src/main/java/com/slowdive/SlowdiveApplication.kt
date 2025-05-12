package com.slowdive

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SlowdiveApplication : Application() {

    companion object {
        const val APP_TAG = "Slowdive"
    }

}