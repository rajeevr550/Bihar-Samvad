package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ConnectionCheckResult
import com.example.data.local.StudioCredentials
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber

@Composable
fun SuperAdminScreen(
    savedCredentials: StudioCredentials,
    connectionResult: ConnectionCheckResult,
    isTestingConnection: Boolean,
    firebaseStatus: Pair<Boolean, String>,
    onSaveCredentials: (StudioCredentials) -> Unit,
    onTestConnection: (StudioCredentials) -> Unit,
    onDownloadGitHubFile: () -> Unit,
    onShareGitHubFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    var metaPageId by remember { mutableStateOf(savedCredentials.metaPageId) }
    var pageAccessToken by remember { mutableStateOf(savedCredentials.pageAccessToken) }
    var makeWebhookUrl by remember { mutableStateOf(savedCredentials.makeWebhookUrl) }
    var admobBannerId by remember { mutableStateOf(savedCredentials.admobBannerId) }
    var showToken by remember { mutableStateOf(false) }

    LaunchedEffect(savedCredentials) {
        if (metaPageId.isEmpty() && savedCredentials.metaPageId.isNotEmpty()) {
            metaPageId = savedCredentials.metaPageId
        }
        if (pageAccessToken.isEmpty() && savedCredentials.pageAccessToken.isNotEmpty()) {
            pageAccessToken = savedCredentials.pageAccessToken
        }
        if (makeWebhookUrl.isEmpty() && savedCredentials.makeWebhookUrl.isNotEmpty()) {
            makeWebhookUrl = savedCredentials.makeWebhookUrl
        }
        if (admobBannerId.isEmpty() && savedCredentials.admobBannerId.isNotEmpty()) {
            admobBannerId = savedCredentials.admobBannerId
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BroadcastBlue,
        unfocusedBorderColor = StudioBorder,
        focusedContainerColor = StudioBackground,
        unfocusedContainerColor = StudioBackground,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    fun currentCreds() = StudioCredentials(
        metaPageId = metaPageId,
        pageAccessToken = pageAccessToken,
        makeWebhookUrl = makeWebhookUrl,
        admobBannerId = admobBannerId
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = BroadcastBlue
                        )
                        Column {
                            Text(
                                text = "Super Admin Credentials Vault",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Stored securely on-device for \"बिहार संवाद\" publishing.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = metaPageId,
                        onValueChange = { metaPageId = it },
                        label = { Text("Meta Page ID") },
                        placeholder = { Text("e.g. 104928374651234", color = TextMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meta_page_id_input")
                    )

                    OutlinedTextField(
                        value = pageAccessToken,
                        onValueChange = { pageAccessToken = it },
                        label = { Text("Never-Expiring Page Access Token") },
                        placeholder = { Text("EAAG...", color = TextMuted) },
                        singleLine = true,
                        visualTransformation = if (showToken) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showToken = !showToken },
                                modifier = Modifier.testTag("toggle_token_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle token visibility"
                                )
                            }
                        },
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("page_access_token_input")
                    )

                    OutlinedTextField(
                        value = makeWebhookUrl,
                        onValueChange = { makeWebhookUrl = it },
                        label = { Text("Make.com Webhook URL") },
                        placeholder = { Text("https://hook.eu2.make.com/...", color = TextMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("make_webhook_input")
                    )

                    OutlinedTextField(
                        value = admobBannerId,
                        onValueChange = { admobBannerId = it },
                        label = { Text("AdMob Banner ID") },
                        placeholder = { Text("ca-app-pub-3940256099942544/6300978111", color = TextMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admob_banner_id_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSaveCredentials(currentCreds()) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_credentials_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_save_credentials))
                        }

                        Button(
                            onClick = { onTestConnection(currentCreds()) },
                            enabled = !isTestingConnection,
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastBlue),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_connection_button")
                        ) {
                            if (isTestingConnection) {
                                CircularProgressIndicator(
                                    color = TextPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Testing...")
                            } else {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.btn_test_connection))
                            }
                        }
                    }
                }
            }

            // Live Diagnostics Card
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Live Integration Diagnostics",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )

                    ConnectionStatusRow(
                        label = "Firebase AI Logic + App Check",
                        statusOk = firebaseStatus.first,
                        detail = firebaseStatus.second
                    )
                    ConnectionStatusRow(
                        label = "Meta Graph API (बिहार संवाद)",
                        statusOk = connectionResult.metaOk,
                        detail = connectionResult.metaMessage
                    )
                    ConnectionStatusRow(
                        label = "Make.com Webhook",
                        statusOk = connectionResult.webhookOk,
                        detail = connectionResult.webhookMessage
                    )
                    ConnectionStatusRow(
                        label = "AdMob Banner Unit",
                        statusOk = if (admobBannerId.isBlank()) null else connectionResult.admobValid,
                        detail = connectionResult.admobMessage
                    )
                }
            }

            // GitHub File Download Card
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "GitHub File & APK Workflow",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Download build-android-apk.yml for .github/workflows/ to automatically build your Android APK whenever you push to GitHub.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onDownloadGitHubFile,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiveEmerald,
                                contentColor = StudioBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_download_github_file_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download .yml")
                        }
                        OutlinedButton(
                            onClick = onShareGitHubFile,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_share_github_file_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share File")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusRow(
    label: String,
    statusOk: Boolean?,
    detail: String
) {
    val iconColor = when (statusOk) {
        true -> LiveEmerald
        false -> ErrorRed
        null -> WarmAmber
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (statusOk == false) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
