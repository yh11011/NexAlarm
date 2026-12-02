package com.nexalarm.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.AuthRepository
import com.nexalarm.app.data.AuthUser
import com.nexalarm.app.ui.components.NexBackTopBar
import com.nexalarm.app.ui.components.NexSegmentedRow
import com.nexalarm.app.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    isOnboarding: Boolean,
    onSuccess: (AuthUser) -> Unit,
    onSkip: () -> Unit,
    onBack: (() -> Unit)?
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var usernameOrEmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentJob by remember { mutableStateOf<Job?>(null) }

    BackHandler(enabled = isLoading) {
        currentJob?.cancel()
        isLoading = false
        errorMessage = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        NexBackTopBar(
            title = S.loginTitle,
            onBack = if (!isOnboarding) onBack else null,
            trailing = {
                if (isOnboarding) {
                    TextButton(onClick = onSkip) {
                        Text(S.skip, color = TextSecondary, fontSize = 14.sp)
                    }
                }
            }
        )

        NexSegmentedRow(
            options = listOf(S.login, S.register),
            selectedIndex = selectedTab,
            onSelect = {
                selectedTab = it
                errorMessage = null
            },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = S.loginWelcome,
                fontSize = 14.sp,
                color = TextSecondary,
                lineHeight = 20.sp
            )

            OutlinedTextField(
                value = usernameOrEmail,
                onValueChange = { usernameOrEmail = it; errorMessage = null },
                label = { Text(S.usernameOrEmail) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(NexCornerRadius.control),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                colors = loginTextFieldColors()
            )

            if (selectedTab == 1) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(S.displayNameOptional) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors = loginTextFieldColors()
                )
            }

            OutlinedTextField(
                value = password,
                onValueChange = { password = it; errorMessage = null },
                label = { Text(S.password) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(NexCornerRadius.control),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (passwordVisible) {
                                if (isAppEnglish) "Hide password" else "隱藏密碼"
                            } else {
                                if (isAppEnglish) "Show password" else "顯示密碼"
                            },
                            tint = TextSecondary
                        )
                    }
                },
                colors = loginTextFieldColors()
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = DangerRed,
                    fontSize = 13.sp
                )
            }

            if (isOnboarding && errorMessage != null) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isAppEnglish) "Skip for now and use without account"
                        else "略過，先不登入直接使用",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    currentJob = scope.launch {
                        isLoading = true
                        errorMessage = null
                        val result = if (selectedTab == 0) {
                            AuthRepository.login(usernameOrEmail.trim(), password)
                        } else {
                            AuthRepository.register(
                                usernameOrEmail.trim(),
                                password,
                                displayName.trim().takeIf { it.isNotBlank() }
                            )
                        }
                        isLoading = false
                        result
                            .onSuccess { user -> onSuccess(user) }
                            .onFailure { e ->
                                if (e !is kotlinx.coroutines.CancellationException) {
                                    errorMessage = e.message ?: S.loginError
                                }
                            }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                enabled = !isLoading && usernameOrEmail.isNotBlank() && password.isNotBlank(),
                shape = RoundedCornerShape(NexCornerRadius.control),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue,
                    contentColor = TextOnPrimary,
                    disabledContainerColor = DarkSurface,
                    disabledContentColor = TextTertiary
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = TextOnPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (selectedTab == 0) S.login else S.register,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun loginTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = DarkSurface,
    unfocusedContainerColor = DarkSurface,
    focusedBorderColor = PrimaryBlue,
    unfocusedBorderColor = DarkBorder.copy(alpha = 0.6f),
    focusedLabelColor = PrimaryBlue,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = PrimaryBlue
)
