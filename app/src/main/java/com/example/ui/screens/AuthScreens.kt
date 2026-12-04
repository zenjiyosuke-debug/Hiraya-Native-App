package com.example.ui.screens

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.core.AuthGender
import com.example.core.AuthValidation
import com.example.core.PendingSignupDraft
import com.example.data.repository.AuthRepository
import com.example.ui.components.NeonCorners
import com.example.ui.components.StatusBanner
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaGoldDeep
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaPinkDeep
import com.example.ui.theme.HirayaPinkSoft
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSkyBlueDeep
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.PlayfairDisplayFamily
import com.google.firebase.auth.FirebaseUser
import java.time.LocalDate

enum class AuthScreenPage {
    SIGN_IN,
    SIGN_UP
}

@Composable
fun HirayaLaunchSplashScreen(
    modifier: Modifier = Modifier,
    showProgress: Boolean = true,
    durationMillis: Int = 3_200
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(showProgress, durationMillis) {
        if (showProgress) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMillis.coerceAtLeast(800), easing = LinearEasing)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF292826))
            .testTag("launch_splash_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_splash_hiraya),
            contentDescription = "HIRAYA — Live Connect Shine",
            contentScale = ContentScale.Fit,
            alignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .size(224.dp)
        )

        if (showProgress) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 22.dp)
                    .fillMaxWidth(0.36f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0.05f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFD69F3A), Color(0xFFFFF2C8))
                            )
                        )
                )
            }
        }
    }
}

/**
 * Two-screen authentication host managing smooth navigation between the dedicated
 * [SignInScreen] and dedicated [SignUpScreen].
 */
@Composable
fun AuthScreen(
    isSigningIn: Boolean,
    isSigningUp: Boolean = false,
    isResettingPassword: Boolean = false,
    statusMessage: String?,
    statusIsError: Boolean,
    onDismissBanner: () -> Unit,
    onEmailSignIn: (email: String, password: String) -> Unit = { _, _ -> },
    onEmailSignUp: (
        email: String,
        password: String,
        displayName: String,
        gender: AuthGender,
        birthdateIso: String
    ) -> Unit = { _, _, _, _, _ -> },
    onSendPasswordReset: (email: String, onResult: (Result<Unit>) -> Unit) -> Unit = { _, cb ->
        cb(Result.success(Unit))
    },
    showGoogleSignIn: Boolean = true,
    onGoogleSignIn: () -> Unit,
    onAttemptSilentSignIn: () -> Unit,
    attemptSilentSignInOnEnter: Boolean = true,
    initialPage: AuthScreenPage = AuthScreenPage.SIGN_IN,
    showDebugGuestButton: Boolean = BuildConfig.DEBUG,
    onDebugGuestSignIn: () -> Unit = {}
) {
    var activePage by rememberSaveable(initialPage) { mutableStateOf(initialPage) }

    LaunchedEffect(attemptSilentSignInOnEnter) {
        if (attemptSilentSignInOnEnter && activePage == AuthScreenPage.SIGN_IN) {
            Log.i(AuthRepository.DIAG_TAG, "[Stage 8] AuthScreen entered; triggering silent sign-in check")
            onAttemptSilentSignIn()
        }
    }
    LaunchedEffect(statusMessage, statusIsError, isSigningIn, isSigningUp) {
        if (!statusMessage.isNullOrBlank()) {
            Log.i(
                AuthRepository.DIAG_TAG,
                "[Stage 8] AuthScreen($activePage) banner: isError=$statusIsError, busy=${isSigningIn || isSigningUp}"
            )
        }
    }

    AnimatedContent(
        targetState = activePage,
        transitionSpec = {
            if (targetState == AuthScreenPage.SIGN_UP) {
                (slideInHorizontally(animationSpec = tween(260)) { it / 3 } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(animationSpec = tween(220)) { -it / 4 } + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(animationSpec = tween(260)) { -it / 3 } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(animationSpec = tween(220)) { it / 4 } + fadeOut(tween(180)))
            }
        },
        label = "hiraya_auth_two_screen_transition"
    ) { page ->
        when (page) {
            AuthScreenPage.SIGN_IN -> {
                SignInScreen(
                    isSigningIn = isSigningIn,
                    isResettingPassword = isResettingPassword,
                    statusMessage = statusMessage,
                    statusIsError = statusIsError,
                    onDismissBanner = onDismissBanner,
                    onEmailSignIn = onEmailSignIn,
                    onSendPasswordReset = onSendPasswordReset,
                    onNavigateToSignUp = {
                        onDismissBanner()
                        activePage = AuthScreenPage.SIGN_UP
                    },
                    showGoogleSignIn = showGoogleSignIn,
                    onGoogleSignIn = onGoogleSignIn,
                    showDebugGuestButton = showDebugGuestButton,
                    onDebugGuestSignIn = onDebugGuestSignIn
                )
            }

            AuthScreenPage.SIGN_UP -> {
                SignUpScreen(
                    isSigningUp = isSigningUp,
                    statusMessage = statusMessage,
                    statusIsError = statusIsError,
                    onDismissBanner = onDismissBanner,
                    onCreateAccount = onEmailSignUp,
                    onNavigateToSignIn = {
                        onDismissBanner()
                        activePage = AuthScreenPage.SIGN_IN
                    }
                )
            }
        }
    }
}

