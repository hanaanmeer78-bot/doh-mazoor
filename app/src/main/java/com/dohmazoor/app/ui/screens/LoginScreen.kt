package com.dohmazoor.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dohmazoor.app.R
import com.dohmazoor.app.auth.AuthRepository
import com.dohmazoor.app.auth.AuthResult
import com.dohmazoor.app.auth.PhoneEmailAuthActivity
import com.dohmazoor.app.auth.PhoneEmailHelper
import kotlinx.coroutines.launch

private enum class LoginTab { GOOGLE, PHONE }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onAuthenticated: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val phoneEmailClientId = stringResource(id = R.string.phone_email_client_id).trim()

    var tab by remember { mutableStateOf(LoginTab.GOOGLE) }
    var displayName by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }

    val phoneEmailLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            isLoading = false
            return@rememberLauncherForActivityResult
        }
        val accessToken = result.data?.getStringExtra(PhoneEmailAuthActivity.EXTRA_ACCESS_TOKEN)
        if (accessToken.isNullOrBlank()) {
            isLoading = false
            errorText = "Verification did not return a token. Please try again."
            return@rememberLauncherForActivityResult
        }
        isLoading = true
        errorText = ""
        scope.launch {
            PhoneEmailHelper.fetchVerifiedPhone(accessToken, phoneEmailClientId)
                .onSuccess { phoneUser ->
                    when (val res = authRepository.signInWithPhoneEmail(phoneUser, displayName)) {
                        is AuthResult.Success -> onAuthenticated()
                        is AuthResult.Error -> errorText = res.message
                    }
                }
                .onFailure { err ->
                    errorText = err.message ?: "Could not confirm verified phone number."
                }
            isLoading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.doh_mazoor_logo),
                contentDescription = "DOH MAZOOR Logo",
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(22.dp))
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Welcome to DOH MAZOOR",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Sign in with Google for live cloud sync, or verify your mobile with free SMS OTP.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = tab == LoginTab.GOOGLE,
                            onClick = { tab = LoginTab.GOOGLE; errorText = "" },
                            modifier = Modifier.weight(1f),
                            label = { Text("Google Sign-In", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Rounded.AccountCircle, null, modifier = Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = tab == LoginTab.PHONE,
                            onClick = { tab = LoginTab.PHONE; errorText = "" },
                            modifier = Modifier.weight(1f),
                            label = { Text("Phone OTP", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    if (tab == LoginTab.GOOGLE) {
                        Text(
                            text = "One-tap Firebase Google Sign-In keeps worker profiles & bookings synced live across phones (100% free).",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val activity = context.findActivity()
                                if (activity == null) {
                                    errorText = "Unable to launch Google Sign-In from this context."
                                    return@Button
                                }
                                errorText = ""
                                isLoading = true
                                scope.launch {
                                    when (val res = authRepository.signInWithGoogle(activity)) {
                                        is AuthResult.Success -> onAuthenticated()
                                        is AuthResult.Error -> errorText = res.message
                                    }
                                    isLoading = false
                                }
                            },
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Signing in...", fontWeight = FontWeight.Bold)
                            } else {
                                Text("Continue with Google", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Your Name (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        Text(
                            text = "Verifies your +91 mobile number via Phone.Email free SMS OTP (no Google Cloud billing needed).",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                if (phoneEmailClientId.isBlank()) {
                                    errorText = "Phone.Email Client ID not set yet. Get a free Client ID at https://admin.phone.email and set PHONE_EMAIL_CLIENT_ID in GitHub Secrets/Variables (or rebuild)."
                                    return@Button
                                }
                                errorText = ""
                                isLoading = true
                                phoneEmailLauncher.launch(
                                    PhoneEmailAuthActivity.createIntent(context, phoneEmailClientId)
                                )
                            },
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Verifying...", fontWeight = FontWeight.Bold)
                            } else {
                                Text("Sign in with Phone OTP", fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(
                            text = if (phoneEmailClientId.isBlank()) {
                                "Setup needed: add PHONE_EMAIL_CLIENT_ID from admin.phone.email. Use Google Sign-In above for instant live cloud sync."
                            } else {
                                "Note: Phone.Email verifies locally on-device. Use Google Sign-In for live multi-phone Firestore sync."
                            },
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (errorText.isNotBlank()) {
                        Text(
                            text = errorText,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    HorizontalDivider()

                    TextButton(
                        onClick = {
                            authRepository.continueAsGuest()
                            onAuthenticated()
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Skip for now — Browse Offline as Guest")
                    }
                }
            }
        }
    }
}
