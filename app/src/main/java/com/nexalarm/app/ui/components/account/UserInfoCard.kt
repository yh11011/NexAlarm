package com.nexalarm.app.ui.components.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.*

@Composable
fun UserInfoCard(
    isLoggedIn: Boolean,
    authDisplayName: String?,
    authUsername: String?,
    onLoginClick: () -> Unit,
    onChangePasswordClick: () -> Unit = {},
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .nexGlassSurface(NexCornerRadius.card)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isLoggedIn) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val displayChar = (authDisplayName?.takeIf { it.isNotBlank() } ?: authUsername ?: "?")
                    .uppercase()
                    .take(1)
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(PrimaryBlue, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayChar,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextOnPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = authDisplayName?.takeIf { it.isNotBlank() } ?: (authUsername ?: ""),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!authDisplayName.isNullOrBlank() && !authUsername.isNullOrBlank()) {
                        Text(
                            text = authUsername,
                            fontSize = 13.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkBorder.copy(alpha = 0.45f), thickness = 0.75.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onChangePasswordClick,
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    border = BorderStroke(1.dp, DarkBorder.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DarkCard,
                        contentColor = TextPrimary
                    )
                ) {
                    Text(S.changePassword, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DangerRed.copy(alpha = 0.06f),
                        contentColor = DangerRed
                    )
                ) {
                    Text(S.logout, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(DarkCard, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = S.notLoggedIn,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = S.notLoggedInSubtitle,
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                Button(
                    onClick = onLoginClick,
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = TextOnPrimary
                    )
                ) {
                    Text(S.loginToAccount, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
