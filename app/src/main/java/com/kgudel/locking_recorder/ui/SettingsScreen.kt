package com.kgudel.locking_recorder.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    segmentVideo: Boolean,
    onSegmentVideoChange: (Boolean) -> Unit,
    showScript: Boolean,
    onShowScriptChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Segment Video Setting
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
            ) {
                Text(
                    text = "Segment Video",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Saves video in 30-second parts. This allows your device to backup the recordings incrementally minimizing the amount of data lost if your phone is seized and prevented from accessing mobile networks.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Switch(
                checked = segmentVideo,
                onCheckedChange = onSegmentVideoChange
            )
        }

        // Show Instructions Setting
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
            ) {
                Text(
                    text = "Show Instructions",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Show legal instructions while recording",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Switch(
                checked = showScript,
                onCheckedChange = onShowScriptChange
            )
        }
    }
}