package com.northfield.stoichlab

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.northfield.stoichlab.ui.StoichLabRoot
import com.northfield.stoichlab.ui.StoichLabViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: StoichLabViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            viewModel.handleShortcutAction(intent?.action)
        }
        setContent {
            StoichLabRoot(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleShortcutAction(intent.action)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumeLifecycle()
    }
}
