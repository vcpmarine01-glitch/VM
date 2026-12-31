package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.Vol00Royal
import com.example.ui.theme.Vol01National
import com.example.ui.theme.Vol02Regional
import com.example.ui.theme.Vol03International
import com.example.ui.theme.Vol04Defense
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class VolumeId(
    val code: String,
    val titleFr: String,
    val titleAr: String,
    val shortFr: String,
    val shortAr: String,
    val accent: Color
) {
    VOL_00(
        code = "VOL. 00",
        titleFr = "Activités Royales",
        titleAr = "الأنشطة الملكية",
        shortFr = "Royales",
        shortAr = "ملكية",
        accent = Vol00Royal
    ),
    VOL_01(
        code = "VOL. 01",
        titleFr = "Actualités Nationales (Maroc)",
        titleAr = "الأخبار الوطنية (المغرب)",
        shortFr = "Maroc",
        shortAr = "المغرب",
        accent = Vol01National
    ),
    VOL_02(
        code = "VOL. 02",
        titleFr = "Actualités Régionales",
        titleAr = "الأخبار الإقليمية",
        shortFr = "Régional",
        shortAr = "إقليمي",
        accent = Vol02Regional
    ),
    VOL_03(
        code = "VOL. 03",
        titleFr = "Actualités Internationales",
        titleAr = "الأخبار الدولية",
        shortFr = "Mondial",
        shortAr = "دولي",
        accent = Vol03International
    ),
    VOL_04(
        code = "VOL. 04",
        titleFr = "Défense Navale & Industrie",
        titleAr = "الدفاع البحري والصناعة",
        shortFr = "Défense",
        shortAr = "دفاع",
        accent = Vol04Defense
    );

    companion object {
        fun safeValueOf(raw: String?): VolumeId =
            entries.firstOrNull { it.name == raw } ?: VOL_03
    }
}

enum class ReliabilityGrade(val labelFr: String, val labelAr: String) {
    A("Fiabilité maximale", "موثوقية قصوى"),
    B("Source généralement fiable", "مصدر موثوق عموماً"),
    C("Source assez fiable", "مصدر موثوق نسبياً"),
    D("À recouper", "يتطلب التقاطع"),
    E("Non fiable / Militant", "غير موثوق / مناصر");

    companion object {
        fun safeValueOf(raw: String?): ReliabilityGrade =
            entries.firstOrNull { it.name == raw } ?: C
    }
}

enum class VerificationStatus(val labelFr: String, val labelAr: String) {
    VERIFIED("Vérifié IA", "موثّق"),
    CORROBORATED("Recoupé", "متقاطع"),
    PENDING("En attente", "قيد التحقق"),
    UNVERIFIED("Non vérifié", "غير موثّق");

    companion object {
        fun safeValueOf(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SourcePlatform(val labelFr: String, val labelAr: String) {
    WEB_RSS("Web RSS", "تغذية RSS"),
    YOUTUBE("YouTube", "يوتيوب"),
    X_TWITTER("X / Twitter", "إكس"),
    TELEGRAM("Telegram", "تيليغرام"),
    SOCIAL("Réseaux", "اجتماعي");

    companion object {
        fun safeValueOf(raw: String?): SourcePlatform =
            entries.firstOrNull { it.name == raw } ?: WEB_RSS
    }
}

enum class PriorityLevel {
    P1, P2, P3, P4;

    companion object {
        fun safeValueOf(raw: String?): PriorityLevel =
            entries.firstOrNull { it.name == raw } ?: P2
    }
}

@Keep
@IgnoreExtraProperties
data class Article(
    @DocumentId val id: String = "",
    val userId: String = "",
    val url: String = "",
    val normalizedUrl: String = "",
    val titleFr: String = "",
    val titleAr: String = "",
    val summaryFr: String = "",
    val summaryAr: String = "",
    val sourceName: String = "",
    val volume: String = VolumeId.VOL_03.name,
    val language: String = "FR",
    val reliability: String = ReliabilityGrade.B.name,
    val verification: String = VerificationStatus.PENDING.name,
    val country: String = "",
    val region: String = "",
    val category: String = "",
    val briefingWindow: String = "12:00",
    val imageUrl: String? = null,
    val breaking: Boolean = false,
    val bookmarked: Boolean = false,
    val publishedAtMs: Long = 0L,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val volumeEnum: VolumeId get() = VolumeId.safeValueOf(volume)
    val reliabilityEnum: ReliabilityGrade get() = ReliabilityGrade.safeValueOf(reliability)
    val verificationEnum: VerificationStatus get() = VerificationStatus.safeValueOf(verification)
}

@Keep
@IgnoreExtraProperties
data class MonitoredSource(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val url: String = "",
    val rssUrl: String? = null,
    val platform: String = SourcePlatform.WEB_RSS.name,
    val volume: String = VolumeId.VOL_03.name,
    val country: String = "",
    val region: String = "",
    val language: String = "FR",
    val reliability: String = ReliabilityGrade.B.name,
    val priority: String = PriorityLevel.P2.name,
    val enabled: Boolean = true,
    val lastStatus: String = "READY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val volumeEnum: VolumeId get() = VolumeId.safeValueOf(volume)
    val platformEnum: SourcePlatform get() = SourcePlatform.safeValueOf(platform)
    val reliabilityEnum: ReliabilityGrade get() = ReliabilityGrade.safeValueOf(reliability)
    val priorityEnum: PriorityLevel get() = PriorityLevel.safeValueOf(priority)
}

@Keep
@IgnoreExtraProperties
data class CollectionRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val windowLabel: String = "12:00",
    val fetchedCount: Long = 0L,
    val keptCount: Long = 0L,
    val failedSources: Long = 0L,
    val startedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PdfReportRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "POINT DE PRESSE DES ACTUALITÉS MARINES",
    val windowLabel: String = "12:00",
    val articleCount: Long = 0L,
    val volumesIncluded: String = "",
    val fileName: String = "",
    val generatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DirectoryEntry(
    val id: String,
    val name: String,
    val url: String,
    val rssUrl: String? = null,
    val regionGroup: String, // "Algérie", "Afrique", "Europe", "Amériques", "Veille spécifique", "Répertoires"
    val country: String,
    val language: String,
    val volume: VolumeId,
    val reliability: ReliabilityGrade,
    val affiliationNote: String? = null,
    val rssVerified: Boolean = false
)

data class RawFeedItem(
    val title: String,
    val url: String,
    val normalizedUrl: String,
    val description: String,
    val sourceName: String,
    val sourceReliability: ReliabilityGrade,
    val sourcePriority: PriorityLevel,
    val language: String,
    val publishedAtMs: Long,
    val imageUrl: String?,
    val suggestedVolume: VolumeId?
)

data class SourceHealthResult(
    val sourceId: String,
    val statusText: String,
    val isOk: Boolean,
    val latencyMs: Long,
    val itemCount: Int
)

data class SavedSearch(
    val id: String,
    val label: String,
    val query: String,
    val volumeFilter: String? = null,
    val countryFilter: String? = null
)
