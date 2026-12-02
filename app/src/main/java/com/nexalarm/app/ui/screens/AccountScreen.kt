package com.nexalarm.app.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.components.NexSectionHeader
import com.nexalarm.app.ui.components.account.*
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.BillingManager

@Composable
fun AccountScreen(
    folderUsed: Int,
    alarmUsed: Int,
    billingManager: BillingManager,
    onPremiumStatusChanged: (Boolean) -> Unit,
    authUsername: String?,
    authDisplayName: String?,
    authToken: String?,
    onLoginClick: () -> Unit,
    onLogout: () -> Unit
) {
    val openMenu = LocalMenuAction.current
    val context = LocalContext.current
    val isPremium by billingManager.isPremium.collectAsState()
    val isLoggedIn = authUsername != null
    var showUpgradeDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    if (showChangePasswordDialog && authToken != null) {
        ChangePasswordDialog(
            token = authToken,
            onDismiss = { showChangePasswordDialog = false }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(NexCornerRadius.card),
            title = { Text(S.logout, color = TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    if (isAppEnglish) "Sign out of this account on this device?"
                    else "確定要在此裝置登出目前帳號嗎？",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    }
                ) {
                    Text(S.logout, color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(S.cancel, color = TextSecondary)
                }
            }
        )
    }

    if (showUpgradeDialog) {
        UpgradeDialog(
            authToken = authToken,
            onDismiss = { showUpgradeDialog = false },
            onPromoSuccess = {
                onPremiumStatusChanged(true)
                showUpgradeDialog = false
            },
            onPurchase = {
                showUpgradeDialog = false
                val activity = context as? Activity ?: return@UpgradeDialog
                billingManager.launchPurchaseFlow(activity)
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AccountHeader(openMenu = openMenu)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            NexSectionHeader(title = S.account)
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                UserInfoCard(
                    isLoggedIn = isLoggedIn,
                    authDisplayName = authDisplayName,
                    authUsername = authUsername,
                    onLoginClick = onLoginClick,
                    onChangePasswordClick = { showChangePasswordDialog = true },
                    onLogout = { showLogoutConfirm = true }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            NexSectionHeader(title = S.currentPlan)
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CurrentPlanCard(
                    isPremium = isPremium,
                    alarmUsed = alarmUsed,
                    folderUsed = folderUsed
                )

                FeatureComparison(isPremium = isPremium)

                if (!isPremium) {
                    Button(
                        onClick = { showUpgradeDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(NexCornerRadius.control),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue,
                            contentColor = TextOnPrimary
                        )
                    ) {
                        Text(
                            text = S.upgradeToPremium,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(88.dp))
        }
    }
}
