package com.caroo.vehiclestudio.ui.screens.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.caroo.vehiclestudio.BuildConfig
import com.caroo.vehiclestudio.data.model.GarageUser
import com.caroo.vehiclestudio.ui.theme.CarooMotion
import com.caroo.vehiclestudio.ui.theme.CarooSpacing
import com.caroo.vehiclestudio.ui.theme.CarooTheme
import com.caroo.vehiclestudio.ui.theme.OnPrimary
import com.caroo.vehiclestudio.ui.theme.OnSecondaryContainer
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceVariant
import com.caroo.vehiclestudio.ui.theme.Outline
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.SecondaryContainer
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHigh
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHighest
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerLow
import com.caroo.vehiclestudio.ui.theme.tabularNums

private const val MAX_GARAGE_SLOTS = 12

private fun profileInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "AK"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(
    user: GarageUser,
    savedBuildsCount: Int,
    myScansCount: Int,
    usedGarageSlots: Int,
    studioLightingEnabled: Boolean,
    useMetricUnits: Boolean,
    wireframeOverlayEnabled: Boolean,
    onToggleStudioLighting: (Boolean) -> Unit,
    onSelectMetricUnits: (Boolean) -> Unit,
    onToggleWireframeOverlay: (Boolean) -> Unit,
    onOpenGarageBuilds: () -> Unit,
    onOpenGarageScans: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onPreviewUpdateGate: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceContainerHigh,
        contentColor = OnSurface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = CarooSpacing.md, bottom = CarooSpacing.sm)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(OnSurfaceVariant.copy(alpha = 0.4f))
            )
        }
    ) {
        AccountSettingsContent(
            user = user,
            savedBuildsCount = savedBuildsCount,
            myScansCount = myScansCount,
            usedGarageSlots = usedGarageSlots,
            studioLightingEnabled = studioLightingEnabled,
            useMetricUnits = useMetricUnits,
            wireframeOverlayEnabled = wireframeOverlayEnabled,
            onToggleStudioLighting = onToggleStudioLighting,
            onSelectMetricUnits = onSelectMetricUnits,
            onToggleWireframeOverlay = onToggleWireframeOverlay,
            onOpenGarageBuilds = onOpenGarageBuilds,
            onOpenGarageScans = onOpenGarageScans,
            onCheckForUpdates = onCheckForUpdates,
            onPreviewUpdateGate = onPreviewUpdateGate,
            onSignOut = onSignOut,
            onBack = onDismiss
        )
    }
}

