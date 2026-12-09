package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.card.CardExporter
import com.example.ui.components.ApkWorkflowDialog
import com.example.ui.components.StudioHeader
import com.example.ui.screens.CardStudioScreen
import com.example.ui.screens.EarningsScreen
import com.example.ui.screens.PostAiScreen
import com.example.ui.screens.SuperAdminScreen
import com.example.ui.theme.BreakingCrimson
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class NavTabMeta(
    val tab: StudioTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTabMeta(
        tab = StudioTab.POST_AI,
        labelRes = R.string.tab_post_ai,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_post_ai"
    ),
    NavTabMeta(
        tab = StudioTab.CARD_STUDIO,
        labelRes = R.string.tab_card_studio,
        selectedIcon = Icons.Rounded.Image,
        unselectedIcon = Icons.Outlined.Image,
        testTag = "nav_tab_card_studio"
    ),
    NavTabMeta(
        tab = StudioTab.EARNINGS,
        labelRes = R.string.tab_earnings,
        selectedIcon = Icons.Rounded.AttachMoney,
        unselectedIcon = Icons.Outlined.AttachMoney,
        testTag = "nav_tab_earnings"
    ),
    NavTabMeta(
        tab = StudioTab.SUPER_ADMIN,
        labelRes = R.string.tab_super_admin,
        selectedIcon = Icons.Rounded.AdminPanelSettings,
        unselectedIcon = Icons.Outlined.AdminPanelSettings,
        testTag = "nav_tab_super_admin"
    )
)

