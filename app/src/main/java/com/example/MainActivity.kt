package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SorobanScreen
import com.example.ui.theme.SorobanLabTheme
import com.example.viewmodel.AbacusViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SorobanLabTheme {
                val vm: AbacusViewModel = viewModel()
                SorobanScreen(viewModel = vm)
            }
        }
    }
}
