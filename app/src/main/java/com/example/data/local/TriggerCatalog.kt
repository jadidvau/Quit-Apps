package com.example.data.local

data class SmokingTrigger(
    val id: String,
    val labelEn: String,
    val labelBn: String
)

object TriggerCatalog {
    val all: List<SmokingTrigger> = listOf(
        SmokingTrigger("TEA", "Tea / Cha", "চা / টং"),
        SmokingTrigger("STRESS", "Stress", "মানসিক চাপ"),
        SmokingTrigger("FRIENDS", "Friends / Hangout", "বন্ধু / আড্ডা"),
        SmokingTrigger("LATE_NIGHT", "Late Night", "গভীর রাত"),
        SmokingTrigger("WORK", "Work", "কাজ"),
        SmokingTrigger("BOREDOM", "Boredom", "একঘেয়েমি"),
        SmokingTrigger("AFTER_MEAL", "After Meal", "খাবারের পর")
    )

    fun labelFor(id: String, isBn: Boolean): String {
        val item = all.firstOrNull { it.id == id } ?: return id
        return if (isBn) item.labelBn else item.labelEn
    }
}
