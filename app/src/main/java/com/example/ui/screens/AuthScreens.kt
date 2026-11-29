package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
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
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaLogoWordmark
import com.example.ui.components.StatusBanner
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaGold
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
        onAttemptSilentSignIn()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.hiraya_login_hero),
            contentDescription = "HIRAYA Stage Backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.45f
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            HirayaVoid.copy(alpha = 0.65f),
                            HirayaVoid.copy(alpha = 0.88f),
                            HirayaVoid
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = Color(0xFF281748).copy(alpha = 0.85f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.55f))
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

                Text(
                    text = "HIRAYA",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontSize = 44.sp,
                        letterSpacing = 5.sp,
                        brush = Brush.horizontalGradient(listOf(HirayaTextPrimary, HirayaGold, HirayaMagenta))
                    )
                )

                Text(
                    text = "The Filipino Live Broadcast, Voice Party, PK Arena & Creator Community.",
                    style = MaterialTheme.typography.bodyLarge.copy(color = HirayaTextSecondary),
                    textAlign = TextAlign.Center
                )
            }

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
                    color = HirayaObsidian.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, HirayaViolet.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = HirayaGold
                            )
                            Column {
                                Text("Verified Creator Sign-In", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Sign in securely with your Google account to sync your wallet, live rooms, and HIRAYA profile.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                )
                            }
                        }

                        Button(
                            onClick = onGoogleSignIn,
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF14121E)
                            )
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = HirayaViolet
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = HirayaViolet,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.size(10.dp))
                                Text(
                                    text = "Continue with Google",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = Color(0xFF14121E),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "By continuing, you agree to the HIRAYA Community Rules & Zero-NSFW Safety Policy.",
                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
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
