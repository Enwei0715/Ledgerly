package com.enwei.moneymanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enwei.moneymanager.ui.AppText
import com.enwei.moneymanager.ui.VaultFonts

/** 一頁的主數字：小標籤、明體大數字、下方一行次要數字（以「·」分隔）。各分頁頂端共用。 */
data class HeroPart(val label: String, val value: String, val color: Color? = null)

@Composable
fun HeroFigure(label: String, value: String, parts: List<HeroPart> = emptyList(), modifier: Modifier = Modifier, valueColor: Color? = null) {
    val gray = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = 20.dp, vertical = 14.dp)) {
        Text(label, fontSize = AppText.caption, color = gray)
        FitText(value, color = valueColor ?: MaterialTheme.colorScheme.onSurface, fontSize = AppText.hero,
            fontWeight = FontWeight.Medium, fontFamily = VaultFonts.serif)
        if (parts.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                parts.forEachIndexed { i, p ->
                    if (i > 0) Text("  ·  ", fontSize = AppText.secondary, color = gray)
                    Text(p.label + " ", fontSize = AppText.secondary, color = gray, maxLines = 1)
                    Text(p.value, fontSize = AppText.secondary, color = p.color ?: MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}
