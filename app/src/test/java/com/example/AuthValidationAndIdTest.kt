package com.example

import com.example.core.AuthGender
import com.example.core.AuthValidation
import com.example.core.HirayaIdFormat
import com.example.core.PasswordStrength
import com.example.core.PendingSignupDraft
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.UserAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import java.time.LocalDate

class AuthValidationAndIdTest {

    @Test
    fun emailValidation_acceptsValidAndRejectsMalformedOrBlank() {
        assertNull(AuthValidation.validateEmail("creator@hiraya.app"))
        assertNull(AuthValidation.validateEmail("  alice.santos+live@example.co.ph  "))
        assertNotNull(AuthValidation.validateEmail(""))
        assertNotNull(AuthValidation.validateEmail("   "))
        assertNotNull(AuthValidation.validateEmail("not-an-email"))
        assertNotNull(AuthValidation.validateEmail("missing@tld"))
        assertNotNull(AuthValidation.validateEmail("@missinguser.com"))
    }

    @Test
    fun passwordValidation_andStrength_enforceLengthAndCharacterMix() {
        assertNotNull(AuthValidation.validateNewPassword(""))
        assertNotNull(AuthValidation.validateNewPassword("short1a"))
        assertNotNull(AuthValidation.validateNewPassword("onlyletters"))
        assertNotNull(AuthValidation.validateNewPassword("123456789"))
        assertNull(AuthValidation.validateNewPassword("hiraya2026"))
        assertNull(AuthValidation.validateNewPassword("HirayaLive!2026"))

        assertEquals(PasswordStrength.EMPTY, AuthValidation.evaluatePasswordStrength(""))
        assertEquals(PasswordStrength.WEAK, AuthValidation.evaluatePasswordStrength("abc123"))
        assertEquals(PasswordStrength.FAIR, AuthValidation.evaluatePasswordStrength("hiraya12"))
        assertEquals(PasswordStrength.STRONG, AuthValidation.evaluatePasswordStrength("HirayaLive2026!"))
    }

    @Test
    fun signInPassword_allowsLegacyNonEmptyPasswordsAndRejectsBlank() {
        assertNotNull(AuthValidation.validateSignInPassword(""))
        assertNull(AuthValidation.validateSignInPassword("123456"))
    }

    @Test
    fun confirmPassword_detectsMismatchAndBlank() {
        assertNotNull(AuthValidation.validateConfirmPassword("Hiraya2026", ""))
        assertNotNull(AuthValidation.validateConfirmPassword("Hiraya2026", "Hiraya2025"))
        assertNull(AuthValidation.validateConfirmPassword("Hiraya2026", "Hiraya2026"))
    }

    @Test
    fun displayNameAndGenderValidation_enforcesBounds() {
        assertNotNull(AuthValidation.validateDisplayName(""))
        assertNotNull(AuthValidation.validateDisplayName("A"))
        assertNotNull(AuthValidation.validateDisplayName("A".repeat(61)))
        assertNull(AuthValidation.validateDisplayName("Miyu Santos"))

        assertNotNull(AuthValidation.validateGender(null))
        AuthGender.entries.forEach { gender ->
            assertNull(AuthValidation.validateGender(gender))
            assertEquals(gender, AuthGender.fromStorage(gender.storageValue))
            assertEquals(gender, AuthGender.fromStorage(gender.label.lowercase()))
        }
        assertEquals(
            listOf("Male", "Female", "Other", "Prefer not to say"),
            AuthGender.entries.map { it.label }
        )
    }

    @Test
    fun automaticAgeCalculation_handlesPassedTodayUpcomingLeapDayAndFuture() {
        val today = LocalDate.of(2026, 6, 15)

        // Birthday already passed this year
        assertEquals(26, AuthValidation.calculateAge(LocalDate.of(2000, 5, 14), today))
        // Birthday is exactly today
        assertEquals(26, AuthValidation.calculateAge(LocalDate.of(2000, 6, 15), today))
        // Birthday upcoming tomorrow
        assertEquals(25, AuthValidation.calculateAge(LocalDate.of(2000, 6, 16), today))
        // Leap day birth date (Feb 29, 2000)
        assertEquals(26, AuthValidation.calculateAge(LocalDate.of(2000, 2, 29), LocalDate.of(2026, 3, 1)))
        assertEquals(25, AuthValidation.calculateAge(LocalDate.of(2000, 2, 29), LocalDate.of(2026, 2, 28)))
        // Future birthdate returns null
        assertNull(AuthValidation.calculateAge(LocalDate.of(2026, 6, 16), today))
    }

