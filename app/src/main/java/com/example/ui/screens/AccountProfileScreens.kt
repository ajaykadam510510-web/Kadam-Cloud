package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.StorageBreakdown
import com.example.ui.components.UserAvatarBadge
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamOnWhiteAction
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamStorageGreen
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamSurfaceElevated
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.ui.theme.KadamWhiteAction
import com.example.util.FormatUtils

private val RecoveryBlueCircle = Color(0xFF35B5FF)
private val RecoveryPhoneBody = Color(0xFF233240)
private val RecoveryKeyGold = Color(0xFFF59E0B)
private val CardBorderDark = Color(0xFF323236)
private val CardSurfaceDark = Color(0xFF171719)
private val EditKeyIconGrey = Color(0xFF909499)

@Composable
fun AccountOverviewScreen(
    fullName: String,
    email: String,
    plan: String,
    avatarSignedUrl: String?,
    recoveryKey: String,
    contactsCount: Int,
    lastSessionLabel: String,
    storageBreakdown: StorageBreakdown,
    onBack: () -> Unit,
    onOpenEditAccount: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenAchievements: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val resolvedName = fullName.ifBlank { "Kadam User" }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showRecoveryKeyDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }

    val usedRatio = if (storageBreakdown.quotaBytes > 0L) {
        (storageBreakdown.totalUsedBytes.toFloat() / storageBreakdown.quotaBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val usedPercent = (usedRatio * 100f).toInt().coerceIn(0, 100)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Minimal Top Bar matching screenshot: Back arrow + Overflow menu, no title text
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("account_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }
            Box {
                IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.testTag("account_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Account options",
                        tint = KadamTextPrimary
                    )
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit account") },
                        onClick = {
                            showOverflowMenu = false
                            onOpenEditAccount()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Show QR code") },
                        onClick = {
                            showOverflowMenu = false
                            showQrDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Back up recovery key") },
                        onClick = {
                            showOverflowMenu = false
                            showRecoveryKeyDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Copy email") },
                        onClick = {
                            showOverflowMenu = false
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Kadam Cloud Email", email))
                            onShowMessage("Email copied")
                        }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // User Avatar + QR Badge + Name + Edit Icon + Email
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 18.dp, top = 8.dp, bottom = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clickable { showQrDialog = true }
                            .testTag("account_avatar_qr")
                    ) {
                        UserAvatarBadge(
                            fullName = resolvedName,
                            size = 72.dp,
                            avatarUrl = avatarSignedUrl
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .border(1.5.dp, KadamBackground, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QrCode2,
                                contentDescription = "Account QR code",
                                tint = Color(0xFF0E6B6B),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenEditAccount)
                            .testTag("account_edit_header")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = resolvedName,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KadamTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit account",
                                tint = KadamTextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = email,
                            fontSize = 14.sp,
                            color = KadamTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HorizontalDivider(color = KadamDivider)
            }

            // Bordered Current Plan Card
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    color = CardSurfaceDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = KadamTextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Current plan",
                                fontSize = 14.sp,
                                color = KadamTextSecondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = plan,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KadamTextPrimary
                            )
                        }
                        Button(
                            onClick = onOpenUpgrade,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KadamWhiteAction,
                                contentColor = KadamOnWhiteAction
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("account_upgrade_button")
                        ) {
                            Text(
                                text = "Upgrade",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Bordered Storage Ring Card
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = CardSurfaceDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onOpenStorage)
                        .testTag("account_storage_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 6.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = Color(0xFF333336),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx)
                                )
                                if (usedRatio > 0f) {
                                    drawArc(
                                        color = KadamStorageGreen,
                                        startAngle = -90f,
                                        sweepAngle = (usedRatio * 360f).coerceAtLeast(4f),
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                    )
                                }
                            }
                            Text(
                                text = "$usedPercent%",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = KadamStorageGreen
                            )
                        }
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${FormatUtils.formatBytes(storageBreakdown.totalUsedBytes)}/${FormatUtils.formatBytes(storageBreakdown.quotaBytes)}",
                                fontSize = 14.sp,
                                color = KadamTextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Storage",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KadamTextPrimary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Back up recovery key row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRecoveryKeyDialog = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .testTag("account_recovery_key_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RecoveryKeyPhoneBadge(size = 40.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Back up recovery key",
                            fontSize = 16.sp,
                            color = KadamTextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Do you remember your password?\nKadam Cloud cannot reset your password if you forget it.",
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = KadamTextSecondary
                        )
                    }
                }
                HorizontalDivider(color = KadamDivider)
            }

            // Contacts row
            item {
                AccountIconRow(
                    icon = Icons.Outlined.PersonOutline,
                    title = "Contacts",
                    subtitle = "$contactsCount ${if (contactsCount == 1) "connection" else "connections"}",
                    onClick = onOpenContacts,
                    testTag = "account_contacts_row"
                )
                HorizontalDivider(color = KadamDivider)
            }

            // Achievements row
            item {
                AccountIconRow(
                    icon = Icons.Outlined.RocketLaunch,
                    title = "Achievements",
                    subtitle = "Invite friends and get rewards",
                    onClick = onOpenAchievements,
                    testTag = "account_achievements_row"
                )
                HorizontalDivider(color = KadamDivider)
            }

            // Last session row
            item {
                AccountIconRow(
                    icon = Icons.Outlined.History,
                    title = "Last session",
                    subtitle = lastSessionLabel,
                    onClick = {},
                    testTag = "account_last_session_row"
                )
            }
        }
    }

    if (showRecoveryKeyDialog) {
        RecoveryKeyDialog(
            recoveryKey = recoveryKey,
            onDismiss = { showRecoveryKeyDialog = false },
            onShowMessage = onShowMessage
        )
    }

    if (showQrDialog) {
        AccountQrDialog(
            fullName = resolvedName,
            email = email,
            onDismiss = { showQrDialog = false },
            onCopyEmail = {
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("Kadam Cloud Email", email))
                onShowMessage("Email copied")
            }
        )
    }
}

