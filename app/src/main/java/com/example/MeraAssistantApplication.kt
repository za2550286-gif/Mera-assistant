package com.example

import android.app.Application
import com.google.firebase.FirebaseApp

class MeraAssistantApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this) `(`
        
        }
        // Note: Firebase App Check is intentionally configured in MainActivity.onCreate(intent)
        // so launch Intent extras (FIREBASE_APPCHECK_DEBUG_TOKEN) are preserved.
    }
}
