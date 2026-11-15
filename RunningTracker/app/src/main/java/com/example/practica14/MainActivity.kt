package com.example.practica14

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.practica14.ui.HistoryScreen
import com.example.practica14.ui.MarkersScreen
import com.example.practica14.ui.RunScreen
import com.example.practica14.ui.theme.RunningTheme
import org.osmdroid.config.Configuration
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configurarOsmdroid()
        setContent {
            RunningTheme {
                RunningApp()
            }
        }
    }

    private fun configurarOsmdroid() {
        val ctx = applicationContext
        val config = Configuration.getInstance()
        config.load(ctx, ctx.getSharedPreferences("osmdroid", MODE_PRIVATE))
        // OSM exige identificar la app: firma unica (sin rastro de "com.example")
        config.userAgentValue = "Practica14_RunningTracker/1.0"
        // Cache de mapas en almacenamiento interno: no requiere permisos de almacenamiento
        val base = File(cacheDir, "osmdroid").apply { mkdirs() }
        config.osmdroidBasePath = base
        config.osmdroidTileCache = File(base, "tiles").apply { mkdirs() }
    }
}

@Composable
fun RunningApp(vm: MainViewModel = viewModel()) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.DirectionsRun, contentDescription = null) },
                    label = { Text("Correr") }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.History, contentDescription = null) },
                    label = { Text("Historial") }
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Place, contentDescription = null) },
                    label = { Text("Marcadores") }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> RunScreen(vm)
                1 -> HistoryScreen(vm)
                else -> MarkersScreen(vm)
            }
        }
    }
}
