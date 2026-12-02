package com.example.practica17

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.practica17.ui.LibrosScreen
import com.example.practica17.ui.theme.Practica17Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Practica17Theme {
                LibrosScreen()
            }
        }
    }
}
