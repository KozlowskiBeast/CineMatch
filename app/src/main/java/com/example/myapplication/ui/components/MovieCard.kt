package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun MovieCard(
    title: String,
    posterPath: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    releaseDateBadge: String? = null,
    onRemove: (() -> Unit)? = null,
    reason: String? = null
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = modifier.padding(8.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.08f)),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(2f / 3f).background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.LocalMovies, null, Modifier.size(44.dp), tint = colors.outline)
            AsyncImage(
                model = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (!releaseDateBadge.isNullOrBlank()) {
                Text(releaseDateBadge, color = Color.White, style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                        .background(Color(0xE010111D), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp))
            }
            if (onRemove != null) {
                FilledIconButton(
                    onClick = onRemove,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.78f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.BookmarkRemove, "Usuń z listy: $title")
                }
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (reason != null) {
                Spacer(Modifier.height(6.dp))
                Text(reason, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                    minLines = 2, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
