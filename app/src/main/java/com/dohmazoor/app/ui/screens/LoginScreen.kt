package com.dohmazoor.app.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dohmazoor.app.R
import com.dohmazoor.app.auth.AuthRepository
import com.dohmazoor.app.auth.AuthResult
import com.dohmazoor.app.auth.OtpChallenge

private enum class LoginTab { PHONE, GMAIL }

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onAuthenticated: () -> Unit
) {
    var tab by remember { mutableStateOf(LoginTab.PHONE) }
    var displayName by remember { mutableStateOf("") }

    // Phone OTP state
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var activeChallenge by remember { mutableStateOf<OtpChallenge?>(null) }

    // Gmail state
    var gmailInput by remember { mutableStateOf("") }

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
                    text = "Sign in with your Phone Number or Gmail account to create profiles, save bookings & help local workers.",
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
                    // Method switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = tab == LoginTab.PHONE,
                            onClick = { tab = LoginTab.PHONE; errorText = "" },
                            modifier = Modifier.weight(1f),
                            label = { Text("Phone (+91)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null, modifier = Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = tab == LoginTab.GMAIL,
                            onClick = { tab = LoginTab.GMAIL; errorText = "" },
                            modifier = Modifier.weight(1f),
                            label = { Text("Gmail Account", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Rounded.Email, null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Your Name (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (tab == LoginTab.PHONE) {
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

                        if (activeChallenge == null) {
                            Button(
                                onClick = {
                                    authRepository.requestPhoneOtp(phoneInput)
                                        .onSuccess {
                                            activeChallenge = it
                                            otpInput = ""
                                            errorText = ""
                                        }
                                        .onFailure { errorText = it.message ?: "Invalid phone number." }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Send 6-Digit OTP", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            // Local preview/demo OTP notice
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x1F10B981),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Demo OTP for ${activeChallenge!!.normalizedPhone}",
                                        fontSize = 11.sp,
                                        color = Color(0xFF047857),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = activeChallenge!!.code,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFF047857)
                                    )
                                    Text(
                                        text = "Local offline verification active. Connect Firebase Auth for real SMS.",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = {
                                    if (it.length <= 6) otpInput = it.filter(Char::isDigit)
                                    errorText = ""
                                },
                                label = { Text("Enter 6-Digit OTP") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        when (val res = authRepository.verifyPhoneOtp(phoneInput, otpInput, displayName)) {
                                            is AuthResult.Success -> onAuthenticated()
                                            is AuthResult.Error -> errorText = res.message
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Verify & Sign In", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        authRepository.requestPhoneOtp(phoneInput)
                                            .onSuccess { activeChallenge = it; otpInput = ""; errorText = "" }
                                            .onFailure { errorText = it.message ?: "Error" }
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Resend", fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = gmailInput,
                            onValueChange = { gmailInput = it; errorText = "" },
                            label = { Text("Gmail / Email Address") },
                            placeholder = { Text("yourname@gmail.com") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                        )
                        Button(
                            onClick = {
                                when (val res = authRepository.signInWithGmail(gmailInput, displayName)) {
                                    is AuthResult.Success -> onAuthenticated()
                                    is AuthResult.Error -> errorText = res.message
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Continue with Gmail", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Saves session locally now. Connect Firebase Google Sign-In (`google-services.json`) for one-tap OAuth.",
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Skip for now — Continue as Guest")
                    }
                }
            }
        }
    }
}
