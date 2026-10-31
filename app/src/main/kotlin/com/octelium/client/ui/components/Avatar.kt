package com.octelium.client.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.octelium.client.R
import com.octelium.client.core.cluster.getInitials
import com.octelium.client.ui.theme.OcteliumTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private const val MAX_AVATAR_BYTES = 2 * 1024 * 1024
private const val AVATAR_TIMEOUT_MS = 10_000

private val avatarCache = LruCache<String, ImageBitmap>(16)

@Composable
fun Avatar(
    url: String?,
    name: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val colors = OcteliumTheme.colors
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val initials = getInitials(name)

    val image by produceState(url?.let { avatarCache.get(it) }, url, sizePx) {
        if (url != null && value == null) {
            value = loadAvatar(url, sizePx)?.also { avatarCache.put(url, it) }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (colors.isDark) Color(0xFF52525B) else Color(0xFF3F3F46))
            .border(1.dp, if (colors.isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = image, animationSpec = tween(200), label = "avatar") { bitmap ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    bitmap != null -> Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )

                    initials.isNotEmpty() -> Text(
                        text = initials,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = (size.value * 0.36f).sp,
                        maxLines = 1,
                    )

                    else -> Icon(
                        painter = painterResource(R.drawable.ic_user_round),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.5f),
                    )
                }
            }
        }
    }
}

private suspend fun loadAvatar(url: String, sizePx: Int): ImageBitmap? = withContext(Dispatchers.IO) {
    try {
        val target = URL(url)
        if (target.protocol != "https") {
            return@withContext null
        }

        val conn = target.openConnection() as HttpURLConnection
        conn.connectTimeout = AVATAR_TIMEOUT_MS
        conn.readTimeout = AVATAR_TIMEOUT_MS
        conn.instanceFollowRedirects = true

        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK || conn.contentLengthLong > MAX_AVATAR_BYTES) {
                return@withContext null
            }

            val bytes = conn.inputStream.use { readLimited(it) } ?: return@withContext null
            decodeAvatar(bytes, sizePx)
        } finally {
            conn.disconnect()
        }
    } catch (err: Exception) {
        null
    }
}

private fun readLimited(input: InputStream): ByteArray? {
    val ret = ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)

    while (true) {
        val n = input.read(buf)
        if (n < 0) {
            return ret.toByteArray()
        }

        if (ret.size() + n > MAX_AVATAR_BYTES) {
            return null
        }

        ret.write(buf, 0, n)
    }
}

private fun decodeAvatar(bytes: ByteArray, sizePx: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        return null
    }

    var sampleSize = 1
    while (bounds.outWidth / (sampleSize * 2) >= sizePx && bounds.outHeight / (sampleSize * 2) >= sizePx) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}
