package com.caroo.vehiclestudio

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.caroo.vehiclestudio.data.repository.StudioRepository
import com.caroo.vehiclestudio.ui.navigation.CarooApp
import com.caroo.vehiclestudio.ui.theme.CarooTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Strictly dark transparent edge-to-edge system bars matching #0B0D10
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val repository = remember { StudioRepository(applicationContext) }
            CarooTheme {
                CarooApp(repository = repository)
            }
        }
    }
}
