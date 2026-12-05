package com.example.ui.screens

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.core.AuthValidation
import com.example.data.repository.AuthRepository
import com.example.ui.components.StatusBanner
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.PlayfairDisplayFamily

/**
 * Dedicated Sign In screen for HIRAYA.
 * Luxury black-and-metallic-gold edge-to-edge UI with glassmorphism login panel.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun SignInScreen(
    isSigningIn: Boolean,
    isResettingPassword: Boolean = false,
    statusMessage: String?,
    statusIsError: Boolean,
    onDismissBanner: () -> Unit,
    onEmailSignIn: (email: String, password: String) -> Unit,
    onSendPasswordReset: (email: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onNavigateToSignUp: () -> Unit,
    showGoogleSignIn: Boolean = true,
    onGoogleSignIn: () -> Unit = {},
    showDebugGuestButton: Boolean = BuildConfig.DEBUG,
    onDebugGuestSignIn: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    val fieldColors = hirayaLuxuryAuthFieldColors()

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    fun submitSignIn() {
        val nextEmailErr = AuthValidation.validateEmail(email)
        val nextPassErr = AuthValidation.validateSignInPassword(password)
        emailError = nextEmailErr
        passwordError = nextPassErr
        if (nextEmailErr == null && nextPassErr == null) {
            focusManager.clearFocus()
            onEmailSignIn(email.trim(), password)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LuxuryBlack)
            .testTag("signin_screen")
    ) {
        LoginLuxuryBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(28.dp))

            // Clean HIRAYA Wordmark + Diamond Divider + Tagline (no crowns)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LuxuryGoldWordmark(
                    text = stringResource(R.string.app_name),
                    fontSizeSp = 42f
                )
                Spacer(Modifier.height(8.dp))
                LuxuryDiamondDivider()
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = LuxuryTextLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 3.8.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(26.dp))

            // Centered Glassmorphism Login Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 408.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatusBanner(
                    message = statusMessage,
                    isError = statusIsError,
                    onDismiss = onDismissBanner
                )

                LuxuryGlassAuthCard {
                    // Card Header: Welcome Back + Clean Gold Divider + Subtitle
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.auth_signin_title),
                            style = TextStyle(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        LuxuryGoldHighlight,
                                        LuxuryGoldBright,
                                        LuxuryGoldMid
                                    )
                                )
                            ),
                            textAlign = TextAlign.Center
                        )
                        LuxuryCleanGoldDivider()
                        Text(
                            text = stringResource(R.string.auth_signin_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = LuxuryTextSubtitle,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    // Email Address Input
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.auth_email_label),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = LuxuryTextLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                if (emailError != null) emailError = null
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.auth_email_placeholder),
                                    fontSize = 13.5.sp,
                                    color = LuxuryTextPlaceholder
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    tint = LuxuryGoldBright,
                                    modifier = Modifier.size(19.dp)
                                )
                            },
                            isError = emailError != null,
                            supportingText = emailError?.let { err ->
                                {
                                    Text(
                                        text = err,
                                        color = HirayaCrimson,
                                        fontSize = 11.sp,
                                        modifier = Modifier.testTag("signin_email_error")
                                    )
                                }
                            },
                            singleLine = true,
                            enabled = !isSigningIn,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(22.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signin_email_input")
                        )
                    }

                    // Password Input + Forgot Password link
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.auth_password_label),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = LuxuryTextLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                if (passwordError != null) passwordError = null
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.auth_password_placeholder),
                                    fontSize = 13.5.sp,
                                    color = LuxuryTextPlaceholder
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = LuxuryGoldBright,
                                    modifier = Modifier.size(19.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("signin_password_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = stringResource(
                                            if (passwordVisible) R.string.auth_hide_password
                                            else R.string.auth_show_password
                                        ),
                                        tint = LuxuryTextLight.copy(alpha = 0.85f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            isError = passwordError != null,
                            supportingText = passwordError?.let { err ->
                                {
                                    Text(
                                        text = err,
                                        color = HirayaCrimson,
                                        fontSize = 11.sp,
                                        modifier = Modifier.testTag("signin_password_error")
                                    )
                                }
                            },
                            singleLine = true,
                            enabled = !isSigningIn,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitSignIn() }
                            ),
                            shape = RoundedCornerShape(22.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signin_password_input")
                        )

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            TextButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    showForgotPasswordDialog = true
                                },
                                enabled = !isSigningIn,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("signin_forgot_password_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.auth_forgot_password),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = LuxuryGoldBright,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }

                    // Primary Pill Sign In Button (Metallic Gold Gradient + Black Bold Label)
                    LuxuryGoldPillButton(
                        text = if (isSigningIn) {
                            stringResource(R.string.auth_signing_in_button)
                        } else {
                            stringResource(R.string.auth_signin_button)
                        },
                        loading = isSigningIn,
                        enabled = !isSigningIn,
                        onClick = ::submitSignIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signin_submit_button")
                    )

                    // Google Login Section
                    if (showGoogleSignIn) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = LuxuryGoldMuted.copy(alpha = 0.55f)
                            )
                            Text(
                                text = stringResource(R.string.auth_or_divider).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = LuxuryGoldBright,
                                    letterSpacing = 1.6.sp,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = LuxuryGoldMuted.copy(alpha = 0.55f)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                Log.i(AuthRepository.DIAG_TAG, "[Stage 1] Continue with Google button tapped")
                                onGoogleSignIn()
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, LuxuryGoldBright.copy(alpha = 0.78f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = LuxuryInputFill,
                                contentColor = LuxuryTextLight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_google_logo),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.sign_in_google),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = LuxuryTextLight,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.5.sp
                                )
                            )
                        }
                    }

                    // Create Account Section
                    OutlinedButton(
                        onClick = onNavigateToSignUp,
                        enabled = !isSigningIn,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, LuxuryGoldMuted.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LuxuryInputFill.copy(alpha = 0.72f),
                            contentColor = LuxuryTextSubtitle
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("navigate_to_signup_button")
                    ) {
                        Text(
                            text = stringResource(R.string.auth_no_account_prompt),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = LuxuryTextSubtitle,
                                fontSize = 13.sp
                            )
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.auth_go_to_signup),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = LuxuryGoldBright,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }

        if (showForgotPasswordDialog) {
            ForgotPasswordDialog(
                initialEmail = email,
                isSending = isResettingPassword,
                onSendReset = onSendPasswordReset,
                onDismiss = { showForgotPasswordDialog = false }
            )
        }
    }
}

@Composable
fun ForgotPasswordDialog(
    initialEmail: String,
    isSending: Boolean,
    onSendReset: (email: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var resetEmail by remember(initialEmail) { mutableStateOf(initialEmail.trim()) }
    var localError by remember { mutableStateOf<String?>(null) }
    var sentSuccess by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0D0B07),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, LuxuryGoldBright.copy(alpha = 0.55f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .testTag("forgot_password_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.auth_reset_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = LuxuryGoldBright
                    )
                )

                if (sentSuccess) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = HirayaEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.auth_reset_sent_message),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = LuxuryTextLight,
                                lineHeight = 18.sp
                            ),
                            modifier = Modifier.testTag("forgot_password_success_text")
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.auth_reset_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = LuxuryTextSubtitle,
                            lineHeight = 18.sp
                        )
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = {
                            resetEmail = it
                            if (localError != null) localError = null
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.auth_email_placeholder),
                                fontSize = 13.sp,
                                color = LuxuryTextPlaceholder
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = LuxuryGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        isError = localError != null,
                        supportingText = localError?.let { err ->
                            {
                                Text(
                                    text = err,
                                    color = HirayaCrimson,
                                    fontSize = 11.sp,
                                    modifier = Modifier.testTag("forgot_password_error_text")
                                )
                            }
                        },
                        singleLine = true,
                        enabled = !isSending,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                            autoCorrectEnabled = false
                        ),
                        shape = RoundedCornerShape(18.dp),
                        colors = hirayaLuxuryAuthFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_password_email_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (sentSuccess) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("forgot_password_done_button")
                        ) {
                            Text(
                                text = stringResource(R.string.startup_diagnostics_close_button),
                                color = LuxuryGoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !isSending,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("forgot_password_cancel_button")
                        ) {
                            Text(
                                text = stringResource(R.string.auth_birthdate_cancel),
                                color = LuxuryTextSubtitle
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                val err = AuthValidation.validateEmail(resetEmail)
                                if (err != null) {
                                    localError = err
                                    return@TextButton
                                }
                                onSendReset(resetEmail.trim()) { result ->
                                    result.onSuccess {
                                        localError = null
                                        sentSuccess = true
                                    }.onFailure { failure ->
                                        localError = failure.message ?: "Unable to send reset link."
                                    }
                                }
                            },
                            enabled = !isSending,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("forgot_password_submit_button")
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = LuxuryGoldBright
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.auth_reset_sending_button),
                                    color = LuxuryGoldBright
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.auth_reset_send_button),
                                    color = LuxuryGoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
