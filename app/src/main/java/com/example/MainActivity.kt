package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.TirbGameScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.TirbViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
        window.decorView.postDelayed({ RuntimePermissionHelper.request(this) }, 500L)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val viewModel: TirbViewModel = viewModel()
        TirbGameScreen(
          viewModel = viewModel,
          modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
        )
      }
    }
  }
}

