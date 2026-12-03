package com.example

import android.content.Intent
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.service.HirayaFirebaseMessagingService
import com.example.ui.HirayaAppRoot
import com.example.ui.MainViewModel
import com.example.ui.theme.HirayaTheme
import java.lang.ref.WeakReference

/**
 * Isolated Compose/Firebase entry point loaded asynchronously AFTER the pure-framework
 * splash screen paints its first frame. Keeping all Compose, ViewModel, AppCheck, and
 * Firebase references inside this class prevents ART from verifying/loading heavy DEX
 * graphs on MainActivity cold start.
 */
object ComposeAppHost {
    private var mainViewModelRef: WeakReference<MainViewModel>? = null
    private var introFinishedState by mutableStateOf(false)

    @JvmStatic
    fun warmAppCheck(activity: ComponentActivity, intent: Intent?) {
        configureAppCheck(activity.applicationContext, intent)
        HirayaFirebaseMessagingService.ensureChannel(activity.applicationContext)
    }

    @JvmStatic
    fun mount(
        activity: ComponentActivity,
        container: ViewGroup,
        intent: Intent?,
        introFinished: Boolean
    ) {
        introFinishedState = introFinished

        val composeView = ComposeView(activity).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HirayaTheme {
                    val vm: MainViewModel = viewModel(viewModelStoreOwner = activity)
                    mainViewModelRef = WeakReference(vm)
                    LaunchedEffect(vm) {
                        val section = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_SECTION)
                        val target = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_TARGET_ID)
                        vm.handleNotificationIntent(section, target)
                    }
                    HirayaAppRoot(
                        viewModel = vm,
                        introFinished = introFinishedState
                    )
                }
            }
        }
        container.removeAllViews()
        container.addView(composeView)
    }

    @JvmStatic
    fun setIntroFinished(finished: Boolean) {
        introFinishedState = finished
    }

    @JvmStatic
    fun onNewIntent(intent: Intent?) {
        val section = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_SECTION)
        val target = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_TARGET_ID)
        mainViewModelRef?.get()?.handleNotificationIntent(section, target)
    }

    @JvmStatic
    fun clearActivityRefs() {
        mainViewModelRef = null
    }
}