    @Test
    fun birthdateValidation_andStrictIsoParsing_rejectInvalidAndUnderage() {
        val today = LocalDate.of(2026, 6, 15)

        assertNull(AuthValidation.parseBirthdateIso("2000-02-30"))
        assertNull(AuthValidation.parseBirthdateIso("2001-02-29"))
        assertNotNull(AuthValidation.parseBirthdateIso("2000-02-29"))
        assertNull(AuthValidation.parseBirthdateIso("not-a-date"))

        // Null / future / under 13 rejected
        assertNotNull(AuthValidation.validateBirthdate(null, today))
        assertNotNull(AuthValidation.validateBirthdate(LocalDate.of(2027, 1, 1), today))
        assertNotNull(AuthValidation.validateBirthdate(LocalDate.of(2013, 6, 16), today)) // 12 yrs
        // Exactly 13 today accepted
        assertNull(AuthValidation.validateBirthdate(LocalDate.of(2013, 6, 15), today))
        // Over 120 rejected
        assertNotNull(AuthValidation.validateBirthdate(LocalDate.of(1900, 1, 1), today))
        // Typical adult accepted
        assertNull(AuthValidation.validateBirthdate(LocalDate.of(1998, 11, 22), today))

        // UTC millis round-trip preserves exact calendar day
        val sample = LocalDate.of(2001, 5, 14)
        val millis = AuthValidation.localDateToUtcMillis(sample)
        assertEquals(sample, AuthValidation.utcMillisToLocalDate(millis))
        assertEquals("2001-05-14", AuthValidation.formatBirthdateIso(sample))
        assertEquals("May 14, 2001", AuthValidation.formatBirthdateDisplay(sample))
    }

    @Test
    fun hirayaIdFormat_generatesValidUniquePermanentIdsAndNormalizesKey() {
        val rng = SecureRandom()
        val generated = (1..250).map { HirayaIdFormat.generateCandidate(rng) }.toSet()
        assertTrue("Expected high uniqueness across 250 generated IDs", generated.size >= 248)
        generated.forEach { id ->
            assertTrue("ID $id should match HRY-XXXXXXXX", HirayaIdFormat.isValid(id))
            assertTrue("ID $id should be 12 chars", id.length == 12)
            assertTrue(id.startsWith("HRY-"))
            assertEquals(id.lowercase(), HirayaIdFormat.normalizeKey(id))
        }

        assertTrue(HirayaIdFormat.isValid("HRY-00482910"))
        assertTrue(HirayaIdFormat.isValid("HRY-AB12CD34"))
        assertFalse(HirayaIdFormat.isValid("HRY-1234567"))
        assertFalse(HirayaIdFormat.isValid("HRY-123456789"))
        assertFalse(HirayaIdFormat.isValid("hry-12345678"))
        assertFalse(HirayaIdFormat.isValid("100250026"))
        assertFalse(HirayaIdFormat.isValid(""))
    }

    @Test
    fun deriveUsernameBase_alwaysProducesRulesCompliantHandle() {
        val rulesRegex = Regex("^[a-z0-9_.]{3,24}$")
        val samples = listOf(
            Triple("Queen Miyu", "miyu@example.com", "uid123456"),
            Triple("✨🌟", "star.live@example.com", "uid987654"),
            Triple("Jo", "ab@example.com", "xyz99887766"),
            Triple("Very Long Display Name With Spaces And Symbols!!!", "long@example.com", "uid0001")
        )
        samples.forEach { (name, email, uid) ->
            val handle = AuthValidation.deriveUsernameBase(name, email, uid)
            assertTrue("Handle '$handle' failed rules regex", rulesRegex.matches(handle))
        }
    }

