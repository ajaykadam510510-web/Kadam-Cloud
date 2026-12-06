package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.HomeCustomizationSettings
import com.example.data.model.HomeSectionType
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary

@Composable
fun CustomiseHomeScreen(
    settings: HomeCustomizationSettings,
    onBack: () -> Unit,
    onSetShortcutsVisible: (Boolean) -> Unit,
    onSetMyAccountVisible: (Boolean) -> Unit,
    onSetSectionVisible: (HomeSectionType, Boolean) -> Unit,
    onReorderSections: (List<HomeSectionType>) -> Unit,
    onResetDefault: () -> Unit
) {
    var showOverflowMenu by remember { mutableStateOf(false) }
    var localOrder by remember(settings.sectionOrder) { mutableStateOf(settings.sectionOrder) }
    var draggingSection by remember { mutableStateOf<HomeSectionType?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableFloatStateOf(168f) }

    val latestOrder by rememberUpdatedState(localOrder)
    val latestOnReorder by rememberUpdatedState(onReorderSections)

    fun isSectionChecked(section: HomeSectionType): Boolean = when (section) {
        HomeSectionType.RECENTS -> settings.showRecents
        HomeSectionType.CONTINUE -> settings.showContinue
        HomeSectionType.DO_MORE -> settings.showDoMore
        HomeSectionType.VIEWED_LINKS -> settings.showViewedLinks
    }

    fun handleDragDelta(section: HomeSectionType, deltaY: Float) {
        dragOffsetY += deltaY
        val currentIdx = localOrder.indexOf(section)
        if (currentIdx < 0) return
        val step = itemHeightPx.coerceAtLeast(80f)
        if (dragOffsetY > step * 0.55f && currentIdx < localOrder.lastIndex) {
            val mutable = localOrder.toMutableList()
            mutable[currentIdx] = mutable[currentIdx + 1].also {
                mutable[currentIdx + 1] = mutable[currentIdx]
            }
            localOrder = mutable
            dragOffsetY -= step
        } else if (dragOffsetY < -step * 0.55f && currentIdx > 0) {
            val mutable = localOrder.toMutableList()
            mutable[currentIdx] = mutable[currentIdx - 1].also {
                mutable[currentIdx - 1] = mutable[currentIdx]
            }
            localOrder = mutable
            dragOffsetY += step
        }
    }

    fun finishDrag() {
        draggingSection = null
        dragOffsetY = 0f
        latestOnReorder(latestOrder)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Top bar matching Customise Home screenshot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("customise_home_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Customise Home",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                    fontWeight = FontWeight.Medium,
                    color = KadamTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Drag sections to reorder",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadamTextSecondary
                )
            }
            Box {
                IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.testTag("customise_home_menu")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Customise Home options",
                        tint = KadamTextPrimary
                    )
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Reset to default") },
                        onClick = {
                            showOverflowMenu = false
                            onResetDefault()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Show all sections") },
                        onClick = {
                            showOverflowMenu = false
                            onSetShortcutsVisible(true)
                            onSetMyAccountVisible(true)
                            HomeSectionType.entries.forEach { onSetSectionVisible(it, true) }
                        }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp)
        ) {
            // Fixed section 1: Shortcuts
            item(key = "fixed_shortcuts") {
                CustomiseHomeSectionRow(
                    title = "Shortcuts",
                    checked = settings.showShortcuts,
                    showDragHandle = false,
                    onCheckedChange = onSetShortcutsVisible,
                    tag = "customise_switch_shortcuts"
                )
            }

            // Fixed section 2: My account
            item(key = "fixed_my_account") {
                CustomiseHomeSectionRow(
                    title = "My account",
                    checked = settings.showMyAccount,
                    showDragHandle = false,
                    onCheckedChange = onSetMyAccountVisible,
                    tag = "customise_switch_my_account"
                )
            }

            // Reorderable sections with '=' drag handle
            itemsIndexed(localOrder, key = { _, section -> section.name }) { _, section ->
                val isDragging = draggingSection == section
                CustomiseHomeSectionRow(
                    title = section.title,
                    checked = isSectionChecked(section),
                    showDragHandle = true,
                    onCheckedChange = { onSetSectionVisible(section, it) },
                    modifier = Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                        }
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                itemHeightPx = size.height.toFloat()
                            }
                        }
                        .pointerInput(section) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingSection = section
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    handleDragDelta(section, dragAmount.y)
                                },
                                onDragEnd = { finishDrag() },
                                onDragCancel = {
                                    draggingSection = null
                                    dragOffsetY = 0f
                                }
                            )
                        },
                    handleModifier = Modifier.pointerInput(section) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                draggingSection = section
                                dragOffsetY = 0f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                handleDragDelta(section, dragAmount)
                            },
                            onDragEnd = { finishDrag() },
                            onDragCancel = {
                                draggingSection = null
                                dragOffsetY = 0f
                            }
                        )
                    },
                    isDragging = isDragging,
                    tag = "customise_switch_${section.name.lowercase()}"
                )
            }
        }
    }
}

@Composable
private fun CustomiseHomeSectionRow(
    title: String,
    checked: Boolean,
    showDragHandle: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
    isDragging: Boolean = false,
    tag: String
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isDragging) Color(0xFF232327) else Color.Transparent)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDragHandle) {
            Box(
                modifier = handleModifier
                    .size(width = 36.dp, height = 36.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = "Drag $title to reorder",
                    tint = Color(0xFF7D7D82),
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(36.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
            color = KadamTextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent = {
                if (checked) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                }
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF1A1A1D),
                checkedTrackColor = Color.White,
                checkedBorderColor = Color.White,
                uncheckedThumbColor = Color(0xFF8E8E93),
                uncheckedTrackColor = Color(0xFF1A1A1D),
                uncheckedBorderColor = Color(0xFF8E8E93)
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
