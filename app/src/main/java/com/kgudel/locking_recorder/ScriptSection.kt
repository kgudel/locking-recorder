package com.kgudel.locking_recorder

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

val scriptElements = listOf("\"Am I free to leave\"", "\"I plead the 5th.\"", "\"I want a lawyer\"", "\"I do not consent to a search\"")
@Composable
fun ScriptSection(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Say politely but firmly:",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline
            )
        )
        for (element in scriptElements) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
                text = element,
                style = MaterialTheme.typography.headlineSmall
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    }
}
