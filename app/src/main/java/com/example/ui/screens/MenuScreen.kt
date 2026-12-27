package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapVerticalCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import com.example.R
import com.example.data.model.StorageBreakdown
import com.example.ui.KadamCloudUiState
import com.example.ui.components.UserAvatarBadge
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamOnWhiteAction
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.ui.theme.KadamWhiteAction
import com.example.util.FormatUtils

enum class MenuDestination {
    PROFILE,
    EDIT_PROFILE,
    UPGRADE,
    STORAGE,
    CONTACTS,
    ACHIEVEMENTS,
    SHARED_ITEMS,
    FAVOURITES,
    DEVICE_CENTRE,
    TRANSFERS,
    OFFLINE_FILES,
    RUBBISH_BIN,
    SETTINGS,
    CAMERA_UPLOADS,
    SYNC_AND_BACKUP,
    CHAT_SETTINGS,
    CHATS,
    NOTIFICATIONS,
    CUSTOMISE_HOME
}

@Composable
fun MenuScreen(
    uiState: KadamCloudUiState,
    storageBreakdown: StorageBreakdown,
    activeTransfersCount: Int,
    onNavigate: (MenuDestination) -> Unit,
    onScanDocClick: () -> Unit,
    onLogOut: () -> Unit
) {
    var suiteExpanded by remember { mutableStateOf(true) }

    val fullName = uiState.profile?.fullName?.takeIf { it.isNotBlank() } ?: "Kadam User"
    val email = uiState.profile?.email ?: ""
    val plan = uiState.profile?.plan ?: "Free"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // Top Notification Bell Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = { onNavigate(MenuDestination.NOTIFICATIONS) },
                    modifier = Modifier.testTag("menu_notifications_button")
                ) {
                    Icon(
                        painter = painterResource(LucideR.drawable.lucide_ic_bell),
                        contentDescription = "Notifications",
                        tint = KadamTextPrimary
                    )
                }
            }
        }

        // User Profile Header Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(MenuDestination.PROFILE) }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("menu_profile_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatarBadge(
                    fullName = fullName,
                    size = 44.dp,
                    avatarUrl = uiState.avatarSignedUrl
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = KadamTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KadamTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    painter = painterResource(LucideR.drawable.lucide_ic_chevron_right),
                    contentDescription = "Account profile",
                    tint = KadamTextSecondary
                )
            }
        }

        // Current Plan + Upgrade Button Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(LucideR.drawable.lucide_ic_shield_check),
                    contentDescription = null,
                    tint = KadamTextPrimary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Current plan",
                        style = MaterialTheme.typography.titleMedium,
                        color = KadamTextPrimary
                    )
                    Text(
                        text = plan,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KadamTextSecondary
                    )
                }
                Button(
                    onClick = { onNavigate(MenuDestination.UPGRADE) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KadamWhiteAction,
                        contentColor = KadamOnWhiteAction
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("menu_upgrade_button")
                ) {
                    Text(
                        text = stringResource(R.string.upgrade),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Core Menu Rows matching screenshots 6 & 7
        item {
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_database,
                title = "Storage",
                subtitle = "${FormatUtils.formatBytes(storageBreakdown.totalUsedBytes)} / ${FormatUtils.formatBytes(storageBreakdown.quotaBytes)}",
                onClick = { onNavigate(MenuDestination.STORAGE) },
                tag = "menu_storage"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_users,
                title = "Contacts",
                subtitle = if (uiState.contacts.isNotEmpty()) "${uiState.contacts.size} contacts" else null,
                onClick = { onNavigate(MenuDestination.CONTACTS) },
                tag = "menu_contacts"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_message_circle,
                title = "Chats",
                onClick = { onNavigate(MenuDestination.CHATS) },
                tag = "menu_chats"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_trophy,
                title = "Achievements",
                onClick = { onNavigate(MenuDestination.ACHIEVEMENTS) },
                tag = "menu_achievements"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_folder_sync,
                title = "Shared items",
                subtitle = if (uiState.sharedLinks.isNotEmpty()) "${uiState.sharedLinks.size} active links" else null,
                onClick = { onNavigate(MenuDestination.SHARED_ITEMS) },
                tag = "menu_shared"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_heart,
                title = "Favourites",
                onClick = { onNavigate(MenuDestination.FAVOURITES) },
                tag = "menu_favourites"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_monitor_smartphone,
                title = "Device centre",
                onClick = { onNavigate(MenuDestination.DEVICE_CENTRE) },
                tag = "menu_device_centre"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_arrow_up_down,
                title = "Transfers",
                subtitle = if (activeTransfersCount > 0) "$activeTransfersCount active" else null,
                onClick = { onNavigate(MenuDestination.TRANSFERS) },
                tag = "menu_transfers"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_cloud_off,
                title = "Offline files",
                onClick = { onNavigate(MenuDestination.OFFLINE_FILES) },
                tag = "menu_offline"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_trash_2,
                title = "Rubbish bin",
                subtitle = FormatUtils.formatBytes(storageBreakdown.trashBytes),
                onClick = { onNavigate(MenuDestination.RUBBISH_BIN) },
                tag = "menu_rubbish_bin"
            )
            MenuRow(
                iconRes = LucideR.drawable.lucide_ic_settings,
                title = "Settings",
                onClick = { onNavigate(MenuDestination.SETTINGS) },
                tag = "menu_settings"
            )
        }

        // Collapsible "Kadam Cloud suite" section (mirrors screenshot 7)
        item {
            HorizontalDivider(color = KadamDivider, modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { suiteExpanded = !suiteExpanded }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Kadam Cloud suite",
                    style = MaterialTheme.typography.titleMedium,
                    color = KadamTextSecondary
                )
                Icon(
                    painter = painterResource(if (suiteExpanded) LucideR.drawable.lucide_ic_chevron_up else LucideR.drawable.lucide_ic_chevron_down),
                    contentDescription = "Toggle Kadam Cloud suite",
                    tint = KadamTextSecondary
                )
            }
            if (suiteExpanded) {
                MenuRow(
                    iconRes = LucideR.drawable.lucide_ic_link,
                    title = "Kadam Share Links",
                    subtitle = "Create expiring signed links for private files",
                    onClick = { onNavigate(MenuDestination.SHARED_ITEMS) },
                    tag = "suite_share_links"
                )
                MenuRow(
                    iconRes = LucideR.drawable.lucide_ic_scan_line,
                    title = "Kadam Doc Scanner",
                    subtitle = "Capture & upload documents directly to Drive",
                    onClick = onScanDocClick,
                    tag = "suite_doc_scanner"
                )
                MenuRow(
                    iconRes = LucideR.drawable.lucide_ic_hard_drive,
                    title = "Storage Cleaner",
                    subtitle = "Review rubbish bin and clear preview cache",
                    onClick = { onNavigate(MenuDestination.RUBBISH_BIN) },
                    tag = "suite_storage_cleaner"
                )
            }
        }

        // Bottom Full-Width "Log out" Button
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                color = KadamSurfaceCard,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(50.dp)
                    .clickable(onClick = onLogOut)
                    .testTag("menu_logout_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.log_out),
                        style = MaterialTheme.typography.titleMedium,
                        color = KadamTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    iconRes: Int,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = title,
            tint = KadamTextPrimary,
            modifier = Modifier.size(25.dp)
        )
        Spacer(modifier = Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = KadamTextPrimary,
                fontWeight = FontWeight.Normal
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadamTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            painter = painterResource(LucideR.drawable.lucide_ic_chevron_right),
            contentDescription = null,
            tint = KadamTextSecondary
        )
    }
}
