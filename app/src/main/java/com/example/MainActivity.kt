package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.service.HirayaFirebaseMessagingService
import com.example.ui.HirayaAppRoot
import com.example.ui.MainViewModel
import com.example.ui.components.applyImmersiveSystemBars
import com.example.ui.theme.HirayaTheme

class MainActivity : ComponentActivity() {
    private var mainViewModelRef: MainViewModel? = null
    @Volatile
    private var immersiveFullscreenLocked: Boolean = false

    fun setImmersiveFullscreenLocked(locked: Boolean) {
        immersiveFullscreenLocked = locked
        applyImmersiveSystemBars(window, window.decorView, locked)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        volumeControlStream = AudioManager.STREAM_MUSIC
        // Initialize Firebase App Check BEFORE any ViewModel or Firebase.ai access
        configureAppCheck(this, intent)
        HirayaFirebaseMessagingService.ensureChannel(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            HirayaTheme {
                val mainViewModel: MainViewModel = viewModel()
                mainViewModelRef = mainViewModel
                LaunchedEffect(Unit) {
                    val section = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_SECTION)
                    val target = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_TARGET_ID)
                    mainViewModel.handleNotificationIntent(section, target)
                }
                HirayaAppRoot(viewModel = mainViewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        volumeControlStream = AudioManager.STREAM_MUSIC
        if (immersiveFullscreenLocked) {
            applyImmersiveSystemBars(window, window.decorView, true)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && immersiveFullscreenLocked) {
            applyImmersiveSystemBars(window, window.decorView, true)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val section = intent.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_SECTION)
        val target = intent.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_TARGET_ID)
        mainViewModelRef?.handleNotificationIntent(section, target)
    }
}
