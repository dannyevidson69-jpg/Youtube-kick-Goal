package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.ui.theme.*
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
        }
    }
}

fun signOutWithCredentialClear(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isCheckingSilent by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingSilent = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingSilent = false
            },
            scope = scope,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian),
        contentAlignment = Alignment.Center,
    ) {
        // Static local bundled HD artwork collage — zero unauthenticated Firestore reads
        AuthThumbnailCollageBackdrop(modifier = Modifier.fillMaxSize())

        // High-contrast dark vignette scrim so sign-in controls pop effortlessly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to GoalObsidian.copy(alpha = 0.42f),
                            0.35f to GoalObsidian.copy(alpha = 0.68f),
                            0.72f to GoalObsidian.copy(alpha = 0.9f),
                            1.0f to GoalObsidian
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Subtle platform pill row echoing YouTube / Kick energy
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuthTagBadge(text = "LIVE", background = GoalLiveBadge, content = Color.White)
                AuthTagBadge(text = "4K HIGHLIGHTS", background = GoalObsidian.copy(alpha = 0.78f), content = GoalCyanAccent)
                AuthTagBadge(text = "SHORTS", background = GoalObsidian.copy(alpha = 0.78f), content = GoalEmeraldPrimary)
            }

            // Frosted brand header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(listOf(GoalEmeraldPrimary, GoalCyanAccent))
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "G",
                        color = GoalObsidian,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                    )
                }

                Column {
                    Text(
                        text = "GOAL",
                        color = TextPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp,
                    )
                    Text(
                        text = "Watch • Stream Live • Shorts",
                        color = GoalEmeraldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    )
                }
            }

            // Frosted Obsidian card with safety pledge & Google Sign-In
            Surface(
                color = GoalDarkSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoalBorder.copy(alpha = 0.8f), RoundedCornerShape(22.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Live football streams, HD match highlights, and creator Shorts in one arena.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AuthHighlightRow(
                            icon = Icons.Default.SportsSoccer,
                            tint = GoalEmeraldPrimary,
                            title = "Live Streams & Shorts",
                            subtitle = "Real video playback and cloud-synced live chat.",
                        )
                        AuthHighlightRow(
                            icon = Icons.Default.Shield,
                            tint = GoalCyanAccent,
                            title = "Contributor Covenant 3.0",
                            subtitle = "Clear community rules and a 4-rung enforcement ladder.",
                        )
                        AuthHighlightRow(
                            icon = Icons.Default.VerifiedUser,
                            tint = GoalGoldAccent,
                            title = "Private & User-Scoped",
                            subtitle = "Reports and likes are secured to your Google account.",
                        )
                    }

                    errorMessage?.let { msg ->
                        Surface(
                            color = GoalCoralRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GoalCoralRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .testTag("auth_error_banner"),
                        ) {
                            Text(
                                text = msg,
                                color = GoalCoralRed,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    if (isCheckingSilent) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = GoalEmeraldPrimary,
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = "Checking Google session...",
                                color = TextSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }

                    // Always render visible interactive Google Sign-In fallback button
                    Button(
                        onClick = {
                            errorMessage = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                    errorMessage = "Sign-in was cancelled. Tap below to try again."
                                },
                            )
                        },
                        enabled = !isSigningIn,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoalEmeraldPrimary,
                            contentColor = GoalObsidian,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = GoalObsidian,
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            Text(
                                text = "Sign in with Google",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }

                    Text(
                        text = "By continuing, you agree to uphold GOAL's Code of Conduct.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthThumbnailCollageBackdrop(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .graphicsLayer {
                rotationZ = -7f
                scaleX = 1.24f
                scaleY = 1.24f
            }
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuthCollageTile(R.drawable.img_thumb_ucl_live, "LIVE • UCL", Modifier.height(175.dp))
            AuthCollageTile(R.drawable.img_thumb_street_skills, "FREESTYLE", Modifier.height(210.dp))
            AuthCollageTile(R.drawable.img_thumb_locker_pro, "PRO", Modifier.height(185.dp))
            AuthCollageTile(R.drawable.img_thumb_fifa_esports, "ESPORTS", Modifier.height(190.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .offset(y = (-42).dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuthCollageTile(R.drawable.img_thumb_short_bicycle, "SHORTS", Modifier.height(255.dp))
            AuthCollageTile(R.drawable.img_thumb_fifa_esports, "LIVE • FIFA", Modifier.height(190.dp))
            AuthCollageTile(R.drawable.img_thumb_ucl_live, "4K MATCH", Modifier.height(205.dp))
            AuthCollageTile(R.drawable.img_thumb_street_skills, "SKILLS", Modifier.height(190.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .offset(y = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuthCollageTile(R.drawable.img_thumb_locker_pro, "EXCLUSIVE", Modifier.height(195.dp))
            AuthCollageTile(R.drawable.img_thumb_ucl_live, "HIGHLIGHTS", Modifier.height(185.dp))
            AuthCollageTile(R.drawable.img_thumb_short_bicycle, "VIRAL CLIP", Modifier.height(245.dp))
            AuthCollageTile(R.drawable.img_thumb_fifa_esports, "WATCHPARTY", Modifier.height(180.dp))
        }
    }
}

@Composable
private fun AuthCollageTile(
    @DrawableRes resId: Int,
    tag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    if (tag.startsWith("LIVE")) GoalLiveBadge else Color.Black.copy(alpha = 0.68f)
                )
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = tag,
                color = if (tag.startsWith("LIVE")) Color.White else GoalEmeraldPrimary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
private fun AuthTagBadge(
    text: String,
    background: Color,
    content: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .border(1.dp, content.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = content,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun AuthHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 12.sp,
            )
        }
    }
}
