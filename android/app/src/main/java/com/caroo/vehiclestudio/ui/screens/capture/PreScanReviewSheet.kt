package com.caroo.vehiclestudio.ui.screens.capture

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caroo.vehiclestudio.data.model.bodyStyleLabel
import com.caroo.vehiclestudio.ui.theme.AccentPrimary
import com.caroo.vehiclestudio.ui.theme.BorderSubtle
import com.caroo.vehiclestudio.ui.theme.CanvasBg
import com.caroo.vehiclestudio.ui.theme.JetBrainsMonoFamily
import com.caroo.vehiclestudio.ui.theme.OnAccent
import com.caroo.vehiclestudio.ui.theme.StatusReady
import com.caroo.vehiclestudio.ui.theme.StatusWarn
import com.caroo.vehiclestudio.ui.theme.SurfaceCard
import com.caroo.vehiclestudio.ui.theme.TextMuted
import com.caroo.vehiclestudio.ui.theme.TextPrimary

private data class QualityChip(val label: String, val state: String, val color: Color)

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
        if (vehicleType == "car") listOf("Maruti Suzuki", "Honda", "Hyundai", "Toyota")
        else listOf("Yamaha", "Royal Enfield", "KTM", "Honda")
    }
    val modelOptions = remember(vehicleType) {
        if (vehicleType == "car") listOf("Wagon R", "Civic Type R", "Creta", "GR86")
        else listOf("MT-15", "R15M", "Classic 350", "Duke 250")
    }
    val styleOptions = remember(vehicleType) {
        if (vehicleType == "car") listOf("hatchback", "sedan", "suv", "coupe")
        else listOf("street_bike", "sport_bike", "cruiser")
    }

    var selectedMake by remember(vehicleType) { mutableStateOf(makeOptions.first()) }
    var selectedModel by remember(vehicleType) { mutableStateOf(modelOptions.first()) }
    var selectedStyle by remember(vehicleType) { mutableStateOf(styleOptions.first()) }
    var isEditing by remember { mutableStateOf(false) }

    val keyframes = remember { listOf("0°", "60°", "120°", "180°", "240°", "300°") }
    val confidence = if (vehicleType == "car") 0.94 else 0.91

    val qualityChips = remember {
        listOf(
            QualityChip("Lighting", "Good", StatusReady),
            QualityChip("Framing", "Good", StatusReady),
            QualityChip("Stability", "Fair", StatusWarn),
            QualityChip("Background", "Good", StatusReady)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onRetake,
        sheetState = sheetState,
        containerColor = SurfaceCard,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AI Pre-Scan Review",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "CAPTURE DURATION • ${captureSeconds}s • 6 KEYFRAMES",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = StatusReady.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusReady.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "READY",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = StatusReady,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal Strip of 6 Mock Keyframes
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(keyframes) { angle ->
                    Box(
                        modifier = Modifier
                            .size(width = 78.dp, height = 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF1A2232), CanvasBg)
                                )
                            )
                            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                            .padding(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(width = 40.dp, height = 18.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.dp, AccentPrimary.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        )
                        Text(
                            text = angle,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = TextPrimary,
                            modifier = Modifier.align(Alignment.BottomStart)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4 Traffic-Light Quality Chips
            Text(
                text = "CAPTURE QUALITY CHECKS",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                qualityChips.forEach { chip ->
                    Surface(
                        shape = CircleShape,
                        color = chip.color.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, chip.color.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (chip.color == StatusReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = chip.color,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${chip.label}: ${chip.state}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = chip.color
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Detected Vehicle Card + One-Tap Edit / Override
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CanvasBg,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AccentPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "DETECTED VEHICLE",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = AccentPrimary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = StatusReady.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatusReady.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${(confidence * 100).toInt()}% MATCH",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = StatusReady,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$selectedMake $selectedModel",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${bodyStyleLabel(selectedStyle).uppercase()} • ${vehicleType.uppercase()}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }
                        TextButton(onClick = { isEditing = !isEditing }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = AccentPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isEditing) "Done" else "Edit",
                                color = AccentPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (isEditing) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        Spacer(modifier = Modifier.height(8.dp))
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

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    onStartReconstruction(selectedMake, selectedModel, selectedStyle, confidence)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentPrimary,
                    contentColor = OnAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Start 3D Reconstruction",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnAccent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onRetake,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Retake 360° Walk-Around", color = TextMuted)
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
            shape = RoundedCornerShape(10.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label.uppercase(),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = TextMuted
                    )
                    Text(
                        text = selected,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = SurfaceCard
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, color = TextPrimary) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
