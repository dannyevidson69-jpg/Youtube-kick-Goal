package com.example.ui.screens.create

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VideoType
import com.example.ui.UploadProgressState
import com.example.ui.components.GoalVideoPlayer
import com.example.ui.components.VideoScaleMode
import com.example.ui.theme.*

@Composable
fun CreateVideoScreen(
    uploadState: UploadProgressState,
    onUploadVideo: (
        title: String,
        description: String,
        type: VideoType,
        category: String,
        tags: String,
        resolution: String,
        localVideoUri: Uri?,
        pickedDurationText: String
    ) -> Unit,
    onResetUpload: () -> Unit,
    onViewVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(VideoType.SHORT) }
    var selectedCategory by remember { mutableStateOf("Highlights") }
    var selectedResolution by remember { mutableStateOf("1080p") }
    var tagsInput by remember { mutableStateOf("#goal #football #viral") }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var selectedVideoName by remember { mutableStateOf("") }
    var previewDurationMs by remember { mutableLongStateOf(0L) }
    var isPreviewMuted by remember { mutableStateOf(true) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            previewDurationMs = 0L
            selectedVideoName = try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) ?: "Selected Video" else "Selected Video"
                } ?: "Selected Video"
            } catch (_: Exception) {
                "Selected Video"
            }
            if (title.isBlank() && selectedVideoName.isNotBlank()) {
                title = selectedVideoName.substringBeforeLast(".")
            }
        }
    }

    val pickedDurationText = if (previewDurationMs > 0L) {
        val totalSec = previewDurationMs / 1000L
        String.format("%d:%02d", totalSec / 60L, totalSec % 60L)
    } else {
        ""
    }

    val categories = listOf("Highlights", "Gaming", "Soccer", "Esports", "Freestyle")
    val resolutions = listOf("1080p", "720p", "480p", "360p")

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Architectural Header
        Surface(
            color = GoalCardSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = GoalEmeraldPrimary)
                    Text(
                        text = "GOAL VIDEO ENGINE PIPELINE",
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        color = GoalEmeraldPrimary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Upload, Transcode & Distribute",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Source media is processed via FFmpeg into multi-bitrate streams (360p-1080p), generated thumbnails, and pushed to global CDN edge servers.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        // Active Uploading Pipeline Progress View
        AnimatedVisibility(visible = uploadState.isUploading || uploadState.isCompleted) {
            Card(
                colors = CardDefaults.cardColors(containerColor = GoalCardElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_progress_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uploadState.isCompleted) "Pipeline Completed! ✅" else "Transcoding In Progress...",
                            fontWeight = FontWeight.Bold,
                            color = if (uploadState.isCompleted) GoalEmeraldPrimary else GoalCyanAccent,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${(uploadState.progressPercent * 100).toInt()}%",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { uploadState.progressPercent },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = if (uploadState.isCompleted) GoalEmeraldPrimary else GoalCyanAccent,
                        trackColor = GoalCardSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = uploadState.currentStep,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )

                    if (uploadState.isCompleted && uploadState.uploadedVideoId != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val id = uploadState.uploadedVideoId
                                    onResetUpload()
                                    onViewVideo(id)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoalEmeraldPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("view_uploaded_video_btn")
                            ) {
                                Text("View Now", color = GoalObsidian, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onResetUpload,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Upload More", color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Video Picker & Live Preview Card
        Text(
            text = "VIDEO SOURCE",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp
        )

        if (selectedVideoUri != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = GoalCardSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("selected_video_preview_card")
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    ) {
                        GoalVideoPlayer(
                            videoUrl = selectedVideoUri.toString(),
                            thumbnailUrl = selectedVideoUri.toString(),
                            isPlaying = !uploadState.isUploading,
                            isActive = true,
                            isMuted = isPreviewMuted,
                            isLooping = true,
                            scaleMode = VideoScaleMode.FIT,
                            onPositionChanged = { _, dur ->
                                if (dur > 0L) previewDurationMs = dur
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        IconButton(
                            onClick = { isPreviewMuted = !isPreviewMuted },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("create_preview_mute_btn")
                        ) {
                            Icon(
                                imageVector = if (isPreviewMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = if (isPreviewMuted) "Unmute preview" else "Mute preview",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (pickedDurationText.isNotBlank()) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = pickedDurationText,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoFile,
                                contentDescription = null,
                                tint = GoalEmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = selectedVideoName.ifBlank { "Selected video" },
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            TextButton(
                                onClick = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                modifier = Modifier.testTag("change_video_button")
                            ) {
                                Text("Change", color = GoalCyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = {
                                    selectedVideoUri = null
                                    selectedVideoName = ""
                                    previewDurationMs = 0L
                                },
                                modifier = Modifier.testTag("remove_video_button")
                            ) {
                                Text("Remove", color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                color = GoalCardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GoalEmeraldPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    }
                    .testTag("pick_video_button")
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GoalEmeraldPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = "Pick video from gallery",
                            tint = GoalEmeraldPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pick Video from Gallery",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Select any MP4 clip from your phone to preview and publish (or publish directly to use a sample stream).",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = GoalEmeraldPrimary
                    )
                }
            }
        }

        // Mode Selector: Short vs Long Video
        Text(
            text = "CONTENT FORMAT",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = if (selectedType == VideoType.SHORT) GoalEmeraldPrimary else GoalCardSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { selectedType = VideoType.SHORT }
                    .testTag("select_format_short")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = if (selectedType == VideoType.SHORT) GoalObsidian else GoalEmeraldPrimary
                    )
                    Column {
                        Text(
                            text = "Short (9:16)",
                            fontWeight = FontWeight.Bold,
                            color = if (selectedType == VideoType.SHORT) GoalObsidian else TextPrimary,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Up to 60 sec",
                            fontSize = 10.sp,
                            color = if (selectedType == VideoType.SHORT) GoalObsidian.copy(alpha = 0.7f) else TextSecondary
                        )
                    }
                }
            }

            Surface(
                color = if (selectedType == VideoType.VIDEO) GoalEmeraldPrimary else GoalCardSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { selectedType = VideoType.VIDEO }
                    .testTag("select_format_video")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SmartDisplay,
                        contentDescription = null,
                        tint = if (selectedType == VideoType.VIDEO) GoalObsidian else GoalCyanAccent
                    )
                    Column {
                        Text(
                            text = "Video (16:9)",
                            fontWeight = FontWeight.Bold,
                            color = if (selectedType == VideoType.VIDEO) GoalObsidian else TextPrimary,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Long-form",
                            fontSize = 10.sp,
                            color = if (selectedType == VideoType.VIDEO) GoalObsidian.copy(alpha = 0.7f) else TextSecondary
                        )
                    }
                }
            }
        }

        // Title Input
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Video Title") },
            placeholder = { Text("e.g. Unbelievable 30-yard curler into the top corner!") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoalEmeraldPrimary,
                unfocusedBorderColor = GoalBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = GoalCardSurface,
                unfocusedContainerColor = GoalCardSurface
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_title_input")
        )

        // Description Input
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            placeholder = { Text("Describe the key moments, player technique, or gameplay...") },
            minLines = 3,
            maxLines = 5,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoalEmeraldPrimary,
                unfocusedBorderColor = GoalBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = GoalCardSurface,
                unfocusedContainerColor = GoalCardSurface
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_description_input")
        )

        // Tags Input
        OutlinedTextField(
            value = tagsInput,
            onValueChange = { tagsInput = it },
            label = { Text("Tags & Hashtags") },
            placeholder = { Text("#goal #soccer #gaming #skills") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoalEmeraldPrimary,
                unfocusedBorderColor = GoalBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = GoalCardSurface,
                unfocusedContainerColor = GoalCardSurface
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Category Picker
        Text(
            text = "CATEGORY",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.take(4).forEach { cat ->
                val isSelected = cat == selectedCategory
                Surface(
                    color = if (isSelected) GoalEmeraldPrimary.copy(alpha = 0.2f) else GoalCardSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = if (isSelected) ButtonDefaults.outlinedButtonBorder else null,
                    modifier = Modifier
                        .clickable { selectedCategory = cat }
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = cat,
                        color = if (isSelected) GoalEmeraldPrimary else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // FFmpeg Quality Target Picker
        Text(
            text = "FFMPEG TRANSCODING QUALITY",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            resolutions.forEach { res ->
                val isSelected = res == selectedResolution
                Surface(
                    color = if (isSelected) GoalCyanAccent.copy(alpha = 0.25f) else GoalCardSurface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable { selectedResolution = res }
                ) {
                    Text(
                        text = res,
                        color = if (isSelected) GoalCyanAccent else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Submit Button
        Button(
            onClick = {
                val uploadTitle = title.ifBlank { "Epic Goal Highlight 🔥⚽" }
                val uploadDesc = description.ifBlank { "Recorded and uploaded through the GOAL video creation pipeline." }
                onUploadVideo(
                    uploadTitle,
                    uploadDesc,
                    selectedType,
                    selectedCategory,
                    tagsInput,
                    selectedResolution,
                    selectedVideoUri,
                    pickedDurationText
                )
            },
            enabled = !uploadState.isUploading,
            colors = ButtonDefaults.buttonColors(
                containerColor = GoalEmeraldPrimary,
                disabledContainerColor = GoalEmeraldPrimary.copy(alpha = 0.3f)
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("publish_video_button")
        ) {
            Icon(imageVector = Icons.Default.Publish, contentDescription = null, tint = GoalObsidian)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Publish to GOAL Video Engine",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = GoalObsidian
            )
        }
    }
}
