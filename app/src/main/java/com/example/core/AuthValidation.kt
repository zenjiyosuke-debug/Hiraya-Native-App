package com.example.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

enum class AuthGender(
    val label: String,
    val storageValue: String,
    val testTagKey: String
) {
    MALE("Male", "Male", "male"),
    FEMALE("Female", "Female", "female"),
    OTHER("Other", "Other", "other"),
    PREFER_NOT_TO_SAY("Prefer not to say", "Prefer not to say", "prefer_not_to_say");

    companion object {
        fun fromStorage(raw: String?): AuthGender? {
            if (raw.isNullOrBlank()) return null
            val cleaned = raw.trim()
            return entries.firstOrNull {
                it.storageValue.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true) ||
                    it.name.equals(cleaned, ignoreCase = true)
            }
        }
    }
}

enum class PasswordStrength(val label: String) {
    EMPTY(""),
    WEAK("Weak"),
    FAIR("Fair"),
    STRONG("Strong")
}

/**
 * Non-secret draft persisted locally across email-verification wait or app restarts.
 * Intentionally excludes passwords or any auth credentials.
 */
@Serializable
data class PendingSignupDraft(
    val uid: String = "",
    val displayName: String = "",
    val gender: String = "",
    val birthdateIso: String = ""
) {
    fun toJsonString(): String = draftJson.encodeToString(this)

    companion object {
        private val draftJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun fromJsonString(raw: String?): PendingSignupDraft? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val parsed = draftJson.decodeFromString<PendingSignupDraft>(raw)
                val cleanUid = parsed.uid.trim()
                if (cleanUid.isBlank()) null
                else PendingSignupDraft(
                    uid = cleanUid,
                    displayName = parsed.displayName.trim(),
                    gender = parsed.gender.trim(),
                    birthdateIso = parsed.birthdateIso.trim()
                )
            }.getOrNull()
        }
    }
}

/**
 * Canonical HIRAYA permanent user ID format: `HRY-XXXXXXXX`.
 */
object HirayaIdFormat {
    val HIRAYA_ID_REGEX = Regex("^HRY-[0-9A-Z]{8}$")
    val NUMERIC_HIRAYA_ID_REGEX = Regex("^HRY-[0-9]{8}$")
    private val sharedRandom = SecureRandom()

    fun generateCandidate(random: SecureRandom = sharedRandom): String {
        val number = random.nextInt(100_000_000)
        return String.format(Locale.US, "HRY-%08d", number)
    }

    fun isValid(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        return HIRAYA_ID_REGEX.matches(raw.trim())
    }

    fun normalizeKey(raw: String): String = raw.trim().lowercase(Locale.US)
}

/**
 * Pure validation, birthdate/age computation, username derivation, and Firebase Auth
 * error mapping shared across Sign In, Sign Up, Forgot Password, and Complete Profile.
 */