    @Test
    fun firebaseAuthErrorMapping_handlesDuplicateEmailInvalidCredentialsAndProviderConfig() {
        val dupMsg = AuthValidation.mapFirebaseAuthError("ERROR_EMAIL_ALREADY_IN_USE", isSignUp = true)
        assertTrue(dupMsg.contains("already exists", ignoreCase = true))

        val invalidCred = AuthValidation.mapFirebaseAuthError("ERROR_INVALID_CREDENTIAL")
        val wrongPwd = AuthValidation.mapFirebaseAuthError("ERROR_WRONG_PASSWORD")
        val userNotFound = AuthValidation.mapFirebaseAuthError("ERROR_USER_NOT_FOUND")
        assertEquals(invalidCred, wrongPwd)
        assertEquals(invalidCred, userNotFound)
        assertTrue(invalidCred.contains("Incorrect email or password", ignoreCase = true))

        val weakPwd = AuthValidation.mapFirebaseAuthError("ERROR_WEAK_PASSWORD", isSignUp = true)
        assertTrue(weakPwd.contains("at least 8", ignoreCase = true))

        val rateLimit = AuthValidation.mapFirebaseAuthError("ERROR_TOO_MANY_REQUESTS")
        assertTrue(rateLimit.contains("Too many attempts", ignoreCase = true))

        val disabledProvider = AuthValidation.mapFirebaseAuthError("ERROR_OPERATION_NOT_ALLOWED", isSignUp = true)
        assertTrue(disabledProvider.contains("Firebase Console", ignoreCase = true))

        val networkErr = AuthValidation.mapFirebaseAuthError("ERROR_NETWORK_REQUEST_FAILED")
        assertTrue(networkErr.contains("internet", ignoreCase = true))

        val googleInvalidCred = AuthValidation.mapFirebaseAuthError("ERROR_INVALID_CREDENTIAL", isGoogleSignIn = true)
        assertFalse(googleInvalidCred.contains("Incorrect email or password", ignoreCase = true))
        assertTrue(googleInvalidCred.contains("Google Sign-In", ignoreCase = true))

        val googleConflict = AuthValidation.mapFirebaseAuthError(
            "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL",
            isGoogleSignIn = true
        )
        assertTrue(googleConflict.contains("different sign-in method", ignoreCase = true))

        val googleDisabled = AuthValidation.mapFirebaseAuthError("ERROR_OPERATION_NOT_ALLOWED", isGoogleSignIn = true)
        assertTrue(googleDisabled.contains("Google Sign-In is not enabled", ignoreCase = true))
    }

    @Test
    fun pendingSignupDraft_roundTripSerialization_neverIncludesPassword() {
        val draft = PendingSignupDraft(
            uid = "uid_abc_123",
            displayName = "Alice Santos",
            gender = AuthGender.FEMALE.storageValue,
            birthdateIso = "2000-05-14"
        )
        val raw = draft.toJsonString()
        assertFalse(raw.contains("password", ignoreCase = true))
        val restored = PendingSignupDraft.fromJsonString(raw)
        assertEquals(draft, restored)
    }

    @Test
    fun userAccountAndDirectory_resolvedHirayaId_preservesLegacyAccounts() {
        val legacy = UserAccount(uid = "legacy_1", bigoId = "100250026")
        assertEquals("100250026", legacy.resolvedHirayaId)

        val modern = UserAccount(uid = "new_1", bigoId = "HRY-48291037", hirayaId = "HRY-48291037")
        assertEquals("HRY-48291037", modern.resolvedHirayaId)

        val legacyDir = MemberDirectoryProfile(uid = "legacy_1", bigoId = "100250026")
        assertEquals("100250026", legacyDir.resolvedHirayaId)
        val modernDir = MemberDirectoryProfile(uid = "new_1", bigoId = "HRY-48291037", hirayaId = "HRY-48291037")
        assertEquals("HRY-48291037", modernDir.resolvedHirayaId)
    }

    @Test
    fun failSafeRegistrationMessages_areClearAndReassureExistingUsers() {
        val unavailable = com.example.data.repository.AuthRepository.REGISTRATION_UNAVAILABLE_MESSAGE
        val serverErr = com.example.data.repository.AuthRepository.REGISTRATION_SERVER_ERROR_MESSAGE
        val syncPending = com.example.data.repository.AuthRepository.REGISTRATION_SYNC_PENDING_MESSAGE

        assertTrue(unavailable.contains("temporarily unavailable", ignoreCase = true))
        assertTrue(unavailable.contains("sign in", ignoreCase = true))
        assertTrue(serverErr.contains("temporarily unavailable", ignoreCase = true))
        assertTrue(syncPending.contains("syncing", ignoreCase = true))
    }

    @Test
    fun secretsConfig_treatsPlaceholderOrBlankBackendUrlAsUnconfigured() {
        val raw = BuildConfig.HIRAYA_API_BASE_URL.trim().trim('"', '\'')
        val resolved = com.example.core.SecretsConfig.hirayaApiBaseUrl
        if (raw.isBlank() || raw.startsWith("YOUR_")) {
            assertEquals("", resolved)
        } else {
            assertTrue(resolved.startsWith("http://") || resolved.startsWith("https://"))
            assertFalse(resolved.endsWith("/"))
        }
    }
}
