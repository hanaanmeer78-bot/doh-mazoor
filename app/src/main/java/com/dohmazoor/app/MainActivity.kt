package com.dohmazoor.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dohmazoor.app.auth.AuthRepository
import com.dohmazoor.app.data.WorkerRepository
import com.dohmazoor.app.media.SoundEffects
import com.dohmazoor.app.ui.KaushalIqApp
import com.dohmazoor.app.ui.theme.KaushalIqTheme

class MainActivity : ComponentActivity() {
    private lateinit var repository: WorkerRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var soundEffects: SoundEffects

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = WorkerRepository(applicationContext)
        authRepository = AuthRepository(applicationContext)
        soundEffects = SoundEffects(applicationContext)
        setContent {
            KaushalIqTheme {
                KaushalIqApp(
                    repository = repository,
                    authRepository = authRepository,
                    soundEffects = soundEffects
                )
            }
        }
    }

    override fun onDestroy() {
        repository.release()
        authRepository.release()
        soundEffects.release()
        super.onDestroy()
    }
}
