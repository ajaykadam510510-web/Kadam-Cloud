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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AchievementRewards
import com.example.data.model.ContactItem
import com.example.data.model.SharedLink
import com.example.ui.components.UserAvatarBadge
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamOnWhiteAction
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamStorageGreen
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.ui.theme.KadamWhiteAction
import com.example.util.FormatUtils

private val AchievementCyan = Color(0xFF53BFE2)

@Composable
fun SharedItemsScreen(
    links: List<SharedLink>,
    onBack: () -> Unit,
    onRevokeLink: (SharedLink) -> Unit,
    onShowMessage: (String) -> Unit,
    onOverlayChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Incoming, 1: Outgoing, 2: Links
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(showSearch) {
        onOverlayChange(showSearch)
    }

    val filteredLinks = remember(links, searchQuery, showSearch) {
        val q = if (showSearch) searchQuery.trim() else ""
        if (q.isBlank()) links else links.filter { it.itemName.contains(q, ignoreCase = true) }
    }

    if (showSearch) {
        KadamSearchScaffold(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onBack = {
                searchQuery = ""
                showSearch = false
            },
            emptySubtitle = "Search shared links and items",
            isEmptyResults = filteredLinks.isEmpty(),
            backTestTag = "shared_search_back",
            inputTestTag = "shared_search_input"
        ) {
            SharedLinksList(
                links = filteredLinks,
                context = context,
                onRevokeLink = onRevokeLink,
                onShowMessage = onShowMessage
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("shared_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Shared items",
                style = MaterialTheme.typography.headlineMedium,
                color = KadamTextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    searchQuery = ""
                    showSearch = true
                },
                modifier = Modifier.testTag("shared_search_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search shared items",
                    tint = KadamTextPrimary
                )
            }
        }

        // Tabs: Incoming | Outgoing | Links
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            val tabs = listOf("Incoming", "Outgoing", "Links")
            tabs.forEachIndexed { idx, label ->
                val isSelected = selectedTab == idx
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTab = idx }
                        .padding(top = 10.dp)
                        .testTag("shared_tab_${label.lowercase()}")
                ) {
                    Text(
                        text = label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isSelected) KadamTextPrimary else KadamTextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(if (isSelected) KadamRed else Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(color = KadamDivider)

        when (selectedTab) {
            0 -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SharedFolderArrowArt()
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "No incoming shared folders",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = KadamTextPrimary
                        )
                    }
                }
            }
            1 -> {
                if (filteredLinks.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SharedFolderArrowArt()
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "No outgoing shared folders",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = KadamTextPrimary
                            )
                        }
                    }
                } else {
                    SharedLinksList(
                        links = filteredLinks,
                        context = context,
                        onRevokeLink = onRevokeLink,
                        onShowMessage = onShowMessage
                    )
                }
            }
            2 -> {
                if (filteredLinks.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SharedFolderArrowArt()
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "No shared links",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = KadamTextPrimary
                            )
                        }
                    }
                } else {
                    SharedLinksList(
                        links = filteredLinks,
                        context = context,
                        onRevokeLink = onRevokeLink,
                        onShowMessage = onShowMessage
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedLinksList(
    links: List<SharedLink>,
    context: Context,
    onRevokeLink: (SharedLink) -> Unit,
    onShowMessage: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(links, key = { it.id }) { link ->
            Surface(
                color = KadamSurfaceCard,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, tint = KadamRed)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = link.itemName,
                            style = MaterialTheme.typography.titleSmall,
                            color = KadamTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Expires ${FormatUtils.formatShortDate(link.expiresAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = KadamTextSecondary
                        )
                    }
                    IconButton(onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Kadam Cloud Link", link.signedUrl))
                        onShowMessage("Signed link copied")
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy link", tint = KadamTextPrimary)
                    }
                    IconButton(onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, link.itemName)
                            putExtra(Intent.EXTRA_TEXT, link.signedUrl)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share ${link.itemName}"))
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share", tint = KadamTextPrimary)
                    }
                    IconButton(onClick = { onRevokeLink(link) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Revoke link", tint = KadamTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedFolderArrowArt() {
    Canvas(modifier = Modifier.size(92.dp)) {
        val w = size.width
        val h = size.height
        // Soft red glow under arrow
        drawCircle(
            color = KadamRed.copy(alpha = 0.22f),
            radius = w * 0.28f,
            center = Offset(w * 0.5f, h * 0.58f)
        )
        // Folder silhouette
        val folderPath = Path().apply {
            moveTo(w * 0.14f, h * 0.22f)
            lineTo(w * 0.38f, h * 0.22f)
            lineTo(w * 0.45f, h * 0.30f)
            lineTo(w * 0.84f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.72f)
            lineTo(w * 0.14f, h * 0.72f)
            close()
        }
        drawPath(
            path = folderPath,
            color = Color(0xFF4C4D52).copy(alpha = 0.72f)
        )
        // Crimson upward arrow
        val arrowShaftTop = Offset(w * 0.5f, h * 0.43f)
        val arrowShaftBottom = Offset(w * 0.5f, h * 0.86f)
        drawLine(
            color = KadamRed,
            start = arrowShaftBottom,
            end = arrowShaftTop,
            strokeWidth = 7.dp.toPx(),
            cap = StrokeCap.Round
        )
        val arrowHead = Path().apply {
            moveTo(w * 0.35f, h * 0.56f)
            lineTo(w * 0.5f, h * 0.41f)
            lineTo(w * 0.65f, h * 0.56f)
        }
        drawPath(
            path = arrowHead,
            color = KadamRed,
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun AchievementsScreen(
    rewards: AchievementRewards,
    onBack: () -> Unit,
    onInviteSent: () -> Unit,
    onStartVpnTrial: () -> Unit,
    onStartPassTrial: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val unlockedGb = rewards.unlockedBytes / (1024L * 1024L * 1024L)
    val rewardNumber = if (unlockedGb > 0L) unlockedGb.toString() else "0"
    val rewardUnit = if (unlockedGb > 0L) "GB" else "B"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("achievements_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Achievements",
                style = MaterialTheme.typography.headlineMedium,
                color = KadamTextPrimary
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            // Hero Rewards Summary Band
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1A1A1C))
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Unlocked rewards",
                        fontSize = 16.sp,
                        color = KadamTextPrimary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = rewardNumber,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Medium,
                            color = AchievementCyan
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = rewardUnit,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = AchievementCyan,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Storage quota",
                        fontSize = 13.sp,
                        color = KadamTextSecondary
                    )
                }
                HorizontalDivider(color = KadamDivider)
            }

            // 1. Invite people to Kadam Cloud
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val inviteIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Join me on Kadam Cloud")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Store and share your files securely with 20 GB free cloud storage on Kadam Cloud."
                                )
                            }
                            context.startActivity(Intent.createChooser(inviteIntent, "Invite friends to Kadam Cloud"))
                            onInviteSent()
                        }
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .testTag("achievement_invite_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFAADDF2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = Color(0xFF2B9E91),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Invite people to Kadam Cloud",
                            fontSize = 16.sp,
                            color = KadamTextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "5 GB extra storage for each invitation, valid for 365 days",
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            color = KadamTextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Invite",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KadamTextPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                HorizontalDivider(color = KadamDivider)
            }

            // 2. Install our mobile app
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onShowMessage("Mobile app installation promotion has expired") }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2D3138)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Smartphone,
                            contentDescription = null,
                            tint = Color(0xFF8C929A),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Install our mobile app",
                            fontSize = 16.sp,
                            color = KadamTextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = AchievementCyan)) { append("5 GB\n") }
                                withStyle(SpanStyle(color = KadamTextSecondary)) { append("storage") }
                            },
                            fontSize = 13.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ExpiredBadge()
                }
                HorizontalDivider(color = KadamDivider)
            }

            // 3. Install our desktop app
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onShowMessage("Desktop app installation promotion has expired") }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3F3A26)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DesktopWindows,
                            contentDescription = null,
                            tint = Color(0xFFAA9B52),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Install our desktop app",
                            fontSize = 16.sp,
                            color = KadamTextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = AchievementCyan)) { append("5 GB\n") }
                                withStyle(SpanStyle(color = KadamTextSecondary)) { append("storage") }
                            },
                            fontSize = 13.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ExpiredBadge()
                }
                HorizontalDivider(color = KadamDivider)
            }

            // 4. Start Kadam VPN free trial
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onStartVpnTrial)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .testTag("achievement_vpn_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(KadamRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Start Kadam VPN free trial",
                            fontSize = 16.sp,
                            color = KadamTextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (rewards.vpnTrialStarted) "Active · +5 GB unlocked"
                            else "5 GB extra storage, valid for 365 days",
                            fontSize = 13.5.sp,
                            color = if (rewards.vpnTrialStarted) KadamStorageGreen else KadamTextSecondary
                        )
                    }
                }
                HorizontalDivider(color = KadamDivider)
            }

            // 5. Start Kadam Pass free trial
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onStartPassTrial)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .testTag("achievement_pass_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(KadamRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Start Kadam Pass free trial",
                            fontSize = 16.sp,
                            color = KadamTextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (rewards.passTrialStarted) "Active · +5 GB unlocked"
                            else "5 GB extra storage, valid for 365 days",
                            fontSize = 13.5.sp,
                            color = if (rewards.passTrialStarted) KadamStorageGreen else KadamTextSecondary
                        )
                    }
                }
                HorizontalDivider(color = KadamDivider)
            }
        }
    }
}

