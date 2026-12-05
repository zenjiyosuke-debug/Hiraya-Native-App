package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Transgender
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AuthGender
import com.example.core.AuthValidation
import com.example.core.PasswordStrength
import com.example.ui.components.StatusBanner
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.PlayfairDisplayFamily
import java.time.LocalDate

/**
 * Dedicated Sign Up screen for HIRAYA.
 * Matches the luxury black-and-metallic-gold glassmorphism design of SignInScreen,
 * with streamlined copy and icon-based gender selection.
 */
@Composable
fun SignUpScreen(
    isSigningUp: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onDismissBanner: () -> Unit,
    onCreateAccount: (
        email: String,
        password: String,
        displayName: String,
        gender: AuthGender,
        birthdateIso: String
    ) -> Unit,
    onNavigateToSignIn: () -> Unit,
    initialBirthdateIso: String = "",
    todayProvider: () -> LocalDate = { LocalDate.now() }
) {
    val focusManager = LocalFocusManager.current
    val fieldColors = hirayaLuxuryAuthFieldColors()

    BackHandler(enabled = !isSigningUp) {
        onNavigateToSignIn()
    }

    var email by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var selectedGenderName by rememberSaveable { mutableStateOf<String?>(null) }
    var birthdateIso by rememberSaveable { mutableStateOf(initialBirthdateIso) }
    var showBirthdatePicker by remember { mutableStateOf(false) }

    var emailError by remember { mutableStateOf<String?>(null) }
    var displayNameError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }
    var genderError by remember { mutableStateOf<String?>(null) }
    var birthdateError by remember { mutableStateOf<String?>(null) }

    val selectedGender = remember(selectedGenderName) {
        selectedGenderName?.let { AuthGender.fromStorage(it) }
    }
    val today = remember { todayProvider() }
    val selectedBirthdate = remember(birthdateIso) {
        AuthValidation.parseBirthdateIso(birthdateIso)
    }
    val calculatedAge = remember(selectedBirthdate, today) {
        selectedBirthdate?.let { AuthValidation.calculateAge(it, today) }
    }
    val passwordStrength = remember(password) {
        AuthValidation.evaluatePasswordStrength(password)
    }

    fun submitSignUp() {
        val nextEmailErr = AuthValidation.validateEmail(email)
        val nextNameErr = AuthValidation.validateDisplayName(displayName)
        val nextPassErr = AuthValidation.validateNewPassword(password)
        val nextConfirmErr = AuthValidation.validateConfirmPassword(password, confirmPassword)
        val nextGenderErr = AuthValidation.validateGender(selectedGender)
        val nextBirthErr = AuthValidation.validateBirthdate(selectedBirthdate, today)

        emailError = nextEmailErr
        displayNameError = nextNameErr
        passwordError = nextPassErr
        confirmPasswordError = nextConfirmErr
        genderError = nextGenderErr
        birthdateError = nextBirthErr

        if (nextEmailErr == null &&
            nextNameErr == null &&
            nextPassErr == null &&
            nextConfirmErr == null &&
            nextGenderErr == null &&
            nextBirthErr == null &&
            selectedGender != null &&
            selectedBirthdate != null
        ) {
            focusManager.clearFocus()
            onCreateAccount(
                email.trim(),
                password,
                displayName.trim(),
                selectedGender,
                AuthValidation.formatBirthdateIso(selectedBirthdate)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LuxuryBlack)
            .testTag("signup_screen")
    ) {
        LoginLuxuryBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Clean Top Navigation returning to Sign In
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 408.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onNavigateToSignIn,
                    enabled = !isSigningUp,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("signup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.auth_back_to_signin),
                        tint = LuxuryGoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.auth_back_to_signin),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = LuxuryTextLight,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    )
                }
            }

            // Clean HIRAYA Wordmark + Diamond Divider + Tagline (no crowns)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LuxuryGoldWordmark(
                    text = stringResource(R.string.app_name),
                    fontSizeSp = 36f
                )
                Spacer(Modifier.height(6.dp))
                LuxuryDiamondDivider()
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = LuxuryTextLight,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 3.6.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(16.dp))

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
                    // Minimal Card Header
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.auth_signup_title),
                            style = TextStyle(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 25.sp,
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
                    }

                    // Email Address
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
                                        modifier = Modifier.testTag("signup_email_error")
                                    )
                                }
                            },
                            singleLine = true,
                            enabled = !isSigningUp,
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
                                .testTag("signup_email_input")
                        )
                    }

                    // Display Name
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.auth_display_name_label),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = LuxuryTextLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = {
                                displayName = it.take(AuthValidation.MAX_DISPLAY_NAME_LENGTH)
                                if (displayNameError != null) displayNameError = null
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.auth_display_name_placeholder),
                                    fontSize = 13.5.sp,
                                    color = LuxuryTextPlaceholder
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = LuxuryGoldBright,
                                    modifier = Modifier.size(19.dp)
                                )
                            },
                            isError = displayNameError != null,
                            supportingText = displayNameError?.let { err ->
                                {
                                    Text(
                                        text = err,
                                        color = HirayaCrimson,
                                        fontSize = 11.sp,
                                        modifier = Modifier.testTag("signup_display_name_error")
                                    )
                                }
                            },
                            singleLine = true,
                            enabled = !isSigningUp,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(22.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_display_name_input")
                        )
                    }

                    // Password with visibility toggle & strength indicator
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.auth_password_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = LuxuryTextLight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            if (passwordStrength != PasswordStrength.EMPTY) {
                                val strengthColor = when (passwordStrength) {
                                    PasswordStrength.WEAK -> HirayaCrimson
                                    PasswordStrength.FAIR -> LuxuryGoldBright
                                    PasswordStrength.STRONG -> HirayaEmerald
                                    PasswordStrength.EMPTY -> LuxuryTextSubtitle
                                }
                                Text(
                                    text = passwordStrength.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = strengthColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    modifier = Modifier.testTag("signup_password_strength")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                if (passwordError != null) passwordError = null
                                if (confirmPasswordError != null && confirmPassword.isNotEmpty()) {
                                    confirmPasswordError = AuthValidation.validateConfirmPassword(it, confirmPassword)
                                }
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.auth_new_password_placeholder),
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
                                        .testTag("signup_password_toggle")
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
                                        modifier = Modifier.testTag("signup_password_error")
                                    )
                                }
                            },
                            singleLine = true,
                            enabled = !isSigningUp,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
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
                                .testTag("signup_password_input")
                        )
                    }

                    // Confirm Password
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.auth_confirm_password_label),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = LuxuryTextLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                if (confirmPasswordError != null) confirmPasswordError = null
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.auth_confirm_password_placeholder),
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
                                    onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("signup_confirm_password_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (confirmPasswordVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = stringResource(
                                            if (confirmPasswordVisible) R.string.auth_hide_password
                                            else R.string.auth_show_password
                                        ),
                                        tint = LuxuryTextLight.copy(alpha = 0.85f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            visualTransformation = if (confirmPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            isError = confirmPasswordError != null,
                            supportingText = confirmPasswordError?.let { err ->
                                {
                                    Text(
                                        text = err,
                                        color = HirayaCrimson,
                                        fontSize = 11.sp,
                                        modifier = Modifier.testTag("signup_confirm_password_error")
                                    )
                                }
                            },
                            singleLine = true,
                            enabled = !isSigningUp,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            shape = RoundedCornerShape(22.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_confirm_password_input")
                        )
                    }

                    // Icon-Only Gender Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.auth_gender_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = LuxuryTextLight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            if (selectedGender != null) {
                                Text(
                                    text = selectedGender.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = LuxuryGoldBright,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp
                                    )
                                )
                            }
                        }

                        LuxuryGenderIconSelector(
                            selected = selectedGender,
                            enabled = !isSigningUp,
                            testTagPrefix = "signup_gender",
                            onSelect = { chosen ->
                                selectedGenderName = chosen.storageValue
                                genderError = null
                            }
                        )

                        genderError?.let { err ->
                            Text(
                                text = err,
                                color = HirayaCrimson,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .testTag("signup_gender_error")
                            )
                        }
                    }

                    // Birthdate Picker + Age Pill
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.auth_birthdate_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = LuxuryTextLight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            if (calculatedAge != null) {
                                val ageValid = calculatedAge >= AuthValidation.MIN_AGE_YEARS
                                Surface(
                                    color = if (ageValid) {
                                        LuxuryGoldBright.copy(alpha = 0.16f)
                                    } else {
                                        HirayaCrimson.copy(alpha = 0.18f)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (ageValid) LuxuryGoldBright.copy(alpha = 0.65f)
                                        else HirayaCrimson.copy(alpha = 0.70f)
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.auth_age_format, calculatedAge),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (ageValid) LuxuryGoldBright else HirayaCrimson,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                            .testTag("signup_calculated_age")
                                    )
                                }
                            }
                        }

                        Surface(
                            color = LuxuryInputFill,
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (birthdateError != null) {
                                    HirayaCrimson
                                } else {
                                    LuxuryGoldMuted.copy(alpha = 0.78f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clickable(enabled = !isSigningUp) { showBirthdatePicker = true }
                                .testTag("signup_birthdate_field")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cake,
                                    contentDescription = stringResource(R.string.auth_birthdate_label),
                                    tint = LuxuryGoldBright,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = if (selectedBirthdate != null) {
                                        AuthValidation.formatBirthdateDisplay(selectedBirthdate)
                                    } else {
                                        stringResource(R.string.auth_birthdate_placeholder)
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (selectedBirthdate != null) {
                                            LuxuryTextLight
                                        } else {
                                            LuxuryTextPlaceholder
                                        },
                                        fontSize = 13.5.sp
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        birthdateError?.let { err ->
                            Text(
                                text = err,
                                color = HirayaCrimson,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .testTag("signup_birthdate_error")
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Primary Metallic-Gold Pill Create Account Button
                    LuxuryGoldPillButton(
                        text = if (isSigningUp) {
                            stringResource(R.string.auth_creating_account_button)
                        } else {
                            stringResource(R.string.auth_create_account_button)
                        },
                        loading = isSigningUp,
                        enabled = !isSigningUp,
                        onClick = ::submitSignUp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_submit_button")
                    )

                    // Navigation link back to Sign In
                    OutlinedButton(
                        onClick = onNavigateToSignIn,
                        enabled = !isSigningUp,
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
                            .testTag("navigate_to_signin_button")
                    ) {
                        Text(
                            text = stringResource(R.string.auth_have_account_prompt),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = LuxuryTextSubtitle,
                                fontSize = 13.sp
                            )
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.auth_go_to_signin),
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

        if (showBirthdatePicker) {
            HirayaBirthdatePickerDialog(
                initialDate = selectedBirthdate,
                today = today,
                onDateSelected = { chosen ->
                    birthdateIso = AuthValidation.formatBirthdateIso(chosen)
                    birthdateError = AuthValidation.validateBirthdate(chosen, today)
                    showBirthdatePicker = false
                },
                onDismiss = { showBirthdatePicker = false }
            )
        }
    }
}

@Composable
private fun LuxuryGenderIconSelector(
    selected: AuthGender?,
    enabled: Boolean,
    testTagPrefix: String,
    onSelect: (AuthGender) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuthGender.entries.forEach { gender ->
            val isSelected = selected == gender
            val icon = when (gender) {
                AuthGender.MALE -> Icons.Rounded.Male
                AuthGender.FEMALE -> Icons.Rounded.Female
                AuthGender.OTHER -> Icons.Rounded.Transgender
                AuthGender.PREFER_NOT_TO_SAY -> Icons.Rounded.PersonOff
            }

            Surface(
                color = if (isSelected) {
                    LuxuryGoldBright.copy(alpha = 0.20f)
                } else {
                    LuxuryInputFill
                },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) {
                        LuxuryGoldBright
                    } else {
                        LuxuryGoldMuted.copy(alpha = 0.65f)
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .semantics { this.selected = isSelected }
                    .clickable(
                        enabled = enabled,
                        role = Role.RadioButton
                    ) { onSelect(gender) }
                    .testTag("${testTagPrefix}_${gender.testTagKey}")
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = gender.label,
                        tint = if (isSelected) LuxuryGoldHighlight else LuxuryTextSubtitle,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
