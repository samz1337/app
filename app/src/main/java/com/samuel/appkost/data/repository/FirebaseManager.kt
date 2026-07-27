package com.samuel.appkost.data.repository

import android.content.Context
import android.util.Log
import com.samuel.appkost.data.dao.AppDao
import com.samuel.appkost.data.entity.*
import com.samuel.appkost.data.entity.Transaction as AppTransaction
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.database.*
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicBoolean

object FirebaseManager {
    private const val TAG = "FirebaseManager"
    private val isInitialized = AtomicBoolean(false)
    private var database: FirebaseDatabase? = null
    private var appDao: AppDao? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Prevent infinite sync loops by keeping track of recently written IDs
    private val locallyWrittenChats = mutableSetOf<String>()
    private val locallyWrittenKosts = mutableSetOf<String>()
    private val locallyWrittenBookings = mutableSetOf<String>()
    private val locallyWrittenUsers = mutableSetOf<String>()
    private val locallyWrittenTransactions = mutableSetOf<String>()
    private val locallyWrittenReviews = mutableSetOf<String>()

    fun init(context: Context, dao: AppDao) {
        if (isInitialized.getAndSet(true)) return
        appDao = dao

        try {
            Log.d(TAG, "Initializing Firebase App...")
            if (FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setApiKey("AIzaSyAO2olblTfI2x8_GZ4i6f0F_I4ReG4vJhg")
                    .setApplicationId("1:520493612985:web:f6946a70281863cec9c068")
                    .setDatabaseUrl("https://aplikasibokingkamarasrama-default-rtdb.asia-southeast1.firebasedatabase.app")
                    .setProjectId("aplikasibokingkamarasrama")
                    .setStorageBucket("aplikasibokingkamarasrama.firebasestorage.app")
                    .build()
                FirebaseApp.initializeApp(context.applicationContext, options)
            }
            database = FirebaseDatabase.getInstance("https://aplikasibokingkamarasrama-default-rtdb.asia-southeast1.firebasedatabase.app")
            Log.d(TAG, "Firebase initialized successfully with Realtime Database!")

            // Start bidirectional synchronization listeners
            startSyncListeners()
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Firebase: ${e.message}", e)
        }
    }

