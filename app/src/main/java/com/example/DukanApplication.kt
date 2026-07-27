package com.example

import android.app.Application
import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.crashlytics.FirebaseCrashlytics

class DukanApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        setupUncaughtExceptionHandler()
        ensureFirebaseInitialized(this)
    }

    private fun setupUncaughtExceptionHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("DukanApplication", "Global uncaught exception in thread ${thread.name}", throwable)
            try {
                FirebaseCrashlytics.getInstance().recordException(throwable)
            } catch (e: Throwable) {
                // Ignore crashlytics reporting errors if not initialized
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        var instance: DukanApplication? = null
            private set

        fun ensureFirebaseInitialized(context: Context) {
            try {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    try {
                        FirebaseApp.initializeApp(context)
                    } catch (e: Exception) {
                        Log.w("DukanApplication", "Default FirebaseApp init failed, using options fallback: ${e.message}")
                        try {
                            val apiKey = try { BuildConfig.FIREBASE_API_KEY } catch (e: Exception) { "AIzaSyB-mc4ztP3PWJwFkIyDLse6nzr0j6p4etA" }
                            val appId = try { BuildConfig.FIREBASE_APP_ID } catch (e: Exception) { "1:111483643071:android:837d59670ddcea5df5920a" }
                            val projectId = try { BuildConfig.FIREBASE_PROJECT_ID } catch (e: Exception) { "dukan-pos-df687" }
                            val gcmSenderId = try { BuildConfig.FIREBASE_MESSAGING_SENDER_ID } catch (e: Exception) { "111483643071" }
                            val storageBucket = try { BuildConfig.FIREBASE_STORAGE_BUCKET } catch (e: Exception) { "dukan-pos-df687.firebasestorage.app" }

                            val options = FirebaseOptions.Builder()
                                .setApplicationId(appId)
                                .setApiKey(apiKey)
                                .setProjectId(projectId)
                                .setGcmSenderId(gcmSenderId)
                                .setStorageBucket(storageBucket)
                                .build()
                            FirebaseApp.initializeApp(context, options)
                        } catch (e2: Exception) {
                            Log.w("DukanApplication", "FirebaseApp custom options init info: ${e2.message}")
                        }
                    }
                }
            } catch (e: Throwable) {
                Log.w("DukanApplication", "FirebaseApp init check completed: ${e.message}")
            }
        }
    }
}

