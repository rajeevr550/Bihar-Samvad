package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.card.NewsCardRenderer
import com.example.data.local.BannerStyle
import com.example.ui.CardDraftState
import com.example.ui.theme.BreakingCrimson
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.NotoDevanagariFamily
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CardStudioScreen(
    draft: CardDraftState,
    onHeadlineChange: (String) -> Unit,
    onSubHeadlineChange: (String) -> Unit,
    onPostBodyChange: (String) -> Unit,
    onDistrictTagChange: (String) -> Unit,
    onDateStampChange: (String) -> Unit,
    onBannerStyleChange: (BannerStyle) -> Unit,
    onRegenerateAiBackground: () -> Unit,
    onRewriteWithAi: () -> Unit,
    onPickBackgroundPhoto: () -> Unit,
    onDownloadHighResPng: () -> Unit,
    onShareCard: () -> Unit,
    onPublishPhotoPost: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 740.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1120.dp)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .verticalScroll(rememberScrollState())
                ) {
                    CardMonitorPreview(draft = draft)
                }
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CardStudioControls(
                        draft = draft,
                        onHeadlineChange = onHeadlineChange,
                        onSubHeadlineChange = onSubHeadlineChange,
                        onPostBodyChange = onPostBodyChange,
                        onDistrictTagChange = onDistrictTagChange,
                        onDateStampChange = onDateStampChange,
                        onBannerStyleChange = onBannerStyleChange,
                        onRegenerateAiBackground = onRegenerateAiBackground,
                        onRewriteWithAi = onRewriteWithAi,
                        onPickBackgroundPhoto = onPickBackgroundPhoto,
                        onDownloadHighResPng = onDownloadHighResPng,
                        onShareCard = onShareCard,
                        onPublishPhotoPost = onPublishPhotoPost
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CardMonitorPreview(draft = draft)
                CardStudioControls(
                    draft = draft,
                    onHeadlineChange = onHeadlineChange,
                    onSubHeadlineChange = onSubHeadlineChange,
                    onPostBodyChange = onPostBodyChange,
                    onDistrictTagChange = onDistrictTagChange,
                    onDateStampChange = onDateStampChange,
                    onBannerStyleChange = onBannerStyleChange,
                    onRegenerateAiBackground = onRegenerateAiBackground,
                    onRewriteWithAi = onRewriteWithAi,
                    onPickBackgroundPhoto = onPickBackgroundPhoto,
                    onDownloadHighResPng = onDownloadHighResPng,
                    onShareCard = onShareCard,
                    onPublishPhotoPost = onPublishPhotoPost
                )
            }
        }
    }
}