    private fun startSyncListeners() {
        val db = database ?: return
        Log.d(TAG, "Starting Firebase real-time sync listeners...")

        // 1. Sync Chats
        db.getReference("chats").addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncChatFromFirebase(snapshot) }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncChatFromFirebase(snapshot) }
            }
            override fun onChildRemoved(snapshot: DataSnapshot) {
                scope.launch {
                    val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return@launch
                    appDao?.let { dao ->
                        withContext(Dispatchers.IO) {
                            val existing = dao.getChatMessageById(id)
                            if (existing != null) dao.deleteChatMessage(existing)
                        }
                    }
                }
            }
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Chats sync cancelled: ${error.message}")
            }
        })

        // 2. Sync Kosts
        db.getReference("kosts").addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncKostFromFirebase(snapshot) }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncKostFromFirebase(snapshot) }
            }
            override fun onChildRemoved(snapshot: DataSnapshot) {
                scope.launch {
                    val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return@launch
                    appDao?.let { dao ->
                        withContext(Dispatchers.IO) {
                            val existing = dao.getKostById(id)
                            if (existing != null) dao.deleteKost(existing)
                        }
                    }
                }
            }
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Kosts sync cancelled: ${error.message}")
            }
        })

        // 3. Sync Bookings
        db.getReference("bookings").addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncBookingFromFirebase(snapshot) }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncBookingFromFirebase(snapshot) }
            }
            override fun onChildRemoved(snapshot: DataSnapshot) {
                scope.launch {
                    val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return@launch
                    appDao?.let { dao ->
                        withContext(Dispatchers.IO) {
                            val existing = dao.getBookingById(id)
                            if (existing != null) dao.deleteBooking(existing)
                        }
                    }
                }
            }
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Bookings sync cancelled: ${error.message}")
            }
        })

        // 4. Sync Users
        db.getReference("users").addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncUserFromFirebase(snapshot) }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncUserFromFirebase(snapshot) }
            }
            override fun onChildRemoved(snapshot: DataSnapshot) {
                scope.launch {
                    val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return@launch
                    appDao?.let { dao ->
                        withContext(Dispatchers.IO) {
                            val existing = dao.getUserById(id)
                            if (existing != null) dao.deleteUser(existing)
                        }
                    }
                }
            }
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Users sync cancelled: ${error.message}")
            }
        })

        // 5. Sync Transactions
        db.getReference("transactions").addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncTransactionFromFirebase(snapshot) }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncTransactionFromFirebase(snapshot) }
            }
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Transactions sync cancelled: ${error.message}")
            }
        })

        // 6. Sync Reviews
        db.getReference("reviews").addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncReviewFromFirebase(snapshot) }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                scope.launch { syncReviewFromFirebase(snapshot) }
            }
            override fun onChildRemoved(snapshot: DataSnapshot) {
                scope.launch {
                    val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return@launch
                    appDao?.let { dao ->
                        withContext(Dispatchers.IO) {
                            val existing = dao.getReviewById(id)
                            if (existing != null) dao.deleteReview(existing)
                        }
                    }
                }
            }
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Reviews sync cancelled: ${error.message}")
            }
        })
    }

    // --- OUTGOING DATA SYNC (LOCAL -> FIREBASE) ---

    fun syncChatToFirebase(chat: ChatMessage) {
        val db = database ?: return
        val key = chat.id.toString()

        val map = mapOf(
            "id" to chat.id,
            "senderId" to chat.senderId,
            "senderName" to chat.senderName,
            "receiverId" to chat.receiverId,
            "receiverName" to chat.receiverName,
            "message" to chat.message,
            "timestamp" to chat.timestamp,
            "isReported" to chat.isReported,
            "reportReason" to chat.reportReason
        )
        db.getReference("chats").child(key).setValue(map)
    }

    fun syncKostToFirebase(kost: Kost) {
        val db = database ?: return
        val key = kost.id.toString()

        val map = mapOf(
            "id" to kost.id,
            "ownerId" to kost.ownerId,
            "ownerName" to kost.ownerName,
            "name" to kost.name,
            "description" to kost.description,
            "address" to kost.address,
            "pricePerMonth" to kost.pricePerMonth,
            "isApproved" to kost.isApproved,
            "isRejected" to kost.isRejected,
            "lat" to kost.lat,
            "lng" to kost.lng,
            "imageUrls" to kost.imageUrls,
            "roomCount" to kost.roomCount,
            "availableRooms" to kost.availableRooms,
            "facilities" to kost.facilities,
            "facilityPhotos" to kost.facilityPhotos
        )
        db.getReference("kosts").child(key).setValue(map)
    }

    fun syncBookingToFirebase(booking: Booking) {
        val db = database ?: return
        val key = booking.id.toString()

        val map = mapOf(
            "id" to booking.id,
            "kostId" to booking.kostId,
            "kostName" to booking.kostName,
            "tenantId" to booking.tenantId,
            "tenantName" to booking.tenantName,
            "ownerId" to booking.ownerId,
            "startDate" to booking.startDate,
            "endDate" to booking.endDate,
            "status" to booking.status,
            "totalAmount" to booking.totalAmount,
            "paymentStatus" to booking.paymentStatus
        )
        db.getReference("bookings").child(key).setValue(map)
    }

    fun syncUserToFirebase(user: User) {
        val db = database ?: return
        val key = user.id.toString()
        val pic = user.profilePicBase64.takeIf { !it.isNullOrBlank() } ?: user.photoUrl.takeIf { !it.isNullOrBlank() } ?: ""

        val map = mapOf(
            "id" to user.id,
            "uid" to user.uid,
            "name" to user.name,
            "email" to user.email,
            "photoUrl" to pic,
            "passwordHash" to user.passwordHash,
            "role" to user.role,
            "isSuspended" to user.isSuspended,
            "isVerifiedOwner" to user.isVerifiedOwner,
            "walletBalance" to user.walletBalance,
            "profilePicBase64" to pic,
            "phone" to user.phone,
            "bio" to user.bio,
            "createdAt" to user.createdAt,
            "lastLogin" to user.lastLogin
        )
        db.getReference("users").child(key).setValue(map)
        if (user.uid.isNotEmpty()) {
            db.getReference("users_by_uid").child(user.uid).setValue(map)
        }
    }

    fun deleteUserFromFirebase(user: User) {
        val db = database ?: return
        val key = user.id.toString()
        db.getReference("users").child(key).removeValue()
        if (user.uid.isNotEmpty()) {
            db.getReference("users_by_uid").child(user.uid).removeValue()
        }
    }

    fun deleteKostFromFirebase(kost: Kost) {
        val db = database ?: return
        val key = kost.id.toString()
        db.getReference("kosts").child(key).removeValue()
    }

    fun deleteBookingFromFirebase(booking: Booking) {
        val db = database ?: return
        val key = booking.id.toString()
        db.getReference("bookings").child(key).removeValue()
    }

    fun deleteReviewFromFirebase(review: Review) {
        val db = database ?: return
        val key = review.id.toString()
        db.getReference("reviews").child(key).removeValue()
    }

    fun deleteChatMessageFromFirebase(chat: ChatMessage) {
        val db = database ?: return
        val key = chat.id.toString()
        db.getReference("chats").child(key).removeValue()
    }

    fun syncTransactionToFirebase(tx: AppTransaction) {
        val db = database ?: return
        val key = tx.id.toString()

        val map = mapOf(
            "id" to tx.id,
            "bookingId" to tx.bookingId,
            "userId" to tx.userId,
            "userName" to tx.userName,
            "amount" to tx.amount,
            "type" to tx.type,
            "status" to tx.status,
            "timestamp" to tx.timestamp,
            "payoutStatus" to tx.payoutStatus,
            "payoutTime" to tx.payoutTime,
            "commissionAmount" to tx.commissionAmount,
            "serviceFee" to tx.serviceFee,
            "transactionFee" to tx.transactionFee,
            "notes" to tx.notes
        )
        db.getReference("transactions").child(key).setValue(map)
    }

    fun syncReviewToFirebase(review: Review) {
        val db = database ?: return
        val key = review.id.toString()

        val map = mapOf(
            "id" to review.id,
            "kostId" to review.kostId,
            "kostName" to review.kostName,
            "tenantId" to review.tenantId,
            "tenantName" to review.tenantName,
            "rating" to review.rating,
            "comment" to review.comment,
            "timestamp" to review.timestamp,
            "isHidden" to review.isHidden,
            "isReported" to review.isReported
        )
        db.getReference("reviews").child(key).setValue(map)
    }

    // --- INCOMING DATA SYNC (FIREBASE -> LOCAL ROOM) ---

    private suspend fun syncChatFromFirebase(snapshot: DataSnapshot) {
        val dao = appDao ?: return
        try {
            val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return
            val key = id.toString()
            if (locallyWrittenChats.contains(key)) return

            val chat = ChatMessage(
                id = id,
                senderId = snapshot.child("senderId").getValue(Long::class.java)?.toInt() ?: 0,
                senderName = snapshot.child("senderName").getValue(String::class.java) ?: "",
                receiverId = snapshot.child("receiverId").getValue(Long::class.java)?.toInt() ?: 0,
                receiverName = snapshot.child("receiverName").getValue(String::class.java) ?: "",
                message = snapshot.child("message").getValue(String::class.java) ?: "",
                timestamp = snapshot.child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis(),
                isReported = snapshot.child("isReported").getValue(Boolean::class.java) ?: false,
                reportReason = snapshot.child("reportReason").getValue(String::class.java) ?: ""
            )

            withContext(Dispatchers.IO) {
                val existing = dao.getChatMessageById(id)
                if (existing == null) {
                    dao.insertChatMessage(chat)
                } else if (existing != chat) {
                    dao.updateChatMessage(chat)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing chat from Firebase: ${e.message}")
        }
    }

    private suspend fun syncKostFromFirebase(snapshot: DataSnapshot) {
        val dao = appDao ?: return
        try {
            val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return
            val key = id.toString()
            if (locallyWrittenKosts.contains(key)) return

            val kost = Kost(
                id = id,
                ownerId = snapshot.child("ownerId").getValue(Long::class.java)?.toInt() ?: 0,
                ownerName = snapshot.child("ownerName").getValue(String::class.java) ?: "",
                name = snapshot.child("name").getValue(String::class.java) ?: "",
                description = snapshot.child("description").getValue(String::class.java) ?: "",
                address = snapshot.child("address").getValue(String::class.java) ?: "",
                pricePerMonth = snapshot.child("pricePerMonth").getValue(Double::class.java) ?: 0.0,
                isApproved = snapshot.child("isApproved").getValue(Boolean::class.java) ?: false,
                isRejected = snapshot.child("isRejected").getValue(Boolean::class.java) ?: false,
                lat = snapshot.child("lat").getValue(Double::class.java) ?: 0.0,
                lng = snapshot.child("lng").getValue(Double::class.java) ?: 0.0,
                imageUrls = snapshot.child("imageUrls").getValue(String::class.java) ?: "",
                roomCount = snapshot.child("roomCount").getValue(Long::class.java)?.toInt() ?: 1,
                availableRooms = snapshot.child("availableRooms").getValue(Long::class.java)?.toInt() ?: 1,
                facilities = snapshot.child("facilities").getValue(String::class.java) ?: "",
                facilityPhotos = snapshot.child("facilityPhotos").getValue(String::class.java) ?: ""
            )

            withContext(Dispatchers.IO) {
                val existing = dao.getKostById(id)
                if (existing == null) {
                    dao.insertKost(kost)
                } else if (existing != kost) {
                    dao.updateKost(kost)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing kost from Firebase: ${e.message}")
        }
    }

    private suspend fun syncBookingFromFirebase(snapshot: DataSnapshot) {
        val dao = appDao ?: return
        try {
            val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return
            val key = id.toString()
            if (locallyWrittenBookings.contains(key)) return

            val booking = Booking(
                id = id,
                kostId = snapshot.child("kostId").getValue(Long::class.java)?.toInt() ?: 0,
                kostName = snapshot.child("kostName").getValue(String::class.java) ?: "",
                tenantId = snapshot.child("tenantId").getValue(Long::class.java)?.toInt() ?: 0,
                tenantName = snapshot.child("tenantName").getValue(String::class.java) ?: "",
                ownerId = snapshot.child("ownerId").getValue(Long::class.java)?.toInt() ?: 0,
                startDate = snapshot.child("startDate").getValue(Long::class.java) ?: 0L,
                endDate = snapshot.child("endDate").getValue(Long::class.java) ?: 0L,
                status = snapshot.child("status").getValue(String::class.java) ?: "PENDING",
                totalAmount = snapshot.child("totalAmount").getValue(Double::class.java) ?: 0.0,
                paymentStatus = snapshot.child("paymentStatus").getValue(String::class.java) ?: "PENDING"
            )

            withContext(Dispatchers.IO) {
                val existing = dao.getBookingById(id)
                if (existing == null) {
                    dao.insertBooking(booking)
                } else if (existing != booking) {
                    dao.updateBooking(booking)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing booking from Firebase: ${e.message}")
        }
    }

    private suspend fun syncUserFromFirebase(snapshot: DataSnapshot) {
        val dao = appDao ?: return
        try {
            val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return
            val key = id.toString()
            if (locallyWrittenUsers.contains(key)) return

            val fbPhotoUrl = snapshot.child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotEmpty() }
            val fbPicBase64 = snapshot.child("profilePicBase64").getValue(String::class.java)?.takeIf { it.isNotEmpty() }

            withContext(Dispatchers.IO) {
                val existing = dao.getUserById(id)
                val finalPhotoUrl = fbPhotoUrl ?: fbPicBase64 ?: existing?.photoUrl ?: existing?.profilePicBase64
                val finalPicBase64 = fbPicBase64 ?: fbPhotoUrl ?: existing?.profilePicBase64 ?: existing?.photoUrl

                val user = User(
                    id = id,
                    uid = snapshot.child("uid").getValue(String::class.java) ?: existing?.uid ?: "",
                    name = snapshot.child("name").getValue(String::class.java) ?: existing?.name ?: "",
                    email = snapshot.child("email").getValue(String::class.java) ?: existing?.email ?: "",
                    photoUrl = finalPhotoUrl,
                    passwordHash = snapshot.child("passwordHash").getValue(String::class.java) ?: existing?.passwordHash ?: "",
                    role = snapshot.child("role").getValue(String::class.java) ?: existing?.role ?: "PENYEWA",
                    isSuspended = snapshot.child("isSuspended").getValue(Boolean::class.java) ?: existing?.isSuspended ?: false,
                    isVerifiedOwner = snapshot.child("isVerifiedOwner").getValue(Boolean::class.java) ?: existing?.isVerifiedOwner ?: false,
                    walletBalance = snapshot.child("walletBalance").getValue(Double::class.java) ?: existing?.walletBalance ?: 0.0,
                    profilePicBase64 = finalPicBase64,
                    phone = snapshot.child("phone").getValue(String::class.java) ?: existing?.phone ?: "",
                    bio = snapshot.child("bio").getValue(String::class.java) ?: existing?.bio ?: "",
                    createdAt = snapshot.child("createdAt").getValue(Long::class.java) ?: existing?.createdAt ?: System.currentTimeMillis(),
                    lastLogin = snapshot.child("lastLogin").getValue(Long::class.java) ?: existing?.lastLogin ?: System.currentTimeMillis()
                )

                if (existing == null) {
                    dao.insertUser(user)
                } else if (existing != user) {
                    dao.updateUser(user)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing user from Firebase: ${e.message}")
        }
    }

    private suspend fun syncTransactionFromFirebase(snapshot: DataSnapshot) {
        val dao = appDao ?: return
        try {
            val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return
            val key = id.toString()
            if (locallyWrittenTransactions.contains(key)) return

            val tx = AppTransaction(
                id = id,
                bookingId = snapshot.child("bookingId").getValue(Long::class.java)?.toInt(),
                userId = snapshot.child("userId").getValue(Long::class.java)?.toInt() ?: 0,
                userName = snapshot.child("userName").getValue(String::class.java) ?: "",
                amount = snapshot.child("amount").getValue(Double::class.java) ?: 0.0,
                type = snapshot.child("type").getValue(String::class.java) ?: "",
                status = snapshot.child("status").getValue(String::class.java) ?: "PENDING",
                timestamp = snapshot.child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis(),
                payoutStatus = snapshot.child("payoutStatus").getValue(String::class.java) ?: "PENDING",
                payoutTime = snapshot.child("payoutTime").getValue(Long::class.java) ?: 0L,
                commissionAmount = snapshot.child("commissionAmount").getValue(Double::class.java) ?: 0.0,
                serviceFee = snapshot.child("serviceFee").getValue(Double::class.java) ?: 0.0,
                transactionFee = snapshot.child("transactionFee").getValue(Double::class.java) ?: 0.0,
                notes = snapshot.child("notes").getValue(String::class.java) ?: ""
            )

            withContext(Dispatchers.IO) {
                val existing = dao.getTransactionById(id)
                if (existing == null) {
                    dao.insertTransaction(tx)
                } else if (existing != tx) {
                    dao.updateTransaction(tx)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing transaction from Firebase: ${e.message}")
        }
    }

    private suspend fun syncReviewFromFirebase(snapshot: DataSnapshot) {
        val dao = appDao ?: return
        try {
            val id = snapshot.child("id").getValue(Long::class.java)?.toInt() ?: return
            val key = id.toString()
            if (locallyWrittenReviews.contains(key)) return

            val review = Review(
                id = id,
                kostId = snapshot.child("kostId").getValue(Long::class.java)?.toInt() ?: 0,
                kostName = snapshot.child("kostName").getValue(String::class.java) ?: "",
                tenantId = snapshot.child("tenantId").getValue(Long::class.java)?.toInt() ?: 0,
                tenantName = snapshot.child("tenantName").getValue(String::class.java) ?: "",
                rating = snapshot.child("rating").getValue(Long::class.java)?.toInt() ?: 5,
                comment = snapshot.child("comment").getValue(String::class.java) ?: "",
                timestamp = snapshot.child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis(),
                isHidden = snapshot.child("isHidden").getValue(Boolean::class.java) ?: false,
                isReported = snapshot.child("isReported").getValue(Boolean::class.java) ?: false
            )

            withContext(Dispatchers.IO) {
                val existing = dao.getReviewById(id)
                if (existing == null) {
                    dao.insertReview(review)
                } else if (existing != review) {
                    dao.updateReview(review)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing review from Firebase: ${e.message}")
        }
    }
}
