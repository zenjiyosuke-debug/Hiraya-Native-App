package com.example

import android.app.Application
import android.os.Build
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppContainer
import com.example.core.StartupDiagnostics
import com.example.core.StartupStage
import com.example.ui.MainViewModel
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM], application = HirayaApplication::class)
class StartupReproductionTest {

    @Test
    fun coldStart_reproducesMainActivityAndComposeMountSequence() {
        val threadErrors = CopyOnWriteArrayList<Pair<String, Throwable>>()
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            threadErrors.add(thread.name to throwable)
        }
        try {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val controller = Robolectric.buildActivity(MainActivity::class.java)
            controller.setup()
            val activity = controller.get()
            assertNotNull(activity)

            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1200))
            val skipBtn = activity.findViewById<android.view.View>(R.id.promo_skip_button)
            if (skipBtn != null && skipBtn.isShown) {
                skipBtn.performClick()
            }
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1500))

            if (threadErrors.isNotEmpty()) {
                val summary = threadErrors.joinToString("\n") { (t, e) ->
                    "Thread=$t -> ${e.stackTraceToString()}"
                }
                throw AssertionError("Uncaught background/main thread exceptions during startup:\n$summary")
            }

            StartupDiagnostics.flushPendingWrites()
            val snapshot = StartupDiagnostics.getSnapshot(app)
            assertNull("Unexpected fatal exception in diagnostics", snapshot.previousJavaFatalClass)
            assertTrue(
                "Expected stage at least ACTIVITY_CREATED, got ${snapshot.currentLastCompletedStage}",
                snapshot.currentLastCompletedStage.order >= StartupStage.ACTIVITY_CREATED.order
            )

            // Also verify AppContainer + MainViewModel instantiation & guest shell entry
            val container = AppContainer.getOrCreate(app)
            assertNotNull(container)
            val vm = MainViewModel(app)
            vm.enterDebugGuestMode()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
            assertTrue(vm.currentAccount.value != null)
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(previousHandler)
        }
    }
}
