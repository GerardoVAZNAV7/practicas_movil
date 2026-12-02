package com.example.practica16

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.practica16.ui.WorkScreen
import com.example.practica16.ui.theme.Practica16Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Practica16Theme {
                WorkScreen()
            }
        }
    }
}
