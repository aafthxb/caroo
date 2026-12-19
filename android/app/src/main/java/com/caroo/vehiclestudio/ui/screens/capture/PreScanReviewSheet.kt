package com.caroo.vehiclestudio.ui.screens.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.caroo.vehiclestudio.data.model.bodyStyleLabel
import com.caroo.vehiclestudio.ui.theme.CarooSpacing
import com.caroo.vehiclestudio.ui.theme.OnPrimary
import com.caroo.vehiclestudio.ui.theme.OnSecondaryContainer
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceVariant
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.SecondaryContainer
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHigh
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerLow
import com.caroo.vehiclestudio.ui.theme.tabularNums
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PreScanReviewSheet(
    vehicleType: String,
    captureSeconds: Int,
    onStartReconstruction: (make: String, model: String, bodyStyle: String, confidence: Double) -> Unit,
    onRetake: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val makeOptions = remember(vehicleType) {
        if (vehicleType == "car") listOf("Porsche", "Audi", "BMW", "Honda", "Lamborghini")
        else listOf("Yamaha", "Royal Enfield", "KTM", "Honda")
    }
    val modelOptions = remember(vehicleType) {
        if (vehicleType == "car") listOf("911 GT3 RS", "R8 V10", "M4 CSL", "Civic Type R", "Urus Performante")
        else listOf("MT-15", "R15M", "Classic 350", "Duke 250")
    }
    val styleOptions = remember(vehicleType) {
        if (vehicleType == "car") listOf("coupe", "sedan", "hatchback", "suv")
        else listOf("street_bike", "sport_bike", "cruiser")
    }

    var selectedMake by remember(vehicleType) { mutableStateOf(makeOptions.first()) }
    var selectedModel by remember(vehicleType) { mutableStateOf(modelOptions.first()) }
    var selectedStyle by remember(vehicleType) { mutableStateOf(styleOptions.first()) }
    var isEditing by remember { mutableStateOf(false) }

    val keyframes = remember { listOf("0°", "60°", "120°", "180°", "240°", "300°") }
    val confidence = if (vehicleType == "car") 0.96 else 0.91
    val qualityChecks = remember {
        listOf(
            "Lighting: Good",
            "Framing: Good",
            "Stability: Fair",
            "Background: Good"
        )
    }

    ModalBottomSheet(
        onDismissRequest = onRetake,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CarooSpacing.xl)
                .padding(bottom = CarooSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(CarooSpacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)) {
                    Text(
                        text = "Pre-Scan Review",
                        style = MaterialTheme.typography.headlineLarge,
                        color = OnSurface
                    )
                    Text(
                        text = "${captureSeconds}s capture / 6 keyframes",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = OnSurfaceVariant
                    )
                }
                Text(
                    text = "Ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = Primary
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
                items(keyframes) { angle ->
                    Surface(
                        color = SurfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(width = 72.dp, height = 52.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CarooSpacing.sm)
                        ) {
                            Text(
                                text = angle,
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = OnSurface,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
                Text(
                    text = "Capture Quality",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
                ) {
                    qualityChecks.forEach { label ->
                        Surface(
                            color = SurfaceContainerLow,
                            shape = CircleShape
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurface,
                                modifier = Modifier.padding(
                                    horizontal = CarooSpacing.md,
                                    vertical = CarooSpacing.xs
                                )
                            )
                        }
                    }
                }
            }

            Surface(
                color = SurfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(CarooSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                        ) {
                            Text(
                                text = "$selectedMake $selectedModel",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${bodyStyleLabel(selectedStyle)} / ${(confidence * 100).roundToInt()}% match",
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = OnSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isEditing) SecondaryContainer else SurfaceContainerHigh)
                                .clickable { isEditing = !isEditing }
                                .padding(horizontal = CarooSpacing.md, vertical = CarooSpacing.sm)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit vehicle",
                                    tint = if (isEditing) OnSecondaryContainer else OnSurface,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isEditing) "Done" else "Edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isEditing) OnSecondaryContainer else OnSurface
                                )
                            }
                        }
                    }

                    if (isEditing) {
                        Row(horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
                            OverrideDropdown(
                                label = "Make",
                                selected = selectedMake,
                                options = makeOptions,
                                onSelect = { selectedMake = it },
                                modifier = Modifier.weight(1f)
                            )
                            OverrideDropdown(
                                label = "Model",
                                selected = selectedModel,
                                options = modelOptions,
                                onSelect = { selectedModel = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OverrideDropdown(
                            label = "Body Style",
                            selected = bodyStyleLabel(selectedStyle),
                            options = styleOptions.map(::bodyStyleLabel),
                            onSelect = { label ->
                                val idx = styleOptions.indexOfFirst { bodyStyleLabel(it) == label }
                                if (idx >= 0) selectedStyle = styleOptions[idx]
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
            ) {
                Button(
                    onClick = {
                        onStartReconstruction(selectedMake, selectedModel, selectedStyle, confidence)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary,
                        contentColor = OnPrimary
                    ),
                    contentPadding = PaddingValues(vertical = CarooSpacing.md),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Start 3D Reconstruction",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                TextButton(
                    onClick = onRetake,
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(contentColor = OnSurfaceVariant)
                ) {
                    Text(
                        text = "Retake 360° Walk-Around",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun OverrideDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            color = SurfaceContainerHigh,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CarooSpacing.md, vertical = CarooSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                    Text(
                        text = selected,
                        style = MaterialTheme.typography.labelLarge,
                        color = OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(CarooSpacing.xs))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = OnSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = SurfaceContainerHigh
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurface
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
