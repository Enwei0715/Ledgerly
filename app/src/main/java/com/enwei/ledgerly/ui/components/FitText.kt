package com.enwei.ledgerly.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * 單行文字：放不下時逐步縮小字級（最小 [minFontSize]），而不是顯示「…」。
 * 縮放完成前不繪製，避免閃一下大字。
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    minFontSize: TextUnit = 10.sp,
    textAlign: TextAlign? = null,
) {
    var fitted by remember(text, style) { mutableStateOf(style) }
    var ready by remember(text, style) { mutableStateOf(false) }
    Text(
        text = text,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        style = fitted,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        textAlign = textAlign,
        onTextLayout = { result ->
            val size = fitted.fontSize
            if (result.didOverflowWidth && size.isSpecified && size.value > minFontSize.value) {
                fitted = fitted.copy(fontSize = (size.value * 0.92f).coerceAtLeast(minFontSize.value).sp)
            } else {
                ready = true
            }
        },
    )
}
