package com.samuel.appkost.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val passwordHash: String = "google_auth",
    val role: String = "PENYEWA", // default: penyewa
    val isSuspended: Boolean = false,
    val isVerifiedOwner: Boolean = false,
    val walletBalance: Double = 0.0,
    val profilePicBase64: String? = null,
    val phone: String = "",
    val bio: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastLogin: Long = System.currentTimeMillis()
)

@Entity(tableName = "kosts")
data class Kost(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ownerId: Int,
    val ownerName: String,
    val name: String,
    val description: String,
    val address: String,
    val pricePerMonth: Double,
    val isApproved: Boolean = false,
    val isRejected: Boolean = false,
    val lat: Double,
    val lng: Double,
    val imageUrls: String, // comma-separated URLs or placeholders
    val roomCount: Int,
    val availableRooms: Int,
    val facilities: String, // comma-separated string
    val facilityPhotos: String = "" // delimited string: "AC:::photoUrl||WiFi:::photoUrl"
)

@Entity(tableName = "bookings")
data class Booking(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val kostId: Int,
    val kostName: String,
    val tenantId: Int,
    val tenantName: String,
    val ownerId: Int,
    val startDate: Long,
    val endDate: Long,
    val status: String, // "PENDING", "CONFIRMED", "CANCELLED"
    val totalAmount: Double,
    val paymentStatus: String = "PENDING" // "PENDING", "PAID"
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val bookingId: Int?,
    val userId: Int,
    val userName: String,
    val amount: Double,
    val type: String, // "BOOKING_PAYMENT", "TOPUP", "WITHDRAWAL", "FUNDS_RELEASE"
    val status: String, // "PENDING", "SUCCESS", "FAILED"
    val timestamp: Long,
    val payoutStatus: String, // "PENDING" (held by admin), "RELEASED" (transferred to owner), "HELD" (on hold)
    val payoutTime: Long = 0, // when funds are scheduled to release (e.g. timestamp + 24 hours)
    val commissionAmount: Double = 0.0,
    val serviceFee: Double = 0.0,
    val transactionFee: Double = 0.0,
    val notes: String = ""
)

@Entity(tableName = "topups")
data class TopUp(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val userName: String,
    val amount: Double,
    val paymentMethod: String,
    val referenceNumber: String,
    val status: String, // "PENDING", "SUCCESS", "FAILED"
    val timestamp: Long
)

@Entity(tableName = "chats")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderId: Int,
    val senderName: String,
    val receiverId: Int,
    val receiverName: String,
    val message: String,
    val timestamp: Long,
    val isReported: Boolean = false,
    val reportReason: String = ""
)

@Entity(tableName = "reviews")
data class Review(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val kostId: Int,
    val kostName: String,
    val tenantId: Int,
    val tenantName: String,
    val rating: Int,
    val comment: String,
    val timestamp: Long,
    val isHidden: Boolean = false,
    val isReported: Boolean = false
)

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val adminId: Int,
    val adminName: String,
    val action: String, // "LOGIN", "LOGOUT", "APPROVE_KOST", "REJECT_KOST", "SUSPEND_USER", "ACTIVATE_USER", "APPROVE_WITHDRAWAL", "UPDATE_SETTINGS"
    val target: String,
    val timestamp: Long
)

@Entity(tableName = "system_settings")
data class SystemSettings(
    @PrimaryKey val id: Int = 1,
    val appName: String = "AppKost",
    val logoUrl: String = "",
    val bannerUrl: String = "",
    val contactPhone: String = "+628123456789",
    val contactEmail: String = "support@appkost.com",
    val adminBankAccount: String = "Bank Mandiri 1234567890 (a/n AppKost Admin)",
    val adminQrisCode: String = "QRIS_CODE_DATA",
    val commissionRate: Double = 5.0, // 5%
    val serviceFee: Double = 5000.0, // flat Rp 5,000
    val transactionFee: Double = 2000.0, // flat Rp 2,000
    val holdPeriodHours: Int = 24 // default 24 hours
)
