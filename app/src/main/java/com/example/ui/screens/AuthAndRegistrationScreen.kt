package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.model.ApprovalStatus
import com.example.model.MessengerAnimal
import com.example.model.UserAccount
import com.example.ui.components.MessengerAnimalIllustration
import com.example.ui.components.RpgButton
import com.example.ui.components.RpgCard
import com.example.ui.components.RpgAmbientBackdrop
import com.example.ui.components.RpgPageHero
import com.example.ui.theme.MutedGold
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuthException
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

private fun ensureFirebaseInitialized(context: Context): Boolean {
    return runCatching {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            true
        } else {
            FirebaseApp.initializeApp(context) != null
        }
    }.getOrElse { e ->
        Log.e("Auth", "Firebase initialization failed", e)
        false
    }
}

private fun formatFirebaseAuthError(e: FirebaseAuthException): String {
    Log.e("Auth", "FirebaseAuthException [${e.errorCode}]: ${e.message}", e)
    return when (e.errorCode) {
        "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_CUSTOM_TOKEN" ->
            "Sign-in credentials could not be verified. Please try again."
        "ERROR_USER_DISABLED" ->
            "This academy account has been disabled."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Network error during sign-in. Check your internet connection."
        "ERROR_APP_NOT_AUTHORIZED" ->
            "App signing certificate is not authorized for Firebase Auth."
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Google Sign-In is not enabled in Firebase Authentication."
        else -> e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Authentication error (${e.errorCode}). Please try again."
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (!ensureFirebaseInitialized(context)) {
        onUnauthenticated()
        return
    }
    if (runCatching { Firebase.auth.currentUser }.getOrNull() != null) {
        onAuthSuccess()
        return
    }
    if (credentialManager == null) {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity() ?: run { onUnauthenticated(); return }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else onUnauthenticated()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.w("Auth", "Auto sign-in FirebaseAuthException [${e.errorCode}]: ${e.message}")
            onUnauthenticated()
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
context: Context,
credentialManager: CredentialManager?,
onAuthSuccess: () -> Unit,
onAuthError: (String) -> Unit,
scope: CoroutineScope,
onAuthCancelled: () -> Unit = {}
) {
if (!ensureFirebaseInitialized(context)) {
onAuthError("Firebase is not configured properly on this device.")
return
}

if (credentialManager == null) {
    onAuthError("Google Credential Manager is unavailable.")
    return
}

val activity = context.findActivity() ?: run {
    onAuthError("Unable to launch Google Sign-In.")
    return
}

val clientId = try {
    context.getString(R.string.default_web_client_id).trim()
} catch (_: Exception) {
    onAuthError("Google Sign-In configuration is missing.")
    return
}

if (clientId.isBlank()) {
    onAuthError("Google Sign-In client ID is blank.")
    return
}

val signInOption = GetGoogleIdOption.Builder()
    .setServerClientId(clientId)
    .setFilterByAuthorizedAccounts(false)
    .setAutoSelectEnabled(false)
    .build()

val request = GetCredentialRequest.Builder()
    .addCredentialOption(signInOption)
    .build()

scope.launch {
    try {
        val credential = credentialManager
            .getCredential(activity, request)
            .credential

        if (credential is CustomCredential &&
            credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val token =
                GoogleIdTokenCredential.createFrom(credential.data).idToken

            val firebaseCredential =
                GoogleAuthProvider.getCredential(token, null)

            Firebase.auth.signInWithCredential(firebaseCredential).await()

            onAuthSuccess()
        } else {
            onAuthError("Unexpected Google credential type.")
        }

    } catch (e: GetCredentialCancellationException) {
        Log.e("Auth", "Google credential error", e)
        onAuthError(
            "Google Credential Error: ${e.javaClass.simpleName}: ${e.message}"
        )

    } catch (e: CancellationException) {
        throw e

    } catch (e: FirebaseAuthException) {
        onAuthError(formatFirebaseAuthError(e))

    } catch (e: Exception) {
        Log.e("Auth", "Google Sign-In failed", e)
        onAuthError(
            e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Google Sign-In failed."
        )
    }
}

}

fun signOutUser(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                    .onFailure { e -> Log.w("Auth", "Firebase signOut failed: ${e.message}") }
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }
            .onFailure { e -> Log.e("Auth", "CredentialManager init failed", e) }
            .getOrNull()
    }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(contentWindowInsets = WindowInsets.safeDrawing, containerColor = Color.Transparent) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            RpgAmbientBackdrop(Modifier.matchParentSize())
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 430.dp, max = 500.dp)
                        .clip(RoundedCornerShape(bottomStart = 38.dp, bottomEnd = 38.dp))
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_academy_world),
                        contentDescription = "The magical world of Bibliotica",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to Color(0x44100B25),
                                0.38f to Color(0x3320183B),
                                0.72f to Color(0xAA171126),
                                1f to Color(0xFF171126)
                            )
                        )
                    )
                    Surface(
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 22.dp),
                        color = Color(0xCC211832),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MutedGold.copy(alpha = 0.72f))
                    ) {
                        Text(
                            "✦  THE COMPANION ADVENTURE  ✦",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            color = Color(0xFFFFDE91),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    MessengerAnimalIllustration(
                        MessengerAnimal.BABY_DRAGON,
                        sizeDp = 154.dp,
                        modifier = Modifier.align(Alignment.Center).padding(top = 22.dp)
                    )
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, bottom = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "BIBLIOTICA",
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "HATCH • EXPLORE • BATTLE • DISCOVER",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFFD98B),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(9.dp))
                        Text(
                            "A living academy filled with curious creatures and forgotten realms.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFECE3FF),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        MessengerAnimalIllustration(MessengerAnimal.BABY_DRAGON, sizeDp = 88.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("YOUR LEGEND STARTS HERE", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Choose your companion, explore magical lands and grow your collection.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    RpgCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = Color(0xEE261D3D),
                        borderColor = MutedGold.copy(alpha = 0.65f)
                    ) {
                        Text("ENTER THE REALM", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Sign in to continue your adventure and keep your progress safe.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD9D0EE)
                        )
                        Spacer(Modifier.height(16.dp))
                        errorMsg?.let { msg ->
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            ) {
                                Text(
                                    msg,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        Button(
                            onClick = {
                                isLoading = true
                                errorMsg = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMsg = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isLoading = false
                                        errorMsg = "Google Sign-In was cancelled. Please try again."
                                    }
                                )
                            },
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth().height(58.dp).testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD477),
                                contentColor = Color(0xFF241832)
                            )
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color(0xFF241832),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Filled.Login, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text("Continue with Google", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Your academy account • Your companion • Your story",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            color = Color(0xFFBDB2D6),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "BIBLIOTICA  •  THE MAGIC LIVES IN YOUR NEXT CHOICE",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun RegistrationScrollScreen(
    defaultName: String,
    onRegister: (name: String, dept: String, collegeId: String) -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember { mutableStateOf(defaultName) }
    var department by remember { mutableStateOf("Arcane Literature") }
    var collegeId by remember { mutableStateOf("") }

    Scaffold(contentWindowInsets = WindowInsets.safeDrawing, containerColor = Color.Transparent) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            RpgAmbientBackdrop(Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            RpgPageHero(
                eyebrow = "YOUR STORY BEGINS HERE",
                title = "Academy Enrollment",
                subtitle = "Choose your path, register your details and receive your academy UID.",
                icon = Icons.Filled.School,
                accent = MutedGold
            )
            Spacer(Modifier.height(14.dp))
            RpgCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MessengerAnimalIllustration(MessengerAnimal.OWL, sizeDp = 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Academy Enrollment", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Complete your college details to receive an immutable UID and house allocation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("reg_name_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Department") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("reg_dept_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = collegeId,
                    onValueChange = { collegeId = it },
                    label = { Text("College Roll / Staff ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("reg_college_id_input")
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            "New accounts enroll as Student. God, Administrators, and Librarians can change roles.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                RpgButton(
                    text = "Submit Registration",
                    onClick = { onRegister(name, department, collegeId) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "submit_registration_button"
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Switch Google Account")
                }
            }
        }
    }
}
}

