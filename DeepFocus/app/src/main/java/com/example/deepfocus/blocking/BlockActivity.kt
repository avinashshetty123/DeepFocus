package com.example.deepfocus.blocking

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import com.example.deepfocus.data.Store
import com.example.deepfocus.ui.screens.ActiveScreen
import com.example.deepfocus.ui.theme.DeepFocusTheme

class BlockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        setContent {
            DeepFocusTheme {
                BackHandler { goHome() }
                ActiveScreen(store, "This app is blocked", onDone = { finish() }, onHome = { goHome() })
            }
        }
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
