package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PostCategory(
    val label: String,
    val arabicLabel: String
) {
    REFLECTION("Reflection", "تدبّر"),
    DUA("Dua Wall", "دعاء"),
    AYAH_NOTE("Ayah Note", "آية"),
    SUNNAH("Sunnah", "سنّة"),
    CHARITY("Sadaqah", "صدقة");

    companion object {
        fun fromRaw(raw: String): PostCategory =
            entries.firstOrNull { it.name == raw } ?: REFLECTION
    }
}

enum class CircleTopic(
    val label: String,
    val arabicLabel: String
) {
    QURAN("Quran", "القرآن"),
    DHIKR("Dhikr", "الذكر"),
    PRAYER("Salah", "الصلاة"),
    CHARITY("Service", "الإحسان"),
    SEERAH("Seerah", "السيرة"),
    COMMUNITY("Ummah", "الأمّة");

    companion object {
        fun fromRaw(raw: String): CircleTopic =
            entries.firstOrNull { it.name == raw } ?: COMMUNITY
    }
}

enum class AvatarOption(
    val key: String,
    val label: String
) {
    CRESCENT("crescent", "Hilal Crescent"),
    LANTERN("lantern", "Brass Lantern"),
    OLIVE("olive", "Olive Branch"),
    ARCH("arch", "Andalusian Arch"),
    STAR("star", "Khatam Star"),
    BOOK("book", "Illuminated Mushaf");

    companion object {
        fun fromKey(key: String): AvatarOption =
            entries.firstOrNull { it.key == key } ?: CRESCENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val city: String = "",
    val avatarKey: String = AvatarOption.CRESCENT.key,
    val email: String = "",
    val dhikrCount: Long = 0L,
    val dailyGoal: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarKey: String = AvatarOption.CRESCENT.key,
    val badge: String = "Community Member",
    val publicProfile: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarKey: String = AvatarOption.CRESCENT.key,
    val circleId: String = "general",
    val circleName: String = "Ummah Commons",
    val category: String = PostCategory.REFLECTION.name,
    val body: String = "",
    val arabicSnippet: String? = null,
    val sourceRef: String? = null,
    val visibility: String = "community",
    val ameenCount: Long = 0L,
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarKey: String = AvatarOption.CRESCENT.key,
    val visibility: String = "community",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FaithCircle(
    @DocumentId val id: String = "",
    val name: String = "",
    val arabicSubtitle: String? = null,
    val description: String = "",
    val topic: String = CircleTopic.COMMUNITY.name,
    val visibility: String = "public",
    val creatorId: String = "",
    val memberCount: Long = 0L,
    val coverKey: String = "lantern",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserAmeen(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val postAuthorName: String = "",
    val postBodyPreview: String = "",
    val sourceRef: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CircleMembership(
    @DocumentId val id: String = "",
    val userId: String = "",
    val circleId: String = "",
    val circleName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DhikrPhrase(
    val id: String,
    val arabic: String,
    val transliteration: String,
    val meaning: String,
    val targetRound: Int = 33
)

data class DailyInspiration(
    val arabic: String,
    val translation: String,
    val reference: String
)

object IslamicGuidanceCatalog {
    val dailyInspirations = listOf(
        DailyInspiration(
            arabic = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            translation = "Verily, in the remembrance of Allah do hearts find rest.",
            reference = "Surah Ar-Ra'd 13:28"
        ),
        DailyInspiration(
            arabic = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
            translation = "For indeed, with hardship comes ease.",
            reference = "Surah Ash-Sharh 94:5"
        ),
        DailyInspiration(
            arabic = "وَقُل رَّبِّ زِدْنِي عِلْمًا",
            translation = "And say, 'My Lord, increase me in knowledge.'",
            reference = "Surah Taha 20:114"
        ),
        DailyInspiration(
            arabic = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً",
            translation = "Our Lord, grant us good in this world and good in the Hereafter.",
            reference = "Surah Al-Baqarah 2:201"
        )
    )

    val dhikrPhrases = listOf(
        DhikrPhrase("subhanallah", "سُبْحَانَ اللَّهِ", "SubhanAllah", "Glory be to Allah", 33),
        DhikrPhrase("alhamdulillah", "الْحَمْدُ لِلَّهِ", "Alhamdulillah", "All praise is due to Allah", 33),
        DhikrPhrase("allahuakbar", "اللَّهُ أَكْبَرُ", "Allahu Akbar", "Allah is the Greatest", 34),
        DhikrPhrase("astaghfirullah", "أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "I seek forgiveness from Allah", 100),
        DhikrPhrase("salawat", "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ", "Allahumma salli 'ala Muhammad", "Blessings upon Prophet Muhammad (SAW)", 100)
    )
}
