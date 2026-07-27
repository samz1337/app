package com.samuel.appkost.data.repository

import com.samuel.appkost.data.dao.AppDao
import com.samuel.appkost.data.entity.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val appDao: AppDao) {

    // --- SEEDING LOGIC ---
    suspend fun seedDatabaseIfNeeded() = withContext(Dispatchers.IO) {
        val samuelAdmin = appDao.getUserByEmail("samuelganteng0000@gmail.com")
        if (samuelAdmin == null) {
            appDao.insertUser(User(name = "Samuel Ganteng", email = "samuelganteng0000@gmail.com", passwordHash = "123", role = "ADMIN", isSuspended = false, isVerifiedOwner = false, walletBalance = 15450000.0))
        }

        val aiBot = appDao.getUserByEmail("ai.assistant@appkost.com")
        if (aiBot == null) {
            appDao.insertUser(User(id = 999, name = "Asisten AI AppKost", email = "ai.assistant@appkost.com", passwordHash = "aibot123", role = "AI_BOT", isSuspended = false, isVerifiedOwner = true, walletBalance = 0.0))
        }

        val users = appDao.getAllUsers().firstOrNull()
        if (users.isNullOrEmpty()) {
            val currentTime = System.currentTimeMillis()

            // 1. Seed Users (Only insert if not already present)
            var adminId = appDao.getUserByEmail("admin@appkost.com")?.id?.toLong()
            if (adminId == null) {
                adminId = appDao.insertUser(User(name = "Super Admin", email = "admin@appkost.com", passwordHash = "admin123", role = "ADMIN", isSuspended = false, isVerifiedOwner = false, walletBalance = 15450000.0))
            }
            val owner1Id = appDao.insertUser(User(name = "Budi Santoso", email = "budi@appkost.com", passwordHash = "budi123", role = "PEMILIK", isSuspended = false, isVerifiedOwner = true, walletBalance = 5200000.0))
            val owner2Id = appDao.insertUser(User(name = "Siti Rahma", email = "siti@appkost.com", passwordHash = "siti123", role = "PEMILIK", isSuspended = false, isVerifiedOwner = false, walletBalance = 0.0))
            val tenant1Id = appDao.insertUser(User(name = "Andi Wijaya", email = "andi@appkost.com", passwordHash = "andi123", role = "PENYEWA", isSuspended = false, isVerifiedOwner = false, walletBalance = 1500000.0))
            val tenant2Id = appDao.insertUser(User(name = "Roni Siregar", email = "roni@appkost.com", passwordHash = "roni123", role = "PENYEWA", isSuspended = true, isVerifiedOwner = false, walletBalance = 25000.0))

            // 2. Seed System Settings
            appDao.insertSettings(SystemSettings(
                appName = "AppKost",
                contactPhone = "+628123456789",
                contactEmail = "support@appkost.com",
                adminBankAccount = "Bank Mandiri 1234567890 (a/n AppKost Admin)",
                adminQrisCode = "QRIS_CODE_DATA",
                commissionRate = 5.0,
                serviceFee = 5000.0,
                transactionFee = 2000.0,
                holdPeriodHours = 24
            ))

            // 3. Seed Kosts
            val kost1Id = appDao.insertKost(Kost(
                ownerId = owner1Id.toInt(),
                ownerName = "Budi Santoso",
                name = "Kost Bahagia Menteng",
                description = "Kost eksklusif di pusat kota Jakarta. Sangat strategis dekat stasiun MRT, halte transjakarta, dan pusat perbelanjaan. Kamar rapi dan bersih siap huni.",
                address = "Jl. Menteng No. 12, Jakarta Pusat",
                pricePerMonth = 1500000.0,
                isApproved = true,
                isRejected = false,
                lat = -6.1856,
                lng = 106.8314,
                imageUrls = "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?q=80&w=400",
                roomCount = 10,
                availableRooms = 4,
                facilities = "AC, WiFi, Kamar Mandi Dalam, Kasur, Lemari, Cuci Setrika",
                facilityPhotos = "AC:::https://images.unsplash.com/photo-1620641788421-7a1c342ea42e?q=80&w=400||WiFi:::https://images.unsplash.com/photo-1544197150-b99a580bb7a8?q=80&w=400||Kamar Mandi Dalam:::https://images.unsplash.com/photo-1584622650111-993a426fbf0a?q=80&w=400||Kasur:::https://images.unsplash.com/photo-1540518614846-7ede433c5163?q=80&w=400"
            ))

            val kost2Id = appDao.insertKost(Kost(
                ownerId = owner1Id.toInt(),
                ownerName = "Budi Santoso",
                name = "Kost Mawar Kuningan",
                description = "Kost tenang dan asri dengan desain minimalis modern di kawasan bisnis Kuningan. Dilengkapi fasilitas penunjang WFH.",
                address = "Jl. Kuningan Barat No. 5, Jakarta Selatan",
                pricePerMonth = 2000000.0,
                isApproved = true,
                isRejected = false,
                lat = -6.2297,
                lng = 106.8294,
                imageUrls = "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?q=80&w=400",
                roomCount = 8,
                availableRooms = 2,
                facilities = "AC, WiFi, TV, Water Heater, Meja Kerja, Dapur Bersama",
                facilityPhotos = "AC:::https://images.unsplash.com/photo-1620641788421-7a1c342ea42e?q=80&w=400||TV:::https://images.unsplash.com/photo-1593784991095-a205069470b6?q=80&w=400||Water Heater:::https://images.unsplash.com/photo-1584622650111-993a426fbf0a?q=80&w=400"
            ))

            val kost3Id = appDao.insertKost(Kost(
                ownerId = owner2Id.toInt(),
                ownerName = "Siti Rahma",
                name = "Kost Melati Depok",
                description = "Kost asri ramah mahasiswa, sangat dekat dengan kampus Universitas Indonesia. Jalan kaki cuma 5 menit ke gerbang utama.",
                address = "Jl. Margonda Raya No. 45, Depok",
                pricePerMonth = 800000.0,
                isApproved = false,
                isRejected = false,
                lat = -6.3725,
                lng = 106.8310,
                imageUrls = "https://images.unsplash.com/photo-1554995207-c18c203602cb?q=80&w=400",
                roomCount = 15,
                availableRooms = 10,
                facilities = "WiFi, Kipas Angin, Kasur, Lemari, Kamar Mandi Luar"
            ))

            val kost4Id = appDao.insertKost(Kost(
                ownerId = owner2Id.toInt(),
                ownerName = "Siti Rahma",
                name = "Kost Lavender Senayan",
                description = "Kost mewah dan eksklusif dengan area parkir mobil pribadi luas di bilangan Senayan.",
                address = "Jl. Asia Afrika No. 10, Jakarta Selatan",
                pricePerMonth = 3500000.0,
                isApproved = false,
                isRejected = true,
                lat = -6.2239,
                lng = 106.7974,
                imageUrls = "https://images.unsplash.com/photo-1564013799919-ab600027ffc6?q=80&w=400",
                roomCount = 5,
                availableRooms = 5,
                facilities = "AC, WiFi, Parkir Mobil, Bathtub, Kulkas Mini, Gym"
            ))

            // Premium Sumatra Kost Seeds
            appDao.insertKost(Kost(
                ownerId = owner1Id.toInt(),
                ownerName = "Budi Santoso",
                name = "Kost Elit Toba View",
                description = "Kost eksklusif dengan pemandangan langsung ke Danau Toba yang indah. Udara sangat sejuk, fasilitas lengkap premium standar hotel, tempat tidur king size, balkon pribadi, dan akses langsung ke restoran tepi danau.",
                address = "Jl. Sisingamangaraja No. 8, Parapat, Danau Toba",
                pricePerMonth = 1800000.0,
                isApproved = true,
                isRejected = false,
                lat = 2.6845,
                lng = 98.9213,
                imageUrls = "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?q=80&w=400",
                roomCount = 6,
                availableRooms = 3,
                facilities = "AC, WiFi, Balkon Danau, Kamar Mandi Dalam, Kasur King, Water Heater, TV"
            ))

            appDao.insertKost(Kost(
                ownerId = owner1Id.toInt(),
                ownerName = "Budi Santoso",
                name = "Kost Premium Medan Marelan",
                description = "Kost modern di area strategis Medan Marelan. Dekat pusat perbelanjaan, kuliner, dan jalan tol Medan-Binjai. Kamar fully furnished dengan desain industrial aesthetic.",
                address = "Jl. Marelan Raya No. 45, Medan, Sumatera Utara",
                pricePerMonth = 1200000.0,
                isApproved = true,
                isRejected = false,
                lat = 3.5952,
                lng = 98.6722,
                imageUrls = "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?q=80&w=400",
                roomCount = 12,
                availableRooms = 5,
                facilities = "AC, WiFi, Meja Kerja, Kasur Queen, Cuci Setrika, Parkir Motor, Dapur"
            ))

            appDao.insertKost(Kost(
                ownerId = owner2Id.toInt(),
                ownerName = "Siti Rahma",
                name = "Kost Executive Palembang Icon",
                description = "Kost super mewah di pusat kota Palembang, hanya selangkah dari Palembang Icon Mall dan Stasiun LRT. Keamanan 24 jam dengan CCTV, lobby mewah, dan layanan kebersihan harian.",
                address = "Jl. Angkatan 45 No. 3, Palembang, Sumatera Selatan",
                pricePerMonth = 2200000.0,
                isApproved = true,
                isRejected = false,
                lat = -2.9761,
                lng = 104.7754,
                imageUrls = "https://images.unsplash.com/photo-1564013799919-ab600027ffc6?q=80&w=400",
                roomCount = 8,
                availableRooms = 2,
                facilities = "AC, WiFi, Smart TV, Gym Akses, Kulkas Mini, Parkir Mobil, Kamar Mandi Dalam, Microwave"
            ))

            appDao.insertKost(Kost(
                ownerId = owner2Id.toInt(),
                ownerName = "Siti Rahma",
                name = "Kost Syariah Padang Indah",
                description = "Kost syariah khusus putri/pasutri resmi di Padang. Lingkungan sangat aman, tenang, islami, dekat dengan Masjid Raya Sumatera Barat dan kantor pemerintahan daerah.",
                address = "Jl. Khatib Sulaiman No. 12, Padang, Sumatera Barat",
                pricePerMonth = 950000.0,
                isApproved = true,
                isRejected = false,
                lat = -0.9471,
                lng = 100.4173,
                imageUrls = "https://images.unsplash.com/photo-1554995207-c18c203602cb?q=80&w=400",
                roomCount = 10,
                availableRooms = 6,
                facilities = "WiFi, Kipas Angin, Kasur, Lemari, Dapur Bersama, Keamanan Portal"
            ))

            // 4. Seed Bookings
            val booking1Id = appDao.insertBooking(Booking(
                kostId = kost1Id.toInt(),
                kostName = "Kost Bahagia Menteng",
                tenantId = tenant1Id.toInt(),
                tenantName = "Andi Wijaya",
                ownerId = owner1Id.toInt(),
                startDate = currentTime - 5 * 24 * 3600 * 1000L,
                endDate = currentTime + 25 * 24 * 3600 * 1000L,
                status = "CONFIRMED",
                totalAmount = 1500000.0,
                paymentStatus = "PAID"
            ))

            val booking2Id = appDao.insertBooking(Booking(
                kostId = kost2Id.toInt(),
                kostName = "Kost Mawar Kuningan",
                tenantId = tenant1Id.toInt(),
                tenantName = "Andi Wijaya",
                ownerId = owner1Id.toInt(),
                startDate = currentTime,
                endDate = currentTime + 30 * 24 * 3600 * 1000L,
                status = "PENDING",
                totalAmount = 2000000.0,
                paymentStatus = "PENDING"
            ))

            // 5. Seed Transactions
            appDao.insertTransaction(Transaction(
                bookingId = booking1Id.toInt(),
                userId = tenant1Id.toInt(),
                userName = "Andi Wijaya",
                amount = 1500000.0,
                type = "BOOKING_PAYMENT",
                status = "SUCCESS",
                timestamp = currentTime - 5 * 24 * 3600 * 1000L,
                payoutStatus = "RELEASED",
                payoutTime = currentTime - 4 * 24 * 3600 * 1000L,
                commissionAmount = 75000.0,
                serviceFee = 5000.0,
                transactionFee = 2000.0,
                notes = "Pembayaran sukses Kost Bahagia Menteng"
            ))

            appDao.insertTransaction(Transaction(
                bookingId = booking2Id.toInt(),
                userId = tenant1Id.toInt(),
                amount = 2000000.0,
                userName = "Andi Wijaya",
                type = "BOOKING_PAYMENT",
                status = "PENDING",
                timestamp = currentTime - 12 * 3600 * 1000L, // 12 hours ago
                payoutStatus = "PENDING",
                payoutTime = currentTime + 12 * 3600 * 1000L, // releases in 12 hours
                commissionAmount = 100000.0,
                serviceFee = 5000.0,
                transactionFee = 2000.0,
                notes = "Pembayaran tertahan Kost Mawar Kuningan"
            ))

            // 6. Seed Topups
            appDao.insertTopUp(TopUp(
                userId = tenant1Id.toInt(),
                userName = "Andi Wijaya",
                amount = 3000000.0,
                paymentMethod = "GoPay",
                referenceNumber = "TOP-GPY-88712",
                status = "SUCCESS",
                timestamp = currentTime - 10 * 24 * 3600 * 1000L
            ))

            appDao.insertTopUp(TopUp(
                userId = tenant1Id.toInt(),
                userName = "Andi Wijaya",
                amount = 500000.0,
                paymentMethod = "Transfer Bank Mandiri",
                referenceNumber = "TOP-MND-44512",
                status = "PENDING",
                timestamp = currentTime - 2 * 3600 * 1000L
            ))

            // 7. Seed Chats
            appDao.insertChatMessage(ChatMessage(
                senderId = tenant1Id.toInt(),
                senderName = "Andi Wijaya",
                receiverId = owner1Id.toInt(),
                receiverName = "Budi Santoso",
                message = "Halo Pak Budi, untuk Kost Bahagia Menteng apakah parkir motor aman?",
                timestamp = currentTime - 2 * 3600 * 1000L
            ))

            appDao.insertChatMessage(ChatMessage(
                senderId = owner1Id.toInt(),
                senderName = "Budi Santoso",
                receiverId = tenant1Id.toInt(),
                receiverName = "Andi Wijaya",
                message = "Halo Mas Andi, aman sekali. Ada pagar besi terkunci rapat dan CCTV 24 jam.",
                timestamp = currentTime - 3600 * 1000L
            ))

            appDao.insertChatMessage(ChatMessage(
                senderId = tenant2Id.toInt(),
                senderName = "Roni Siregar",
                receiverId = owner1Id.toInt(),
                receiverName = "Budi Santoso",
                message = "PROMO PINJAMAN ONLINE BUNGA 0% LANGSUNG CAIR!! KLIK LINK INI!",
                timestamp = currentTime - 15 * 60 * 1000L,
                isReported = true,
                reportReason = "Promosi Spam / Penipuan"
            ))

            // 8. Seed Reviews
            appDao.insertReview(Review(
                kostId = kost1Id.toInt(),
                kostName = "Kost Bahagia Menteng",
                tenantId = tenant1Id.toInt(),
                tenantName = "Andi Wijaya",
                rating = 5,
                comment = "Kamar kos sangat bersih, bapak kos sangat ramah dan merespon cepat kendala, WiFi super ngebut!",
                timestamp = currentTime - 3 * 24 * 3600 * 1000L
            ))

            appDao.insertReview(Review(
                kostId = kost2Id.toInt(),
                kostName = "Kost Mawar Kuningan",
                tenantId = tenant2Id.toInt(),
                tenantName = "Roni Siregar",
                rating = 1,
                comment = "Kamar mandi agak kotor dan WiFi kadang putus sendiri! Jelek bgt!",
                timestamp = currentTime - 12 * 3600 * 1000L,
                isReported = true
            ))

            // 9. Seed Audit Logs
            appDao.insertAuditLog(AuditLog(adminId = adminId.toInt(), adminName = "Super Admin", action = "LOGIN", target = "Sistem Admin Dashboard", timestamp = currentTime - 4 * 3600 * 1000L))
            appDao.insertAuditLog(AuditLog(adminId = adminId.toInt(), adminName = "Super Admin", action = "APPROVE_KOST", target = "Kost Bahagia Menteng (ID 1)", timestamp = currentTime - 3 * 3600 * 1000L))
            appDao.insertAuditLog(AuditLog(adminId = adminId.toInt(), adminName = "Super Admin", action = "SUSPEND_USER", target = "Roni Siregar (ID 5)", timestamp = currentTime - 15 * 60 * 1000L))
        }

        // Always check if the user-requested admin account exists, to ensure it's created even if seeded before
        val targetAdmin = appDao.getUserByEmail("samuelganteng0000@gmail.com")
        if (targetAdmin == null) {
            appDao.insertUser(User(
                name = "Samuel Ganteng",
                email = "samuelganteng0000@gmail.com",
                passwordHash = "123",
                role = "ADMIN",
                isSuspended = false,
                isVerifiedOwner = false,
                walletBalance = 15000000.0
            ))
        }
    }

    // --- USER ACTIONS ---
    val allUsers: Flow<List<User>> = appDao.getAllUsers()
    suspend fun getUserById(id: Int): User? = appDao.getUserById(id)
    suspend fun getUserByEmail(email: String): User? = appDao.getUserByEmail(email)
    suspend fun getUserByUid(uid: String): User? = appDao.getUserByUid(uid)
    suspend fun insertUser(user: User): Long {
        val id = appDao.insertUser(user)
        val savedUser = user.copy(id = id.toInt())
        FirebaseManager.syncUserToFirebase(savedUser)
        return id
    }
    suspend fun updateUser(user: User) {
        appDao.updateUser(user)
        FirebaseManager.syncUserToFirebase(user)
    }
    suspend fun deleteUser(user: User) {
        appDao.deleteUser(user)
        FirebaseManager.deleteUserFromFirebase(user)
    }

    // --- KOST ACTIONS ---
    val allKosts: Flow<List<Kost>> = appDao.getAllKosts()
    suspend fun getKostById(id: Int): Kost? = appDao.getKostById(id)
    fun getKostsByOwner(ownerId: Int): Flow<List<Kost>> = appDao.getKostsByOwner(ownerId)
    suspend fun insertKost(kost: Kost): Long {
        val id = appDao.insertKost(kost)
        val savedKost = kost.copy(id = id.toInt())
        FirebaseManager.syncKostToFirebase(savedKost)
        return id
    }
    suspend fun updateKost(kost: Kost) {
        appDao.updateKost(kost)
        FirebaseManager.syncKostToFirebase(kost)
    }
    suspend fun deleteKost(kost: Kost) {
        appDao.deleteKost(kost)
        FirebaseManager.deleteKostFromFirebase(kost)
    }

    // --- BOOKING ACTIONS ---
    val allBookings: Flow<List<Booking>> = appDao.getAllBookings()
    fun getBookingsByTenant(tenantId: Int): Flow<List<Booking>> = appDao.getBookingsByTenant(tenantId)
    fun getBookingsByOwner(ownerId: Int): Flow<List<Booking>> = appDao.getBookingsByOwner(ownerId)
    suspend fun getBookingById(id: Int): Booking? = appDao.getBookingById(id)
    suspend fun insertBooking(booking: Booking): Long {
        val id = appDao.insertBooking(booking)
        val savedBooking = booking.copy(id = id.toInt())
        FirebaseManager.syncBookingToFirebase(savedBooking)
        return id
    }
    suspend fun updateBooking(booking: Booking) {
        appDao.updateBooking(booking)
        FirebaseManager.syncBookingToFirebase(booking)
    }

    // --- TRANSACTION ACTIONS ---
    val allTransactions: Flow<List<Transaction>> = appDao.getAllTransactions()
    fun getTransactionsByUser(userId: Int): Flow<List<Transaction>> = appDao.getTransactionsByUser(userId)
    suspend fun getTransactionById(id: Int): Transaction? = appDao.getTransactionById(id)
    suspend fun insertTransaction(transaction: Transaction): Long {
        val id = appDao.insertTransaction(transaction)
        val savedTx = transaction.copy(id = id.toInt())
        FirebaseManager.syncTransactionToFirebase(savedTx)
        return id
    }
    suspend fun updateTransaction(transaction: Transaction) {
        appDao.updateTransaction(transaction)
        FirebaseManager.syncTransactionToFirebase(transaction)
    }

    // --- TOPUP ACTIONS ---
    val allTopUps: Flow<List<TopUp>> = appDao.getAllTopUps()
    fun getTopUpsByUser(userId: Int): Flow<List<TopUp>> = appDao.getTopUpsByUser(userId)
    suspend fun insertTopUp(topUp: TopUp): Long = appDao.insertTopUp(topUp)
    suspend fun updateTopUp(topUp: TopUp) = appDao.updateTopUp(topUp)

    // --- CHAT ACTIONS ---
    val allChats: Flow<List<ChatMessage>> = appDao.getAllChats()
    fun getChatsForUser(userId: Int): Flow<List<ChatMessage>> = appDao.getChatsForUser(userId)
    suspend fun insertChatMessage(message: ChatMessage): Long {
        val id = appDao.insertChatMessage(message)
        val savedMsg = message.copy(id = id.toInt())
        FirebaseManager.syncChatToFirebase(savedMsg)
        return id
    }
    suspend fun reportChatMessage(id: Int, reason: String) = appDao.reportChatMessage(id, reason)

    // --- REVIEW ACTIONS ---
    val allReviews: Flow<List<Review>> = appDao.getAllReviews()
    fun getReviewsForKost(kostId: Int): Flow<List<Review>> = appDao.getReviewsForKost(kostId)
    suspend fun insertReview(review: Review): Long {
        val id = appDao.insertReview(review)
        val savedReview = review.copy(id = id.toInt())
        FirebaseManager.syncReviewToFirebase(savedReview)
        return id
    }
    suspend fun updateReview(review: Review) {
        appDao.updateReview(review)
        FirebaseManager.syncReviewToFirebase(review)
    }
    suspend fun deleteReview(review: Review) {
        appDao.deleteReview(review)
        FirebaseManager.deleteReviewFromFirebase(review)
    }

    // --- AUDIT LOG ACTIONS ---
    val allAuditLogs: Flow<List<AuditLog>> = appDao.getAllAuditLogs()
    suspend fun insertAuditLog(log: AuditLog): Long = appDao.insertAuditLog(log)

    // --- SYSTEM SETTINGS ACTIONS ---
    suspend fun getSettings(): SystemSettings {
        return appDao.getSettings() ?: SystemSettings().also { appDao.insertSettings(it) }
    }
    suspend fun updateSettings(settings: SystemSettings) = appDao.insertSettings(settings)
}