@Composable
fun EditAccountScreen(
    fullName: String,
    email: String,
    avatarSignedUrl: String?,
    recoveryKey: String,
    isUpdatingAvatar: Boolean = false,
    onBack: () -> Unit,
    onUpdateName: (String) -> Unit,
    onChangeProfileImage: () -> Unit,
    onChangeEmailAddress: (String) -> Unit,
    onChangePassword: (String) -> Unit,
    onLogOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val resolvedName = fullName.ifBlank { "Kadam User" }
    var showChangeNameDialog by remember { mutableStateOf(false) }
    var showChangeEmailDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showRecoveryKeyDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Top Full-Bleed Profile Banner matching screenshot
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFFC27410),
                                    Color(0xFF7D4806),
                                    Color(0xFF1F160A)
                                )
                            )
                        )
                ) {
                    if (!avatarSignedUrl.isNullOrBlank()) {
                        val headerContext = LocalContext.current
                        AsyncImage(
                            model = ImageRequest.Builder(headerContext)
                                .data(avatarSignedUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = resolvedName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = resolvedName.uppercase(),
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                                color = Color(0x40000000),
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }

                    // Top subtle scrim + Bottom dark gradient scrim
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color(0x55000000),
                                    0.35f to Color.Transparent,
                                    0.72f to Color(0x88121212),
                                    1f to Color(0xEE121212)
                                )
                            )
                    )

                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 6.dp, top = 8.dp)
                            .testTag("edit_account_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = resolvedName,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(KadamStorageGreen)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = email,
                            fontSize = 13.5.sp,
                            color = Color(0xFFE0E0E0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Account Action Rows
            item {
                EditAccountActionRow(
                    title = "Change name",
                    onClick = { showChangeNameDialog = true },
                    testTag = "edit_change_name"
                )
                HorizontalDivider(color = KadamDivider)
                EditAccountActionRow(
                    title = if (isUpdatingAvatar) "Updating profile image..." else "Change profile image",
                    onClick = onChangeProfileImage,
                    enabled = !isUpdatingAvatar,
                    isBusy = isUpdatingAvatar,
                    testTag = "edit_change_image"
                )
                HorizontalDivider(color = KadamDivider)
                EditAccountActionRow(
                    title = "Change email address",
                    onClick = { showChangeEmailDialog = true },
                    testTag = "edit_change_email"
                )
                HorizontalDivider(color = KadamDivider)
                EditAccountActionRow(
                    title = "Change password",
                    onClick = { showChangePasswordDialog = true },
                    testTag = "edit_change_password"
                )
                HorizontalDivider(color = KadamDivider)
            }

            // Recovery Key Section matching screenshot
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    RecoveryKeyDocumentBadge(size = 40.dp)
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Recovery key",
                            fontSize = 16.sp,
                            color = KadamTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Do you remember your password?\nKadam Cloud cannot reset your password if you forget it.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = KadamTextSecondary
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Back up recovery key",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KadamTextPrimary,
                            modifier = Modifier
                                .clickable { showRecoveryKeyDialog = true }
                                .padding(vertical = 4.dp)
                                .testTag("edit_backup_recovery_key")
                        )
                    }
                }
                HorizontalDivider(color = KadamDivider)
            }

            // Log Out Button matching screenshot
            item {
                Spacer(modifier = Modifier.height(22.dp))
                Surface(
                    color = KadamSurfaceCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CardBorderDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(48.dp)
                        .clickable(onClick = onLogOut)
                        .testTag("edit_account_logout")
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Log out",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KadamTextPrimary
                        )
                    }
                }
            }
        }
    }

    if (showChangeNameDialog) {
        TextInputModal(
            title = "Change name",
            initialValue = fullName,
            placeholder = "Full name",
            confirmLabel = "Save",
            onDismiss = { showChangeNameDialog = false },
            onConfirm = { newName ->
                showChangeNameDialog = false
                onUpdateName(newName)
            }
        )
    }

    if (showChangeEmailDialog) {
        TextInputModal(
            title = "Change email address",
            initialValue = email,
            placeholder = "Email address",
            confirmLabel = "Update",
            onDismiss = { showChangeEmailDialog = false },
            onConfirm = { newEmail ->
                showChangeEmailDialog = false
                onChangeEmailAddress(newEmail)
            }
        )
    }

    if (showChangePasswordDialog) {
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            containerColor = KadamSurfaceCard,
            title = { Text("Change password", color = KadamTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("New password (min 6 chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KadamRed,
                            unfocusedBorderColor = KadamDivider,
                            focusedTextColor = KadamTextPrimary,
                            unfocusedTextColor = KadamTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it },
                        label = { Text("Confirm password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KadamRed,
                            unfocusedBorderColor = KadamDivider,
                            focusedTextColor = KadamTextPrimary,
                            unfocusedTextColor = KadamTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            newPass.length < 6 -> onShowMessage("Password must be at least 6 characters")
                            newPass != confirmPass -> onShowMessage("Passwords do not match")
                            else -> {
                                showChangePasswordDialog = false
                                onChangePassword(newPass)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
                ) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) {
                    Text("Cancel", color = KadamTextSecondary)
                }
            }
        )
    }

    if (showRecoveryKeyDialog) {
        RecoveryKeyDialog(
            recoveryKey = recoveryKey,
            onDismiss = { showRecoveryKeyDialog = false },
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun AccountIconRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = KadamTextPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                color = KadamTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 13.5.sp,
                color = KadamTextSecondary
            )
        }
    }
}

