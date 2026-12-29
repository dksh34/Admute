package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableIntStateOf
import com.example.ui.MuteBeatRoot
import com.example.ui.MuteBeatViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MuteBeatViewModel by viewModels {
        MuteBeatViewModel.Factory((application as MuteBeatApp).container)
    }

    private val openSponsorsTrigger = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleShareIntent(intent)
        setContent {
            MuteBeatRoot(
                viewModel = viewModel,
                openSponsorsTrigger = openSponsorsTrigger.intValue
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        if (viewModel.loadSponsorVideo(sharedText)) {
            openSponsorsTrigger.intValue += 1
        }
    }
}
