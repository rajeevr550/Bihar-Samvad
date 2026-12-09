package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.card.CardExporter
import com.example.card.NewsCardRenderer
import com.example.data.ai.NewsAiRepository
import com.example.data.ai.ensureAppCheckToken
import com.example.data.ai.firstAppCheckFailureDetail
import com.example.data.ai.getFirebaseDiagnosticMessage
import com.example.data.ai.getSavedPersonalDebugToken
import com.example.data.ai.isFirebaseConfigured
import com.example.data.ai.lastAppCheckStatus
import com.example.data.ai.saveAndApplyPersonalDebugToken
import com.example.data.local.BannerStyle
import com.example.data.local.ConnectionCheckResult
import com.example.data.local.EarningLogEntity
import com.example.data.local.NewsCategory
import com.example.data.local.PostRecordEntity
import com.example.data.local.ScheduleInterval
import com.example.data.local.StudioCredentials
import com.example.data.local.StudioDatabase
import com.example.data.local.StudioPreferences
import com.example.data.local.StudioSettings
import com.example.data.network.SocialPublisher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "StudioViewModel"

enum class StudioTab {
    POST_AI,
    CARD_STUDIO,
    EARNINGS,
    SUPER_ADMIN
}

sealed interface PipelineState {
    data object Idle : PipelineState
    data class Running(val step: String, val progress: Float) : PipelineState
    data class Success(val message: String) : PipelineState
    data class Error(val message: String) : PipelineState
}

