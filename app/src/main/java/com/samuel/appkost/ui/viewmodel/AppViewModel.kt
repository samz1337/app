package com.samuel.appkost.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.samuel.appkost.data.database.AppDatabase
import com.samuel.appkost.data.entity.*
import com.samuel.appkost.data.repository.AppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class AppViewModel(application: Application) : AndroidViewModel(application) {
    // --- PERMISSION MANAGER & PERSISTENCE ---
    private val prefs = application.getSharedPreferences("KostAppPermissions", android.content.Context.MODE_PRIVATE)

    private val _isFirstLaunch = MutableStateFlow(prefs.getBoolean("is_first_launch", true))
    val isFirstLaunch: StateFlow<Boolean> = _isFirstLaunch.asStateFlow()

    private val _isGpsActive = MutableStateFlow(prefs.getBoolean("is_gps_active", true))
    val isGpsActive: StateFlow<Boolean> = _isGpsActive.asStateFlow()

    // Permissions: "UNDECIDED", "GRANTED", "DENIED", "PERMANENTLY_DENIED"
    private val _locationPermission = MutableStateFlow(prefs.getString("location_perm", "UNDECIDED") ?: "UNDECIDED")
    val locationPermission: StateFlow<String> = _locationPermission.asStateFlow()

    private val _cameraPermission = MutableStateFlow(prefs.getString("camera_perm", "UNDECIDED") ?: "UNDECIDED")
    val cameraPermission: StateFlow<String> = _cameraPermission.asStateFlow()

    private val _mediaPermission = MutableStateFlow(prefs.getString("media_perm", "UNDECIDED") ?: "UNDECIDED")
    val mediaPermission: StateFlow<String> = _mediaPermission.asStateFlow()

    private val _notificationPermission = MutableStateFlow(prefs.getString("notification_perm", "UNDECIDED") ?: "UNDECIDED")
    val notificationPermission: StateFlow<String> = _notificationPermission.asStateFlow()

    private val _biometricPermission = MutableStateFlow(prefs.getString("biometric_perm", "UNDECIDED") ?: "UNDECIDED")
    val biometricPermission: StateFlow<String> = _biometricPermission.asStateFlow()

    // Realtime GPS tracking simulations in Sumatra!
    private val _userLat = MutableStateFlow(prefs.getFloat("user_lat", -0.9471f).toDouble()) // Default Padang, Sumatra Barat
    val userLat: StateFlow<Double> = _userLat.asStateFlow()

    private val _userLng = MutableStateFlow(prefs.getFloat("user_lng", 100.4173f).toDouble())
    val userLng: StateFlow<Double> = _userLng.asStateFlow()

    private val _userLocationName = MutableStateFlow(prefs.getString("user_location_name", "Kota Padang, Sumatera Barat") ?: "Kota Padang, Sumatera Barat")
    val userLocationName: StateFlow<String> = _userLocationName.asStateFlow()

    private val _isLoadingLocation = MutableStateFlow(false)
    val isLoadingLocation: StateFlow<Boolean> = _isLoadingLocation.asStateFlow()

    private val repository: AppRepository

    // Current user session state
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // UI Feedback state
    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = AppRepository(database.appDao())

        // Initialize Firebase programmatically with user's project
        com.samuel.appkost.data.repository.FirebaseManager.init(application, database.appDao())

        // Initial Seed
        viewModelScope.launch {
            repository.seedDatabaseIfNeeded()
            // Restore saved session if exists
            val savedUserId = prefs.getInt("active_user_id", -1)
            if (savedUserId != -1) {
                val user = repository.getUserById(savedUserId)
                if (user != null && !user.isSuspended) {
                    _currentUser.value = user
                } else {
                    prefs.edit().remove("active_user_id").apply()
                }
            }

            // Sync current user if database record updates
            repository.allUsers.collect { userList ->
                val current = _currentUser.value
                if (current != null) {
                    val updatedFromDb = userList.find { it.id == current.id }
                    if (updatedFromDb != null && updatedFromDb != current) {
                        _currentUser.value = updatedFromDb
                    }
                }
            }
        }
        
        // Sync real system permissions at startup
        syncRealSystemPermissions()
    }

    // Reactive StateFlows from Room
    val users: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val kosts: StateFlow<List<Kost>> = repository.allKosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookings: StateFlow<List<Booking>> = repository.allBookings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topups: StateFlow<List<TopUp>> = repository.allTopUps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chats: StateFlow<List<ChatMessage>> = repository.allChats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reviews: StateFlow<List<Review>> = repository.allReviews
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLog>> = repository.allAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _systemSettings = MutableStateFlow(SystemSettings())
    val systemSettings: StateFlow<SystemSettings> = _systemSettings.asStateFlow()

    // Current active chat target
    private val _activeChatUserId = MutableStateFlow<Int?>(null)
    val activeChatUserId: StateFlow<Int?> = _activeChatUserId.asStateFlow()

    private val _hasShownLoginSkeleton = MutableStateFlow(false)
    val hasShownLoginSkeleton: StateFlow<Boolean> = _hasShownLoginSkeleton.asStateFlow()

    fun markLoginSkeletonShown() {
        _hasShownLoginSkeleton.value = true
    }

    init {
        viewModelScope.launch {
            _systemSettings.value = repository.getSettings()
        }
    }

    fun selectChatUser(userId: Int?) {
        _activeChatUserId.value = userId
    }

    fun showMessage(msg: String) {
        viewModelScope.launch {
            _snackbarMessage.emit(msg)
        }
    }

    fun setFirstLaunch(value: Boolean) {
        _isFirstLaunch.value = value
        prefs.edit().putBoolean("is_first_launch", value).apply()
    }

    fun setGpsActive(value: Boolean) {
        _isGpsActive.value = value
        prefs.edit().putBoolean("is_gps_active", value).apply()
        if (value && _locationPermission.value == "GRANTED") {
            acquireRealtimeLocation()
        }
    }

    fun updatePermission(permissionName: String, status: String) {
        prefs.edit().putString("${permissionName.lowercase()}_perm", status).apply()
        when (permissionName.uppercase()) {
            "LOCATION" -> {
                _locationPermission.value = status
                if (status == "GRANTED" && _isGpsActive.value) {
                    acquireRealtimeLocation()
                }
            }
            "CAMERA" -> _cameraPermission.value = status
            "MEDIA" -> _mediaPermission.value = status
            "NOTIFICATION" -> _notificationPermission.value = status
            "BIOMETRIC" -> _biometricPermission.value = status
        }
    }

    fun syncRealSystemPermissions() {
        val context = getApplication<android.app.Application>()
        val fineLocationGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val coarseLocationGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (fineLocationGranted || coarseLocationGranted) {
            _locationPermission.value = "GRANTED"
            prefs.edit().putString("location_perm", "GRANTED").apply()
        } else {
            // Keep current value if already granted in state, otherwise undecided
            if (_locationPermission.value != "GRANTED") {
                _locationPermission.value = "UNDECIDED"
                prefs.edit().putString("location_perm", "UNDECIDED").apply()
            }
        }

        val cameraGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (cameraGranted) {
            _cameraPermission.value = "GRANTED"
            prefs.edit().putString("camera_perm", "GRANTED").apply()
        }

        val mediaPermissionToRequest = if (android.os.Build.VERSION.SDK_INT >= 33) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val mediaGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            mediaPermissionToRequest
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (mediaGranted) {
            _mediaPermission.value = "GRANTED"
            prefs.edit().putString("media_perm", "GRANTED").apply()
        }
    }

    fun acquireRealtimeLocation() {
        if (_locationPermission.value != "GRANTED") {
            return
        }
        _isLoadingLocation.value = true
        
        viewModelScope.launch {
            try {
                val context = getApplication<android.app.Application>()
                val locationManager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as android.location.LocationManager
                val hasGps = locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)
                val hasNetwork = locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
                
                if (!hasGps && !hasNetwork) {
                    _isGpsActive.value = false
                    prefs.edit().putBoolean("is_gps_active", false).apply()
                    useLastKnownOrFallback(locationManager, context)
                    return@launch
                }
                
                _isGpsActive.value = true
                prefs.edit().putBoolean("is_gps_active", true).apply()
                
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    val locationListener = object : android.location.LocationListener {
                        override fun onLocationChanged(location: android.location.Location) {
                            val lat = location.latitude
                            val lng = location.longitude
                            var locName = "Lokasi Saya (GPS Real-time)"
                            
                            try {
                                val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
                                val addresses = geocoder.getFromLocation(lat, lng, 1)
                                if (!addresses.isNullOrEmpty()) {
                                    val address = addresses[0]
                                    locName = address.locality ?: address.subAdminArea ?: address.adminArea ?: "Lokasi Real-Time"
                                }
                            } catch (e: Exception) {
                                locName = "Lokasi Sekitar (${String.format(java.util.Locale.US, "%.4f", lat)}, ${String.format(java.util.Locale.US, "%.4f", lng)})"
                            }
                            
                            _userLat.value = lat
                            _userLng.value = lng
                            _userLocationName.value = locName
                            _isLoadingLocation.value = false
                            
                            prefs.edit()
                                .putFloat("user_lat", lat.toFloat())
                                .putFloat("user_lng", lng.toFloat())
                                .putString("user_location_name", locName)
                                .apply()
                                
                            locationManager.removeUpdates(this)
                        }
                        override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                        override fun onProviderEnabled(provider: String) {}
                        override fun onProviderDisabled(provider: String) {}
                    }
                    
                    try {
                        var updatesRequested = false
                        if (hasGps) {
                            locationManager.requestLocationUpdates(
                                android.location.LocationManager.GPS_PROVIDER,
                                0L,
                                0f,
                                locationListener
                            )
                            updatesRequested = true
                        }
                        if (hasNetwork) {
                            locationManager.requestLocationUpdates(
                                android.location.LocationManager.NETWORK_PROVIDER,
                                0L,
                                0f,
                                locationListener
                            )
                            updatesRequested = true
                        }
                        
                        if (updatesRequested) {
                            // Timeout fallback task
                            viewModelScope.launch {
                                kotlinx.coroutines.delay(8000) // wait 8 seconds for accurate lock
                                if (_isLoadingLocation.value) {
                                    locationManager.removeUpdates(locationListener)
                                    useLastKnownOrFallback(locationManager, context)
                                }
                            }
                        } else {
                            useLastKnownOrFallback(locationManager, context)
                        }
                    } catch (se: SecurityException) {
                        _isLoadingLocation.value = false
                    }
                }
            } catch (e: Exception) {
                val context = getApplication<android.app.Application>()
                val locationManager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as android.location.LocationManager
                useLastKnownOrFallback(locationManager, context)
            }
        }
    }

    private fun useLastKnownOrFallback(
        locationManager: android.location.LocationManager,
        context: android.content.Context
    ) {
        var bestLocation: android.location.Location? = null
        try {
            val providers = locationManager.getProviders(true)
            for (provider in providers) {
                val loc = try {
                    locationManager.getLastKnownLocation(provider)
                } catch (se: SecurityException) {
                    null
                }
                if (loc != null) {
                    if (bestLocation == null || loc.accuracy < bestLocation.accuracy) {
                        bestLocation = loc
                    }
                }
            }
        } catch (e: Exception) {}
        
        if (bestLocation != null) {
            val lat = bestLocation.latitude
            val lng = bestLocation.longitude
            var locName = "Lokasi Terakhir Terdeteksi"
            try {
                val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
                val addresses = geocoder.getFromLocation(lat, lng, 1)
                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    locName = address.locality ?: address.subAdminArea ?: address.adminArea ?: "Lokasi Real-Time"
                }
            } catch (e: Exception) {
                locName = "Lokasi Sekitar (${String.format(java.util.Locale.US, "%.4f", lat)}, ${String.format(java.util.Locale.US, "%.4f", lng)})"
            }
            
            _userLat.value = lat
            _userLng.value = lng
            _userLocationName.value = locName
            _isLoadingLocation.value = false
            prefs.edit()
                .putFloat("user_lat", lat.toFloat())
                .putFloat("user_lng", lng.toFloat())
                .putString("user_location_name", locName)
                .apply()
        } else {
            // Default Sumatera Padang
            _userLat.value = -0.9471
            _userLng.value = 100.4173
            _userLocationName.value = "Kota Padang, Sumatera Barat"
            _isLoadingLocation.value = false
            prefs.edit()
                .putFloat("user_lat", -0.9471f)
                .putFloat("user_lng", 100.4173f)
                .putString("user_location_name", "Kota Padang, Sumatera Barat")
                .apply()
        }
    }

    fun setSpecificSumatraLocation(name: String, lat: Double, lng: Double) {
        _userLat.value = lat
        _userLng.value = lng
        _userLocationName.value = name
        prefs.edit()
            .putFloat("user_lat", lat.toFloat())
            .putFloat("user_lng", lng.toFloat())
            .putString("user_location_name", name)
            .apply()
    }

    fun resetAllPermissions() {
        prefs.edit().clear().apply()
        _isFirstLaunch.value = true
        _isGpsActive.value = true
        _locationPermission.value = "UNDECIDED"
        _cameraPermission.value = "UNDECIDED"
        _mediaPermission.value = "UNDECIDED"
        _notificationPermission.value = "UNDECIDED"
        _biometricPermission.value = "UNDECIDED"
        _userLat.value = -0.9471
        _userLng.value = 100.4173
        _userLocationName.value = "Kota Padang, Sumatera Barat"
        showMessage("Izin aplikasi berhasil di-reset untuk Developer Sandbox!")
    }

    // --- AUTHENTICATION ---
    fun login(email: String, passwordHash: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val user = repository.getUserByEmail(email)
            if (user == null) {
                onResult(false, "Email tidak terdaftar")
            } else if (user.passwordHash != passwordHash) {
                onResult(false, "Password salah")
            } else if (user.isSuspended) {
                onResult(false, "Akun Anda ditangguhkan (suspended). Silakan hubungi admin.")
            } else {
                _currentUser.value = user
                prefs.edit().putInt("active_user_id", user.id).apply()
                if (user.role == "ADMIN") {
                    repository.insertAuditLog(AuditLog(
                        adminId = user.id,
                        adminName = user.name,
                        action = "LOGIN",
                        target = "Sistem Admin Dashboard",
                        timestamp = System.currentTimeMillis()
                    ))
                }
                onResult(true, "Login berhasil")
            }
        }
    }

    fun register(name: String, email: String, passwordHash: String, role: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val existing = repository.getUserByEmail(email)
            if (existing != null) {
                onResult(false, "Email sudah terdaftar")
                return@launch
            }

            val newUser = User(
                name = name,
                email = email,
                passwordHash = passwordHash,
                role = role,
                isSuspended = false,
                isVerifiedOwner = false, // Must be verified by Admin if role is PEMILIK
                walletBalance = 0.0
            )
            repository.insertUser(newUser)
            onResult(true, "Registrasi berhasil! Silakan login.")
        }
    }

    fun loginWithGoogle(
        uid: String = "",
        googleEmail: String,
        googleName: String,
        photoUrl: String? = null,
        role: String = "PENYEWA",
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                var existing = if (uid.isNotBlank()) repository.getUserByUid(uid) else null
                if (existing == null && googleEmail.isNotBlank()) {
                    existing = repository.getUserByEmail(googleEmail)
                }

                val now = System.currentTimeMillis()

                if (existing != null) {
                    if (existing.isSuspended) {
                        onResult(false, "Akun Google Anda ditangguhkan (suspended). Silakan hubungi admin.")
                        return@launch
                    }

                    val updatedUser = existing.copy(
                        uid = if (uid.isNotBlank()) uid else existing.uid,
                        photoUrl = photoUrl ?: existing.photoUrl,
                        lastLogin = now
                    )
                    repository.updateUser(updatedUser)

                    _currentUser.value = updatedUser
                    prefs.edit().putInt("active_user_id", updatedUser.id).apply()

                    if (updatedUser.role == "ADMIN") {
                        repository.insertAuditLog(AuditLog(
                            adminId = updatedUser.id,
                            adminName = updatedUser.name,
                            action = "LOGIN_GOOGLE_FIREBASE",
                            target = "Google Firebase Auth",
                            timestamp = now
                        ))
                    }
                    onResult(true, "Berhasil masuk dengan akun Google: ${updatedUser.email}")
                } else {
                    val name = if (googleName.isNotBlank()) googleName else googleEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                    val newUser = User(
                        uid = if (uid.isNotBlank()) uid else "google_" + UUID.randomUUID().toString().take(12),
                        name = name,
                        email = googleEmail,
                        photoUrl = photoUrl,
                        passwordHash = "google_auth_token",
                        role = if (role.isNotBlank()) role else "PENYEWA", // default: penyewa
                        isSuspended = false,
                        isVerifiedOwner = false,
                        walletBalance = 0.0,
                        createdAt = now,
                        lastLogin = now
                    )
                    val newId = repository.insertUser(newUser)
                    val createdUser = (if (uid.isNotBlank()) repository.getUserByUid(uid) else null)
                        ?: repository.getUserByEmail(googleEmail)
                        ?: newUser.copy(id = newId.toInt())

                    _currentUser.value = createdUser
                    prefs.edit().putInt("active_user_id", createdUser.id).apply()
                    onResult(true, "Akun Google berhasil dibuat! Selamat datang, ${createdUser.name}")
                }
            } catch (e: Exception) {
                onResult(false, "Gagal memproses autentikasi Google: ${e.message}")
            }
        }
    }

    fun loginWithGoogle(googleEmail: String, googleName: String, role: String, onResult: (Boolean, String) -> Unit) {
        loginWithGoogle(
            uid = "",
            googleEmail = googleEmail,
            googleName = googleName,
            photoUrl = null,
            role = role,
            onResult = onResult
        )
    }

    fun logout() {
        val user = _currentUser.value
        if (user != null && user.role == "ADMIN") {
            viewModelScope.launch {
                repository.insertAuditLog(AuditLog(
                    adminId = user.id,
                    adminName = user.name,
                    action = "LOGOUT",
                    target = "Sistem Admin Dashboard",
                    timestamp = System.currentTimeMillis()
                ))
            }
        }
        try {
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
        } catch (e: Exception) {
            // Ignored if Firebase Auth instance not fully loaded
        }
        _currentUser.value = null
        _hasShownLoginSkeleton.value = false
        prefs.edit().remove("active_user_id").apply()
    }

    // --- ADMIN USER MANAGEMENT ---
    fun suspendUser(targetUserId: Int) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val user = repository.getUserById(targetUserId)
            if (user != null) {
                val updated = user.copy(isSuspended = true)
                repository.updateUser(updated)
                repository.insertAuditLog(AuditLog(
                    adminId = admin.id,
                    adminName = admin.name,
                    action = "SUSPEND_USER",
                    target = "${user.name} (ID: ${user.id})",
                    timestamp = System.currentTimeMillis()
                ))
                showMessage("User ${user.name} berhasil di-suspend")
            }
        }
    }

    fun activateUser(targetUserId: Int) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val user = repository.getUserById(targetUserId)
            if (user != null) {
                val updated = user.copy(isSuspended = false)
                repository.updateUser(updated)
                repository.insertAuditLog(AuditLog(
                    adminId = admin.id,
                    adminName = admin.name,
                    action = "ACTIVATE_USER",
                    target = "${user.name} (ID: ${user.id})",
                    timestamp = System.currentTimeMillis()
                ))
                showMessage("User ${user.name} aktif kembali")
            }
        }
    }

    fun verifyOwner(targetUserId: Int, approve: Boolean) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val user = repository.getUserById(targetUserId)
            if (user != null) {
                val updated = user.copy(isVerifiedOwner = approve)
                repository.updateUser(updated)
                repository.insertAuditLog(AuditLog(
                    adminId = admin.id,
                    adminName = admin.name,
                    action = if (approve) "VERIFY_OWNER" else "REJECT_OWNER",
                    target = "${user.name} (ID: ${user.id})",
                    timestamp = System.currentTimeMillis()
                ))
                showMessage(if (approve) "Pemilik kost ${user.name} berhasil diverifikasi" else "Verifikasi pemilik kost ditolak")
            }
        }
    }

    fun editUser(targetUserId: Int, newName: String, newEmail: String, newRole: String) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val user = repository.getUserById(targetUserId)
            if (user != null) {
                val updated = user.copy(name = newName, email = newEmail, role = newRole)
                repository.updateUser(updated)
                repository.insertAuditLog(AuditLog(
                    adminId = admin.id,
                    adminName = admin.name,
                    action = "EDIT_USER",
                    target = "${user.name} (ID: ${user.id})",
                    timestamp = System.currentTimeMillis()
                ))
                showMessage("User berhasil diperbarui")
            }
        }
    }

    fun updateSelfProfile(
        newName: String,
        newPhone: String = "",
        newBio: String = "",
        newProfilePicBase64: String? = null
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val picToSave = newProfilePicBase64.takeIf { !it.isNullOrBlank() }
                ?: user.profilePicBase64.takeIf { !it.isNullOrBlank() }
                ?: user.photoUrl.takeIf { !it.isNullOrBlank() }

            val updated = user.copy(
                name = newName,
                phone = newPhone,
                bio = newBio,
                profilePicBase64 = picToSave,
                photoUrl = picToSave ?: user.photoUrl
            )
            repository.updateUser(updated)
            _currentUser.value = updated
            pushNotification("Profil Diperbarui", "Data dan foto profil $newName berhasil diperbarui.")
            showMessage("Profil Anda berhasil diperbarui")
        }
    }

    fun updateSelfProfileByEmail(newName: String, newEmail: String) {
        val user = _currentUser.value ?: return
        updateSelfProfile(newName = newName, newPhone = user.phone, newBio = user.bio, newProfilePicBase64 = null)
    }

    fun deleteUser(targetUserId: Int) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val user = repository.getUserById(targetUserId)
            if (user != null) {
                repository.deleteUser(user)
                repository.insertAuditLog(AuditLog(
                    adminId = admin.id,
                    adminName = admin.name,
                    action = "DELETE_USER",
                    target = "${user.name} (ID: ${user.id})",
                    timestamp = System.currentTimeMillis()
                ))
                showMessage("User berhasil dihapus")
            }
        }
    }

    fun resetPassword(targetUserId: Int, newPass: String) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val user = repository.getUserById(targetUserId)
            if (user != null) {
                val updated = user.copy(passwordHash = newPass)
                repository.updateUser(updated)
                repository.insertAuditLog(AuditLog(
                    adminId = admin.id,
                    adminName = admin.name,
                    action = "RESET_PASSWORD",
                    target = "${user.name} (ID: ${user.id})",
                    timestamp = System.currentTimeMillis()
                ))
                showMessage("Password user ${user.name} telah di-reset")
            }
        }
    }

    // --- KOST MANAGEMENT ---
    fun createKost(name: String, description: String, address: String, price: Double, rooms: Int, facilities: String, lat: Double, lng: Double, imageUrl: String, facilityPhotos: String = "") {
        val owner = _currentUser.value ?: return
        viewModelScope.launch {
            val newKost = Kost(
                ownerId = owner.id,
                ownerName = owner.name,
                name = name,
                description = description,
                address = address,
                pricePerMonth = price,
                isApproved = false, // Needs admin approval
                isRejected = false,
                lat = lat,
                lng = lng,
                imageUrls = imageUrl.ifEmpty { "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?q=80&w=400" },
                roomCount = rooms,
                availableRooms = rooms,
                facilities = facilities,
                facilityPhotos = facilityPhotos
            )
            repository.insertKost(newKost)
            showMessage("Kost berhasil diajukan untuk ditinjau Admin.")
        }
    }

    fun approveKost(kostId: Int, approve: Boolean) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val kost = repository.getKostById(kostId)
            if (kost != null) {
                val updated = kost.copy(isApproved = approve, isRejected = !approve)
                repository.updateKost(updated)
                repository.insertAuditLog(AuditLog(
                    adminId = admin.id,
                    adminName = admin.name,
                    action = if (approve) "APPROVE_KOST" else "REJECT_KOST",
                    target = "${kost.name} (ID: ${kost.id})",
                    timestamp = System.currentTimeMillis()
                ))
                showMessage(if (approve) "Kost ${kost.name} disetujui!" else "Kost ${kost.name} ditolak.")
            }
        }
    }

    fun deleteKost(kostId: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val kost = repository.getKostById(kostId)
            if (kost != null) {
                repository.deleteKost(kost)
                if (user.role == "ADMIN") {
                    repository.insertAuditLog(AuditLog(
                        adminId = user.id,
                        adminName = user.name,
                        action = "DELETE_KOST",
                        target = "${kost.name} (ID: ${kost.id})",
                        timestamp = System.currentTimeMillis()
                    ))
                }
                showMessage("Kost berhasil dihapus.")
            }
        }
    }

    fun editKost(kostId: Int, name: String, description: String, address: String, price: Double, roomCount: Int, facilities: String, facilityPhotos: String? = null) {
        viewModelScope.launch {
            val kost = repository.getKostById(kostId)
            if (kost != null) {
                val updated = kost.copy(
                    name = name,
                    description = description,
                    address = address,
                    pricePerMonth = price,
                    roomCount = roomCount,
                    facilities = facilities,
                    facilityPhotos = facilityPhotos ?: kost.facilityPhotos
                )
                repository.updateKost(updated)
                showMessage("Kost berhasil diperbarui.")
            }
        }
    }

    // --- BOOKING & PAYMENT FLOW ---
    fun createBooking(kostId: Int, durationMonths: Int) {
        val tenant = _currentUser.value ?: return
        viewModelScope.launch {
            val kost = repository.getKostById(kostId) ?: return@launch
            val currentTime = System.currentTimeMillis()
            val total = (kost.pricePerMonth * durationMonths)

            // Setup fees
            val sSettings = repository.getSettings()
            val finalTotal = total + sSettings.serviceFee + sSettings.transactionFee

            val newBooking = Booking(
                kostId = kost.id,
                kostName = kost.name,
                tenantId = tenant.id,
                tenantName = tenant.name,
                ownerId = kost.ownerId,
                startDate = currentTime,
                endDate = currentTime + (durationMonths * 30L * 24 * 3600 * 1000),
                status = "PENDING",
                totalAmount = finalTotal,
                paymentStatus = "PENDING"
            )
            repository.insertBooking(newBooking)
            showMessage("Pengajuan Booking dikirim! Silakan selesaikan pembayaran.")
        }
    }

    fun payBooking(bookingId: Int) {
        payBookingWithMethod(bookingId, "DOMPET")
    }

    fun payBookingWithMethod(bookingId: Int, method: String) {
        val tenant = _currentUser.value ?: return
        viewModelScope.launch {
            val booking = repository.getBookingById(bookingId) ?: return@launch
            
            if (method == "DOMPET") {
                if (tenant.walletBalance < booking.totalAmount) {
                    showMessage("Saldo dompet tidak mencukupi. Silakan lakukan Top Up!")
                    return@launch
                }
                // Deduct tenant wallet
                val updatedTenant = tenant.copy(walletBalance = tenant.walletBalance - booking.totalAmount)
                repository.updateUser(updatedTenant)
                _currentUser.value = updatedTenant
            }

            // Calculate admin commission & owner payout
            val sSettings = repository.getSettings()
            val commission = (booking.totalAmount * (sSettings.commissionRate / 100.0))
            val payoutAmount = booking.totalAmount - commission - sSettings.serviceFee - sSettings.transactionFee

            // Add payment to Transaction log as HELD for 24 hours
            val payoutReleaseTime = System.currentTimeMillis() + (sSettings.holdPeriodHours * 3600 * 1000L)
            repository.insertTransaction(Transaction(
                bookingId = booking.id,
                userId = tenant.id,
                userName = tenant.name,
                amount = booking.totalAmount,
                type = "BOOKING_PAYMENT",
                status = "SUCCESS",
                timestamp = System.currentTimeMillis(),
                payoutStatus = "PENDING", // Held by Admin first
                payoutTime = payoutReleaseTime,
                commissionAmount = commission,
                serviceFee = sSettings.serviceFee,
                transactionFee = sSettings.transactionFee,
                notes = "Pembayaran booking ${booking.kostName} via $method"
            ))

            // Update Booking status
            val updatedBooking = booking.copy(paymentStatus = "PAID", status = "CONFIRMED")
            repository.updateBooking(updatedBooking)

            // Deduct available rooms in Kost
            val kost = repository.getKostById(booking.kostId)
            if (kost != null && kost.availableRooms > 0) {
                repository.updateKost(kost.copy(availableRooms = kost.availableRooms - 1))
            }

            if (method == "DOMPET") {
                showMessage("Pembayaran Booking Sukses! Saldo Anda terpotong.")
            } else {
                showMessage("Pembayaran Booking via $method Sukses! Status terkonfirmasi.")
            }
        }
    }

    fun cancelBooking(bookingId: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val booking = repository.getBookingById(bookingId) ?: return@launch
            val updated = booking.copy(status = "CANCELLED")
            repository.updateBooking(updated)

            // Refund if paid
            if (booking.paymentStatus == "PAID") {
                val tenant = repository.getUserById(booking.tenantId)
                if (tenant != null) {
                    repository.updateUser(tenant.copy(walletBalance = tenant.walletBalance + booking.totalAmount))
                }
            }

            if (user.role == "ADMIN") {
                repository.insertAuditLog(AuditLog(
                    adminId = user.id,
                    adminName = user.name,
                    action = "CANCEL_BOOKING",
                    target = "Booking ID: ${booking.id}",
                    timestamp = System.currentTimeMillis()
                ))
            }
            showMessage("Booking dibatalkan.")
        }
    }

    // --- TOPUP OPERATIONS ---
    fun requestTopUp(amount: Double, method: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val ref = "TOP-" + UUID.randomUUID().toString().substring(0, 8).uppercase()
            val topUp = TopUp(
                userId = user.id,
                userName = user.name,
                amount = amount,
                paymentMethod = method,
                referenceNumber = ref,
                status = "PENDING",
                timestamp = System.currentTimeMillis()
            )
            repository.insertTopUp(topUp)
            showMessage("Permintaan Top Up diajukan. Silakan lakukan transfer.")
        }
    }

    fun approveTopUp(topUpId: Int, approve: Boolean) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val topupsList = topups.value
            val topUp = topupsList.find { it.id == topUpId } ?: return@launch

            val status = if (approve) "SUCCESS" else "FAILED"
            val updatedTopUp = topUp.copy(status = status)
            repository.updateTopUp(updatedTopUp)

            if (approve) {
                // Credit user wallet
                val user = repository.getUserById(topUp.userId)
                if (user != null) {
                    val updatedUser = user.copy(walletBalance = user.walletBalance + topUp.amount)
                    repository.updateUser(updatedUser)
                    // If current user is the one topped up, update session
                    if (_currentUser.value?.id == user.id) {
                        _currentUser.value = updatedUser
                    }
                }
            }

            repository.insertAuditLog(AuditLog(
                adminId = admin.id,
                adminName = admin.name,
                action = if (approve) "APPROVE_TOPUP" else "REJECT_TOPUP",
                target = "${topUp.userName} (ID: ${topUp.userId}) - Rp${topUp.amount}",
                timestamp = System.currentTimeMillis()
            ))
            showMessage(if (approve) "Top Up disetujui! Saldo user bertambah." else "Top Up ditolak.")
        }
    }

    // --- FUNDS DISBURSEMENT & AUTO-PAYOUT ---
    fun releasePayoutManually(transactionId: Int) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val tx = repository.getTransactionById(transactionId) ?: return@launch
            if (tx.payoutStatus != "PENDING") {
                showMessage("Dana sudah dicairkan atau tidak dalam status tertahan.")
                return@launch
            }

            // release funds to owner
            val booking = repository.getBookingById(tx.bookingId ?: 0) ?: return@launch
            val owner = repository.getUserById(booking.ownerId)
            if (owner != null) {
                val sSettings = repository.getSettings()
                val commission = (tx.amount * (sSettings.commissionRate / 100.0))
                val payoutAmount = tx.amount - commission - sSettings.serviceFee - sSettings.transactionFee

                repository.updateUser(owner.copy(walletBalance = owner.walletBalance + payoutAmount))
                repository.updateTransaction(tx.copy(payoutStatus = "RELEASED"))

                repository.insertAuditLog(AuditLog(
                    adminId = admin.id,
                    adminName = admin.name,
                    action = "RELEASE_PAYOUT_MANUAL",
                    target = "Tx ID: ${tx.id} to Owner ${owner.name}",
                    timestamp = System.currentTimeMillis()
                ))
                showMessage("Dana berhasil dicairkan secara manual ke pemilik kost.")
            }
        }
    }

    fun requestWithdrawal(amount: Double) {
        val owner = _currentUser.value ?: return
        if (owner.walletBalance < amount) {
            showMessage("Saldo penarikan tidak mencukupi.")
            return
        }
        viewModelScope.launch {
            // Deduct owner wallet
            val updatedOwner = owner.copy(walletBalance = owner.walletBalance - amount)
            repository.updateUser(updatedOwner)
            _currentUser.value = updatedOwner

            // Log payout transaction
            repository.insertTransaction(Transaction(
                bookingId = null,
                userId = owner.id,
                userName = owner.name,
                amount = amount,
                type = "WITHDRAWAL",
                status = "PENDING",
                timestamp = System.currentTimeMillis(),
                payoutStatus = "PENDING",
                notes = "Penarikan Dana Pemilik Kost"
            ))
            showMessage("Permintaan penarikan berhasil diajukan!")
        }
    }

    fun approveWithdrawal(transactionId: Int, approve: Boolean) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val tx = repository.getTransactionById(transactionId) ?: return@launch
            val status = if (approve) "SUCCESS" else "FAILED"
            val updatedTx = tx.copy(status = status)
            repository.updateTransaction(updatedTx)

            if (!approve) {
                // Refund owner if rejected
                val owner = repository.getUserById(tx.userId)
                if (owner != null) {
                    repository.updateUser(owner.copy(walletBalance = owner.walletBalance + tx.amount))
                }
            }

            repository.insertAuditLog(AuditLog(
                adminId = admin.id,
                adminName = admin.name,
                action = if (approve) "APPROVE_WITHDRAWAL" else "REJECT_WITHDRAWAL",
                target = "${tx.userName} - Rp${tx.amount}",
                timestamp = System.currentTimeMillis()
            ))
            showMessage(if (approve) "Penarikan dana disetujui!" else "Penarikan dana ditolak.")
        }
    }

    // --- CHATS ---
    fun sendMessage(receiverId: Int, receiverName: String, msg: String) {
        val sender = _currentUser.value ?: return
        viewModelScope.launch {
            val newMsg = ChatMessage(
                senderId = sender.id,
                senderName = sender.name,
                receiverId = receiverId,
                receiverName = receiverName,
                message = msg,
                timestamp = System.currentTimeMillis()
            )
            repository.insertChatMessage(newMsg)

            // Auto reply if receiver is AI Bot (ID 999 or Asisten AI)
            if (receiverId == 999 || receiverName.contains("Asisten AI", ignoreCase = true) || receiverName.contains("Bot", ignoreCase = true)) {
                val currentKosts = kosts.value
                val aiReplyText = com.samuel.appkost.data.repository.GeminiAiRepository.chatWithAiAssistant(msg, currentKosts)
                val aiMsg = ChatMessage(
                    senderId = 999,
                    senderName = "Asisten AI AppKost",
                    receiverId = sender.id,
                    receiverName = sender.name,
                    message = aiReplyText,
                    timestamp = System.currentTimeMillis() + 100
                )
                repository.insertChatMessage(aiMsg)
            }
        }
    }

    // --- AI TOOLS INTEGRATION ---
    fun getAiRecommendations(prompt: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val currentKosts = kosts.value
            val result = com.samuel.appkost.data.repository.GeminiAiRepository.getKostRecommendations(prompt, currentKosts)
            onResult(result)
        }
    }

    fun generateKostDescriptionWithAi(
        name: String,
        price: Double,
        address: String,
        facilities: String,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = com.samuel.appkost.data.repository.GeminiAiRepository.generateKostDescription(name, price, address, facilities)
            onResult(result)
        }
    }

    fun summarizeKostReviewsWithAi(kostId: Int, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val kost = kosts.value.find { it.id == kostId }
            val kostReviews = reviews.value.filter { it.kostId == kostId }
            val result = com.samuel.appkost.data.repository.GeminiAiRepository.summarizeKostReviews(kost?.name ?: "Kost", kostReviews)
            onResult(result)
        }
    }

    fun reportMessage(messageId: Int, reason: String) {
        viewModelScope.launch {
            repository.reportChatMessage(messageId, reason)
            showMessage("Laporan chat dikirim ke admin.")
        }
    }

    // --- REVIEWS ---
    fun submitReview(kostId: Int, rating: Int, comment: String) {
        val tenant = _currentUser.value ?: return
        viewModelScope.launch {
            val kost = repository.getKostById(kostId) ?: return@launch
            val review = Review(
                kostId = kost.id,
                kostName = kost.name,
                tenantId = tenant.id,
                tenantName = tenant.name,
                rating = rating,
                comment = comment,
                timestamp = System.currentTimeMillis()
            )
            repository.insertReview(review)
            showMessage("Ulasan berhasil dikirim!")
        }
    }

    fun hideReview(reviewId: Int, hide: Boolean) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val reviewList = reviews.value
            val review = reviewList.find { it.id == reviewId } ?: return@launch
            val updated = review.copy(isHidden = hide)
            repository.updateReview(updated)

            repository.insertAuditLog(AuditLog(
                adminId = admin.id,
                adminName = admin.name,
                action = if (hide) "HIDE_REVIEW" else "SHOW_REVIEW",
                target = "Review ID: ${review.id}",
                timestamp = System.currentTimeMillis()
            ))
            showMessage(if (hide) "Ulasan disembunyikan" else "Ulasan ditampilkan kembali")
        }
    }

    fun deleteReview(reviewId: Int) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val reviewList = reviews.value
            val review = reviewList.find { it.id == reviewId } ?: return@launch
            repository.deleteReview(review)

            repository.insertAuditLog(AuditLog(
                adminId = admin.id,
                adminName = admin.name,
                action = "DELETE_REVIEW",
                target = "Review ID: ${review.id}",
                timestamp = System.currentTimeMillis()
            ))
            showMessage("Ulasan berhasil dihapus permanen.")
        }
    }

    // --- SYSTEM SETTINGS ---
    fun updateSettings(appName: String, phone: String, email: String, bank: String, commRate: Double, holdHours: Int) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            val current = repository.getSettings()
            val updated = current.copy(
                appName = appName,
                contactPhone = phone,
                contactEmail = email,
                adminBankAccount = bank,
                commissionRate = commRate,
                holdPeriodHours = holdHours
            )
            repository.updateSettings(updated)
            _systemSettings.value = updated

            repository.insertAuditLog(AuditLog(
                adminId = admin.id,
                adminName = admin.name,
                action = "UPDATE_SETTINGS",
                target = "Sistem Konfigurasi",
                timestamp = System.currentTimeMillis()
            ))
            showMessage("Pengaturan sistem diperbarui.")
        }
    }

    // --- FAVORITES SYSTEM ---
    private val _favoritedKostIds = MutableStateFlow<Set<Int>>(emptySet())
    val favoritedKostIds: StateFlow<Set<Int>> = _favoritedKostIds.asStateFlow()

    fun toggleFavorite(kostId: Int) {
        val current = _favoritedKostIds.value
        if (current.contains(kostId)) {
            _favoritedKostIds.value = current - kostId
            showMessage("Kost dihapus dari Favorit")
        } else {
            _favoritedKostIds.value = current + kostId
            showMessage("Kost ditambahkan ke Favorit")
        }
    }

    // --- SIMULATED NOTIFICATION DISPATCHER ---
    private val _notifications = MutableStateFlow<List<String>>(listOf(
        "[INFO] Promo Kost Hemat: Dapatkan diskon 10% untuk pemesanan pertama Anda!",
        "[SISTEM] Pembaruan Keamanan: Kini verifikasi pemilik kost lebih aman dan transparan.",
        "[INFO] Selamat datang di AppKost! Cari dan sewa kost impian Anda dengan sangat mudah."
    ))
    val notifications: StateFlow<List<String>> = _notifications.asStateFlow()

    fun pushNotification(title: String, message: String) {
        val notifyText = "[$title] $message"
        _notifications.value = listOf(notifyText) + _notifications.value
        com.samuel.appkost.utils.NotificationHelper.showSystemNotification(getApplication(), title, message)
    }

    fun sendNotification(recipientType: String, specificUserId: Int?, title: String, content: String) {
        val admin = _currentUser.value ?: return
        viewModelScope.launch {
            pushNotification(title, content)

            repository.insertAuditLog(AuditLog(
                adminId = admin.id,
                adminName = admin.name,
                action = "SEND_NOTIFICATION",
                target = "$recipientType - $title",
                timestamp = System.currentTimeMillis()
            ))
            showMessage("Notifikasi berhasil dikirim!")
        }
    }
}
