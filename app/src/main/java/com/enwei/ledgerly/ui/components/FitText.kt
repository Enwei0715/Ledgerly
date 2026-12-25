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
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * 單行文字：放不下時逐步縮小字級（最小 [minFontSize]）；若仍超出則以省略號收斂，不使用跑馬燈。
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    minFontSize: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    @Suppress("UNUSED_PARAMETER") marqueeOnOverflow: Boolean = false,
) {
    // 一般文字最多縮一成，同一列表的字才不會忽大忽小；金額會指定更小的下限，寧可縮小也不截斷
    val floor = when {
        minFontSize.isSpecified -> minFontSize.value
        style.fontSize.isSpecified -> (style.fontSize.value * 0.9f).coerceAtLeast(10f)
        else -> 10f
    }
    var fitted by remember(text, style) { mutableStateOf(style) }
    var fullHeight by remember(style) { mutableStateOf(0) }
    var ready by remember(text, style) { mutableStateOf(false) }
    Text(
        text = text,
        modifier = modifier
            .layout { measurable, constraints ->
                // 縮字後仍保留原本的高度，同一排的卡片與列表列高才會一致
                val p = measurable.measure(constraints)
                val h = maxOf(p.height, fullHeight).coerceIn(constraints.minHeight, constraints.maxHeight)
                val dy = (h - p.height) / 2
                layout(p.width, h, mapOf(FirstBaseline to p[FirstBaseline] + dy, LastBaseline to p[LastBaseline] + dy)) { p.place(0, dy) }
            }
            .drawWithContent { if (ready) drawContent() },
        style = fitted,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        onTextLayout = { result ->
            // 只記真正排版後的文字高度；在 layout 裡記會混進量測用的假高度，把卡片撐得很長
            fullHeight = maxOf(fullHeight, kotlin.math.ceil(result.multiParagraph.height).toInt())
            val size = fitted.fontSize
            // 有「…」時文字寬度會等於可用寬度，didOverflowWidth 永遠是 false，要另外看有沒有被省略
            val cut = result.didOverflowWidth || (result.lineCount > 0 && result.isLineEllipsized(0))
            if (cut && size.isSpecified && size.value > floor + 0.1f) {
                fitted = fitted.copy(fontSize = (size.value * 0.92f).coerceAtLeast(floor).sp)
            } else {
                ready = true
            }
        },
    )
}
