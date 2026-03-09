package com.kgudel.locking_recorder.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp

data class InfoBubble(val title: String, val content: String, val endLink: String? = null, val endLinkText: String? = null)
val infoBubbles = listOf(
    InfoBubble(
        "App Permissions",
        "This app requires access to your device's camera, microphone, the ability to lock your phone, and the ability to send notifications (this is required for the app to continue recording even if the app is minimized) to function. This app will never move data off your phone."
    ),
    InfoBubble(
        title = "Locking the Screen",
        content = "When you start the recorder the app will lock your screen and disable biometric access. However, this functionality will not work if no screen lock has been created for the phone. A strong password of more than 6 characters is the most secure screen unlock"
    ),
    InfoBubble(
        title = "Backing Up Videos",
        content = "This app does not include any functionality to independently upload videos to an external server. Instead, It relies on your phone's inbuilt backup features. To ensure that your recordings are accessible even if your phone is not, ensure that you have backup turned on and set to backup over mobile data.",
        endLink = "https://support.google.com/photos/answer/9343402?hl=en",
        endLinkText = "See instructions from Google for more details."
    )
)

@Composable
fun InformationScreen(innerPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        for (bubble in infoBubbles) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = bubble.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildAnnotatedString {
                            append(bubble.content)
                            if (bubble.endLink != null) {
                                withLink(
                                    LinkAnnotation.Url(
                                        url = bubble.endLink,
                                        styles = TextLinkStyles(style = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold))
                                    )
                                ) {
                                    append(bubble.endLinkText)
                                }
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
