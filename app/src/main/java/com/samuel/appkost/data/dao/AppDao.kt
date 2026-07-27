package com.samuel.appkost.data.dao

import androidx.room.*
import com.samuel.appkost.data.entity.User
import com.samuel.appkost.data.entity.Kost
import com.samuel.appkost.data.entity.Booking
import com.samuel.appkost.data.entity.Transaction
import com.samuel.appkost.data.entity.TopUp
import com.samuel.appkost.data.entity.ChatMessage
import com.samuel.appkost.data.entity.Review
import com.samuel.appkost.data.entity.AuditLog
import com.samuel.appkost.data.entity.SystemSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- USER DAO ---
    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserById(id: Int): User?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    suspend fun getUserByUid(uid: String): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User): Long

    @Update
    suspend fun updateUser(user: User)

    @Delete
    suspend fun deleteUser(user: User)

    // --- KOST DAO ---
    @Query("SELECT * FROM kosts")
    fun getAllKosts(): Flow<List<Kost>>

    @Query("SELECT * FROM kosts WHERE id = :id")
    suspend fun getKostById(id: Int): Kost?

    @Query("SELECT * FROM kosts WHERE ownerId = :ownerId")
    fun getKostsByOwner(ownerId: Int): Flow<List<Kost>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKost(kost: Kost): Long

    @Update
    suspend fun updateKost(kost: Kost)

    @Delete
    suspend fun deleteKost(kost: Kost)

    // --- BOOKING DAO ---
    @Query("SELECT * FROM bookings")
    fun getAllBookings(): Flow<List<Booking>>

    @Query("SELECT * FROM bookings WHERE tenantId = :tenantId")
    fun getBookingsByTenant(tenantId: Int): Flow<List<Booking>>

    @Query("SELECT * FROM bookings WHERE ownerId = :ownerId")
    fun getBookingsByOwner(ownerId: Int): Flow<List<Booking>>

    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun getBookingById(id: Int): Booking?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: Booking): Long

    @Update
    suspend fun updateBooking(booking: Booking)

    @Delete
    suspend fun deleteBooking(booking: Booking)

    // --- TRANSACTION DAO ---
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY timestamp DESC")
    fun getTransactionsByUser(userId: Int): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Int): Transaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    // --- TOPUP DAO ---
    @Query("SELECT * FROM topups ORDER BY timestamp DESC")
    fun getAllTopUps(): Flow<List<TopUp>>

    @Query("SELECT * FROM topups WHERE userId = :userId ORDER BY timestamp DESC")
    fun getTopUpsByUser(userId: Int): Flow<List<TopUp>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopUp(topUp: TopUp): Long

    @Update
    suspend fun updateTopUp(topUp: TopUp)

    // --- CHAT DAO ---
    @Query("SELECT * FROM chats ORDER BY timestamp ASC")
    fun getAllChats(): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chats WHERE senderId = :userId OR receiverId = :userId ORDER BY timestamp ASC")
    fun getChatsForUser(userId: Int): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chats WHERE id = :id")
    suspend fun getChatMessageById(id: Int): ChatMessage?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessage): Long

    @Update
    suspend fun updateChatMessage(message: ChatMessage)

    @Delete
    suspend fun deleteChatMessage(message: ChatMessage)

    @Query("UPDATE chats SET isReported = 1, reportReason = :reason WHERE id = :id")
    suspend fun reportChatMessage(id: Int, reason: String)

    // --- REVIEW DAO ---
    @Query("SELECT * FROM reviews ORDER BY timestamp DESC")
    fun getAllReviews(): Flow<List<Review>>

    @Query("SELECT * FROM reviews WHERE kostId = :kostId AND isHidden = 0 ORDER BY timestamp DESC")
    fun getReviewsForKost(kostId: Int): Flow<List<Review>>

    @Query("SELECT * FROM reviews WHERE id = :id")
    suspend fun getReviewById(id: Int): Review?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: Review): Long

    @Update
    suspend fun updateReview(review: Review)

    @Delete
    suspend fun deleteReview(review: Review)

    // --- AUDIT LOG DAO ---
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun getAllAuditLogs(): Flow<List<AuditLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLog): Long

    // --- SYSTEM SETTINGS DAO ---
    @Query("SELECT * FROM system_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): SystemSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: SystemSettings)
}
