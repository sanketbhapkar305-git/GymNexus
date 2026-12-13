package com.gymnexus.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Single-row business profile (id is always 1). */
@Entity(tableName = "business_profile")
data class BusinessProfile(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val ownerName: String = "",
    val phone: String = "",
    val email: String = "",
    val logoPath: String? = null,
    val currency: String = "₹",
    val reminderTemplate: String = DEFAULT_TEMPLATE
) {
    companion object {
        const val DEFAULT_TEMPLATE =
            "Hi {name}, your {plan} membership at {gym} ({location}) {status} on {date}. " +
                "Amount due: {due}. Please renew to keep training with us!"
    }
}

@Entity(tableName = "locations")
data class GymLocation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val phone: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "members", indices = [Index("locationId")])
data class Member(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val locationId: Long,
    val name: String,
    val phone: String,
    val altPhone: String = "",
    val email: String = "",
    val address: String = "",
    val gender: String = "",
    val dobEpochDay: Long? = null,
    val emergencyName: String = "",
    val emergencyPhone: String = "",
    val healthNotes: String = "",
    val joinEpochDay: Long,
    val active: Boolean = true
)

@Entity(tableName = "plans", indices = [Index("locationId")])
data class Plan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val locationId: Long,
    val name: String,
    val durationDays: Int,
    val price: Double,
    val archived: Boolean = false
)

object SubStatus {
    const val ACTIVE = "ACTIVE"
    const val FROZEN = "FROZEN"
    const val ENDED = "ENDED"
}

@Entity(tableName = "subscriptions", indices = [Index("memberId"), Index("locationId")])
data class Subscription(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val locationId: Long,
    val planId: Long,
    val planName: String,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val amount: Double,
    val discount: Double = 0.0,
    val status: String = SubStatus.ACTIVE,
    val frozenOnEpochDay: Long? = null
) {
    val payable: Double get() = (amount - discount).coerceAtLeast(0.0)
}

@Entity(tableName = "payments", indices = [Index("subscriptionId"), Index("locationId")])
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subscriptionId: Long,
    val memberId: Long,
    val locationId: Long,
    val amount: Double,
    val epochDay: Long,
    val mode: String = "Cash",
    val receiptNo: String = "",
    val note: String = ""
)
