package com.example.ui.screens

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.catalog.HirayaCatalogs
import com.example.data.repository.AuthRepository
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaLogoWordmark
import com.example.ui.components.StatusBanner
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldDeep
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.PlayfairDisplayFamily
import com.google.firebase.auth.FirebaseUser

@Composable
fun AuthScreen(
    isSigningIn: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onDismissBanner: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onAttemptSilentSignIn: () -> Unit
) {
    LaunchedEffect(Unit) {
        Log.i(AuthRepository.DIAG_TAG, "[Stage 8] AuthScreen entered; triggering silent sign-in check")
        onAttemptSilentSignIn()
    }
    LaunchedEffect(statusMessage, statusIsError, isSigningIn) {
        if (!statusMessage.isNullOrBlank()) {
            Log.i(
                AuthRepository.DIAG_TAG,
                "[Stage 8] AuthScreen banner: isError=$statusIsError, isSigningIn=$isSigningIn, message=$statusMessage"
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_login_hero),
            contentDescription = "HIRAYA Stage Backdrop",
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.32f to HirayaVoid.copy(alpha = 0.28f),
                        0.56f to HirayaVoid.copy(alpha = 0.82f),
                        0.82f to HirayaVoid.copy(alpha = 0.96f),
                        1.0f to HirayaVoid
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            Spacer(Modifier.height(180.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color(0xFF1F1238).copy(alpha = 0.90f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(HirayaGold, HirayaMagenta))
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "HIRAYA Crown",
                            tint = HirayaGold,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Text(
                    text = "HIRAYA",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 5.sp,
                        brush = Brush.horizontalGradient(listOf(HirayaGold, HirayaTextPrimary, HirayaGoldDeep))
                    )
                )

                Surface(
                    color = Color(0xFF281748).copy(alpha = 0.85f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.50f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = HirayaGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "LIVE · CONNECT · SHINE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = CinzelFamily,
                                color = HirayaGold,
                                letterSpacing = 1.6.sp
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatusBanner(
                    message = statusMessage,
                    isError = statusIsError,
                    onDismiss = onDismissBanner
                )

                Surface(
                    color = HirayaObsidian.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(
                            listOf(
                                HirayaMagenta.copy(alpha = 0.75f),
                                HirayaViolet.copy(alpha = 0.75f),
                                HirayaGold.copy(alpha = 0.55f)
                            )
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Button(
                            onClick = {
                                Log.i(AuthRepository.DIAG_TAG, "[Stage 1] Continue with Google button tapped")
                                onGoogleSignIn()
                            },
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = HirayaTextPrimary,
                                disabledContainerColor = Color.Transparent,
                                disabledContentColor = HirayaTextSecondary
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(HirayaViolet, HirayaMagenta)
                                        ),
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = HirayaGold.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(999.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = HirayaTextPrimary
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_google_logo),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = "Continue with Google",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = HirayaTextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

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
        city: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    LaunchedEffect(firebaseUser.uid) {
        Log.i(
            AuthRepository.DIAG_TAG,
            "[Stage 8] CompleteProfileScreen entered for uid=${firebaseUser.uid}, email=${firebaseUser.email}"
        )
    }
    val defaultName = firebaseUser.displayName?.take(40).orEmpty()
    val defaultUser = firebaseUser.email
        ?.substringBefore("@")
        ?.lowercase()
        ?.replace(Regex("[^a-z0-9_.]"), "")
        ?.take(24)
        ?.ifBlank { "hiraya_member" }
        ?: "hiraya_member"

    var displayName by remember { mutableStateOf(defaultName) }
    var username by remember { mutableStateOf(defaultUser) }
    var bigoId by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("Official HIRAYA community member.") }
    var city by remember { mutableStateOf("Metro Manila") }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) avatarUri = uri
    }

    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(scroll)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HirayaLogoWordmark(fontSizeSp = 20)
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, HirayaBorder),
                modifier = Modifier.testTag("onboarding_sign_out_button")
            ) {
                Text("Switch Account")
            }
        }

        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Complete Your HIRAYA Profile", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Signed in as ${firebaseUser.email ?: "Google User"}",
                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
            )

            StatusBanner(statusMessage, statusIsError, onDismissBanner)

            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(98.dp)
                    .clip(CircleShape)
                    .background(HirayaSurface)
                    .border(2.dp, HirayaGold, CircleShape)
                    .clickable {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("onboarding_pick_avatar"),
                contentAlignment = Alignment.Center
            ) {
                if (avatarUri != null) {
                    AsyncImage(
                        model = avatarUri,
                        contentDescription = "Selected profile picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = "Upload photo", tint = HirayaGold)
                        Text("Avatar", style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary))
                    }
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_display_name")
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' } },
                label = { Text("@username (unique)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_username")
            )

            OutlinedTextField(
                value = bigoId,
                onValueChange = { bigoId = it },
                label = { Text("HIRAYA / Host ID (optional)") },
                placeholder = { Text("Auto-generated if left blank") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_bigo_id")
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Bio / Intro") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Home City", style = MaterialTheme.typography.labelMedium.copy(color = HirayaTextSecondary))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HirayaCatalogs.PH_CITIES.take(3).forEach { c ->
                    val selected = city == c
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable { city = c },
                        color = if (selected) HirayaViolet else HirayaSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = c,
                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextPrimary),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            StatusBanner(statusMessage, statusIsError, onDismissBanner)

            HirayaGradientButton(
                text = "Enter HIRAYA",
                isLoading = isBusy,
                onClick = {
                    onSubmitProfile(displayName, username, bigoId, avatarUri, bio, "Philippines", city)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_submit_button")
            )
        }
    }
}
