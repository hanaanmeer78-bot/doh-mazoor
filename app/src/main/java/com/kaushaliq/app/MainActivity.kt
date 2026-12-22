package com.kaushaliq.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kaushaliq.app.auth.AuthRepository
import com.kaushaliq.app.data.WorkerRepository
import com.kaushaliq.app.ui.KaushalIqApp
import com.kaushaliq.app.ui.theme.KaushalIqTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = WorkerRepository(applicationContext)
        val authRepository = AuthRepository(applicationContext)
        setContent {
            KaushalIqTheme {
                KaushalIqApp(
                    repository = repository,
                    authRepository = authRepository
                )
            }
        }
    }
}