@Composable
fun BiharSamvadApp(
    viewModel: StudioViewModel = viewModel()
) {
    val context = LocalContext.current
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val earningLogs by viewModel.earningLogs.collectAsStateWithLifecycle()
    val autoPostEnabled by viewModel.autoPostEnabled.collectAsStateWithLifecycle()
    val countdownSeconds by viewModel.countdownSeconds.collectAsStateWithLifecycle()
    val pipelineState by viewModel.pipelineState.collectAsStateWithLifecycle()
    val cardDraft by viewModel.cardDraft.collectAsStateWithLifecycle()
    val connectionCheck by viewModel.connectionCheck.collectAsStateWithLifecycle()
    val isTestingConnection by viewModel.isTestingConnection.collectAsStateWithLifecycle()
    val firebaseDiagnostic by viewModel.firebaseDiagnostic.collectAsStateWithLifecycle()
    val personalDebugToken by viewModel.personalDebugToken.collectAsStateWithLifecycle()

    var showApkDialog by remember { mutableStateOf(false) }
    var pendingYamlContent by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveLogoFromUri(uri)
        }
    }

    val cardPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomBackgroundFromUri(uri)
        }
    }

    val saveYamlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/yaml")
    ) { uri ->
        val yaml = pendingYamlContent
        if (uri != null && yaml != null) {
            val res = CardExporter.writeTextToUri(context, uri, yaml)
            if (res.isSuccess) {
                showApkDialog = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Saved build-android-apk.yml")
                }
            }
        }
        pendingYamlContent = null
    }

    fun downloadGitHubWorkflowFile() {
        coroutineScope.launch {
            val result = CardExporter.saveGitHubWorkflowToDownloads(context)
            result.fold(
                onSuccess = { msg ->
                    showApkDialog = false
                    snackbarHostState.showSnackbar(msg)
                },
                onFailure = {
                    pendingYamlContent = CardExporter.buildCapacitorApkWorkflowYaml()
                    saveYamlLauncher.launch("build-android-apk.yml")
                }
            )
        }
    }

    BackHandler(enabled = activeTab != StudioTab.POST_AI) {
        viewModel.selectTab(StudioTab.POST_AI)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 740.dp

        Scaffold(
            containerColor = StudioBackground,
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                StudioHeader(
                    logoPath = settings.logoPath,
                    onUploadLogoClick = {
                        logoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onClearLogoClick = { viewModel.clearLogo() },
                    onGetApkClick = { showApkDialog = true }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NAV_TABS.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TextPrimary,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = BreakingCrimson.copy(alpha = 0.25f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NAV_TABS.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TextPrimary,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = BroadcastBlue.copy(alpha = 0.28f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(StudioBackground)
                ) {
                    when (activeTab) {
                        StudioTab.POST_AI -> PostAiScreen(
                            autoPostEnabled = autoPostEnabled,
                            includeAiPhoto = settings.includeAiPhoto,
                            countdownSeconds = countdownSeconds,
                            selectedInterval = settings.scheduleInterval,
                            selectedCategory = settings.selectedCategory,
                            pipelineState = pipelineState,
                            posts = posts,
                            onToggleAutoPost = { viewModel.toggleAutoPost() },
                            onToggleIncludeAiPhoto = { viewModel.setIncludeAiPhoto(it) },
                            onRunAutoNewsNow = { topic -> viewModel.runAutoNewsPipelineNow(topic) },
                            onSelectInterval = { viewModel.selectScheduleInterval(it) },
                            onSelectCategory = { viewModel.selectCategory(it) },
                            onOpenInCardStudio = { viewModel.openPostInCardStudio(it) },
                            onPublishSavedPost = { viewModel.publishSavedPost(it) }
                        )

                        StudioTab.CARD_STUDIO -> CardStudioScreen(
                            draft = cardDraft,
                            onHeadlineChange = { viewModel.updateCardHeadline(it) },
                            onSubHeadlineChange = { viewModel.updateCardSubHeadline(it) },
                            onPostBodyChange = { viewModel.updateCardPostBody(it) },
                            onDistrictTagChange = { viewModel.updateCardDistrictTag(it) },
                            onDateStampChange = { viewModel.updateCardDateStamp(it) },
                            onBannerStyleChange = { viewModel.toggleBannerStyle(it) },
                            onRegenerateAiBackground = { viewModel.regenerateCardBackground() },
                            onRewriteWithAi = { viewModel.rewriteCardCopyWithAi() },
                            onPickBackgroundPhoto = {
                                cardPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onDownloadHighResPng = { viewModel.downloadHighResPng() },
                            onShareCard = { viewModel.shareCurrentCard() },
                            onPublishPhotoPost = { viewModel.publishCurrentCardToPage() }
                        )

                        StudioTab.EARNINGS -> EarningsScreen(
                            posts = posts,
                            earningLogs = earningLogs,
                            dailyTarget = settings.dailyPostTarget,
                            onUpdateDailyTarget = { viewModel.updateDailyPostTarget(it) },
                            onAddEarningLog = { src, amt, note ->
                                viewModel.addEarningLog(src, amt, note)
                            },
                            onDeleteEarningLog = { viewModel.deleteEarningLog(it) }
                        )

                        StudioTab.SUPER_ADMIN -> SuperAdminScreen(
                            savedCredentials = settings.credentials,
                            connectionResult = connectionCheck,
                            isTestingConnection = isTestingConnection,
                            firebaseStatus = firebaseDiagnostic,
                            personalDebugToken = personalDebugToken,
                            onSaveCredentials = { viewModel.saveCredentials(it) },
                            onTestConnection = { viewModel.testConnections(it) },
                            onSavePersonalDebugToken = { viewModel.savePersonalDebugToken(it) },
                            onDownloadGitHubFile = { downloadGitHubWorkflowFile() },
                            onShareGitHubFile = { CardExporter.shareGitHubWorkflowFile(context) }
                        )
                    }
                }
            }
        }
    }

    if (showApkDialog) {
        ApkWorkflowDialog(
            onDismiss = { showApkDialog = false },
            onDirectDownloadClick = { downloadGitHubWorkflowFile() },
            onShareFileClick = { CardExporter.shareGitHubWorkflowFile(context) },
            onCopiedToast = {
                showApkDialog = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("GitHub workflow YAML copied to clipboard")
                }
            }
        )
    }
}
