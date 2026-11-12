
package com.example.finora

import android.app.Application
import com.example.finora.di.AppContainer

class FinoraApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Initialize FINORA dependency container
        AppContainer
    }
}
