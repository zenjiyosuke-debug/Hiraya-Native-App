package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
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
import com.example.ui.theme.HirayaTheme

class MainActivity : ComponentActivity() {
    private var mainViewModelRef: MainViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val section = intent.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_SECTION)
        val target = intent.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_TARGET_ID)
        mainViewModelRef?.handleNotificationIntent(section, target)
    }
}
