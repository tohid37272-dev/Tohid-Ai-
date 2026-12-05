package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AudioWaveGlyph
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.OnlineDot
import com.example.ui.model.DrawerItem
import com.example.ui.model.DrawerSection
import com.example.ui.model.tohidDrawerItems
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.MidnightPlum
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SideMenuDrawerContent(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    onCloseDrawer: () -> Unit
) {
    val extended = LocalTohidColors.current
    val grouped = tohidDrawerItems.groupBy { it.section }

    ModalDrawerSheet(
        drawerContainerColor = ObsidianVoid.copy(alpha = 0.96f),
        drawerContentColor = TextPrimary,
        modifier = Modifier
            .width(316.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepAmethyst,
                            ObsidianVoid,
                            MidnightPlum.copy(alpha = 0.72f)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Drawer Brand & Male AI Avatar Header
            GlassCard(
                shape = RoundedCornerShape(22.dp),
                containerColor = extended.glassSurface,
                borderBrush = extended.neonBorderBrush,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tohid_avatar_1796309081534),
                        contentDescription = "TOHID AI Male Assistant Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .border(2.dp, extended.neonBorderBrush, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AudioWaveGlyph(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "TOHID AI",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                letterSpacing = 1.2.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            OnlineDot(isOnline = true)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "আপনার কণ্ঠ, আমার জগৎ",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Companion Suite • UI v1.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    GlassCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close navigation menu",
                        onClick = onCloseDrawer,
                        size = 40.dp,
                        iconSize = 18.dp,
                        modifier = Modifier.testTag("drawer_close_button")
                    )
                }
            }

            // Scrollable 17-item Menu
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                DrawerSection.entries.forEach { section ->
                    val items = grouped[section].orEmpty()
                    if (items.isNotEmpty()) {
                        item(key = "header_${section.name}") {
                            Text(
                                text = when (section) {
                                    DrawerSection.CORE -> "COMPANION CORE"
                                    DrawerSection.CREATIVE_VISION -> "VISION & CREATIVE"
                                    DrawerSection.DEVELOPER_POWER -> "DEVELOPER & AGENT TOOLS"
                                    DrawerSection.SYSTEM -> "SYSTEM"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonPurple.copy(alpha = 0.9f),
                                letterSpacing = 1.3.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 4.dp)
                            )
                        }
                        items(items = items, key = { it.id }) { item ->
                            DrawerMenuRow(
                                item = item,
                                isSelected = currentRoute == item.route,
                                onClick = { onSelectRoute(item.route) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerMenuRow(
    item: DrawerItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val extended = LocalTohidColors.current
    val bgColor = if (isSelected) {
        Brush.horizontalGradient(
            colors = listOf(
                NeonPurple.copy(alpha = 0.28f),
                NeonPink.copy(alpha = 0.16f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color.Transparent)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .then(
                if (isSelected) {
                    Modifier.border(
                        BorderStroke(1.dp, extended.neonBorderBrush),
                        RoundedCornerShape(16.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag("drawer_item_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isSelected) NeonPink.copy(alpha = 0.22f)
                    else extended.glassSurface
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
                tint = if (isSelected) NeonPink else TextSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isSelected) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (item.badge != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = NeonPurple.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
            ) {
                Text(
                    text = item.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}
