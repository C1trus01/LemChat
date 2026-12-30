package com.flxrs.dankchat.ui.chat.messages.common

import com.flxrs.dankchat.preferences.appearance.LocalChatStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle

import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.preferences.appearance.LocalChatSizing
import kotlinx.collections.immutable.ImmutableList

@Composable
fun SimpleMessageContainer(
    message: String,
    timestamp: String,
    fontSize: TextUnit,
    lightBackgroundColor: Color,
    darkBackgroundColor: Color,
    textAlpha: Float,
    modifier: Modifier = Modifier,
    // Null for texts that only resolve at composition time, those run link detection here
    links: ImmutableList<LinkUi>? = null,
    boldText: String? = null,
    timestampSpacerWidth: Dp = 6.dp,
) {
    val bgColor = rememberBackgroundColor(lightBackgroundColor, darkBackgroundColor)
    val chatStyle = LocalChatStyle.current
    val automatic = rememberAdaptiveTextColor(bgColor)
    val textColor = chatStyle.message(automatic)
    val linkColor = rememberAdaptiveLinkColor(bgColor)
    val timestampColor = chatStyle.timestamp(automatic)

    val annotatedString =
        remember(message, links, boldText, timestamp, textColor, linkColor, timestampColor, fontSize, timestampSpacerWidth) {
            buildAnnotatedString {
                if (timestamp.isNotEmpty()) {
                    withStyle(timestampSpanStyle(fontSize.value, timestampColor)) {
                        append(timestamp)
                    }
                    appendInlineSpacer(timestampSpacerWidth)
                }
                withStyle(SpanStyle(color = textColor)) {
                    val appendSegment: AnnotatedString.Builder.(segment: String, segmentStart: Int) -> Unit = { segment, segmentStart ->
                        when {
                            links != null -> appendWithLinks(segment, segmentStart, links, linkColor)
                            else -> appendWithLinks(segment, linkColor)
                        }
                    }

                    val boldIndex =
                        when {
                            boldText != null -> message.indexOf(boldText, ignoreCase = true)
                            else -> -1
                        }
                    when {
                        boldIndex >= 0 && boldText != null -> {
                            appendSegment(message.substring(0, boldIndex), 0)
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append(message.substring(boldIndex, boldIndex + boldText.length))
                            }
                            appendSegment(message.substring(boldIndex + boldText.length), boldIndex + boldText.length)
                        }

                        else -> appendSegment(message, 0)
                    }
                }
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .alpha(textAlpha)
                .background(bgColor)
                .padding(horizontal = 6.dp, vertical = LocalChatSizing.current.verticalPadding),
    ) {
        LinkableText(
            text = annotatedString,
            style = chatStyle.textStyle(fontSize),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
