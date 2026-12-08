package com.example.data.local

enum class NewsCategory(val label: String, val hindiLabel: String, val promptHint: String) {
    ALL_BIHAR(
        label = "All Bihar",
        hindiLabel = "बिहार मुख्य समाचार",
        promptHint = "Major trending news across Bihar districts (infrastructure, education, economy, governance, public interest) or top national news impacting Bihar"
    ),
    PATNA_BHAGALPUR(
        label = "Patna/Bhagalpur",
        hindiLabel = "पटना • भागलपुर विशेष",
        promptHint = "Regional breaking updates focused on Patna and Bhagalpur (smart city, Ganga bridge, rail/airport connectivity, local administration, trade)"
    ),
    GOVT_SCHEMES(
        label = "Govt Schemes",
        hindiLabel = "सरकारी योजना अलर्ट",
        promptHint = "Bihar State Government and Central welfare schemes for farmers, students, women entrepreneurship, and employment updates"
    ),
    BREAKING(
        label = "Breaking",
        hindiLabel = "ब्रेकिंग न्यूज़",
        promptHint = "Urgent, high-impact breaking news alert in Bihar or national affairs requiring immediate reader attention on social media"
    )
}

enum class ScheduleInterval(val label: String, val minutes: Int) {
    MIN_15("15m", 15),
    MIN_30("30m", 30),
    HOUR_1("1 hr", 60),
    HOUR_2("2 hr", 120);

    companion object {
        fun fromMinutes(minutes: Int): ScheduleInterval =
            entries.firstOrNull { it.minutes == minutes } ?: MIN_30
    }
}

enum class BannerStyle(val label: String) {
    CRIMSON_BLUE("Breaking Red & Royal Blue"),
    BLUE_CRIMSON("Royal Blue & Crimson")
}

data class GeneratedNewsPackage(
    val headlineHindi: String,
    val subHeadlineHindi: String,
    val postBodyHindi: String,
    val districtTag: String,
    val imagePromptEnglish: String,
    val category: NewsCategory
)

data class StudioCredentials(
    val metaPageId: String = "",
    val pageAccessToken: String = "",
    val makeWebhookUrl: String = "",
    val admobBannerId: String = ""
)

data class ConnectionCheckResult(
    val metaOk: Boolean? = null,
    val metaMessage: String = "Not tested",
    val webhookOk: Boolean? = null,
    val webhookMessage: String = "Not tested",
    val admobValid: Boolean = false,
    val admobMessage: String = "Not configured",
    val checkedAtMs: Long = 0L
)
