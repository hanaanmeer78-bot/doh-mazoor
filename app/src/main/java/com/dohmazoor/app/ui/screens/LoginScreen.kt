package com.dohmazoor.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dohmazoor.app.R
import com.dohmazoor.app.auth.AuthRepository
import com.dohmazoor.app.auth.AuthResult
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

    var tab by remember { mutableStateOf(LoginTab.GOOGLE) }
    var displayName by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var sentToPhone by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }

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
                    text = "Sign in to sync worker profiles, saved helpers & bookings live across phones.",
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
                            label = { Text("Phone (+91)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    if (tab == LoginTab.GOOGLE) {
                        Text(
                            text = "One-tap Firebase Google Sign-In keeps your profiles and bookings synced securely.",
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

                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = {
                                phoneInput = it.filter { ch -> ch.isDigit() || ch == '+' }
                                errorText = ""
                            },
                            label = { Text("Mobile Number (+91)") },
                            placeholder = { Text("9829012345") },
                            prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                        )

                        if (sentToPhone == null) {
                            Button(
                                onClick = {
                                    val activity = context.findActivity()
                                    if (activity == null) {
                                        errorText = "Unable to start SMS verification."
                                        return@Button
                                    }
                                    errorText = ""
                                    isLoading = true
                                    authRepository.requestPhoneOtp(
                                        activity = activity,
                                        rawPhone = phoneInput,
                                        displayName = displayName,
                                        onCodeSent = { normalized ->
                                            isLoading = false
                                            sentToPhone = normalized
                                            otpInput = ""
                                        },
                                        onAutoVerified = {
                                            isLoading = false
                                            onAuthenticated()
                                        },
                                        onError = { msg ->
                                            isLoading = false
                                            errorText = msg
                                        }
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
                                    Text("Sending SMS OTP...", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Send SMS OTP", fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = "Uses Firebase Phone Auth SMS. Enable Phone provider & SHA fingerprint in Firebase Console if prompted.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = "Enter the 6-digit SMS code sent to $sentToPhone",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = {
                                    if (it.length <= 6) otpInput = it.filter(Char::isDigit)
                                    errorText = ""
                                },
                                label = { Text("6-Digit SMS OTP") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        isLoading = true
                                        errorText = ""
                                        scope.launch {
                                            when (val res = authRepository.verifyPhoneOtp(phoneInput, otpInput, displayName)) {
                                                is AuthResult.Success -> onAuthenticated()
                                                is AuthResult.Error -> errorText = res.message
                                            }
                                            isLoading = false
                                        }
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Verify & Sign In", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val activity = context.findActivity() ?: return@OutlinedButton
                                        isLoading = true
                                        errorText = ""
                                        authRepository.requestPhoneOtp(
                                            activity = activity,
                                            rawPhone = phoneInput,
                                            displayName = displayName,
                                            onCodeSent = { normalized ->
                                                isLoading = false
                                                sentToPhone = normalized
                                                otpInput = ""
                                            },
                                            onAutoVerified = {
                                                isLoading = false
                                                onAuthenticated()
                                            },
                                            onError = { msg ->
                                                isLoading = false
                                                errorText = msg
                                            }
                                        )
                                    },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Resend", fontSize = 12.sp)
                                }
                            }
                        }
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