@Composable
fun PendingApprovalScreen(user: UserAccount, onSignOut: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Scaffold(contentWindowInsets = WindowInsets.safeDrawing, containerColor = Color.Transparent) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            RpgAmbientBackdrop(Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
            RpgPageHero(
                eyebrow = if (user.approvalEnum() == ApprovalStatus.REJECTED) "ACADEMY ENROLMENT" else "THE LIBRARIAN'S REVIEW",
                title = if (user.approvalEnum() == ApprovalStatus.REJECTED) "Enrollment Update" else "Verification in Progress",
                subtitle = if (user.approvalEnum() == ApprovalStatus.REJECTED) "Your application needs attention from the Grand Library desk." else "Your account is safely queued for academy verification.",
                icon = Icons.Filled.School,
                accent = MutedGold
            )
            Spacer(Modifier.height(14.dp))
            RpgCard(modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    MessengerAnimalIllustration(MessengerAnimal.OWL, sizeDp = 76.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (user.approvalEnum() == ApprovalStatus.REJECTED) "Registration Declined" else "Awaiting Librarian Verification",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (user.approvalEnum() == ApprovalStatus.REJECTED) {
                            "Please contact the Grand Library desk for enrollment assistance."
                        } else {
                            "A Librarian will verify your college ID soon, assign you to an academy house, and deliver your Magical Monster Egg."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Your Immutable UID: ${user.appUid}", fontWeight = FontWeight.Bold)
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(user.appUid))
                                copied = true
                            }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UID", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (copied) {
                        Text("UID copied!", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(onClick = onSignOut) {
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}
}
