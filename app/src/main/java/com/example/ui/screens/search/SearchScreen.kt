package com.example.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VideoEntity
import com.example.data.model.VideoType
import com.example.ui.screens.home.HomeVideoCard
import com.example.ui.theme.*

@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    searchResults: List<VideoEntity>,
    onVideoClick: (String) -> Unit,
    onShortClick: (String) -> Unit,
    onLikeClick: (String) -> Unit,
    onSaveClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val trendingTags = listOf("#goal", "#fifa26", "#bicyclekick", "#freestyle", "#championsleague", "#tactics")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian)
            .padding(16.dp)
    ) {
        // Search Input Bar
        TextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search videos, shorts, creators, #tags...", color = TextMuted, fontSize = 13.sp) },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = GoalEmeraldPrimary)
            },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary)
                    }
                }
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = GoalCardSurface,
                unfocusedContainerColor = GoalCardSurface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_text_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Trending Tags Shelf
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = Icons.Default.TrendingUp, contentDescription = null, tint = GoalGoldAccent, modifier = Modifier.size(16.dp))
            Text("TRENDING TAGS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted, letterSpacing = 1.sp)
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            items(trendingTags) { tag ->
                Surface(
                    color = GoalCardSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.clickable { onQueryChange(tag) }
                ) {
                    Text(
                        text = tag,
                        color = GoalCyanAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Search Results
        Text(
            text = "RESULTS (${searchResults.size})",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (searchResults.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No matching videos or creators found.", color = TextSecondary, fontSize = 13.sp)
                    }
                }
            } else {
                items(searchResults) { video ->
                    if (video.videoType == VideoType.SHORT) {
                        HomeVideoCard(
                            video = video,
                            onVideoClick = { onShortClick(video.id) },
                            onLikeClick = { onLikeClick(video.id) },
                            onSaveClick = { onSaveClick(video.id) },
                            onCreatorClick = {}
                        )
                    } else {
                        HomeVideoCard(
                            video = video,
                            onVideoClick = { onVideoClick(video.id) },
                            onLikeClick = { onLikeClick(video.id) },
                            onSaveClick = { onSaveClick(video.id) },
                            onCreatorClick = {}
                        )
                    }
                }
            }
        }
    }
}
