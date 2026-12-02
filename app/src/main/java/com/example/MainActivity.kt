package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.service.HirayaFirebaseMessagingService
import com.example.ui.HirayaAppRoot
import com.example.ui.MainViewModel
import com.example.ui.components.applyImmersiveSystemBars
import com.example.ui.theme.HirayaTheme

class MainActivity : ComponentActivity() {
    companion object {
        @Volatile
        private var engineBootstrappedInProcess = false
    }

    private var mainViewModelRef: MainViewModel? = null
    @Volatile
    private var immersiveFullscreenLocked: Boolean = false

    fun setImmersiveFullscreenLocked(locked: Boolean) {
        immersiveFullscreenLocked = locked
        applyImmersiveSystemBars(window, window.decorView, locked)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val launchStartElapsedMs = SystemClock.elapsedRealtime()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            HirayaTheme {
                var appEngineReady by remember { mutableStateOf(engineBootstrappedInProcess) }
                LaunchedEffect(Unit) {
                    if (!appEngineReady) {
                        // Paint Frame 1 (launch splash) immediately before initializing Firebase & ViewModel
                        withFrameNanos { }
                        configureAppCheck(this@MainActivity, intent)
                        HirayaFirebaseMessagingService.ensureChannel(this@MainActivity)
                        engineBootstrappedInProcess = true
                        appEngineReady = true
                    }
                }

                val mainViewModel: MainViewModel? = if (appEngineReady) {
                    viewModel<MainViewModel>().also { vm ->
                        mainViewModelRef = vm
                        LaunchedEffect(vm) {
                            val section = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_SECTION)
                            val target = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_TARGET_ID)
                            vm.handleNotificationIntent(section, target)
                        }
                    }
                } else {
                    null
                }

                HirayaAppRoot(
                    viewModel = mainViewModel,
                    launchStartElapsedMs = launchStartElapsedMs
                )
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