@Composable
internal fun AccountSettingsContent(
    user: GarageUser,
    savedBuildsCount: Int,
    myScansCount: Int,
    usedGarageSlots: Int,
    studioLightingEnabled: Boolean,
    useMetricUnits: Boolean,
    wireframeOverlayEnabled: Boolean,
    onToggleStudioLighting: (Boolean) -> Unit,
    onSelectMetricUnits: (Boolean) -> Unit,
    onToggleWireframeOverlay: (Boolean) -> Unit,
    onOpenGarageBuilds: () -> Unit,
    onOpenGarageScans: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onPreviewUpdateGate: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    // Developer Options stays collapsed by default (caroo_design_system / account_settings)
    var developerExpanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (developerExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "dev_options_chevron"
    )
    val initials = remember(user.displayName) { profileInitials(user.displayName) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = CarooSpacing.xl)
            .padding(top = CarooSpacing.sm, bottom = CarooSpacing.xxxl),
        verticalArrangement = Arrangement.spacedBy(CarooSpacing.xxl)
    ) {
        // Header: Back Arrow + Account Title + Version
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainerLow)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = OnSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "Account",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface
                )
            }
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = OnSurfaceVariant
            )
        }

        // Tonal Profile Block
        Surface(
            color = SurfaceContainerLow,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CarooSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.lg)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(SecondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSecondaryContainer
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)) {
                    Text(
                        text = user.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3-Column Stat Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md)
        ) {
            AccountStatTile(
                value = savedBuildsCount.toString(),
                label = "Saved Builds",
                onClick = onOpenGarageBuilds,
                modifier = Modifier.weight(1f)
            )
            AccountStatTile(
                value = myScansCount.toString(),
                label = "360° Scans",
                onClick = onOpenGarageScans,
                modifier = Modifier.weight(1f)
            )
            AccountStatTile(
                value = "${usedGarageSlots.coerceAtMost(MAX_GARAGE_SLOTS)}/$MAX_GARAGE_SLOTS",
                label = "Garage Slots",
                onClick = onOpenGarageBuilds,
                modifier = Modifier.weight(1f)
            )
        }

        // Preferences
        Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
            Text(
                text = "Preferences",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant,
                modifier = Modifier.padding(horizontal = CarooSpacing.xs)
            )

            Surface(
                color = SurfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Studio Lighting Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CarooSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Studio Lighting",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface
                        )
                        Switch(
                            checked = studioLightingEnabled,
                            onCheckedChange = onToggleStudioLighting,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnPrimary,
                                checkedTrackColor = Primary,
                                checkedBorderColor = Color.Transparent,
                                uncheckedThumbColor = OnSurfaceVariant,
                                uncheckedTrackColor = SurfaceContainerHighest,
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = Outline)

                    // Units Segmented Pill Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CarooSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Units",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SurfaceContainerHigh)
                                .padding(CarooSpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                        ) {
                            listOf(true to "Metric", false to "Imperial").forEach { (isMetric, label) ->
                                val active = useMetricUnits == isMetric
                                val bg by animateColorAsState(
                                    targetValue = if (active) SecondaryContainer else Color.Transparent,
                                    animationSpec = CarooMotion.ColorStateTween,
                                    label = "unit_toggle_bg"
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(bg)
                                        .clickable { onSelectMetricUnits(isMetric) }
                                        .padding(horizontal = CarooSpacing.md, vertical = CarooSpacing.xs)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) OnSecondaryContainer else OnSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = Outline)

                    // Offline Studio Mode Status (plain text, zero green dots)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CarooSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Studio Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface
                        )
                        Text(
                            text = "Offline Ready",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }
        }

        // App & Updates + Collapsible Developer Options
        Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
            Text(
                text = "App & Updates",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant,
                modifier = Modifier.padding(horizontal = CarooSpacing.xs)
            )

            Surface(
                color = SurfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CarooSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Version",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface
                        )
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = MaterialTheme.typography.bodyMedium.tabularNums(),
                            color = OnSurfaceVariant
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = Outline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCheckForUpdates)
                            .padding(CarooSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Check for Updates",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = Outline)

                    // Collapsible Developer Options (collapsed by default)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { developerExpanded = !developerExpanded }
                            .padding(CarooSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Developer Options",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = if (developerExpanded) "Collapse Developer Options" else "Expand Developer Options",
                            tint = OnSurfaceVariant,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(chevronRotation)
                        )
                    }

                    AnimatedVisibility(
                        visible = developerExpanded,
                        enter = expandVertically() + fadeIn(tween(150)),
                        exit = shrinkVertically() + fadeOut(tween(120))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(thickness = 1.dp, color = Outline)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = CarooSpacing.lg,
                                        vertical = CarooSpacing.md
                                    ),
                                verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleWireframeOverlay(!wireframeOverlayEnabled) }
                                        .padding(vertical = CarooSpacing.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Wireframe Overlay",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurfaceVariant
                                    )
                                    Text(
                                        text = if (wireframeOverlayEnabled) "On" else "Off",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurface
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = CarooSpacing.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Mesh Tolerance",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurfaceVariant
                                    )
                                    Text(
                                        text = "0.4 mm",
                                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                                        color = OnSurface
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onPreviewUpdateGate)
                                        .padding(vertical = CarooSpacing.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Preview Update Modal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurfaceVariant
                                    )
                                    Text(
                                        text = "Open",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sign Out Pill Button
        Surface(
            color = SurfaceContainerLow,
            shape = CircleShape,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .clickable(onClick = onSignOut)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CarooSpacing.xl, vertical = CarooSpacing.md),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sign Out",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnSurface
                )
            }
        }
    }
}

@Composable
private fun AccountStatTile(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(CarooSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge.tabularNums(),
                color = OnSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(name = "Account Settings", widthDp = 390, heightDp = 820)
@Composable
fun AccountSettingsContentPreview() {
    CarooTheme {
        Surface(
            color = SurfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            AccountSettingsContent(
                user = GarageUser("usr_alexei_001", "Alexei Kovalenko", "alexei@caroo.studio"),
                savedBuildsCount = 12,
                myScansCount = 7,
                usedGarageSlots = 4,
                studioLightingEnabled = true,
                useMetricUnits = true,
                wireframeOverlayEnabled = false,
                onToggleStudioLighting = {},
                onSelectMetricUnits = {},
                onToggleWireframeOverlay = {},
                onOpenGarageBuilds = {},
                onOpenGarageScans = {},
                onCheckForUpdates = {},
                onPreviewUpdateGate = {},
                onSignOut = {},
                onBack = {}
            )
        }
    }
}
