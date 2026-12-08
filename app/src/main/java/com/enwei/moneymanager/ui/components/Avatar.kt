package com.enwei.moneymanager.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enwei.moneymanager.MoneyApp
import com.enwei.moneymanager.net.Cloud
import com.enwei.moneymanager.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

/** Google 頭像：記憶體＋檔案快取；沒有頭像時顯示名字第一個字，未登入顯示人像圖示 */
object AvatarImage {
    private var url: String? = null
    private var bmp: ImageBitmap? = null
    private var triedLookup = false

    private fun file() = File(MoneyApp.instance.cacheDir, "avatar.img")

    fun clear() { url = null; bmp = null; runCatching { file().delete() } }

    suspend fun load(src: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (src == url && bmp != null) return@withContext bmp
        // Google 頭像網址結尾的「=s96-c」是尺寸，換成較大的讓畫面清晰
        val big = src.replace(Regex("=s\\d+-c$"), "=s192-c")
        val f = file(); val tag = File(f.path + ".url")
        val bytes = if (f.exists() && tag.exists() && tag.readText() == big) f.readBytes() else runCatching {
            Http.client.newCall(Request.Builder().url(big).build()).execute().use { r ->
                if (!r.isSuccessful) null else r.body?.bytes()
            }
        }.getOrNull()?.also { f.writeBytes(it); tag.writeText(big) }
        val b = bytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull() }
        if (b != null) { url = src; bmp = b }
        b
    }

    suspend fun lookupOnce() {
        if (triedLookup) return
        triedLookup = true
        runCatching { Cloud.fetchPhoto() }
    }
}

@Composable
fun UserAvatar(size: Dp, modifier: Modifier = Modifier) {
    val user by Cloud.user.collectAsStateWithLifecycle()
    val u = user
    if (u == null) {
        Icon(Icons.Outlined.AccountCircle, "帳號", modifier.size(size), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    var img by remember(u.photo) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(u.uid, u.photo) {
        if (u.photo.isBlank()) AvatarImage.lookupOnce() else img = AvatarImage.load(u.photo)
    }
    val i = img
    if (i != null) Image(i, "帳號", modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
    else Box(modifier.size(size).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
        Text(u.name.take(1).ifBlank { "?" }, fontSize = (size.value * 0.45f).sp, color = MaterialTheme.colorScheme.primary)
    }
}
