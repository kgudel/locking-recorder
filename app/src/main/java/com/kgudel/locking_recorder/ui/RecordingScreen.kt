package com.kgudel.locking_recorder.ui

import android.view.ViewGroup
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.kgudel.locking_recorder.ScriptSection
import androidx.camera.core.Preview as CameraPreview

@Composable
fun RecordingScreen(
    showScript: Boolean,
    isLocked: Boolean,
    onStopRecording: () -> Unit,
    onSurfaceProviderReady: (CameraPreview.SurfaceProvider) -> Unit,
    innerPadding: PaddingValues
) {
    val layoutDirection = LocalLayoutDirection.current
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .weight(if (showScript) 1f else 10f)
                .fillMaxWidth()
        ) {
            CameraPreviewContainer(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = innerPadding.calculateTopPadding(),
                        start = innerPadding.calculateStartPadding(layoutDirection),
                        end = innerPadding.calculateEndPadding(layoutDirection)
                    ),
                onSurfaceProviderReady = onSurfaceProviderReady
            )
        }

        Column(
            modifier = if (showScript) {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            } else {
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            }
        ) {
            if (showScript) {
                ScriptSection(
                    modifier = Modifier
                        .weight(1f)
                        .padding(
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            end = innerPadding.calculateEndPadding(layoutDirection)
                        )
                )
            }

            // Stop Recording Button - Disabled when locked to prevent unauthorized stopping
            Button(
                onClick = onStopRecording,
                enabled = !isLocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLocked) Color.Gray else Color.Red,
                    disabledContainerColor = Color.Gray
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Text(if (isLocked) "UNLOCK TO STOP" else "STOP RECORDING")
                }
            }
        }
    }
}

@Composable
fun CameraPreviewContainer(
    modifier: Modifier = Modifier,
    onSurfaceProviderReady: (CameraPreview.SurfaceProvider) -> Unit
) {
    AndroidView(
        factory = { context ->
            PreviewView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                onSurfaceProviderReady(this.surfaceProvider)
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
