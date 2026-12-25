package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun rememberSkeletonBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val translate by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_offset"
    )
    return Brush.linearGradient(
        colors = listOf(base.copy(alpha = 0.72f), highlight, base.copy(alpha = 0.72f)),
        start = Offset(translate, 0f),
        end = Offset(translate + 380f, 180f)
    )
}

@Composable
private fun SkeletonBox(
    brush: Brush,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

/**
 * Shimmer skeleton matching the Music Home card shelves + quick song rows.
 */
@Composable
fun MusicHomeSkeleton(
    topPadding: Dp = 116.dp,
    bottomPadding: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val brush = rememberSkeletonBrush()
    LazyColumn(
        userScrollEnabled = false,
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding)
    ) {
        // Quick shelf 1: Listen again cards
        item(key = "sk_shelf_1") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 14.dp)
            ) {
                SkeletonBox(
                    brush = brush,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .width(138.dp)
                        .height(22.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    userScrollEnabled = false,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(4) {
                        Column(modifier = Modifier.width(124.dp)) {
                            SkeletonBox(
                                brush = brush,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(124.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            SkeletonBox(
                                brush = brush,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .height(13.dp)
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            SkeletonBox(
                                brush = brush,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth(0.56f)
                                    .height(11.dp)
                            )
                        }
                    }
                }
            }
        }

        // Featured album/playlist shelf
        item(key = "sk_shelf_2") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
            ) {
                SkeletonBox(
                    brush = brush,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .width(172.dp)
                        .height(22.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    userScrollEnabled = false,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(3) {
                        Column(modifier = Modifier.width(150.dp)) {
                            SkeletonBox(
                                brush = brush,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            SkeletonBox(
                                brush = brush,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .height(13.dp)
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            SkeletonBox(
                                brush = brush,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth(0.60f)
                                    .height(11.dp)
                            )
                        }
                    }
                }
            }
        }

        // Song list shelf
        item(key = "sk_songs_header") {
            SkeletonBox(
                brush = brush,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                    .width(146.dp)
                    .height(22.dp)
            )
        }
        items(4) { idx ->
            SkeletonSongRow(brush = brush, isCircular = idx == 2)
        }
    }
}

/**
 * Shimmer skeleton matching Charts, Moods, and Search results lists.
 */
@Composable
fun MusicListSkeleton(
    topPadding: Dp = 8.dp,
    bottomPadding: Dp = 24.dp,
    itemCount: Int = 9,
    showRanks: Boolean = false,
    modifier: Modifier = Modifier
) {
    val brush = rememberSkeletonBrush()
    LazyColumn(
        userScrollEnabled = false,
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding)
    ) {
        if (showRanks) {
            item(key = "sk_chart_header") {
                SkeletonBox(
                    brush = brush,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .width(154.dp)
                        .height(22.dp)
                )
            }
        }
        items(itemCount) { index ->
            SkeletonSongRow(
                brush = brush,
                isCircular = !showRanks && index % 4 == 2,
                rankNumber = if (showRanks) index + 1 else null
            )
        }
    }
}

@Composable
private fun SkeletonSongRow(
    brush: Brush,
    isCircular: Boolean = false,
    rankNumber: Int? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rankNumber != null) {
            SkeletonBox(
                brush = brush,
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier
                    .width(20.dp)
                    .height(16.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        SkeletonBox(
            brush = brush,
            shape = if (isCircular) CircleShape else RoundedCornerShape(12.dp),
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            SkeletonBox(
                brush = brush,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(14.dp)
            )
            Spacer(modifier = Modifier.height(7.dp))
            SkeletonBox(
                brush = brush,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth(0.48f)
                    .height(11.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        SkeletonBox(
            brush = brush,
            shape = CircleShape,
            modifier = Modifier.size(20.dp)
        )
    }
}
