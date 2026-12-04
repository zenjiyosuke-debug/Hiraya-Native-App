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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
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
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaPinkSoft
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.PlayfairDisplayFamily
import java.time.LocalDate

/**
 * Dedicated Sign Up screen for HIRAYA.
 * Collects email, password, confirm password, display name, gender, and birthdate
 * with live automatic age calculation. Separate from SignInScreen.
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
    val fieldColors = hirayaAuthTextFieldColors()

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
            .background(HirayaVoid)
            .testTag("signup_screen")
    ) {
        AuthAmbientBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Back arrow returning to Sign In
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 428.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onNavigateToSignIn,
                    enabled = !isSigningUp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("signup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.auth_back_to_signin),
                        tint = HirayaTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.auth_back_to_signin),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = HirayaTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = HirayaTextSecondary,
                        fontSize = 9.5.sp,
                        letterSpacing = 2.4.sp
                    )
                )
                Spacer(Modifier.width(12.dp))
            }

            Spacer(Modifier.height(4.dp))

            // Compact HIRAYA Branding
            HirayaCrownBadge(sizeDp = 46)
            Spacer(Modifier.height(6.dp))
            HirayaWordmark(fontSizeSp = 30f)

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 428.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatusBanner(
                    message = statusMessage,
                    isError = statusIsError,
                    onDismiss = onDismissBanner
                )

                Surface(
                    color = HirayaSurface.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, HirayaBorder),
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.auth_signup_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = PlayfairDisplayFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Bold,
                                    color = HirayaChampagneGold
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.auth_signup_subtitle),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = HirayaTextSecondary,
                                    fontSize = 12.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Email Address
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = stringResource(R.string.auth_email_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = HirayaTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = {
                                    email = it
                                    if (emailError != null) emailError = null
                                },
                                placeholder = {
                                    Text(stringResource(R.string.auth_email_placeholder), fontSize = 13.sp)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = null,
                                        tint = HirayaChampagneGold,
                                        modifier = Modifier.size(18.dp)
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
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_email_input")
                            )
                        }

                        // Display Name
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = stringResource(R.string.auth_display_name_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = HirayaTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = {
                                    displayName = it.take(AuthValidation.MAX_DISPLAY_NAME_LENGTH)
                                    if (displayNameError != null) displayNameError = null
                                },
                                placeholder = {
                                    Text(stringResource(R.string.auth_display_name_placeholder), fontSize = 13.sp)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = HirayaChampagneGold,
                                        modifier = Modifier.size(18.dp)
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
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_display_name_input")
                            )
                        }

                        // Password with visibility toggle & strength indicator
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.auth_password_label),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = HirayaTextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                if (passwordStrength != PasswordStrength.EMPTY) {
                                    val strengthColor = when (passwordStrength) {
                                        PasswordStrength.WEAK -> HirayaCrimson
                                        PasswordStrength.FAIR -> HirayaChampagneGold
                                        PasswordStrength.STRONG -> HirayaEmerald
                                        PasswordStrength.EMPTY -> HirayaTextSecondary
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
                                    Text(stringResource(R.string.auth_new_password_placeholder), fontSize = 12.5.sp)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = HirayaChampagneGold,
                                        modifier = Modifier.size(18.dp)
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
                                            tint = HirayaTextSecondary,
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
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_password_input")
                            )
                        }

                        // Confirm Password
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = stringResource(R.string.auth_confirm_password_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = HirayaTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    if (confirmPasswordError != null) confirmPasswordError = null
                                },
                                placeholder = {
                                    Text(stringResource(R.string.auth_confirm_password_placeholder), fontSize = 13.sp)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = HirayaChampagneGold,
                                        modifier = Modifier.size(18.dp)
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
                                            tint = HirayaTextSecondary,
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
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_confirm_password_input")
                            )
                        }

                        // Gender Selection (Male, Female, Other, Prefer not to say)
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

                        // Birthdate Picker + Auto-Calculated Age Badge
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
                                    val ageValid = calculatedAge >= AuthValidation.MIN_AGE_YEARS
                                    Surface(
                                        color = if (ageValid) {
                                            HirayaChampagneGold.copy(alpha = 0.16f)
                                        } else {
                                            HirayaCrimson.copy(alpha = 0.18f)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (ageValid) HirayaChampagneGold.copy(alpha = 0.55f)
                                            else HirayaCrimson.copy(alpha = 0.65f)
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.auth_age_format, calculatedAge),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (ageValid) HirayaChampagneGold else HirayaCrimson,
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
                                color = HirayaInnerPanel,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (birthdateError != null) HirayaCrimson else HirayaBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable(enabled = !isSigningUp) { showBirthdatePicker = true }
                                    .testTag("signup_birthdate_field")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cake,
                                        contentDescription = stringResource(R.string.auth_birthdate_label),
                                        tint = HirayaChampagneGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (selectedBirthdate != null) {
                                            AuthValidation.formatBirthdateDisplay(selectedBirthdate)
                                        } else {
                                            stringResource(R.string.auth_birthdate_placeholder)
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = if (selectedBirthdate != null) {
                                                HirayaTextPrimary
                                            } else {
                                                HirayaTextSecondary.copy(alpha = 0.7f)
                                            },
                                            fontSize = 13.5.sp
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selectedBirthdate != null) {
                                        Text(
                                            text = AuthValidation.formatBirthdateIso(selectedBirthdate),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = HirayaTextSecondary,
                                                fontSize = 10.5.sp
                                            )
                                        )
                                    }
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

                        // Permanent HIRAYA ID info chip
                        Surface(
                            color = HirayaSurfaceElevated.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HirayaSkyBlue.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = HirayaSkyBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.auth_hiraya_id_note),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = HirayaTextSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                )
                            }
                        }

                        // Create Account CTA
                        HirayaAuthGradientButton(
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
                    }
                }

                // Navigation link back to dedicated Sign In screen
                TextButton(
                    onClick = onNavigateToSignIn,
                    enabled = !isSigningUp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("navigate_to_signin_button")
                ) {
                    Text(
                        text = stringResource(R.string.auth_have_account_prompt),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = HirayaTextSecondary,
                            fontSize = 13.sp
                        )
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.auth_go_to_signin),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = HirayaPinkSoft,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    )
                }

                HirayaCrownDivider()
                Spacer(Modifier.height(12.dp))
            }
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
