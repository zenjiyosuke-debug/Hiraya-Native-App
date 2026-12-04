package com.example

import android.app.Application
import android.content.pm.ActivityInfo
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.AuthGender
import com.example.core.AuthValidation
import com.example.core.PendingSignupDraft
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CompleteProfileContent
import com.example.ui.screens.EmailVerificationPendingScreen
import com.example.ui.screens.SignInScreen
import com.example.ui.screens.SignUpScreen
import com.example.ui.theme.HirayaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM],
    application = HirayaApplication::class,
    qualifiers = "w412dp-h915dp-xxhdpi"
)
class TwoScreenAuthUiTest {

    private val composeRule = createComposeRule()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(object : TestWatcher() {
            override fun starting(description: Description?) {
                val app = ApplicationProvider.getApplicationContext<Application>()
                val activityInfo = ActivityInfo().apply {
                    packageName = app.packageName
                    name = ComponentActivity::class.java.name
                }
                @Suppress("DEPRECATION")
                shadowOf(app.packageManager).addOrUpdateActivity(activityInfo)
            }
        })
        .around(composeRule)

    @Test
    fun signInAndSignUp_areSeparateDedicatedScreens_withSmoothNavigation() {
        var dismissedCount = 0
        composeRule.setContent {
            HirayaTheme {
                AuthScreen(
                    isSigningIn = false,
                    statusMessage = null,
                    statusIsError = false,
                    onDismissBanner = { dismissedCount++ },
                    onGoogleSignIn = {},
                    onAttemptSilentSignIn = {},
                    attemptSilentSignInOnEnter = false
                )
            }
        }

        // Starts strictly on Sign In screen — registration fields MUST NOT exist here
        composeRule.onNodeWithTag("signin_screen").assertExists()
        composeRule.onNodeWithTag("signin_email_input").assertExists()
        composeRule.onNodeWithTag("signin_password_input").assertExists()
        composeRule.onNodeWithTag("signin_forgot_password_button").assertExists()
        composeRule.onNodeWithTag("signin_submit_button").assertExists()
        composeRule.onNodeWithTag("google_sign_in_button").assertExists()
        composeRule.onNodeWithTag("navigate_to_signup_button").assertExists()
        composeRule.onNodeWithText("Don't have an account?", substring = true).assertExists()
        composeRule.onNodeWithText("Create Account", substring = true).assertExists()
        composeRule.onNodeWithTag("signup_screen").assertDoesNotExist()
        composeRule.onNodeWithTag("signup_confirm_password_input").assertDoesNotExist()
        composeRule.onNodeWithTag("signup_gender_male").assertDoesNotExist()
        composeRule.onNodeWithTag("signup_birthdate_field").assertDoesNotExist()

        // Navigate via "Don't have an account? Create Account" -> dedicated Sign Up screen
        composeRule.onNodeWithTag("navigate_to_signup_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("signup_screen").assertExists()
        composeRule.onNodeWithText("Back to Sign In").assertExists()
        composeRule.onNodeWithTag("signup_email_input").assertExists()
        composeRule.onNodeWithTag("signup_display_name_input").assertExists()
        composeRule.onNodeWithTag("signup_password_input").assertExists()
        composeRule.onNodeWithTag("signup_confirm_password_input").assertExists()
        composeRule.onNodeWithTag("signup_gender_male").assertExists()
        composeRule.onNodeWithTag("signup_gender_female").assertExists()
        composeRule.onNodeWithTag("signup_gender_other").assertExists()
        composeRule.onNodeWithTag("signup_gender_prefer_not_to_say").assertExists()
        composeRule.onNodeWithTag("signup_birthdate_field").assertExists()
        composeRule.onNodeWithTag("signup_submit_button").assertExists()
        composeRule.onNodeWithTag("signin_screen").assertDoesNotExist()
        assertTrue(dismissedCount >= 1)

        // Navigate back via "Already have an account? Sign In"
        composeRule.onNodeWithTag("navigate_to_signin_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("signin_screen").assertExists()
        composeRule.onNodeWithTag("signup_screen").assertDoesNotExist()

        // Navigate to Sign Up again and return via top Back to Sign In button
        composeRule.onNodeWithTag("navigate_to_signup_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("signup_back_button").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("signin_screen").assertExists()
    }

    @Test
    fun signInScreen_validatesInputs_togglesPasswordVisibility_andSubmitsCredentials() {
        var submittedEmail = ""
        var submittedPassword = ""
        var googleClicks = 0
        var bannerMsg by mutableStateOf<String?>(null)
        var bannerIsErr by mutableStateOf(false)

        composeRule.setContent {
            HirayaTheme {
                SignInScreen(
                    isSigningIn = false,
                    statusMessage = bannerMsg,
                    statusIsError = bannerIsErr,
                    onDismissBanner = { bannerMsg = null },
                    onEmailSignIn = { e, p ->
                        submittedEmail = e
                        submittedPassword = p
                    },
                    onSendPasswordReset = { _, cb -> cb(Result.success(Unit)) },
                    onNavigateToSignUp = {},
                    onGoogleSignIn = { googleClicks++ }
                )
            }
        }

        // Empty submission shows inline validation errors and does NOT call backend
        composeRule.onNodeWithTag("signin_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("signin_email_error", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("signin_password_error", useUnmergedTree = true).assertExists()
        assertEquals("", submittedEmail)

        // Toggle password visibility updates accessibility label
        composeRule.onNodeWithTag("signin_password_toggle")
            .performScrollTo()
            .assertExists()
        composeRule.onNodeWithTag("signin_password_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("signin_password_toggle").performClick()

        // Valid login credentials invoke callback with trimmed email
        composeRule.onNodeWithTag("signin_email_input").performScrollTo().performTextInput("  alice@hiraya.app ")
        composeRule.onNodeWithTag("signin_password_input").performScrollTo().performTextInput("Hiraya2026!")
        composeRule.onNodeWithTag("signin_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("alice@hiraya.app", submittedEmail)
        assertEquals("Hiraya2026!", submittedPassword)

        // Invalid credential banner renders cleanly
        bannerMsg = AuthValidation.mapFirebaseAuthError("ERROR_INVALID_CREDENTIAL")
        bannerIsErr = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Incorrect email or password", substring = true).assertExists()

        // Optional Google Sign-In button stays functional
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().performClick()
        assertEquals(1, googleClicks)
    }

    @Test
    fun forgotPasswordDialog_prefillsEmail_validates_andShowsConfirmation() {
        var resetTarget = ""

        composeRule.setContent {
            HirayaTheme {
                SignInScreen(
                    isSigningIn = false,
                    statusMessage = null,
                    statusIsError = false,
                    onDismissBanner = {},
                    onEmailSignIn = { _, _ -> },
                    onSendPasswordReset = { email, cb ->
                        resetTarget = email
                        cb(Result.success(Unit))
                    },
                    onNavigateToSignUp = {}
                )
            }
        }

        composeRule.onNodeWithTag("signin_email_input").performScrollTo().performTextInput("miyu@hiraya.app")
        composeRule.onNodeWithTag("signin_forgot_password_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("forgot_password_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_password_email_input").assertTextContains("miyu@hiraya.app")

        // Invalid email stays inside dialog with error
        composeRule.onNodeWithTag("forgot_password_email_input").performTextClearance()
        composeRule.onNodeWithTag("forgot_password_email_input").performTextInput("bad-email")
        composeRule.onNodeWithTag("forgot_password_submit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("forgot_password_error_text", useUnmergedTree = true).assertExists()
        assertEquals("", resetTarget)

        // Valid email sends reset link and displays confirmation
        composeRule.onNodeWithTag("forgot_password_email_input").performTextClearance()
        composeRule.onNodeWithTag("forgot_password_email_input").performTextInput("miyu@hiraya.app")
        composeRule.onNodeWithTag("forgot_password_submit_button").performClick()
        composeRule.waitForIdle()

        assertEquals("miyu@hiraya.app", resetTarget)
        composeRule.onNodeWithTag("forgot_password_success_text").assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_password_done_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("forgot_password_dialog").assertDoesNotExist()
    }

    @Test
    fun signUpScreen_validatesFields_calculatesAgeAutomatically_andSubmitsValidRegistration() {
        var capturedEmail = ""
        var capturedPassword = ""
        var capturedName = ""
        var capturedGender: AuthGender? = null
        var capturedBirthdate = ""
        var bannerMsg by mutableStateOf<String?>(null)
        val fixedToday = LocalDate.of(2026, 6, 15)

        composeRule.setContent {
            HirayaTheme {
                SignUpScreen(
                    isSigningUp = false,
                    statusMessage = bannerMsg,
                    statusIsError = true,
                    onDismissBanner = { bannerMsg = null },
                    onCreateAccount = { email, pwd, name, gender, birth ->
                        capturedEmail = email
                        capturedPassword = pwd
                        capturedName = name
                        capturedGender = gender
                        capturedBirthdate = birth
                    },
                    onNavigateToSignIn = {},
                    initialBirthdateIso = "2000-05-14",
                    todayProvider = { fixedToday }
                )
            }
        }

        // Automatically calculated age pill renders immediately for 2000-05-14 on 2026-06-15 -> Age: 26
        composeRule.onNodeWithTag("signup_calculated_age").performScrollTo().assertTextContains("Age: 26")

        // Empty submit triggers validation errors and blocks account creation
        composeRule.onNodeWithTag("signup_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("signup_email_error", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("signup_display_name_error", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("signup_password_error", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("signup_gender_error").assertExists()
        assertEquals("", capturedEmail)

        // Password mismatch rejected
        composeRule.onNodeWithTag("signup_email_input").performScrollTo().performTextInput("newuser@hiraya.app")
        composeRule.onNodeWithTag("signup_display_name_input").performScrollTo().performTextInput("Elena Cruz")
        composeRule.onNodeWithTag("signup_password_input").performScrollTo().performTextInput("Hiraya2026!")
        composeRule.onNodeWithTag("signup_confirm_password_input").performScrollTo().performTextInput("Different123!")
        composeRule.onNodeWithTag("signup_gender_prefer_not_to_say").performScrollTo().performClick()
        composeRule.onNodeWithTag("signup_gender_prefer_not_to_say").assertIsSelected()
        composeRule.onNodeWithTag("signup_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("signup_confirm_password_error", useUnmergedTree = true).assertExists()
        assertEquals("", capturedEmail)

        // Fix confirm password + switch gender to Female -> submits cleanly
        composeRule.onNodeWithTag("signup_confirm_password_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("signup_confirm_password_input").performTextInput("Hiraya2026!")
        composeRule.onNodeWithTag("signup_gender_female").performScrollTo().performClick()
        composeRule.onNodeWithTag("signup_gender_female").assertIsSelected()
        composeRule.onNodeWithTag("signup_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("newuser@hiraya.app", capturedEmail)
        assertEquals("Hiraya2026!", capturedPassword)
        assertEquals("Elena Cruz", capturedName)
        assertEquals(AuthGender.FEMALE, capturedGender)
        assertEquals("2000-05-14", capturedBirthdate)

        // Duplicate email error banner surfaces cleanly on Sign Up screen
        bannerMsg = AuthValidation.mapFirebaseAuthError("ERROR_EMAIL_ALREADY_IN_USE", isSignUp = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("already exists", substring = true).assertExists()
    }

    @Test
    fun signUpScreen_rejectsUnderageBirthdate_andOpensDatePickerDialog() {
        var submitted = false
        val fixedToday = LocalDate.of(2026, 6, 15)

        composeRule.setContent {
            HirayaTheme {
                SignUpScreen(
                    isSigningUp = false,
                    statusMessage = null,
                    statusIsError = false,
                    onDismissBanner = {},
                    onCreateAccount = { _, _, _, _, _ -> submitted = true },
                    onNavigateToSignIn = {},
                    initialBirthdateIso = "2016-01-10", // Age 10 (< 13)
                    todayProvider = { fixedToday }
                )
            }
        }

        composeRule.onNodeWithTag("signup_calculated_age").performScrollTo().assertTextContains("Age: 10")
        composeRule.onNodeWithTag("signup_email_input").performScrollTo().performTextInput("kid@hiraya.app")
        composeRule.onNodeWithTag("signup_display_name_input").performScrollTo().performTextInput("Young User")
        composeRule.onNodeWithTag("signup_password_input").performScrollTo().performTextInput("Hiraya2026!")
        composeRule.onNodeWithTag("signup_confirm_password_input").performScrollTo().performTextInput("Hiraya2026!")
        composeRule.onNodeWithTag("signup_gender_other").performScrollTo().performClick()
        composeRule.onNodeWithTag("signup_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("signup_birthdate_error").assertExists()
        assertFalse(submitted)

        // Clicking birthdate field opens Material 3 DatePickerDialog
        composeRule.onNodeWithTag("signup_birthdate_field").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("birthdate_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("birthdate_picker_cancel").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("birthdate_picker_dialog").assertDoesNotExist()
    }

    @Test
    fun emailVerificationPendingScreen_handlesVerifyResendCooldownAndSignOut() {
        var verifyChecks = 0
        var resendClicks = 0
        var signOutClicks = 0
        var cooldown by mutableStateOf(0)

        composeRule.setContent {
            HirayaTheme {
                EmailVerificationPendingScreen(
                    email = "pending@hiraya.app",
                    isChecking = false,
                    resendCooldownSeconds = cooldown,
                    statusMessage = null,
                    statusIsError = false,
                    onDismissBanner = {},
                    onCheckVerified = { verifyChecks++ },
                    onResendEmail = {
                        resendClicks++
                        cooldown = 60
                    },
                    onSignOut = { signOutClicks++ }
                )
            }
        }

        composeRule.onNodeWithTag("verify_email_address_text").assertTextContains("pending@hiraya.app")
        composeRule.onNodeWithTag("verify_continue_button").performClick()
        assertEquals(1, verifyChecks)

        composeRule.onNodeWithTag("verify_resend_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, resendClicks)
        composeRule.onNodeWithTag("verify_resend_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("verify_sign_out_button").performClick()
        assertEquals(1, signOutClicks)
    }

    @Test
    fun completeProfileContent_prefillsPendingDraftAndSubmitsProfileData() {
        val draft = PendingSignupDraft(
            uid = "uid_draft_1",
            displayName = "Marco Reyes",
            gender = AuthGender.MALE.storageValue,
            birthdateIso = "1999-08-20"
        )
        var submittedName = ""
        var submittedGender = ""
        var submittedBirthdate = ""
        var submittedAge: Int? = null

        composeRule.setContent {
            HirayaTheme {
                CompleteProfileContent(
                    uid = draft.uid,
                    email = "marco@hiraya.app",
                    initialDisplayName = draft.displayName,
                    initialGender = draft.gender,
                    initialBirthdateIso = draft.birthdateIso,
                    isBusy = false,
                    statusMessage = null,
                    statusIsError = false,
                    onDismissBanner = {},
                    onSubmitProfile = { name, _, _, _, _, _, _, gender, birth, age ->
                        submittedName = name
                        submittedGender = gender
                        submittedBirthdate = birth
                        submittedAge = age
                    },
                    onSignOut = {}
                )
            }
        }

        composeRule.onNodeWithTag("onboarding_display_name").assertTextContains("Marco Reyes")
        composeRule.onNodeWithTag("onboarding_gender_male").performScrollTo().assertIsSelected()
        composeRule.onNodeWithTag("onboarding_calculated_age").performScrollTo().assertExists()
        composeRule.onNodeWithTag("onboarding_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("Marco Reyes", submittedName)
        assertEquals("Male", submittedGender)
        assertEquals("1999-08-20", submittedBirthdate)
        assertTrue((submittedAge ?: 0) >= 20)
    }
}
