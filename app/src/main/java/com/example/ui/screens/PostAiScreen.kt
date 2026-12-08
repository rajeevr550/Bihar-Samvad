package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.NewsCategory
import com.example.data.local.PostRecordEntity
import com.example.data.local.ScheduleInterval
import com.example.ui.PipelineState
import com.example.ui.theme.BreakingCrimson
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LiveEmeraldContainer
import com.example.ui.theme.NotoDevanagariFamily
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostAiScreen(
    autoPostEnabled: Boolean,
    includeAiPhoto: Boolean,
    countdownSeconds: Int,
    selectedInterval: ScheduleInterval,
    selectedCategory: NewsCategory,
    pipelineState: PipelineState,
    posts: List<PostRecordEntity>,
    onToggleAutoPost: () -> Unit,
    onToggleIncludeAiPhoto: (Boolean) -> Unit,
    onRunAutoNewsNow: (String?) -> Unit,
    onSelectInterval: (ScheduleInterval) -> Unit,
    onSelectCategory: (NewsCategory) -> Unit,
    onOpenInCardStudio: (PostRecordEntity) -> Unit,
    onPublishSavedPost: (PostRecordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var topicHint by remember { mutableStateOf("") }
    val filteredPosts = remember(posts, selectedCategory) {
        if (selectedCategory == NewsCategory.ALL_BIHAR) {
            posts
        } else {
            posts.filter { it.category == selectedCategory.name }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                // Hero Auto-Post Mode Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (autoPostEnabled) {
                                    listOf(LiveEmerald, BroadcastBlue)
                                } else {
                                    listOf(BreakingCrimson.copy(alpha = 0.7f), BroadcastBlue.copy(alpha = 0.7f))
                                }
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (autoPostEnabled) LiveEmerald else BreakingCrimson)
                                )
                                Text(
                                    text = stringResource(R.string.auto_mode_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                            }

                            Surface(
                                color = if (autoPostEnabled) LiveEmeraldContainer else StudioSurfaceElevated,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (autoPostEnabled) {
                                        val mins = countdownSeconds / 60
                                        val secs = countdownSeconds % 60
                                        String.format(Locale.US, "LIVE • %02d:%02d", mins, secs)
                                    } else {
                                        "STANDBY"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (autoPostEnabled) LiveEmerald else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.auto_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = topicHint,
                            onValueChange = { topicHint = it },
                            placeholder = {
                                Text(
                                    text = "Optional focus topic (e.g. पटना मेट्रो, किसान सम्मान निधि)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BroadcastBlue,
                                unfocusedBorderColor = StudioBorder,
                                focusedContainerColor = StudioBackground,
                                unfocusedContainerColor = StudioBackground,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("topic_hint_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI Newsroom Photo (Imagen)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (includeAiPhoto) "Requires Firebase Blaze plan" else "Free Card Mode active (Hindi Copy + Card)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = includeAiPhoto,
                                onCheckedChange = onToggleIncludeAiPhoto,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = BroadcastBlue,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = StudioBackground
                                ),
                                modifier = Modifier.testTag("toggle_ai_photo_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onToggleAutoPost,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (autoPostEnabled) Color(0xFFDC2626) else LiveEmerald,
                                    contentColor = if (autoPostEnabled) Color.White else StudioBackground
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("toggle_autopost_button")
                            ) {
                                Icon(
                                    imageVector = if (autoPostEnabled) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(
                                        if (autoPostEnabled) R.string.btn_stop_autopost else R.string.btn_start_autopost
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    onRunAutoNewsNow(topicHint.takeIf { it.isNotBlank() })
                                },
                                enabled = pipelineState !is PipelineState.Running,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BroadcastBlue,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("auto_news_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.btn_auto_now),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Pipeline status feedback
            item {
                AnimatedVisibility(visible = pipelineState !is PipelineState.Idle) {
                    when (pipelineState) {
                        is PipelineState.Running -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BroadcastBlue.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = BroadcastBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = pipelineState.step,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { pipelineState.progress },
                                        color = BroadcastBlue,
                                        trackColor = StudioBackground,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }

                        is PipelineState.Success -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = LiveEmeraldContainer),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = LiveEmerald
                                    )
                                    Text(
                                        text = pipelineState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }

                        is PipelineState.Error -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = ErrorContainer),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = ErrorRed
                                        )
                                        Text(
                                            text = pipelineState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ErrorRed
                                        )
                                    }
                                    if (includeAiPhoto && pipelineState.message.contains("Blaze", ignoreCase = true)) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        TextButton(
                                            onClick = { onToggleIncludeAiPhoto(false) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("switch_free_card_mode_button")
                                        ) {
                                            Text(
                                                text = "Switch to Free Card Mode (No Blaze Needed)",
                                                color = LiveEmerald,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        TextButton(
                                            onClick = { onRunAutoNewsNow(topicHint.takeIf { it.isNotBlank() }) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("retry_pipeline_button")
                                        ) {
                                            Text(
                                                text = "Retry Now",
                                                color = TextPrimary,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        PipelineState.Idle -> Unit
                    }
                }
            }

            // Schedule Interval & Category Filters
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_schedule_interval),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ScheduleInterval.entries.forEach { interval ->
                                val selected = interval == selectedInterval
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectInterval(interval) },
                                    label = { Text(interval.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LiveEmeraldContainer,
                                        selectedLabelColor = LiveEmerald,
                                        containerColor = StudioBackground,
                                        labelColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag("interval_chip_${interval.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Newspaper,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_news_category),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NewsCategory.entries.forEach { cat ->
                                val selected = cat == selectedCategory
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectCategory(cat) },
                                    label = { Text(cat.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BreakingCrimson.copy(alpha = 0.22f),
                                        selectedLabelColor = Color(0xFFFDA4AF),
                                        containerColor = StudioBackground,
                                        labelColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Recent Automated Posts Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Automated Newsroom Feed",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${filteredPosts.size} stories",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            if (filteredPosts.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = StudioSurface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Newspaper,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No stories generated yet in ${selectedCategory.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap \"Auto News + Card Now\" to generate a Hindi breaking news story and 1080x1350 card.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(filteredPosts, key = { it.id }) { post ->
                    AutomatedPostCard(
                        post = post,
                        onOpenInCardStudio = { onOpenInCardStudio(post) },
                        onPublishClick = { onPublishSavedPost(post) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AutomatedPostCard(
    post: PostRecordEntity,
    onOpenInCardStudio: () -> Unit,
    onPublishClick: () -> Unit
) {
    val thumbBitmap = remember(post.cardImagePath) {
        post.cardImagePath?.let { path ->
            if (File(path).exists()) BitmapFactory.decodeFile(path)?.asImageBitmap() else null
        }
    }
    val timeLabel = remember(post.createdAtEpochMs) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(post.createdAtEpochMs))
    }

    val (statusLabel, statusBg, statusText) = when (post.publishStatus) {
        "PUBLISHED_META" -> Triple("Meta Published", LiveEmeraldContainer, LiveEmerald)
        "PUBLISHED_WEBHOOK" -> Triple("Webhook Sent", Color(0xFF1E3A8A), Color(0xFF93C5FD))
        else -> Triple("Card Ready", StudioSurfaceElevated, WarmAmber)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            .testTag("post_item_${post.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap,
                        contentDescription = "Generated News Card",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(76.dp)
                            .height(95.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = statusBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = post.headlineHindi,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = NotoDevanagariFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = TextPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = post.postBodyHindi,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = NotoDevanagariFamily
                        ),
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenInCardStudio,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_card_studio_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Card Studio", style = MaterialTheme.typography.labelMedium)
                }

                if (post.publishStatus == "CARD_READY") {
                    Button(
                        onClick = onPublishClick,
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastBlue),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("publish_saved_post_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Publish", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