/**
 * Shown for newly registered Email/Password accounts until Firebase email verification
 * is confirmed before permanent HIRAYA ID minting and Firestore profile creation.
 */
@Composable
fun EmailVerificationPendingScreen(
    email: String,
    isChecking: Boolean,
    resendCooldownSeconds: Int,
    statusMessage: String?,
    statusIsError: Boolean,
    onDismissBanner: () -> Unit,
    onCheckVerified: () -> Unit,
    onResendEmail: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
            .testTag("email_verification_screen")
    ) {
        AuthAmbientBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            HirayaCrownBadge()
            Spacer(Modifier.height(10.dp))
            HirayaWordmark(fontSizeSp = 30f)
            Spacer(Modifier.height(18.dp))

            Surface(
                color = HirayaSurface.copy(alpha = 0.96f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, HirayaBorder),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    NeonCorners(goldTone = true, modifier = Modifier.matchParentSize())

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(HirayaSkyBlue.copy(alpha = 0.14f))
                                .border(1.dp, HirayaSkyBlue.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MarkEmailRead,
                                contentDescription = stringResource(R.string.auth_verify_title),
                                tint = HirayaChampagneGold,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.auth_verify_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = HirayaSkyBlue,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                fontSize = 10.sp
                            )
                        )

                        Text(
                            text = stringResource(R.string.auth_verify_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Bold,
                                color = HirayaChampagneGold
                            ),
                            textAlign = TextAlign.Center
                        )

                        if (email.isNotBlank()) {
                            Surface(
                                color = HirayaInnerPanel,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, HirayaBorder)
                            ) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = HirayaTextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                        .testTag("verify_email_address_text")
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.auth_verify_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = HirayaTextSecondary,
                                lineHeight = 18.sp,
                                fontSize = 12.5.sp
                            ),
                            textAlign = TextAlign.Center
                        )

                        StatusBanner(
                            message = statusMessage,
                            isError = statusIsError,
                            onDismiss = onDismissBanner
                        )

                        HirayaAuthGradientButton(
                            text = if (isChecking) {
                                stringResource(R.string.auth_verify_checking_button)
                            } else {
                                stringResource(R.string.auth_verify_continue_button)
                            },
                            loading = isChecking,
                            enabled = !isChecking,
                            onClick = onCheckVerified,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verify_continue_button")
                        )

                        val canResend = !isChecking && resendCooldownSeconds <= 0
                        OutlinedButton(
                            onClick = onResendEmail,
                            enabled = canResend,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (canResend) HirayaChampagneGold.copy(alpha = 0.55f)
                                else HirayaBorder
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = HirayaChampagneGold,
                                disabledContentColor = HirayaTextSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("verify_resend_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (resendCooldownSeconds > 0) {
                                    stringResource(R.string.auth_verify_resend_cooldown, resendCooldownSeconds)
                                } else {
                                    stringResource(R.string.auth_verify_resend_button)
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        TextButton(
                            onClick = onSignOut,
                            enabled = !isChecking,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("verify_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = stringResource(R.string.auth_sign_out),
                                tint = HirayaCrimson,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.auth_sign_out),
                                color = HirayaCrimson,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun hirayaAuthTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = HirayaInnerPanel,
    unfocusedContainerColor = HirayaInnerPanel,
    disabledContainerColor = HirayaInnerPanel.copy(alpha = 0.6f),
    errorContainerColor = HirayaInnerPanel,
    focusedBorderColor = HirayaPink,
    unfocusedBorderColor = HirayaBorder,
    errorBorderColor = HirayaCrimson,
    focusedTextColor = HirayaTextPrimary,
    unfocusedTextColor = HirayaTextPrimary,
    disabledTextColor = HirayaTextSecondary,
    cursorColor = HirayaChampagneGold,
    focusedPlaceholderColor = HirayaTextSecondary.copy(alpha = 0.65f),
    unfocusedPlaceholderColor = HirayaTextSecondary.copy(alpha = 0.65f)
)

@Composable
internal fun HirayaWordmark(fontSizeSp: Float = 36f) {
    Text(
        text = "HIRAYA",
        style = MaterialTheme.typography.displaySmall.copy(
            fontFamily = PlayfairDisplayFamily,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Black,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 4f).sp,
            letterSpacing = 1.8.sp,
            brush = Brush.verticalGradient(
                0.0f to Color(0xFFFFF7D6),
                0.34f to Color(0xFFF9DF8B),
                0.66f to HirayaChampagneGold,
                1.0f to HirayaGoldDeep
            )
        )
    )
}

@Composable
internal fun HirayaAuthGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = HirayaTextSecondary
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.heightIn(min = 50.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        if (enabled || loading) {
                            listOf(HirayaPinkDeep, HirayaSkyBlueDeep)
                        } else {
                            listOf(HirayaSurfaceElevated, HirayaSurfaceElevated)
                        }
                    ),
                    shape = RoundedCornerShape(999.dp)
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (enabled || loading) 0.25f else 0.1f),
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = HirayaChampagneGold
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                )
            }
        }
    }
}

