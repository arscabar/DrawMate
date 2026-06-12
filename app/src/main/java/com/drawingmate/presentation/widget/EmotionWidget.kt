package com.drawingmate.presentation.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

class EmotionWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color(0xFF161A2B))
                    .padding(8.dp),
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "마음 보내기 ⚡",
                    style = TextStyle(
                        color = ColorProvider(androidx.compose.ui.graphics.Color.White),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                )
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                ) {
                    EmojiButton(emoji = "💖")
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    EmojiButton(emoji = "🥺")
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                ) {
                    EmojiButton(emoji = "😡")
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    EmojiButton(emoji = "📞")
                }
            }
        }
    }

    @Composable
    private fun EmojiButton(emoji: String) {
        androidx.glance.Button(
            text = emoji,
            onClick = actionRunCallback<EmotionClickCallback>(
                actionParametersOf(EmotionClickCallback.EmojiKey to emoji)
            ),
            modifier = GlanceModifier.size(44.dp)
        )
    }
}

class EmotionClickCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val emoji = parameters[EmojiKey] ?: return
        val workRequest = OneTimeWorkRequestBuilder<EmotionPingWorker>()
            .setInputData(workDataOf("emoji" to emoji))
            .build()
        WorkManager.getInstance(context).enqueue(workRequest)
    }

    companion object {
        val EmojiKey = ActionParameters.Key<String>("emoji")
    }
}