@Composable
private fun CardMonitorPreview(draft: CardDraftState) {
    val previewImage = remember(draft.renderedCardBitmap) {
        draft.renderedCardBitmap?.asImageBitmap()
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "1080 × 1350 News Card Canvas",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Surface(
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "4:5 PNG • बिहार संवाद",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1080f / 1350f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioBackground)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (previewImage != null) {
                    Image(
                        bitmap = previewImage,
                        contentDescription = "1080x1350 Bihar Samvad Breaking News Card",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CircularProgressIndicator(color = BroadcastBlue)
                }

                if (draft.isGeneratingImage) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.68f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = BreakingCrimson)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Generating Imagen Newsroom Photo (30–60s)...",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardStudioControls(
    draft: CardDraftState,
    onHeadlineChange: (String) -> Unit,
    onSubHeadlineChange: (String) -> Unit,
    onPostBodyChange: (String) -> Unit,
    onDistrictTagChange: (String) -> Unit,
    onDateStampChange: (String) -> Unit,
    onBannerStyleChange: (BannerStyle) -> Unit,
    onRegenerateAiBackground: () -> Unit,
    onRewriteWithAi: () -> Unit,
    onPickBackgroundPhoto: () -> Unit,
    onDownloadHighResPng: () -> Unit,
    onShareCard: () -> Unit,
    onPublishPhotoPost: () -> Unit
) {
    if (!draft.cardError.isNullOrBlank()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = ErrorContainer),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = draft.cardError,
                style = MaterialTheme.typography.bodyMedium,
                color = ErrorRed,
                modifier = Modifier.padding(12.dp)
            )
        }
    }

    // AI & Photo toolbar
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedButton(
            onClick = onRegenerateAiBackground,
            enabled = !draft.isGeneratingImage,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("ai_bg_button")
        ) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("AI News Photo", style = MaterialTheme.typography.labelMedium)
        }

        OutlinedButton(
            onClick = onRewriteWithAi,
            enabled = !draft.isGeneratingImage,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("ai_rewrite_button")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("AI Headline", style = MaterialTheme.typography.labelMedium)
        }

        OutlinedButton(
            onClick = onPickBackgroundPhoto,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("pick_photo_button")
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Gallery Photo", style = MaterialTheme.typography.labelMedium)
        }
    }

    // Banner Style Chips
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        BannerStyle.entries.forEach { style ->
            FilterChip(
                selected = draft.bannerStyle == style,
                onClick = { onBannerStyleChange(style) },
                label = { Text(style.label, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BreakingCrimson.copy(alpha = 0.25f),
                    selectedLabelColor = TextPrimary,
                    containerColor = StudioSurface,
                    labelColor = TextSecondary
                ),
                modifier = Modifier.testTag("banner_style_${style.name.lowercase()}")
            )
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BroadcastBlue,
        unfocusedBorderColor = StudioBorder,
        focusedContainerColor = StudioSurface,
        unfocusedContainerColor = StudioSurface,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    OutlinedTextField(
        value = draft.headlineHindi,
        onValueChange = onHeadlineChange,
        label = { Text("Hindi Headline (Noto Sans Devanagari)") },
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = NotoDevanagariFamily),
        minLines = 2,
        maxLines = 4,
        colors = fieldColors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_headline_input")
    )

    OutlinedTextField(
        value = draft.subHeadlineHindi,
        onValueChange = onSubHeadlineChange,
        label = { Text("Sub-headline") },
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoDevanagariFamily),
        singleLine = true,
        colors = fieldColors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_subheadline_input")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = draft.districtTag,
            onValueChange = onDistrictTagChange,
            label = { Text("District / Beat Tag") },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoDevanagariFamily),
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(0.45f)
                .testTag("card_district_input")
        )
        OutlinedTextField(
            value = draft.dateStamp,
            onValueChange = onDateStampChange,
            label = { Text("Date Stamp") },
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = { onDateStampChange(NewsCardRenderer.formatHindiDateStamp()) }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset date stamp")
                }
            },
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(0.55f)
                .testTag("card_datestamp_input")
        )
    }

    OutlinedTextField(
        value = draft.postBodyHindi,
        onValueChange = onPostBodyChange,
        label = { Text("Facebook Post Copy (Hindi)") },
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoDevanagariFamily),
        minLines = 3,
        maxLines = 6,
        colors = fieldColors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_post_body_input")
    )

    // Primary Action Buttons
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onDownloadHighResPng,
            colors = ButtonDefaults.buttonColors(containerColor = BroadcastBlue),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("download_png_button")
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_download_png), style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = onShareCard,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier
                .size(48.dp)
                .testTag("share_card_button")
        ) {
            Icon(Icons.Rounded.Share, contentDescription = "Share PNG", modifier = Modifier.size(18.dp))
        }
    }

    Button(
        onClick = onPublishPhotoPost,
        enabled = !draft.isPublishing,
        colors = ButtonDefaults.buttonColors(
            containerColor = LiveEmerald,
            contentColor = StudioBackground
        ),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("publish_photo_post_button")
    ) {
        if (draft.isPublishing) {
            CircularProgressIndicator(
                color = StudioBackground,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Publishing to बिहार संवाद...", style = MaterialTheme.typography.labelLarge)
        } else {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.btn_publish_photo_post), style = MaterialTheme.typography.labelLarge)
        }
    }
}
