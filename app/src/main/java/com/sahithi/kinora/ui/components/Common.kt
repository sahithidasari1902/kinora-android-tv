package com.sahithi.kinora.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.sahithi.kinora.data.repo.MediaItem
import com.sahithi.kinora.ui.theme.KinoraColors

val ScreenPadding = 48.dp

private val cardShape = RoundedCornerShape(10.dp)

/** Focusable card that grows and gets an accent border when the D-pad lands on it. */
@Composable
fun FocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(cardShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = KinoraColors.Surface,
            focusedContainerColor = KinoraColors.SurfaceHigh,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(3.dp, KinoraColors.Accent), shape = cardShape),
        ),
    ) { content() }
}

@Composable
fun PosterCard(item: MediaItem, onClick: () -> Unit, modifier: Modifier = Modifier, width: Dp = 150.dp) {
    Column(modifier.width(width)) {
        FocusCard(onClick = onClick, modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f)) {
            Box(Modifier.fillMaxSize().background(KinoraColors.SurfaceHigh)) {
                if (item.posterUrl != null) {
                    AsyncImage(
                        model = item.posterUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        item.title, Modifier.align(Alignment.Center).padding(8.dp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                if (item.rating > 0) RatingBadge(item.rating, Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            item.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge, color = KinoraColors.TextPrimary,
        )
        Text(
            listOfNotNull(item.year, if (item.type.path == "tv") "Series" else "Movie").joinToString(" • "),
            style = MaterialTheme.typography.labelMedium, color = KinoraColors.TextSecondary,
        )
    }
}

@Composable
fun RatingBadge(rating: Double, modifier: Modifier = Modifier) {
    Row(
        modifier.background(Color(0xCC000000), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Star, null, tint = KinoraColors.Gold, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text("%.1f".format(rating), style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

/** A titled horizontal row of posters, e.g. "Popular Movies". */
@Composable
fun MediaRow(title: String, items: List<MediaItem>, onItemClick: (MediaItem) -> Unit, modifier: Modifier = Modifier) {
    if (items.isEmpty()) return
    Column(modifier.fillMaxWidth()) {
        if (title.isNotBlank()) RowTitle(title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            items(items, key = { "${it.type}-${it.id}" }) { item ->
                PosterCard(item, onClick = { onItemClick(item) })
            }
        }
    }
}

@Composable
fun RowTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        color = KinoraColors.TextPrimary,
        modifier = Modifier.padding(start = ScreenPadding, top = 16.dp),
    )
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier, label: String = "Loading…") {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = KinoraColors.TextSecondary)
    }
}

@Composable
fun ErrorBox(message: String, onRetry: (() -> Unit)?, modifier: Modifier = Modifier, autoFocus: Boolean = false) {
    val focus = remember { FocusRequester() }
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Something went wrong", style = MaterialTheme.typography.headlineSmall, color = KinoraColors.TextPrimary)
        Text(message, style = MaterialTheme.typography.bodyLarge, color = KinoraColors.TextSecondary)
        if (onRetry != null) {
            KinoraButton("Retry", onClick = onRetry, modifier = Modifier.focusRequester(focus))
            if (autoFocus) LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        }
    }
}

@Composable
fun EmptyBox(message: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = KinoraColors.TextSecondary)
    }
}

@Composable
fun KinoraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.colors(
            containerColor = if (selected) KinoraColors.Accent else KinoraColors.SurfaceHigh,
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text)
    }
}

val BackdropScrim = Brush.horizontalGradient(
    0f to KinoraColors.Background,
    0.45f to KinoraColors.Background.copy(alpha = 0.85f),
    1f to Color.Transparent,
)
val BottomScrim = Brush.verticalGradient(0.5f to Color.Transparent, 1f to KinoraColors.Background)