data class CardDraftState(
    val headlineHindi: String = "पटना में नई मेट्रो और गंगा एक्सप्रेसवे परियोजनाओं से विकास को मिली नई गति",
    val subHeadlineHindi: String = "बिहार के प्रमुख जिलों में बुनियादी ढांचे और डिजिटल सेवाओं का तेज़ी से विस्तार",
    val postBodyHindi: String = "बिहार संवाद विशेष रिपोर्ट: राजधानी पटना समेत राज्य के प्रमुख शहरों में यातायात और नागरिक सुविधाओं को आधुनिक बनाने के लिए नई योजनाओं पर काम तेज़ हो गया है।\n\nइस पहल से स्थानीय व्यापार, छात्रों और रोज़गार के अवसरों को सीधा लाभ मिलेगा। आपकी इस पर क्या राय है? कमेंट में बताएं।\n\n#BiharSamvad #BiharNews #Patna #BiharDevelopment",
    val districtTag: String = "बिहार संवाद",
    val dateStamp: String = NewsCardRenderer.formatHindiDateStamp(),
    val bannerStyle: BannerStyle = BannerStyle.CRIMSON_BLUE,
    val backgroundBitmap: Bitmap? = null,
    val renderedCardBitmap: Bitmap? = null,
    val isGeneratingImage: Boolean = false,
    val isPublishing: Boolean = false,
    val cardError: String? = null
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = StudioPreferences(application)
    private val dao = StudioDatabase.getInstance(application).studioDao()
    private val aiRepository = NewsAiRepository()
    private val publisher = SocialPublisher()

    val settings: StateFlow<StudioSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudioSettings()
    )

    val posts: StateFlow<List<PostRecordEntity>> = dao.observeAllPosts().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val earningLogs: StateFlow<List<EarningLogEntity>> = dao.observeAllEarnings().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _activeTab = MutableStateFlow(StudioTab.POST_AI)
    val activeTab: StateFlow<StudioTab> = _activeTab.asStateFlow()

    private val _autoPostEnabled = MutableStateFlow(false)
    val autoPostEnabled: StateFlow<Boolean> = _autoPostEnabled.asStateFlow()

    private val _countdownSeconds = MutableStateFlow(0)
    val countdownSeconds: StateFlow<Int> = _countdownSeconds.asStateFlow()

    private val _pipelineState = MutableStateFlow<PipelineState>(PipelineState.Idle)
    val pipelineState: StateFlow<PipelineState> = _pipelineState.asStateFlow()

    private val _cardDraft = MutableStateFlow(CardDraftState())
    val cardDraft: StateFlow<CardDraftState> = _cardDraft.asStateFlow()

    private val _connectionCheck = MutableStateFlow(ConnectionCheckResult())
    val connectionCheck: StateFlow<ConnectionCheckResult> = _connectionCheck.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _firebaseDiagnostic = MutableStateFlow(getFirebaseDiagnosticMessage(application))
    val firebaseDiagnostic: StateFlow<Pair<Boolean, String>> = _firebaseDiagnostic.asStateFlow()

    private val _personalDebugToken = MutableStateFlow(getSavedPersonalDebugToken(application))
    val personalDebugToken: StateFlow<String> = _personalDebugToken.asStateFlow()

    private var schedulerJob: Job? = null
    private var renderJob: Job? = null

    init {
        refreshCardRender()
        viewModelScope.launch {
            settings.collect {
                refreshCardRender()
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _activeTab.value = tab
    }

    fun toggleAutoPost() {
        val next = !_autoPostEnabled.value
        _autoPostEnabled.value = next
        if (next) {
            startAutoScheduler()
            _events.tryEmit("Auto Breaking News Mode activated (${settings.value.scheduleInterval.label})")
        } else {
            schedulerJob?.cancel()
            schedulerJob = null
            _countdownSeconds.value = 0
            _events.tryEmit("Auto Breaking News Mode paused")
        }
    }

    private fun startAutoScheduler() {
        schedulerJob?.cancel()
        schedulerJob = viewModelScope.launch {
            while (_autoPostEnabled.value) {
                val totalSeconds = settings.value.scheduleInterval.minutes * 60
                for (remaining in totalSeconds downTo 1) {
                    if (!_autoPostEnabled.value) return@launch
                    _countdownSeconds.value = remaining
                    delay(1_000L)
                }
                if (_autoPostEnabled.value && _pipelineState.value !is PipelineState.Running) {
                    runAutoNewsPipelineInternal(customTopic = null, openCardStudioOnDone = false)
                }
            }
        }
    }

    fun selectScheduleInterval(interval: ScheduleInterval) {
        viewModelScope.launch {
            prefs.saveScheduleInterval(interval)
            if (_autoPostEnabled.value) {
                startAutoScheduler()
            }
        }
    }

    fun selectCategory(category: NewsCategory) {
        viewModelScope.launch {
            prefs.saveSelectedCategory(category)
        }
    }

    fun setIncludeAiPhoto(enabled: Boolean) {
        viewModelScope.launch {
            prefs.saveIncludeAiPhoto(enabled)
            if (!enabled && _pipelineState.value is PipelineState.Error) {
                _pipelineState.value = PipelineState.Idle
            }
            _events.tryEmit(
                if (enabled) "AI Photo mode enabled (requires Firebase Blaze)"
                else "Free Card Mode enabled (Hindi News + Broadcast Card)"
            )
        }
    }

    fun runAutoNewsPipelineNow(customTopic: String? = null) {
        if (_pipelineState.value is PipelineState.Running) return
        viewModelScope.launch {
            runAutoNewsPipelineInternal(customTopic = customTopic, openCardStudioOnDone = false)
        }
    }

    private suspend fun runAutoNewsPipelineInternal(
        customTopic: String?,
        openCardStudioOnDone: Boolean
    ) {
        val currentSettings = settings.value
        val category = currentSettings.selectedCategory
        val dateStamp = NewsCardRenderer.formatHindiDateStamp()

        try {
            if (!isFirebaseConfigured(getApplication())) {
                _pipelineState.value = PipelineState.Error(
                    "Firebase config (google-services.json) was missing when this APK was built. Add GOOGLE_SERVICES_JSON secret in GitHub and rebuild the APK."
                )
                return
            }
            _pipelineState.value = PipelineState.Running(
                step = "Fetching & writing journalistic Hindi news copy...",
                progress = 0.25f
            )
            val newsPkg = runWithAppCheckRefresh {
                aiRepository.generateHindiNewsPackage(
                    category = category,
                    customTopicHint = customTopic,
                    dateLabel = dateStamp
                )
            }

            var bgBitmap: Bitmap? = null
            var bgException: Throwable? = null
            if (currentSettings.includeAiPhoto) {
                _pipelineState.value = PipelineState.Running(
                    step = "Generating photorealistic newsroom photo...",
                    progress = 0.55f
                )
                val bgBitmapResult = runCatching {
                    aiRepository.generateNewsBackgroundImage(newsPkg.imagePromptEnglish)
                }
                bgException = bgBitmapResult.exceptionOrNull()
                if (bgException is CancellationException && bgException !is TimeoutCancellationException) {
                    throw bgException
                }
                bgBitmap = bgBitmapResult.getOrNull()
            }

            _pipelineState.value = PipelineState.Running(
                step = "Composing 1080x1350 Bihar Samvad News Card...",
                progress = 0.78f
            )
            val cardBitmap = withContext(Dispatchers.Default) {
                NewsCardRenderer.renderCard(
                    context = getApplication(),
                    backgroundBitmap = bgBitmap,
                    headlineHindi = newsPkg.headlineHindi,
                    subHeadlineHindi = newsPkg.subHeadlineHindi,
                    districtTag = newsPkg.districtTag,
                    dateStamp = dateStamp,
                    bannerStyle = _cardDraft.value.bannerStyle,
                    logoPath = currentSettings.logoPath
                )
            }

            val savedCardPath = CardExporter.saveCardToInternalFile(getApplication(), cardBitmap)
            val imageErrorHint = bgException?.let { formatAiError(it) }

            _cardDraft.update {
                it.copy(
                    headlineHindi = newsPkg.headlineHindi,
                    subHeadlineHindi = newsPkg.subHeadlineHindi,
                    postBodyHindi = newsPkg.postBodyHindi,
                    districtTag = newsPkg.districtTag,
                    dateStamp = dateStamp,
                    backgroundBitmap = bgBitmap,
                    renderedCardBitmap = cardBitmap,
                    cardError = imageErrorHint
                )
            }

            if (bgBitmap == null && bgException != null) {
                dao.insertPost(
                    PostRecordEntity(
                        headlineHindi = newsPkg.headlineHindi,
                        subHeadlineHindi = newsPkg.subHeadlineHindi,
                        postBodyHindi = newsPkg.postBodyHindi,
                        districtTag = newsPkg.districtTag,
                        category = category.name,
                        publishStatus = "CARD_READY",
                        estimatedReach = 0L,
                        cardImagePath = savedCardPath
                    )
                )
                _pipelineState.value = PipelineState.Error(
                    "Hindi copy generated & saved to Card Studio, but AI photo failed: $imageErrorHint"
                )
                return
            }

            val creds = currentSettings.credentials
            val hasPublishTarget =
                (creds.metaPageId.isNotBlank() && creds.pageAccessToken.isNotBlank()) ||
                    creds.makeWebhookUrl.isNotBlank()

            if (hasPublishTarget) {
                _pipelineState.value = PipelineState.Running(
                    step = "Publishing card & Hindi copy to बिहार संवाद...",
                    progress = 0.92f
                )
                val publishResult = publisher.publishNewsCard(
                    credentials = creds,
                    cardBitmap = cardBitmap,
                    headlineHindi = newsPkg.headlineHindi,
                    subHeadlineHindi = newsPkg.subHeadlineHindi,
                    postBodyHindi = newsPkg.postBodyHindi,
                    districtTag = newsPkg.districtTag,
                    categoryLabel = category.label
                )

                publishResult.fold(
                    onSuccess = { outcome ->
                        dao.insertPost(
                            PostRecordEntity(
                                headlineHindi = newsPkg.headlineHindi,
                                subHeadlineHindi = newsPkg.subHeadlineHindi,
                                postBodyHindi = newsPkg.postBodyHindi,
                                districtTag = newsPkg.districtTag,
                                category = category.name,
                                publishStatus = outcome.channel,
                                externalPostId = outcome.externalId,
                                estimatedReach = 1250L,
                                cardImagePath = savedCardPath
                            )
                        )
                        _pipelineState.value = PipelineState.Success(outcome.detailMessage)
                    },
                    onFailure = { err ->
                        dao.insertPost(
                            PostRecordEntity(
                                headlineHindi = newsPkg.headlineHindi,
                                subHeadlineHindi = newsPkg.subHeadlineHindi,
                                postBodyHindi = newsPkg.postBodyHindi,
                                districtTag = newsPkg.districtTag,
                                category = category.name,
                                publishStatus = "CARD_READY",
                                estimatedReach = 0L,
                                cardImagePath = savedCardPath
                            )
                        )
                        _pipelineState.value = PipelineState.Error(
                            "Card generated & saved locally, but publish failed: ${err.localizedMessage}"
                        )
                    }
                )
            } else {
                dao.insertPost(
                    PostRecordEntity(
                        headlineHindi = newsPkg.headlineHindi,
                        subHeadlineHindi = newsPkg.subHeadlineHindi,
                        postBodyHindi = newsPkg.postBodyHindi,
                        districtTag = newsPkg.districtTag,
                        category = category.name,
                        publishStatus = "CARD_READY",
                        estimatedReach = 0L,
                        cardImagePath = savedCardPath
                    )
                )
                _pipelineState.value = PipelineState.Success(
                    "News card & Hindi copy ready! Add Meta Page ID & Token in Super Admin to auto-publish."
                )
            }

            if (openCardStudioOnDone) {
                _activeTab.value = StudioTab.CARD_STUDIO
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Auto news pipeline timed out", e)
            _pipelineState.value = PipelineState.Error("AI generation timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Auto news pipeline failed", e)
            _pipelineState.value = PipelineState.Error(formatAiError(e))
        }
    }

    private suspend fun <T> runWithAppCheckRefresh(block: suspend () -> T): T {
        val tokenCheck = ensureAppCheckToken(getApplication(), forceRefresh = false)
        _firebaseDiagnostic.value = getFirebaseDiagnosticMessage(getApplication())
        // Do NOT block the AI call if App Check fails locally — if Firebase AI Logic is Unenforced
        // in Firebase Console for a sideloaded APK, block() will still succeed.
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val tokenErr = tokenCheck.exceptionOrNull()
            if (tokenErr != null) {
                val combined = "${e.localizedMessage.orEmpty()} ${e.cause?.localizedMessage.orEmpty()}".lowercase()
                if ("app check" in combined || "403" in combined) {
                    throw IllegalStateException(
                        "${e.localizedMessage ?: "HTTP 403"} (${firstAppCheckFailureDetail ?: tokenErr.localizedMessage ?: lastAppCheckStatus})",
                        e
                    )
                }
            }
            throw e
        }
    }

    private fun formatAiError(error: Throwable): String {
        val raw = error.localizedMessage.orEmpty()
        val causeMsg = error.cause?.localizedMessage.orEmpty()
        val combined = "$raw $causeMsg".lowercase()
        val detail = raw.ifBlank { causeMsg }.take(260)
        return when {
            "default firebaseapp is not initialized" in combined || "initializeapp" in combined ->
                "Firebase config (google-services.json) was missing when this APK was built. Add app/google-services.json (or GitHub Secret GOOGLE_SERVICES_JSON) and rebuild the APK."
            "limit: 0" in combined || "exceeded your current quota" in combined || "quota" in combined ->
                "Firebase Free Tier quota limit reached (AI image generation requires the Firebase Blaze plan). Turn off AI Newsroom Photo for Free Card Mode or pick a Gallery Photo in Card Studio."
            "app attestation failed" in combined ->
                "Firebase rejected this sideloaded APK (App attestation failed). Fix: Open Super Admin -> generate & paste an App Check Debug Token into Firebase Console (App Check > Manage debug tokens), OR set Firebase AI Logic to Unenforced in Firebase Console."
            "too many attempts" in combined ->
                "App Check rate-limited (Too many attempts). Close & reopen the app, or set a Firebase Console Debug Token in Super Admin. Detail: ${firstAppCheckFailureDetail ?: detail}"
            "app check" in combined || "403" in combined ->
                "Firebase App Check / HTTP 403 ($lastAppCheckStatus): $detail"
            "something unexpected happened" in combined && causeMsg.isNotBlank() ->
                "Network or AI stream error: $causeMsg. Please tap Auto News + Card again."
            else -> detail.ifBlank { "AI request failed." }
        }
    }

    fun updateCardHeadline(value: String) {
        _cardDraft.update { it.copy(headlineHindi = value) }
        refreshCardRender()
    }

    fun updateCardSubHeadline(value: String) {
        _cardDraft.update { it.copy(subHeadlineHindi = value) }
        refreshCardRender()
    }

    fun updateCardPostBody(value: String) {
        _cardDraft.update { it.copy(postBodyHindi = value) }
    }

    fun updateCardDistrictTag(value: String) {
        _cardDraft.update { it.copy(districtTag = value) }
        refreshCardRender()
    }

    fun updateCardDateStamp(value: String) {
        _cardDraft.update { it.copy(dateStamp = value) }
        refreshCardRender()
    }

    fun toggleBannerStyle(style: BannerStyle) {
        _cardDraft.update { it.copy(bannerStyle = style) }
        refreshCardRender()
    }

    private fun refreshCardRender() {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val draft = _cardDraft.value
            val logoPath = settings.value.logoPath
            val bitmap = withContext(Dispatchers.Default) {
                NewsCardRenderer.renderCard(
                    context = getApplication(),
                    backgroundBitmap = draft.backgroundBitmap,
                    headlineHindi = draft.headlineHindi,
                    subHeadlineHindi = draft.subHeadlineHindi,
                    districtTag = draft.districtTag,
                    dateStamp = draft.dateStamp,
                    bannerStyle = draft.bannerStyle,
                    logoPath = logoPath
                )
            }
            _cardDraft.update { it.copy(renderedCardBitmap = bitmap) }
        }
    }

    fun regenerateCardBackground() {
        if (_cardDraft.value.isGeneratingImage) return
        viewModelScope.launch {
            _cardDraft.update { it.copy(isGeneratingImage = true, cardError = null) }
            try {
                val prompt = "Editorial newsroom scene in Bihar India matching headline: ${_cardDraft.value.headlineHindi}. Realistic documentary photojournalism, dramatic daylight."
                val bg = aiRepository.generateNewsBackgroundImage(prompt)
                _cardDraft.update { it.copy(backgroundBitmap = bg, isGeneratingImage = false) }
                refreshCardRender()
                _events.tryEmit("New AI newsroom background applied")
            } catch (e: TimeoutCancellationException) {
                _cardDraft.update {
                    it.copy(
                        isGeneratingImage = false,
                        cardError = "Image generation timed out after 60s. Please retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Card background image failed", e)
                _cardDraft.update {
                    it.copy(
                        isGeneratingImage = false,
                        cardError = formatAiError(e)
                    )
                }
            }
        }
    }

    fun rewriteCardCopyWithAi() {
        if (_cardDraft.value.isGeneratingImage) return
        viewModelScope.launch {
            _cardDraft.update { it.copy(isGeneratingImage = true, cardError = null) }
            try {
                val pkg = runWithAppCheckRefresh {
                    aiRepository.generateHindiNewsPackage(
                        category = settings.value.selectedCategory,
                        customTopicHint = _cardDraft.value.headlineHindi,
                        dateLabel = _cardDraft.value.dateStamp
                    )
                }
                _cardDraft.update {
                    it.copy(
                        headlineHindi = pkg.headlineHindi,
                        subHeadlineHindi = pkg.subHeadlineHindi,
                        postBodyHindi = pkg.postBodyHindi,
                        districtTag = pkg.districtTag,
                        isGeneratingImage = false
                    )
                }
                refreshCardRender()
                _events.tryEmit("Headline & Hindi post copy refreshed by Gemini")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI rewrite failed", e)
                _cardDraft.update {
                    it.copy(
                        isGeneratingImage = false,
                        cardError = formatAiError(e)
                    )
                }
            }
        }
    }

    fun setCustomBackgroundFromUri(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                }
            }
            if (bitmap != null) {
                _cardDraft.update { it.copy(backgroundBitmap = bitmap, cardError = null) }
                refreshCardRender()
                _events.tryEmit("Custom news photo loaded into Card Studio")
            } else {
                _events.tryEmit("Unable to decode selected image")
            }
        }
    }

    fun downloadHighResPng() {
        val bitmap = _cardDraft.value.renderedCardBitmap ?: return
        viewModelScope.launch {
            val result = CardExporter.saveCardPngToGallery(getApplication(), bitmap)
            result.fold(
                onSuccess = {
                    _events.tryEmit("Saved 1080x1350 High-Res PNG to Pictures/BiharSamvadStudio")
                },
                onFailure = { err ->
                    _events.tryEmit("Save failed: ${err.localizedMessage}")
                }
            )
        }
    }

    fun shareCurrentCard() {
        val bitmap = _cardDraft.value.renderedCardBitmap ?: return
        CardExporter.shareCardImage(getApplication(), bitmap)
    }

    fun publishCurrentCardToPage() {
        val draft = _cardDraft.value
        val bitmap = draft.renderedCardBitmap ?: return
        if (draft.isPublishing) return

        viewModelScope.launch {
            _cardDraft.update { it.copy(isPublishing = true, cardError = null) }
            val result = publisher.publishNewsCard(
                credentials = settings.value.credentials,
                cardBitmap = bitmap,
                headlineHindi = draft.headlineHindi,
                subHeadlineHindi = draft.subHeadlineHindi,
                postBodyHindi = draft.postBodyHindi,
                districtTag = draft.districtTag,
                categoryLabel = settings.value.selectedCategory.label
            )

            result.fold(
                onSuccess = { outcome ->
                    val savedPath = CardExporter.saveCardToInternalFile(getApplication(), bitmap)
                    dao.insertPost(
                        PostRecordEntity(
                            headlineHindi = draft.headlineHindi,
                            subHeadlineHindi = draft.subHeadlineHindi,
                            postBodyHindi = draft.postBodyHindi,
                            districtTag = draft.districtTag,
                            category = settings.value.selectedCategory.name,
                            publishStatus = outcome.channel,
                            externalPostId = outcome.externalId,
                            estimatedReach = 1450L,
                            cardImagePath = savedPath
                        )
                    )
                    _cardDraft.update { it.copy(isPublishing = false) }
                    _events.tryEmit(outcome.detailMessage)
                },
                onFailure = { err ->
                    _cardDraft.update {
                        it.copy(
                            isPublishing = false,
                            cardError = err.localizedMessage ?: "Publishing failed."
                        )
                    }
                }
            )
        }
    }

    fun openPostInCardStudio(post: PostRecordEntity) {
        viewModelScope.launch {
            val loadedBg = withContext(Dispatchers.IO) {
                post.cardImagePath?.let { path ->
                    val file = File(path)
                    if (file.exists()) BitmapFactory.decodeFile(path) else null
                }
            }
            _cardDraft.update {
                it.copy(
                    headlineHindi = post.headlineHindi,
                    subHeadlineHindi = post.subHeadlineHindi,
                    postBodyHindi = post.postBodyHindi,
                    districtTag = post.districtTag,
                    dateStamp = NewsCardRenderer.formatHindiDateStamp(post.createdAtEpochMs),
                    backgroundBitmap = loadedBg ?: it.backgroundBitmap,
                    cardError = null
                )
            }
            refreshCardRender()
            _activeTab.value = StudioTab.CARD_STUDIO
        }
    }

    fun publishSavedPost(post: PostRecordEntity) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                post.cardImagePath?.let { path ->
                    if (File(path).exists()) BitmapFactory.decodeFile(path) else null
                }
            } ?: _cardDraft.value.renderedCardBitmap ?: return@launch

            val result = publisher.publishNewsCard(
                credentials = settings.value.credentials,
                cardBitmap = bitmap,
                headlineHindi = post.headlineHindi,
                subHeadlineHindi = post.subHeadlineHindi,
                postBodyHindi = post.postBodyHindi,
                districtTag = post.districtTag,
                categoryLabel = post.category
            )
            result.fold(
                onSuccess = { outcome ->
                    dao.updatePostPublishState(
                        id = post.id,
                        status = outcome.channel,
                        externalPostId = outcome.externalId,
                        reach = maxOf(post.estimatedReach, 1300L)
                    )
                    _events.tryEmit(outcome.detailMessage)
                },
                onFailure = { err ->
                    _events.tryEmit("Publish error: ${err.localizedMessage}")
                }
            )
        }
    }

    fun saveLogoFromUri(uri: Uri) {
        viewModelScope.launch {
            val path = prefs.saveLogoFromUri(uri)
            if (path != null) {
                _events.tryEmit("Custom बिहार संवाद logo saved locally")
                refreshCardRender()
            } else {
                _events.tryEmit("Could not load selected logo image")
            }
        }
    }

    fun clearLogo() {
        viewModelScope.launch {
            prefs.clearLogo()
            _events.tryEmit("Reverted to default बिहार संवाद watermark")
            refreshCardRender()
        }
    }

    fun saveCredentials(credentials: StudioCredentials) {
        viewModelScope.launch {
            prefs.saveCredentials(credentials)
            _events.tryEmit("Super Admin credentials saved locally")
        }
    }

    fun savePersonalDebugToken(token: String) {
        val (ok, msg) = saveAndApplyPersonalDebugToken(getApplication(), token)
        _personalDebugToken.value = getSavedPersonalDebugToken(getApplication())
        _firebaseDiagnostic.value = if (ok) {
            getFirebaseDiagnosticMessage(getApplication())
        } else {
            false to msg
        }
        _events.tryEmit(msg)
    }

    fun testConnections(credentials: StudioCredentials) {
        if (_isTestingConnection.value) return
        viewModelScope.launch {
            _isTestingConnection.value = true
            prefs.saveCredentials(credentials)
            val appCheckResult = ensureAppCheckToken(getApplication(), forceRefresh = false)
            _firebaseDiagnostic.value = appCheckResult.fold(
                onSuccess = { getFirebaseDiagnosticMessage(getApplication()) },
                onFailure = { err ->
                    false to "App Check failed ($lastAppCheckStatus): ${firstAppCheckFailureDetail ?: err.localizedMessage ?: "Unknown error"}"
                }
            )
            val result = publisher.testConnections(credentials)
            _connectionCheck.value = result
            _isTestingConnection.value = false
        }
    }

    fun addEarningLog(source: String, amountInr: Double, note: String) {
        viewModelScope.launch {
            dao.insertEarningLog(
                EarningLogEntity(
                    source = source,
                    amountInr = amountInr,
                    note = note.trim()
                )
            )
            _events.tryEmit("Logged ₹${String.format("%.2f", amountInr)} from $source")
        }
    }

    fun deleteEarningLog(id: Long) {
        viewModelScope.launch {
            dao.deleteEarningLog(id)
        }
    }

    fun updateDailyPostTarget(target: Int) {
        viewModelScope.launch {
            prefs.saveDailyPostTarget(target)
        }
    }
}
