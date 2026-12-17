package app.stylus.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.stylus.desktop.ui.theme.StylusTheme
import app.stylus.shared.core.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO
import kotlin.math.absoluteValue

private val artworkCache = ConcurrentHashMap<String, ImageBitmap>()

@Composable
fun Artwork(
    song: Song?,
    theme: StylusTheme,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val image by produceState<ImageBitmap?>(initialValue = song?.id?.let(artworkCache::get), song?.id) {
        val id = song?.id ?: return@produceState

        value = artworkCache[id] ?: loadArtwork(id)?.also { artworkCache[id] = it }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(placeholderBrush(song?.id, theme)),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            Image(
                bitmap = image!!,
                contentDescription = song?.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = theme.onSurface.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxSize(0.34f)
            )
        }
    }
}

private suspend fun loadArtwork(videoId: String): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val connection = URL("https://i.ytimg.com/vi/$videoId/mqdefault.jpg")
            .openConnection() as HttpURLConnection

        connection.connectTimeout = 5_000
        connection.readTimeout = 5_000
        connection.instanceFollowRedirects = true
        connection.useCaches = true

        connection.inputStream.use { stream ->
            ImageIO.read(stream)?.toComposeImageBitmap()
        }
    }.getOrNull()
}

private fun placeholderBrush(id: String?, theme: StylusTheme): Brush {
    val palette = listOf(
        theme.accent,
        theme.accent.copy(alpha = 0.65f),
        theme.panelRaised,
        theme.muted.copy(alpha = 0.55f)
    )
    val seed = (id?.hashCode() ?: 0).absoluteValue
    val first = palette[seed % palette.size]
    val second = palette[(seed / 7) % palette.size]
    return Brush.linearGradient(listOf(first.copy(alpha = 0.55f), second.copy(alpha = 0.25f)))
}
