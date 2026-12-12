package com.example.floatingreminder

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.floatingreminder.overlay.OverlayService

class MainActivity : ComponentActivity() {
    private var overlayPermissionGranted by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        updateOverlayPermission()
        setContent {
            MaterialTheme {
                SetupScreen(
                    overlayPermissionGranted = overlayPermissionGranted,
                    onPrimaryAction = ::handlePrimaryAction,
                    onStopBubble = { stopService(Intent(this, OverlayService::class.java)) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateOverlayPermission()
    }

    private fun updateOverlayPermission() {
        overlayPermissionGranted = Settings.canDrawOverlays(this)
    }

    private fun handlePrimaryAction() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }

        overlayPermissionGranted = true
        startForegroundService(
            Intent(this, OverlayService::class.java)
                .setAction(OverlayService.ACTION_SHOW_BUBBLE)
        )
    }
}

@Composable
private fun SetupScreen(
    overlayPermissionGranted: Boolean,
    onPrimaryAction: () -> Unit,
    onStopBubble: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(
                    if (overlayPermissionGranted) {
                        R.string.overlay_permission_granted
                    } else {
                        R.string.overlay_permission_required
                    }
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onPrimaryAction) {
                Text(
                    text = stringResource(
                        if (overlayPermissionGranted) {
                            R.string.show_bubble
                        } else {
                            R.string.grant_overlay_permission
                        }
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onStopBubble) {
                Text(text = stringResource(R.string.stop_bubble))
            }
        }
    }
}