@Composable
private fun EditAccountActionRow(
    title: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isBusy: Boolean = false,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 20.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            color = if (enabled) KadamTextPrimary else KadamTextSecondary
        )
        if (isBusy) {
            CircularProgressIndicator(
                color = KadamRed,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun RecoveryKeyPhoneBadge(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(RecoveryBlueCircle),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(size * 0.44f)
                .height(size * 0.62f)
                .clip(RoundedCornerShape(3.dp))
                .background(RecoveryPhoneBody),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Key,
                contentDescription = null,
                tint = RecoveryKeyGold,
                modifier = Modifier.size(size * 0.36f)
            )
        }
    }
}

@Composable
private fun RecoveryKeyDocumentBadge(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(4.dp))
            .background(EditKeyIconGrey)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            repeat(6) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color(0xFF2B2D30))
                )
            }
        }
    }
}

@Composable
private fun RecoveryKeyDialog(
    recoveryKey: String,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val keyText = recoveryKey.ifBlank { "Generating recovery key..." }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = {
            Text(
                text = "Back up recovery key",
                color = KadamTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Store this key somewhere safe outside this device. Kadam Cloud cannot reset your password if you forget it.",
                    color = KadamTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = KadamSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = keyText,
                        color = KadamTextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Kadam Cloud Recovery Key", keyText))
                            onShowMessage("Recovery key copied")
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            tint = KadamTextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy", color = KadamTextPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Kadam Cloud Recovery Key")
                                putExtra(Intent.EXTRA_TEXT, "Kadam Cloud Recovery Key:\n$keyText")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Save recovery key"))
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export key", color = KadamTextPrimary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun AccountQrDialog(
    fullName: String,
    email: String,
    onDismiss: () -> Unit,
    onCopyEmail: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("Kadam Cloud ID", color = KadamTextPrimary) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(168.dp)
                ) {
                    val seed = remember(email) { email.hashCode() }
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        val grid = 9
                        val cell = size.width / grid
                        for (r in 0 until grid) {
                            for (c in 0 until grid) {
                                val isCorner = (r < 3 && c < 3) || (r < 3 && c >= grid - 3) || (r >= grid - 3 && c < 3)
                                val isCornerBorder = isCorner && (
                                    r == 0 || r == 2 || r == grid - 3 || r == grid - 1 ||
                                        c == 0 || c == 2 || c == grid - 3 || c == grid - 1
                                    )
                                val isCornerCenter = (r == 1 && c == 1) || (r == 1 && c == grid - 2) || (r == grid - 2 && c == 1)
                                val bit = (((seed xor (r * 31 + c * 17)) and 1) == 0)
                                val fill = if (isCorner) (isCornerBorder || isCornerCenter) else bit
                                if (fill) {
                                    drawRect(
                                        color = Color(0xFF121212),
                                        topLeft = Offset(c * cell, r * cell),
                                        size = Size(cell * 0.92f, cell * 0.92f)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(fullName, style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                Text(email, style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = onCopyEmail) {
                Text("Copy email", color = KadamRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = KadamTextSecondary)
            }
        }
    )
}