object AuthValidation {
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_PASSWORD_LENGTH = 128
    const val MIN_DISPLAY_NAME_LENGTH = 2
    const val MAX_DISPLAY_NAME_LENGTH = 60
    const val MAX_EMAIL_LENGTH = 160
    const val MIN_AGE_YEARS = 13
    const val MAX_AGE_YEARS = 120

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$"
    )
    private val STRICT_ISO_DATE: DateTimeFormatter = DateTimeFormatter
        .ofPattern("uuuu-MM-dd", Locale.US)
        .withResolverStyle(ResolverStyle.STRICT)
    private val DISPLAY_DATE: DateTimeFormatter = DateTimeFormatter
        .ofPattern("MMM d, uuuu", Locale.US)

    fun validateEmail(raw: String): String? {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> "Please enter your email address."
            trimmed.length > MAX_EMAIL_LENGTH -> "Email address is too long."
            !EMAIL_REGEX.matches(trimmed) -> "Please enter a valid email address."
            else -> null
        }
    }

    fun validateSignInPassword(raw: String): String? {
        return when {
            raw.isEmpty() -> "Please enter your password."
            raw.length > MAX_PASSWORD_LENGTH -> "Password is too long."
            else -> null
        }
    }

    fun validateNewPassword(raw: String): String? {
        return when {
            raw.isEmpty() -> "Please enter a password."
            raw.length < MIN_PASSWORD_LENGTH ->
                "Password must be at least $MIN_PASSWORD_LENGTH characters."
            raw.length > MAX_PASSWORD_LENGTH -> "Password is too long."
            !raw.any { it.isLetter() } || !raw.any { it.isDigit() } ->
                "Password must include at least one letter and one number."
            else -> null
        }
    }

    fun evaluatePasswordStrength(raw: String): PasswordStrength {
        if (raw.isEmpty()) return PasswordStrength.EMPTY
        val hasLetter = raw.any { it.isLetter() }
        val hasDigit = raw.any { it.isDigit() }
        val hasUpper = raw.any { it.isUpperCase() }
        val hasLower = raw.any { it.isLowerCase() }
        val hasSymbol = raw.any { !it.isLetterOrDigit() }
        return when {
            raw.length < MIN_PASSWORD_LENGTH || !hasLetter || !hasDigit -> PasswordStrength.WEAK
            raw.length >= 12 && hasUpper && hasLower && hasDigit && hasSymbol -> PasswordStrength.STRONG
            raw.length >= 10 && ((hasUpper && hasLower) || hasSymbol) -> PasswordStrength.STRONG
            else -> PasswordStrength.FAIR
        }
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isEmpty() -> "Please confirm your password."
            password != confirmPassword -> "Passwords do not match."
            else -> null
        }
    }

    fun validateDisplayName(raw: String): String? {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> "Please enter your display name."
            trimmed.length < MIN_DISPLAY_NAME_LENGTH ->
                "Display name must be at least $MIN_DISPLAY_NAME_LENGTH characters."
            trimmed.length > MAX_DISPLAY_NAME_LENGTH ->
                "Display name must be $MAX_DISPLAY_NAME_LENGTH characters or fewer."
            else -> null
        }
    }

    fun validateGender(gender: AuthGender?): String? {
        return if (gender == null) "Please select a gender option." else null
    }

    fun parseBirthdateIso(iso: String?): LocalDate? {
        if (iso.isNullOrBlank()) return null
        val trimmed = iso.trim()
        if (trimmed.length != 10) return null
        return runCatching { LocalDate.parse(trimmed, STRICT_ISO_DATE) }.getOrNull()
    }

    fun formatBirthdateIso(date: LocalDate): String = date.format(STRICT_ISO_DATE)

    fun formatBirthdateIso(year: Int, month: Int, day: Int): String =
        formatBirthdateIso(LocalDate.of(year, month, day))

    fun formatBirthdateDisplay(date: LocalDate): String = date.format(DISPLAY_DATE)

    fun utcMillisToLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    fun localDateToUtcMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun calculateAge(birthdate: LocalDate, today: LocalDate = LocalDate.now()): Int? {
        if (birthdate.isAfter(today)) return null
        return Period.between(birthdate, today).years
    }

    fun calculateAgeFromIso(birthdateIso: String?, today: LocalDate = LocalDate.now()): Int? {
        val parsed = parseBirthdateIso(birthdateIso) ?: return null
        return calculateAge(parsed, today)
    }

    fun validateBirthdate(birthdate: LocalDate?, today: LocalDate = LocalDate.now()): String? {
        if (birthdate == null) return "Please select your birthdate."
        val age = calculateAge(birthdate, today)
            ?: return "Birthdate cannot be in the future."
        return when {
            age < MIN_AGE_YEARS -> "You must be at least $MIN_AGE_YEARS years old to create an account."
            age > MAX_AGE_YEARS -> "Please enter a valid birthdate."
            else -> null
        }
    }

    /**
     * Derives a Firestore-rules-compliant lowercase username base (`^[a-z0-9_.]{3,24}$`)
     * leaving room for a numeric suffix if collisions occur.
     */
    fun deriveUsernameBase(displayName: String, email: String, uid: String): String {
        val fromName = sanitizeHandle(displayName)
        if (fromName.length >= 3) return fromName.take(24)

        val emailPrefix = email.substringBefore("@")
        val fromEmail = sanitizeHandle(emailPrefix)
        if (fromEmail.length >= 3) return fromEmail.take(24)

        val uidPart = sanitizeHandle(uid).take(8)
        val combined = "hiraya_${uidPart.ifEmpty { "user" }}"
        return combined.take(24)
    }

    private fun sanitizeHandle(raw: String): String {
        val collapsed = raw.trim()
            .lowercase(Locale.US)
            .replace(Regex("[\\s-]+"), "_")
            .replace(Regex("[^a-z0-9_.]"), "")
            .replace(Regex("_{2,}"), "_")
            .trim('_', '.')
        return collapsed
    }

    fun mapFirebaseAuthError(
        errorCode: String?,
        fallbackMessage: String? = null,
        isSignUp: Boolean = false,
        isGoogleSignIn: Boolean = false
    ): String {
        return when (errorCode?.uppercase(Locale.US)) {
            "ERROR_EMAIL_ALREADY_IN_USE",
            "EMAIL_EXISTS" ->
                "An account with this email already exists. Try signing in instead."

            "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL",
            "ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
                "An account already exists with this email using a different sign-in method. Sign in with your original method first."

            "ERROR_INVALID_EMAIL",
            "INVALID_EMAIL" ->
                "Please enter a valid email address."

            "ERROR_WRONG_PASSWORD",
            "ERROR_USER_NOT_FOUND" ->
                "Incorrect email or password. Please check your details and try again."

            "ERROR_INVALID_CREDENTIAL",
            "INVALID_LOGIN_CREDENTIALS" ->
                if (isGoogleSignIn) {
                    "Google Sign-In credentials could not be verified. Please try again."
                } else {
                    "Incorrect email or password. Please check your details and try again."
                }

            "ERROR_WEAK_PASSWORD",
            "WEAK_PASSWORD" ->
                "Password is too weak. Use at least $MIN_PASSWORD_LENGTH characters with letters and numbers."

            "ERROR_USER_DISABLED",
            "USER_DISABLED" ->
                "This account has been disabled. Please contact HIRAYA support."

            "ERROR_USER_TOKEN_EXPIRED",
            "USER_TOKEN_EXPIRED",
            "ERROR_INVALID_USER_TOKEN",
            "INVALID_USER_TOKEN" ->
                "Your sign-in session expired. Please sign in again."

            "ERROR_TOO_MANY_REQUESTS",
            "TOO_MANY_ATTEMPTS_TRY_LATER" ->
                "Too many attempts right now. Please wait a moment and try again."

            "ERROR_OPERATION_NOT_ALLOWED",
            "OPERATION_NOT_ALLOWED" ->
                when {
                    isGoogleSignIn ->
                        "Google Sign-In is not enabled in Firebase Authentication yet. Enable Google in Firebase Console or sign in with email and password."
                    isSignUp ->
                        "Email/Password registration is not enabled in Firebase Authentication yet. Enable Email/Password in Firebase Console or continue with Google."
                    else ->
                        "Email/Password sign-in is not enabled in Firebase Authentication yet. Enable Email/Password in Firebase Console or continue with Google."
                }

            "ERROR_NETWORK_REQUEST_FAILED" ->
                "No internet connection. Please check your network and try again."

            "ERROR_REQUIRES_RECENT_LOGIN" ->
                "Please sign in again to complete this action."

            else -> {
                val clean = fallbackMessage?.trim().orEmpty()
                if (!isGoogleSignIn && clean.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true)) {
                    "Incorrect email or password. Please check your details and try again."
                } else if (clean.contains("OPERATION_NOT_ALLOWED", ignoreCase = true)) {
                    if (isGoogleSignIn) {
                        "Google Sign-In is not enabled in Firebase Authentication yet. Enable Google in Firebase Console or sign in with email and password."
                    } else {
                        "Email/Password sign-in is not enabled in Firebase Authentication yet. Enable Email/Password in Firebase Console or continue with Google."
                    }
                } else if (clean.isNotBlank()) {
                    clean
                } else if (isGoogleSignIn) {
                    "Unable to sign in with Google right now. Please try again."
                } else if (isSignUp) {
                    "Unable to create your account right now. Please try again."
                } else {
                    "Unable to sign in right now. Please try again."
                }
            }
        }
    }
}
