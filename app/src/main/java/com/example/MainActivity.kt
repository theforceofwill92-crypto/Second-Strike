package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.CombatDynastyApp
import com.example.ui.theme.CombatDynastyTheme
import com.example.ui.viewmodel.CombatViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CombatDynastyTheme {
                val viewModel: CombatViewModel = viewModel()
                CombatDynastyApp(viewModel = viewModel)
            }
        }
    }
}