@Composable
internal fun AuthGenderSelector(
    selected: AuthGender?,
    enabled: Boolean,
    testTagPrefix: String,
    onSelect: (AuthGender) -> Unit
) {
    val rows = remember { AuthGender.entries.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { gender ->
                    val isSelected = selected == gender
                    Surface(
                        color = if (isSelected) HirayaPink.copy(alpha = 0.18f) else HirayaInnerPanel,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) HirayaChampagneGold else HirayaBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { this.selected = isSelected }
                            .clickable(
                                enabled = enabled,
                                role = Role.RadioButton
                            ) { onSelect(gender) }
                            .testTag("${testTagPrefix}_${gender.testTagKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = HirayaChampagneGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                            }
                            Text(
                                text = gender.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (isSelected) HirayaChampagneGold else HirayaTextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HirayaBirthdatePickerDialog(
    initialDate: LocalDate?,
    today: LocalDate = LocalDate.now(),
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val maxMillis = remember(today) { AuthValidation.localDateToUtcMillis(today) }
    val minYear = (today.year - AuthValidation.MAX_AGE_YEARS).coerceAtLeast(1900)
    val defaultDate = remember(initialDate, today) {
        initialDate ?: LocalDate.of((today.year - 20).coerceIn(minYear, today.year), 1, 1)
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = AuthValidation.localDateToUtcMillis(defaultDate),
        yearRange = minYear..today.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= maxMillis
            override fun isSelectableYear(year: Int): Boolean = year in minYear..today.year
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = HirayaSurface),
        modifier = Modifier.testTag("birthdate_picker_dialog"),
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        onDateSelected(AuthValidation.utcMillisToLocalDate(millis))
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("birthdate_picker_confirm")
            ) {
                Text(
                    text = stringResource(R.string.auth_birthdate_confirm),
                    color = HirayaChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("birthdate_picker_cancel")
            ) {
                Text(
                    text = stringResource(R.string.auth_birthdate_cancel),
                    color = HirayaTextSecondary
                )
            }
        }
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text = stringResource(R.string.auth_birthdate_dialog_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = HirayaChampagneGold,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            },
            colors = DatePickerDefaults.colors(
                containerColor = HirayaSurface,
                titleContentColor = HirayaChampagneGold,
                headlineContentColor = HirayaTextPrimary,
                weekdayContentColor = HirayaTextSecondary,
                subheadContentColor = HirayaTextSecondary,
                navigationContentColor = HirayaTextPrimary,
                yearContentColor = HirayaTextPrimary,
                currentYearContentColor = HirayaChampagneGold,
                selectedYearContainerColor = HirayaPinkDeep,
                selectedYearContentColor = Color.White,
                dayContentColor = HirayaTextPrimary,
                disabledDayContentColor = HirayaTextSecondary.copy(alpha = 0.35f),
                selectedDayContainerColor = HirayaPinkDeep,
                selectedDayContentColor = Color.White,
                todayContentColor = HirayaChampagneGold,
                todayDateBorderColor = HirayaChampagneGold
            )
        )
    }
}

@Composable
internal fun HirayaCrownDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, HirayaChampagneGold.copy(alpha = 0.8f))
                    )
                )
        )
        Spacer(Modifier.width(12.dp))
        Canvas(modifier = Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val crown = Path().apply {
                moveTo(w * 0.12f, h * 0.30f)
                lineTo(w * 0.32f, h * 0.56f)
                lineTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.68f, h * 0.56f)
                lineTo(w * 0.88f, h * 0.30f)
                lineTo(w * 0.78f, h * 0.78f)
                lineTo(w * 0.22f, h * 0.78f)
                close()
            }
            drawPath(path = crown, color = HirayaChampagneGold)
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(HirayaChampagneGold.copy(alpha = 0.8f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
internal fun AuthAmbientBackground() {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to HirayaVoid,
                        0.48f to HirayaSurface,
                        1.0f to HirayaVoid
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(HirayaPink.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(540f, 360f),
                        radius = 780f
                    )
                )
        )

        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val w = size.width
            val h = size.height

            val fillWave = Path().apply {
                moveTo(0f, h * 0.63f)
                cubicTo(w * 0.23f, h * 0.36f, w * 0.43f, h * 0.86f, w * 0.70f, h * 0.54f)
                cubicTo(w * 0.85f, h * 0.35f, w * 0.93f, h * 0.52f, w, h * 0.42f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = fillWave, color = HirayaSkyBlue.copy(alpha = 0.12f))

            val strokeWave1 = Path().apply {
                moveTo(0f, h * 0.63f)
                cubicTo(w * 0.23f, h * 0.36f, w * 0.43f, h * 0.86f, w * 0.70f, h * 0.54f)
                cubicTo(w * 0.85f, h * 0.35f, w * 0.93f, h * 0.52f, w, h * 0.42f)
            }
            drawPath(
                path = strokeWave1,
                brush = Brush.horizontalGradient(
                    listOf(
                        HirayaPink.copy(alpha = 0f),
                        HirayaPink.copy(alpha = 0.45f),
                        HirayaSkyBlue.copy(alpha = 0f)
                    )
                ),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            val strokeWave2 = Path().apply {
                moveTo(0f, h * 0.79f)
                cubicTo(w * 0.27f, h * 0.60f, w * 0.52f, h * 0.94f, w * 0.77f, h * 0.67f)
                cubicTo(w * 0.88f, h * 0.56f, w * 0.95f, h * 0.65f, w, h * 0.60f)
            }
            drawPath(
                path = strokeWave2,
                brush = Brush.horizontalGradient(
                    listOf(
                        HirayaSkyBlue.copy(alpha = 0f),
                        HirayaSkyBlue.copy(alpha = 0.38f),
                        HirayaPink.copy(alpha = 0f)
                    )
                ),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
internal fun HirayaCrownBadge(sizeDp: Int = 54) {
    val iconScale = sizeDp / 54f
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((16 * iconScale).dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        HirayaSurfaceElevated.copy(alpha = 0.96f),
                        HirayaVoid.copy(alpha = 0.96f)
                    )
                )
            )
            .border(
                width = 1.25.dp,
                color = HirayaPinkSoft.copy(alpha = 0.65f),
                shape = RoundedCornerShape((16 * iconScale).dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size((30 * iconScale).dp, (26 * iconScale).dp)) {
            val sx = size.width / 36f
            val sy = size.height / 30f
            val crownPath = Path().apply {
                moveTo(4.5f * sx, 9f * sy)
                lineTo(11.5f * sx, 16f * sy)
                lineTo(18f * sx, 6f * sy)
                lineTo(24.5f * sx, 16f * sy)
                lineTo(31.5f * sx, 9f * sy)
                lineTo(28f * sx, 22f * sy)
                lineTo(8f * sx, 22f * sy)
                close()
            }
            drawPath(
                path = crownPath,
                color = HirayaGoldLight,
                style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round)
            )
            drawLine(
                color = HirayaGoldLight,
                start = Offset(8.5f * sx, 25.5f * sy),
                end = Offset(27.5f * sx, 25.5f * sy),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Completes profile setup for verified Google or Email/Password accounts that do not yet
 * have a `users/{uid}` document in Firestore. Pre-fills from [pendingDraft] when available.
 */
@Composable
fun CompleteProfileScreen(
    firebaseUser: FirebaseUser,
    isBusy: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onDismissBanner: () -> Unit,
    onSubmitProfile: (
        displayName: String,
        username: String,
        bigoId: String,
        avatarUri: Uri?,
        bio: String,
        country: String,
        city: String,
        gender: String,
        birthdateIso: String,
        age: Int?
    ) -> Unit,
    onSignOut: () -> Unit,
    pendingDraft: PendingSignupDraft? = null
) {
    LaunchedEffect(firebaseUser.uid) {
        Log.i(
            AuthRepository.DIAG_TAG,
            "[Stage 8] CompleteProfileScreen entered for uid=${firebaseUser.uid}"
        )
    }

    CompleteProfileContent(
        uid = firebaseUser.uid,
        email = firebaseUser.email.orEmpty(),
        initialDisplayName = pendingDraft?.displayName?.takeIf { it.isNotBlank() }
            ?: firebaseUser.displayName?.take(40).orEmpty(),
        initialGender = pendingDraft?.gender.orEmpty(),
        initialBirthdateIso = pendingDraft?.birthdateIso.orEmpty(),
        isBusy = isBusy,
        statusMessage = statusMessage,
        statusIsError = statusIsError,
        onDismissBanner = onDismissBanner,
        onSubmitProfile = onSubmitProfile,
        onSignOut = onSignOut
    )
}

@Composable
fun CompleteProfileContent(
    uid: String,
    email: String,
    initialDisplayName: String = "",
    initialGender: String = "",
    initialBirthdateIso: String = "",
    isBusy: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onDismissBanner: () -> Unit,
    onSubmitProfile: (
        displayName: String,
        username: String,
        bigoId: String,
        avatarUri: Uri?,
        bio: String,
        country: String,
        city: String,
        gender: String,
        birthdateIso: String,
        age: Int?
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val defaultUser = remember(uid, initialDisplayName, email) {
        AuthValidation.deriveUsernameBase(initialDisplayName, email, uid)
    }

    var displayName by remember(uid) { mutableStateOf(initialDisplayName) }
    var username by remember(uid) { mutableStateOf(defaultUser) }
    var avatarUri by remember(uid) { mutableStateOf<Uri?>(null) }
    var selectedGender by remember(uid) { mutableStateOf(AuthGender.fromStorage(initialGender)) }
    var birthdateIso by remember(uid) { mutableStateOf(initialBirthdateIso) }
    var showBirthdatePicker by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val today = remember { LocalDate.now() }
    val selectedBirthdate = remember(birthdateIso) { AuthValidation.parseBirthdateIso(birthdateIso) }
    val calculatedAge = remember(selectedBirthdate, today) {
        selectedBirthdate?.let { AuthValidation.calculateAge(it, today) }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) avatarUri = uri
    }

    val fieldColors = hirayaAuthTextFieldColors()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("complete_profile_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = HirayaSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 448.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                NeonCorners(goldTone = true, modifier = Modifier.matchParentSize())

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "HIRAYA · COMPLETE PROFILE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = HirayaSkyBlue,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.8.sp
                                )
                            )
                            Text(
                                text = "Finish Your HIRAYA Account",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    brush = Brush.verticalGradient(
                                        0.0f to Color(0xFFFFF7D6),
                                        0.35f to Color(0xFFF9DF8B),
                                        0.70f to HirayaChampagneGold,
                                        1.0f to HirayaGoldDeep
                                    )
                                )
                            )
                            Text(
                                text = email.ifBlank { "Verified Account" },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = HirayaTextSecondary,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            onClick = onSignOut,
                            color = HirayaSurfaceElevated,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, HirayaCrimson.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_sign_out_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.auth_sign_out),
                                    tint = Color(0xFFFECACA),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.auth_sign_out),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color(0xFFFECACA),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                        }
                    }

                    StatusBanner(
                        message = localError ?: statusMessage,
                        isError = localError != null || statusIsError,
                        onDismiss = {
                            localError = null
                            onDismissBanner()
                        }
                    )

                    // Compact Avatar Picker Row (Android Photo Picker — zero storage permissions)
                    Surface(
                        color = HirayaInnerPanel,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HirayaBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isBusy) {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("onboarding_pick_avatar")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(HirayaSurfaceElevated)
                                    .border(1.dp, HirayaChampagneGold.copy(alpha = 0.50f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarUri != null) {
                                    AsyncImage(
                                        model = avatarUri,
                                        contentDescription = "Avatar preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = "Upload profile avatar",
                                        tint = HirayaChampagneGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (avatarUri != null) {
                                    "Change Profile Photo"
                                } else {
                                    "Add Profile Photo (Optional)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = HirayaChampagneGold,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                )
                            )
                        }
                    }

                    // Display Name *
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Display Name *",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = HirayaTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = {
                                displayName = it.take(AuthValidation.MAX_DISPLAY_NAME_LENGTH)
                                localError = null
                            },
                            placeholder = { Text("Your HIRAYA Display Name", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = HirayaChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            singleLine = true,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_display_name")
                        )
                    }

                    // Custom Username *
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Custom Username *",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = HirayaTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = { input ->
                                username = input.lowercase().filter { c ->
                                    c.isLetterOrDigit() || c == '_' || c == '.'
                                }.take(32)
                                localError = null
                            },
                            placeholder = { Text("e.g. queen_miyu", fontSize = 13.sp) },
                            singleLine = true,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_username")
                        )
                        Text(
                            text = "Your permanent unique HIRAYA ID (HRY-XXXXXXXX) will be assigned automatically.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = HirayaTextSecondary,
                                fontSize = 11.sp
                            )
                        )
                    }

                    // Gender selection
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.auth_gender_label),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = HirayaTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        AuthGenderSelector(
                            selected = selectedGender,
                            enabled = !isBusy,
                            testTagPrefix = "onboarding_gender",
                            onSelect = {
                                selectedGender = it
                                localError = null
                            }
                        )
                    }

                    // Birthdate + Auto Age
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.auth_birthdate_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = HirayaTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            if (calculatedAge != null) {
                                Text(
                                    text = stringResource(R.string.auth_age_format, calculatedAge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = HirayaChampagneGold,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.testTag("onboarding_calculated_age")
                                )
                            }
                        }
                        Surface(
                            color = HirayaInnerPanel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HirayaBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(enabled = !isBusy) { showBirthdatePicker = true }
                                .testTag("onboarding_birthdate_field")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cake,
                                    contentDescription = stringResource(R.string.auth_birthdate_label),
                                    tint = HirayaChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = selectedBirthdate?.let { AuthValidation.formatBirthdateDisplay(it) }
                                        ?: stringResource(R.string.auth_birthdate_placeholder),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (selectedBirthdate != null) HirayaTextPrimary
                                        else HirayaTextSecondary.copy(alpha = 0.7f),
                                        fontSize = 13.sp
                                    )
                                )
                            }
                        }
                    }

                    // Complete & Enter HIRAYA CTA Pill
                    Button(
                        onClick = {
                            val nameErr = AuthValidation.validateDisplayName(displayName)
                            if (nameErr != null) {
                                localError = nameErr
                                return@Button
                            }
                            if (selectedBirthdate != null) {
                                val birthErr = AuthValidation.validateBirthdate(selectedBirthdate, today)
                                if (birthErr != null) {
                                    localError = birthErr
                                    return@Button
                                }
                            }
                            localError = null
                            onSubmitProfile(
                                displayName.trim(),
                                username.trim(),
                                "",
                                avatarUri,
                                "Official HIRAYA community member.",
                                "Philippines",
                                "Metro Manila",
                                selectedGender?.storageValue.orEmpty(),
                                selectedBirthdate?.let { AuthValidation.formatBirthdateIso(it) }.orEmpty(),
                                calculatedAge
                            )
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_submit_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(
                                    brush = Brush.horizontalGradient(listOf(HirayaPinkDeep, HirayaSkyBlueDeep)),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (isBusy) "Creating Profile..." else "Complete & Enter HIRAYA",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showBirthdatePicker) {
            HirayaBirthdatePickerDialog(
                initialDate = selectedBirthdate,
                today = today,
                onDateSelected = { chosen ->
                    birthdateIso = AuthValidation.formatBirthdateIso(chosen)
                    localError = AuthValidation.validateBirthdate(chosen, today)
                    showBirthdatePicker = false
                },
                onDismiss = { showBirthdatePicker = false }
            )
        }
    }
}
