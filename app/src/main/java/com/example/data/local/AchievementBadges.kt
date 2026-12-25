package com.example.data.local

enum class BadgeKind { TIME, SAVINGS }

data class AchievementBadge(
    val id: String,
    val kind: BadgeKind,
    val targetValue: Double, // seconds for TIME, BDT for SAVINGS
    val titleEn: String,
    val titleBn: String,
    val subtitleEn: String,
    val subtitleBn: String
)

data class BadgeProgressState(
    val badge: AchievementBadge,
    val progress: Float,
    val isUnlocked: Boolean
)

object AchievementBadges {
    val all: List<AchievementBadge> = listOf(
        // Time milestones
        AchievementBadge("t_24h", BadgeKind.TIME, 24.0 * 3600.0, "24 Hours", "২৪ ঘণ্টা", "First clean day", "প্রথম ধূমপানমুক্ত দিন"),
        AchievementBadge("t_3d", BadgeKind.TIME, 3.0 * 86400.0, "3 Days", "৩ দিন", "Nicotine cleared", "নিকোটিন মুক্ত"),
        AchievementBadge("t_7d", BadgeKind.TIME, 7.0 * 86400.0, "1 Week", "১ সপ্তাহ", "Clearer air ahead", "স্বচ্ছ বাতাসের শুরু"),
        AchievementBadge("t_14d", BadgeKind.TIME, 14.0 * 86400.0, "2 Weeks", "২ সপ্তাহ", "Circulation boosts", "রক্ত সঞ্চালন উন্নত"),
        AchievementBadge("t_30d", BadgeKind.TIME, 30.0 * 86400.0, "1 Month", "১ মাস", "Lungs clearing", "ফুসফুস পরিষ্কার"),
        AchievementBadge("t_90d", BadgeKind.TIME, 90.0 * 86400.0, "3 Months", "৩ মাস", "Stronger stamina", "বাড়তি শক্তি ও দম"),
        AchievementBadge("t_1y", BadgeKind.TIME, 365.0 * 86400.0, "1 Year", "১ বছর", "Heart risk halved", "হৃদরোগের ঝুঁকি অর্ধেক"),

        // Savings milestones (BDT)
        AchievementBadge("s_500", BadgeKind.SAVINGS, 500.0, "৳500", "৳৫০০", "First savings", "প্রথম সঞ্চয়"),
        AchievementBadge("s_1000", BadgeKind.SAVINGS, 1000.0, "৳1,000", "৳১,০০০", "Smart habit", "বুদ্ধিমান অভ্যাস"),
        AchievementBadge("s_5000", BadgeKind.SAVINGS, 5000.0, "৳5,000", "৳৫,০০০", "Milestone fund", "দারুণ সঞ্চয়"),
        AchievementBadge("s_10000", BadgeKind.SAVINGS, 10000.0, "৳10,000", "৳১০,০০০", "Major freedom", "বড় মুক্তি"),
        AchievementBadge("s_25000", BadgeKind.SAVINGS, 25000.0, "৳25,000", "৳২৫,০০০", "Life upgrade", "জীবনের বড় অর্জন")
    )

    fun evaluate(streakSeconds: Long, totalSavedBdt: Double): List<BadgeProgressState> {
        return all.map { badge ->
            val current = when (badge.kind) {
                BadgeKind.TIME -> streakSeconds.toDouble()
                BadgeKind.SAVINGS -> totalSavedBdt
            }
            val pct = (current / badge.targetValue).toFloat().coerceIn(0f, 1f)
            BadgeProgressState(
                badge = badge,
                progress = pct,
                isUnlocked = current >= badge.targetValue
            )
        }
    }
}
