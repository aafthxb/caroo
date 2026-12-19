package com.caroo.vehiclestudio.ui.screens.auth

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.caroo.vehiclestudio.ui.theme.CarooSpacing
import com.caroo.vehiclestudio.ui.theme.CycloramaLitCenter
import com.caroo.vehiclestudio.ui.theme.OnPrimary
import com.caroo.vehiclestudio.ui.theme.OnSecondaryContainer
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceVariant
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.SecondaryContainer
import com.caroo.vehiclestudio.ui.theme.Surface as ObsidianSurface
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHigh
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerLow

@Composable
fun AuthScreen(
    onAuthenticated: (email: String, displayName: String?) -> Unit
) {
    var isSignUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("alexei@caroo.studio") }
    var password by remember { mutableStateOf("password") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SurfaceContainerHigh,
        unfocusedContainerColor = SurfaceContainerHigh,
        focusedBorderColor = Primary,
        unfocusedBorderColor = Color.Transparent,
        focusedTextColor = OnSurface,
        unfocusedTextColor = OnSurface,
        cursorColor = Primary,
        focusedLabelColor = Primary,
        unfocusedLabelColor = OnSurfaceVariant
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(CycloramaLitCenter, ObsidianSurface),
                    radius = 900f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CarooSpacing.xl, vertical = CarooSpacing.xxxl),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SecondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = OnSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(CarooSpacing.md))
                Text(
                    text = "CAROO",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface
                )
            }

            Spacer(modifier = Modifier.height(CarooSpacing.xxl))

            Surface(
                color = SurfaceContainerLow,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CarooSpacing.xl),
                    verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(SurfaceContainerHigh)
                            .padding(CarooSpacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                    ) {
                        listOf(false to "Sign In", true to "Create Account").forEach { (signUpTab, label) ->
                            val active = isSignUp == signUpTab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (active) SecondaryContainer else Color.Transparent)
                                    .clickable { isSignUp = signUpTab }
                                    .padding(vertical = CarooSpacing.sm),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) OnSecondaryContainer else OnSurfaceVariant
                                )
                            }
                        }
                    }

                    if (isSignUp) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Display Name") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = OnSurfaceVariant)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = textFieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Email, contentDescription = null, tint = OnSurfaceVariant)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = OnSurfaceVariant)
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(CarooSpacing.xs))

                    Button(
                        onClick = { onAuthenticated(email, name.takeIf { isSignUp }) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = OnPrimary
                        ),
                        contentPadding = PaddingValues(vertical = CarooSpacing.md),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isSignUp) "Create Account" else "Sign In to Showroom",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(
                        onClick = { onAuthenticated("alexei@caroo.studio", "Alexei Kovalenko") },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Continue as Alexei Kovalenko",
                            style = MaterialTheme.typography.labelLarge,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(CarooSpacing.lg))

            Text(
                text = "Offline Studio Mode — No backend required",
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
