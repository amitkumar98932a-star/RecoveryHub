package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import com.example.ui.screens.RecoveryAppShell
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.RecoveryViewModel

class MainActivity : ComponentActivity() {
  private val viewModel: RecoveryViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val systemDark = isSystemInDarkTheme()
      var isDarkTheme by remember { mutableStateOf(systemDark) }

      MyApplicationTheme(darkTheme = isDarkTheme) {
        RecoveryAppShell(
          viewModel = viewModel,
          isDarkTheme = isDarkTheme,
          onToggleDarkTheme = { isDarkTheme = it }
        )
      }
    }
  }
}