@Composable
private fun ExpiredBadge() {
    Box(
        modifier = Modifier
            .border(1.dp, KadamRed.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Expired",
            fontSize = 14.sp,
            color = KadamTextPrimary
        )
    }
}

@Composable
fun ContactsScreen(
    contacts: List<ContactItem>,
    onBack: () -> Unit,
    onAddContact: (String, String) -> Unit,
    onDeleteContact: (ContactItem) -> Unit,
    onShowMessage: (String) -> Unit,
    onOverlayChange: (Boolean) -> Unit = {}
) {
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(showSearch) {
        onOverlayChange(showSearch)
    }

    val filtered = remember(contacts, searchQuery, showSearch) {
        val q = if (showSearch) searchQuery.trim() else ""
        if (q.isBlank()) contacts
        else contacts.filter {
            it.contactName.contains(q, ignoreCase = true) ||
                it.contactEmail.contains(q, ignoreCase = true)
        }
    }

    if (showSearch) {
        KadamSearchScaffold(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onBack = {
                searchQuery = ""
                showSearch = false
            },
            emptySubtitle = "Search contacts by name or email",
            isEmptyResults = filtered.isEmpty(),
            backTestTag = "contacts_search_back",
            inputTestTag = "contacts_search_input"
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { "sc_${it.id}" }) { contact ->
                    Surface(
                        color = KadamSurfaceCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatarBadge(fullName = contact.contactName, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.contactName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KadamTextPrimary
                                )
                                Text(
                                    text = contact.contactEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KadamTextSecondary
                                )
                            }
                            IconButton(onClick = { onDeleteContact(contact) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remove contact",
                                    tint = KadamTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("contacts_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = KadamTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Contacts",
                    style = MaterialTheme.typography.headlineMedium,
                    color = KadamTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        searchQuery = ""
                        showSearch = true
                    },
                    modifier = Modifier.testTag("contacts_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search contacts",
                        tint = KadamTextPrimary
                    )
                }
            }

            // Requests & Groups header rows matching screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        infoDialog = "Contact requests" to "No pending contact requests right now."
                    }
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .testTag("contacts_requests_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonAddAlt,
                    contentDescription = "Requests",
                    tint = KadamTextPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(20.dp))
                Text(
                    text = "Requests",
                    fontSize = 16.sp,
                    color = KadamTextPrimary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        infoDialog = "Groups" to "Create and manage shared contact groups after adding trusted contacts."
                    }
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .testTag("contacts_groups_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Groups,
                    contentDescription = "Groups",
                    tint = KadamTextPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(20.dp))
                Text(
                    text = "Groups",
                    fontSize = 16.sp,
                    color = KadamTextPrimary
                )
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No contacts found",
                        fontSize = 16.sp,
                        color = KadamTextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        Surface(
                            color = KadamSurfaceCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatarBadge(fullName = contact.contactName, size = 40.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.contactName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = KadamTextPrimary
                                    )
                                    Text(
                                        text = contact.contactEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KadamTextSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteContact(contact) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove contact",
                                        tint = KadamTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom-right white rounded-square FAB matching screenshot
        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = KadamWhiteAction,
            contentColor = KadamOnWhiteAction,
            shape = RoundedCornerShape(16.dp),
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .size(56.dp)
                .testTag("contacts_add_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Add contact",
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = KadamSurfaceCard,
            title = { Text("Add contact", color = KadamTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KadamRed,
                            unfocusedBorderColor = KadamDivider,
                            focusedTextColor = KadamTextPrimary,
                            unfocusedTextColor = KadamTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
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
                        if (name.isBlank() || !email.contains("@")) {
                            onShowMessage("Enter a valid name and email")
                        } else {
                            onAddContact(name.trim(), email.trim())
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = KadamTextSecondary)
                }
            }
        )
    }

    infoDialog?.let { (t, body) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            containerColor = KadamSurfaceCard,
            title = { Text(t, color = KadamTextPrimary) },
            text = { Text(body, color = KadamTextSecondary) },
            confirmButton = {
                TextButton(onClick = { infoDialog = null }) {
                    Text("Close", color = KadamRed)
                }
            }
        )
    }
}
