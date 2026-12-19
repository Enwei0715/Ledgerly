package com.enwei.ledgerly.ui.components

import androidx.compose.foundation.basicMarquee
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * 單行文字：放不下時逐步縮小字級（最小 [minFontSize]），而不是顯示「…」。
 * 縮放完成前不繪製，避免閃一下大字；若勾選 [marqueeOnOverflow] 且已縮至最小仍超出，改以柔和跑馬燈捲動顯示。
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
    marqueeOnOverflow: Boolean = false,
) {
    var fitted by remember(text, style) { mutableStateOf(style) }
    var ready by remember(text, style) { mutableStateOf(false) }
    var stillOverflows by remember(text, style) { mutableStateOf(false) }
    Text(
        text = text,
        modifier = modifier
            .then(if (marqueeOnOverflow && stillOverflows) Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 28.dp) else Modifier)
            .drawWithContent { if (ready) drawContent() },
        style = fitted,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        textAlign = textAlign,
        onTextLayout = { result ->
            val size = fitted.fontSize
            if (result.didOverflowWidth) {
                if (size.isSpecified && size.value > minFontSize.value + 0.1f) {
                    fitted = fitted.copy(fontSize = (size.value * 0.92f).coerceAtLeast(minFontSize.value).sp)
                } else {
                    stillOverflows = true
                    ready = true
                }
            } else {
                ready = true
            }
        },
    )
}
