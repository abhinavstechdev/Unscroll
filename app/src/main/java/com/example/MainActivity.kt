package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.UnscrollApp
import com.example.ui.UnscrollViewModel

class MainActivity : ComponentActivity() {

  private val viewModel: UnscrollViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val openReports = intent?.getBooleanExtra("open_reports", false) == true
    setContent {
      UnscrollApp(
        viewModel = viewModel,
        onExitApp = { finish() },
        initialOpenReports = openReports,
      )
    }
  }
}
