package com.samuel.appkost.ui.screens

import com.samuel.appkost.ui.components.AppCircularProgressIndicator
import com.samuel.appkost.ui.components.AppLoadingContent
import com.samuel.appkost.ui.components.AppLoadingOverlay
import com.samuel.appkost.ui.components.HotbarItem
import com.samuel.appkost.ui.components.ModernFloatingHotbar
import com.samuel.appkost.ui.components.UserAvatar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView

import androidx.compose.animation.*
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.samuel.appkost.data.entity.*
import com.samuel.appkost.ui.viewmodel.AppViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun TenantDashboard(
    viewModel: AppViewModel,
    currentScreen: Screen,
    onNavigateTo: (Screen) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Explore, 1: Bookings, 2: Wallet, 3: Chat

    val currentUser by viewModel.currentUser.collectAsState()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentScreen == Screen.TenantHome) {
                ModernFloatingHotbar(
                    items = listOf(
                        HotbarItem("Beranda", Icons.Default.Home),
                        HotbarItem("Booking", Icons.Default.ConfirmationNumber),
                        HotbarItem("Dompet", Icons.Default.AccountBalanceWallet),
                        HotbarItem("Pesan", Icons.Default.Chat)
                    ),
                    selectedIndex = selectedTab,
                    onItemSelected = { selectedTab = it }
                )
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        SharedTransitionLayout {
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        if (targetState is Screen.TenantKostDetail || initialState is Screen.TenantKostDetail) {
                            (fadeIn(animationSpec = tween(380)) + scaleIn(initialScale = 0.96f, animationSpec = tween(380)))
                                .togetherWith(fadeOut(animationSpec = tween(250)) + scaleOut(targetScale = 0.98f, animationSpec = tween(250)))
                        } else if (targetState is Screen.TenantHome) {
                            (slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)))
                                .togetherWith(slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)))
                        } else {
                            (slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)))
                                .togetherWith(slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)))
                        }
                    },
                    label = "TenantScreenTransition"
                ) { screen ->
                    val animatedVisibilityScope = this
                    val sharedTransitionScope = this@SharedTransitionLayout

                    when (screen) {
                        is Screen.TenantHome -> {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    (fadeIn(animationSpec = tween(220, delayMillis = 80)) + scaleIn(initialScale = 0.95f, animationSpec = tween(220, delayMillis = 80)))
                                        .togetherWith(fadeOut(animationSpec = tween(120)))
                                },
                                label = "TenantTabTransition"
                            ) { tab ->
                                when (tab) {
                                    0 -> TenantExploreView(viewModel, onNavigateTo, sharedTransitionScope, animatedVisibilityScope)
                                    1 -> TenantBookingsView(viewModel)
                                    2 -> TenantWalletView(viewModel)
                                    3 -> TenantChatListView(viewModel, onNavigateTo)
                                }
                            }
                        }
                        is Screen.TenantKostDetail -> {
                            TenantKostDetailView(viewModel, screen.kostId, onNavigateTo, onBack, sharedTransitionScope, animatedVisibilityScope)
                        }
                        is Screen.TenantChatDetail -> {
                            TenantChatDetailView(viewModel, screen.otherUserId, screen.otherUserName, onBack)
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}

// Format Rupiah helper
fun formatRupiah(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
    return format.format(amount).replace("Rp", "Rp ").replace(",00", "")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun TenantExploreView(
    viewModel: AppViewModel,
    onNavigateTo: (Screen) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFacilityFilter by remember { mutableStateOf<String?>(null) }
    var maxPriceFilter by remember { mutableStateOf<Double?>(null) }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showOnlyFavorites by remember { mutableStateOf(false) }
    var sortByDistance by remember { mutableStateOf(false) }

    val kosts by viewModel.kosts.collectAsState()
    val reviews by viewModel.reviews.collectAsState()
    val favoritedKostIds by viewModel.favoritedKostIds.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val hasShownLoginSkeleton by viewModel.hasShownLoginSkeleton.collectAsState()
    var isSkeletonLoading by remember { mutableStateOf(!hasShownLoginSkeleton) }

    LaunchedEffect(hasShownLoginSkeleton) {
        if (!hasShownLoginSkeleton) {
            kotlinx.coroutines.delay(700)
            isSkeletonLoading = false
            viewModel.markLoginSkeletonShown()
        }
    }

    if (isSkeletonLoading) {
        com.samuel.appkost.ui.components.SkeletonExploreView()
        return
    }

    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("KostAppPermissions", android.content.Context.MODE_PRIVATE) }
    
    val profilePicBitmap = remember(currentUser?.profilePicBase64) {
        val base64 = currentUser?.profilePicBase64
        if (!base64.isNullOrEmpty()) {
            try {
                val decodedBytes = android.util.Base64.decode(base64, android.util.Base64.NO_WRAP)
                android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            } catch (e: Exception) {
                try {
                    val decodedBytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
                    android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                } catch (ex: Exception) {
                    ex.printStackTrace()
                    null
                }
            }
        } else {
            null
        }
    }

    var lastReadNotificationCount by remember(currentUser) {
        mutableStateOf(
            currentUser?.let { prefs.getInt("last_read_notifications_${it.id}", 0) } ?: 0
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null && currentUser != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                
                if (originalBitmap != null) {
                    val maxSize = 360 // Sharp resolution but extremely lightweight
                    val width = originalBitmap.width
                    val height = originalBitmap.height
                    val (newWidth, newHeight) = if (width > height) {
                        val ratio = height.toFloat() / width.toFloat()
                        maxSize to (maxSize * ratio).toInt()
                    } else {
                        val ratio = width.toFloat() / height.toFloat()
                        (maxSize * ratio).toInt() to maxSize
                    }
                    val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)
                    val outputStream = java.io.ByteArrayOutputStream()
                    scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, outputStream)
                    val byteArray = outputStream.toByteArray()
                    val base64String = android.util.Base64.encodeToString(byteArray, android.util.Base64.NO_WRAP)
                    
                    val sizeKb = byteArray.size / 1024
                    val formattedB64 = "data:image/jpeg;base64,$base64String"
                    viewModel.updateSelfProfile(
                        newName = currentUser!!.name,
                        newPhone = currentUser!!.phone,
                        newBio = currentUser!!.bio,
                        newProfilePicBase64 = formattedB64
                    )
                    viewModel.showMessage("Foto profil dikompresi otomatis menjadi $sizeKb KB!")
                } else {
                    viewModel.showMessage("Gagal membaca file gambar.")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                viewModel.showMessage("Gagal memuat foto profil.")
            }
        }
    }

    // Accurately adjustable user coordinates with custom landmarks
    val userLat by viewModel.userLat.collectAsState()
    val userLng by viewModel.userLng.collectAsState()
    val userLocationName by viewModel.userLocationName.collectAsState()
    val isGpsActive by viewModel.isGpsActive.collectAsState()
    val locationPermission by viewModel.locationPermission.collectAsState()
    val isLoadingLocation by viewModel.isLoadingLocation.collectAsState()
    var showGpsCalibrationDialog by remember { mutableStateOf(false) }

    // AI Recommendation States
    var showAiRecommendDialog by remember { mutableStateOf(false) }
    var aiPromptInput by remember { mutableStateOf("") }
    var isGeneratingAiRecommend by remember { mutableStateOf(false) }
    var aiRecommendResultText by remember { mutableStateOf("") }

    // Haversine distance calculator inside Compose
    fun getDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Radius of earth in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
                kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
                kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return r * c
    }

    val filteredKosts = kosts.filter { kost ->
        kost.isApproved &&
        (!showOnlyFavorites || favoritedKostIds.contains(kost.id)) &&
        (searchQuery.isEmpty() || kost.name.contains(searchQuery, ignoreCase = true) || kost.address.contains(searchQuery, ignoreCase = true)) &&
        (selectedFacilityFilter == null || kost.facilities.contains(selectedFacilityFilter!!, ignoreCase = true)) &&
        (maxPriceFilter == null || kost.pricePerMonth <= maxPriceFilter!!)
    }

    // Sort by distance if selected
    val sortedKosts = if (sortByDistance) {
        filteredKosts.sortedBy { getDistance(userLat, userLng, it.lat, it.lng) }
    } else {
        filteredKosts
    }

    // --- ACCURATE GPS CALIBRATION DIALOG ---
    if (showGpsCalibrationDialog) {
        var tempLatStr by remember { mutableStateOf(userLat.toString()) }
        var tempLngStr by remember { mutableStateOf(userLng.toString()) }
        var isScanning by remember { mutableStateOf(false) }
        var scanStatus by remember { mutableStateOf("") }
        val scope = rememberCoroutineScope()

        val presets = listOf(
            Triple("Jakarta Pusat", -6.1856, 106.8314),
            Triple("Depok, Jabar", -6.3725, 106.8310),
            Triple("Bandung, Jabar", -6.9175, 107.6191),
            Triple("Surabaya, Jatim", -7.2575, 112.7521),
            Triple("Denpasar, Bali", -8.6705, 115.2126),
            Triple("Medan, Sumut", 3.5952, 98.6722),
            Triple("Palembang, Sumsel", -2.9761, 104.7754),
            Triple("Padang, Sumbar", -0.9471, 100.4173),
            Triple("Pekanbaru, Riau", 0.5071, 101.4478)
        )

        AlertDialog(
            onDismissRequest = { showGpsCalibrationDialog = false },
            title = {
                Column {
                    Text("Kalibrasi GPS & Jarak Presisi", color = Color(0xFF0F172A), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Tentukan titik GPS untuk mengukur jarak akurat ke properti kost di Indonesia", color = Color(0xFF64748B), fontSize = 12.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 450.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Custom drawn Interactive Radar Map
                    Text("VISUALISASI POSISI KOST (RADAR)", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Grid
                            val step = 30.dp.toPx()
                            for (x in 0..size.width.toInt() step step.toInt()) {
                                drawLine(Color(0xFFE2E8F0), Offset(x.toFloat(), 0f), Offset(x.toFloat(), size.height), strokeWidth = 1f)
                            }
                            for (y in 0..size.height.toInt() step step.toInt()) {
                                drawLine(Color(0xFFE2E8F0), Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), strokeWidth = 1f)
                            }

                            val centerX = size.width / 2
                            val centerY = size.height / 2

                            // Concentric range rings
                            drawCircle(Color(0xFF2563EB).copy(alpha = 0.05f), radius = 120f, center = Offset(centerX, centerY))
                            drawCircle(Color(0xFF2563EB).copy(alpha = 0.1f), radius = 60f, center = Offset(centerX, centerY))

                            // Draw central user dot with pulse ripple
                            drawCircle(Color(0xFF2563EB).copy(alpha = 0.2f), radius = 16f, center = Offset(centerX, centerY))
                            drawCircle(Color(0xFF2563EB), radius = 6f, center = Offset(centerX, centerY))

                            // Draw all approved kosts relative to user coordinates on map!
                            kosts.filter { it.isApproved }.forEach { k ->
                                val dx = ((k.lng - userLng) * 1200f).toFloat()
                                val dy = (- (k.lat - userLat) * 1200f).toFloat() // negate dy because latitude goes upwards but screen y goes downwards

                                val kx = centerX + dx
                                val ky = centerY + dy

                                // Only draw if within bounds
                                if (kx in 0f..size.width && ky in 0f..size.height) {
                                    drawLine(Color(0xFF2563EB).copy(alpha = 0.3f), Offset(centerX, centerY), Offset(kx, ky), strokeWidth = 1.5f)
                                    drawCircle(Color(0xFFD97706), radius = 5f, center = Offset(kx, ky))
                                }
                            }
                        }
                        
                        Text(
                            text = "Anda (Pusat)",
                            color = Color(0xFF2563EB),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center).offset(y = 15.dp)
                        )
                        Text(
                            text = "Kost Terdekat (Pin Jingga)",
                            color = Color(0xFFD97706),
                            fontSize = 8.sp,
                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                        )
                    }

                    // Autodetect GPS simulation button
                    Button(
                        onClick = {
                            isScanning = true
                            scope.launch {
                                scanStatus = "Mencari konstelasi GPS..."
                                kotlinx.coroutines.delay(400)
                                scanStatus = "Mengunci orbit satelit Indonesia..."
                                kotlinx.coroutines.delay(400)
                                scanStatus = "Sinkronisasi selesai!"
                                kotlinx.coroutines.delay(200)
                                viewModel.acquireRealtimeLocation()
                                isScanning = false
                                showGpsCalibrationDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isScanning
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isScanning) {
                                AppCircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp, primaryColor = Color.White)
                                Text(scanStatus, color = Color.White, fontSize = 13.sp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Pindai Lokasi Real-Time Satelit", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Presets
                    Text("LOKASI LANDMARK INDONESIA", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.chunked(2).forEach { chunk ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                chunk.forEach { preset ->
                                    val isSelected = userLocationName == preset.first
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) Color(0xFF2563EB) else Color(0xFFF1F5F9))
                                            .border(1.dp, if (isSelected) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                            .clickable {
                                                tempLatStr = preset.second.toString()
                                                tempLngStr = preset.third.toString()
                                                viewModel.setSpecificSumatraLocation(preset.first, preset.second, preset.third)
                                            }
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(preset.first, color = if (isSelected) Color.White else Color(0xFF334155), fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }

                    // Custom input fields
                    Text("KOORDINAT MANUAL KUSTOM", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = tempLatStr,
                            onValueChange = { tempLatStr = it },
                            label = { Text("Latitude", fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedBorderColor = Color(0xFF2563EB),
                                unfocusedBorderColor = Color(0xFFCBD5E1)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = tempLngStr,
                            onValueChange = { tempLngStr = it },
                            label = { Text("Longitude", fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedBorderColor = Color(0xFF2563EB),
                                unfocusedBorderColor = Color(0xFFCBD5E1)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedLat = tempLatStr.toDoubleOrNull()
                        val parsedLng = tempLngStr.toDoubleOrNull()
                        if (parsedLat != null && parsedLng != null) {
                            val name = "Kustom (${String.format(Locale.US, "%.3f, %.3f", parsedLat, parsedLng)})"
                            viewModel.setSpecificSumatraLocation(name, parsedLat, parsedLng)
                            showGpsCalibrationDialog = false
                        } else {
                            viewModel.showMessage("Koordinat tidak valid!")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Terapkan Lokasi", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGpsCalibrationDialog = false }) {
                    Text("Tutup", color = Color(0xFF64748B))
                }
            },
            containerColor = Color.White
        )
    }

    // --- BEAUTIFUL COMPREHENSIVE EDIT PROFILE DIALOG ---
    if (showEditProfileDialog) {
        var newName by remember { mutableStateOf(currentUser?.name ?: "") }
        val currentEmail = currentUser?.email ?: ""
        var newPhone by remember { mutableStateOf(currentUser?.phone ?: "") }
        var newBio by remember { mutableStateOf(currentUser?.bio ?: "") }
        var selectedAvatarColor by remember { mutableStateOf(Color(0xFF2563EB)) }
        val avatarColors = listOf(Color(0xFF2563EB), Color(0xFF0284C7), Color(0xFF7C3AED), Color(0xFFEC4899))

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Profil Lengkap Anda",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    Text(
                        text = "Lengkapi data untuk mempermudah pendaftaran kost",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Profile Avatar Section
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clickable { launcher.launch("image/*") },
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(selectedAvatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            val dialogPicUrl = currentUser?.profilePicBase64?.takeIf { com.samuel.appkost.ui.components.isUrlOrFilePath(it) } ?: currentUser?.photoUrl?.takeIf { com.samuel.appkost.ui.components.isUrlOrFilePath(it) }
                            if (!dialogPicUrl.isNullOrEmpty()) {
                                AsyncImage(
                                    model = dialogPicUrl,
                                    contentDescription = "Foto Profil",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else if (profilePicBitmap != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = profilePicBitmap.asImageBitmap(),
                                    contentDescription = "Foto Profil",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = (newName.ifBlank { currentUser?.name ?: "P" }).take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 36.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .background(Color(0xFFF1F5F9), CircleShape)
                                .border(1.dp, Color(0xFFCBD5E1), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(12.dp))
                        }
                    }
                    Text(
                        text = "Ketuk foto untuk mengambil dari galeri",
                        color = Color(0xFF2563EB),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )

                    // Avatar Color Picker
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        avatarColors.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(color, CircleShape)
                                    .border(
                                        width = if (selectedAvatarColor == color) 2.dp else 0.dp,
                                        color = if (selectedAvatarColor == color) Color(0xFF2563EB) else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedAvatarColor = color }
                            )
                        }
                    }

                    Divider(color = Color(0xFFE2E8F0))

                    // Input Form Fields
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nama Lengkap") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF2563EB)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF2563EB),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            focusedLabelColor = Color(0xFF2563EB),
                            unfocusedLabelColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = currentEmail,
                        onValueChange = { },
                        readOnly = true,
                        enabled = false,
                        label = { Text("Email (Terkunci)") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF64748B)) },
                        trailingIcon = { Icon(Icons.Default.Lock, contentDescription = "Email terkunci", tint = Color(0xFF64748B)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledBorderColor = Color(0xFFE2E8F0),
                            disabledTextColor = Color(0xFF64748B),
                            disabledLabelColor = Color(0xFF94A3B8),
                            disabledLeadingIconColor = Color(0xFF64748B),
                            disabledTrailingIconColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it },
                        label = { Text("Nomor Telepon") },
                        placeholder = { Text("081234567890", color = Color(0xFF94A3B8)) },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = Color(0xFF2563EB)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF2563EB),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            focusedLabelColor = Color(0xFF2563EB),
                            unfocusedLabelColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newBio,
                        onValueChange = { newBio = it },
                        label = { Text("Bio Singkat") },
                        placeholder = { Text("Tuliskan bio Anda...", color = Color(0xFF94A3B8)) },
                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF2563EB)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF2563EB),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            focusedLabelColor = Color(0xFF2563EB),
                            unfocusedLabelColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            viewModel.updateSelfProfile(
                                newName = newName,
                                newPhone = newPhone,
                                newBio = newBio
                            )
                            viewModel.showMessage("Profil berhasil diperbarui!")
                            showEditProfileDialog = false
                        } else {
                            viewModel.showMessage("Harap isi Nama Lengkap!")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Simpan", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Batal", color = Color(0xFF64748B))
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // --- NOTIFICATIONS DIALOG ---
    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = Color(0xFF2563EB))
                    Text(
                        text = "Notifikasi Masuk",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (notifications.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Tidak ada notifikasi baru", color = Color(0xFF64748B), fontSize = 14.sp)
                        }
                    } else {
                        notifications.reversed().forEach { notify ->
                            val parts = notify.split("] ", limit = 2)
                            val tag = if (parts.size > 1) parts[0].removePrefix("[") else "INFO"
                            val content = if (parts.size > 1) parts[1] else notify

                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    if (tag == "SISTEM") Color(0xFFFEE2E2) else Color(0xFFEFF6FF),
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = tag,
                                                color = if (tag == "SISTEM") Color(0xFFDC2626) else Color(0xFF2563EB),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text("Baru", color = Color(0xFF2563EB), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(text = content, color = Color(0xFF0F172A), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showNotificationsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Tutup", color = Color.White)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // --- AI RECOMMENDATION DIALOG ---
    if (showAiRecommendDialog) {
        AlertDialog(
            onDismissRequest = { showAiRecommendDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🤖", fontSize = 22.sp)
                    Column {
                        Text("Asisten AI Rekomendasi Kost", color = Color(0xFF0F172A), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Powered by Gemini 3.5 Flash", color = Color(0xFF2563EB), fontSize = 11.sp)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Tulis kriteria kost impian Anda atau pilih opsi cepat:", color = Color(0xFF64748B), fontSize = 12.sp)

                    // Quick Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickChips = listOf(
                            "🏠 Dekat Pusat Kota & Wifi",
                            "💰 Budget di bawah 1.5 Juta",
                            "🚿 Kamar Mandi Dalam & AC",
                            "🎓 Kost tenang untuk WFH/Kuliah"
                        )
                        quickChips.forEach { chip ->
                            SuggestionChip(
                                onClick = { aiPromptInput = chip.substringAfter(" ") },
                                label = { Text(chip, fontSize = 11.sp, color = Color(0xFF2563EB)) },
                                colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Color(0xFFEFF6FF))
                            )
                        }
                    }

                    OutlinedTextField(
                        value = aiPromptInput,
                        onValueChange = { aiPromptInput = it },
                        placeholder = { Text("Contoh: Cari kost dekat Kuningan harga 1 juta fasilitas Wifi", color = Color(0xFF94A3B8)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF2563EB),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            if (aiPromptInput.isNotBlank()) {
                                isGeneratingAiRecommend = true
                                viewModel.getAiRecommendations(aiPromptInput) { result ->
                                    aiRecommendResultText = result
                                    isGeneratingAiRecommend = false
                                }
                            }
                        },
                        enabled = !isGeneratingAiRecommend && aiPromptInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isGeneratingAiRecommend) {
                            AppCircularProgressIndicator(size = 18.dp, strokeWidth = 2.dp, primaryColor = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Menganalisis Kost...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rekomendasikan Kost (AI)")
                        }
                    }

                    if (aiRecommendResultText.isNotBlank()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(aiRecommendResultText, color = Color(0xFF0F172A), fontSize = 12.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAiRecommendDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Tutup", color = Color.White)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // --- CUSTOM MODERN HEADER (PERFECTLY ALIGNED) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onNavigateTo(Screen.Profile) }
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UserAvatar(
                    user = currentUser,
                    name = currentUser?.name ?: "Penyewa",
                    size = 44.dp,
                    fontSize = 18.sp
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Halo, Penyewa!", color = Color(0xFF64748B), fontSize = 12.sp)
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Profil",
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = currentUser?.name ?: "Penyewa",
                        color = Color(0xFF0F172A),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = { showOnlyFavorites = !showOnlyFavorites }) {
                    Icon(
                        imageVector = if (showOnlyFavorites) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorit",
                        tint = if (showOnlyFavorites) Color(0xFFEF4444) else Color(0xFF64748B)
                    )
                }

                Box {
                    IconButton(onClick = { 
                        showNotificationsDialog = true 
                        if (currentUser != null) {
                            prefs.edit().putInt("last_read_notifications_${currentUser!!.id}", notifications.size).apply()
                            lastReadNotificationCount = notifications.size
                        }
                    }) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifikasi", tint = Color(0xFF64748B))
                    }
                    if (notifications.size > lastReadNotificationCount) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFFEF4444), CircleShape)
                                .align(Alignment.TopEnd)
                                .offset(x = (-4).dp, y = 4.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.logout() },
                    modifier = Modifier.testTag("logout_button")
                ) {
                    Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color(0xFF64748B))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cari area, nama kost...", color = Color(0xFF64748B)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF2563EB)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color(0xFF2563EB),
                unfocusedBorderColor = Color(0xFFE2E8F0),
                focusedTextColor = Color(0xFF0F172A),
                unfocusedTextColor = Color(0xFF0F172A)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("kost_search_input")
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // GPS Location Detection Panel (Keren & Smooth) - Now scrolls with the list!
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (sortByDistance) Color(0xFFEFF6FF) else Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (sortByDistance) Color(0xFF2563EB) else Color(0xFFE2E8F0),
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "GPS Lokasi",
                                    tint = if (sortByDistance) Color(0xFF2563EB) else Color(0xFF64748B),
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = "Lokasi GPS: $userLocationName",
                                        color = Color(0xFF0F172A),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = String.format(Locale.US, "Koordinat: %.5f, %.5f (Akurasi Tinggi)", userLat, userLng),
                                        color = Color(0xFF64748B),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Switch(
                                checked = sortByDistance,
                                onCheckedChange = { sortByDistance = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF2563EB),
                                    uncheckedThumbColor = Color(0xFF94A3B8),
                                    uncheckedTrackColor = Color(0xFFE2E8F0)
                                )
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        Divider(color = Color(0xFFE2E8F0))
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (sortByDistance) "✓ Pengurutan jarak terdekat aktif" else "Pengurutan jarak tidak aktif",
                                color = if (sortByDistance) Color(0xFF2563EB) else Color(0xFF64748B),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp))
                                    .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(8.dp))
                                    .clickable { showGpsCalibrationDialog = true }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(12.dp))
                                    Text("Kalibrasi Jarak", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showOnlyFavorites) "Kost Favorit Anda" else "Pilihan Kost Untukmu",
                        color = Color(0xFF0F172A),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("${sortedKosts.size} kost tersedia", color = Color(0xFF2563EB), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        
            if (sortedKosts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showOnlyFavorites) "Belum ada kost favorit yang ditambahkan" else "Tidak ada kost yang cocok dengan filter",
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(sortedKosts) { kost ->
                    // Calculate rating
                    val kostReviews = reviews.filter { it.kostId == kost.id && !it.isHidden }
                    val avgRating = if (kostReviews.isNotEmpty()) kostReviews.map { it.rating }.average() else 4.8

                    val cardModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                        with(sharedTransitionScope) {
                            Modifier
                                .fillMaxWidth()
                                .sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "kost_card_${kost.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope
                                )
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                .clickable { onNavigateTo(Screen.TenantKostDetail(kost.id)) }
                        }
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                            .clickable { onNavigateTo(Screen.TenantKostDetail(kost.id)) }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = cardModifier
                    ) {
                        Column {
                            Box(modifier = Modifier.height(160.dp)) {
                                val imageModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                                    with(sharedTransitionScope) {
                                        Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                            .sharedElement(
                                                state = rememberSharedContentState(key = "kost_image_${kost.id}"),
                                                animatedVisibilityScope = animatedVisibilityScope
                                            )
                                    }
                                } else {
                                    Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                }

                                AsyncImage(
                                    model = kost.imageUrls,
                                    contentDescription = kost.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = imageModifier
                                )
                                // Price Badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(12.dp)
                                        .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${formatRupiah(kost.pricePerMonth)}/bln",
                                        color = Color(0xFF2563EB),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                // Room vacancy badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                        .background(
                                            if (kost.availableRooms > 0) Color(0xFF2563EB) else Color(0xFFDC2626),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (kost.availableRooms > 0) "${kost.availableRooms} Kamar Sisa" else "Penuh",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }

                                // Elegant Heart Favorite Icon (Floating Top-Left)
                                val isFavorited = favoritedKostIds.contains(kost.id)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                        .size(36.dp)
                                        .background(Color.White.copy(alpha = 0.9f), CircleShape)
                                        .clickable { viewModel.toggleFavorite(kost.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFavorited) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorit",
                                        tint = if (isFavorited) Color(0xFFEF4444) else Color(0xFF64748B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val titleModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                                        with(sharedTransitionScope) {
                                            Modifier
                                                .weight(1f)
                                                .sharedBounds(
                                                    sharedContentState = rememberSharedContentState(key = "kost_title_${kost.id}"),
                                                    animatedVisibilityScope = animatedVisibilityScope
                                                )
                                        }
                                    } else {
                                        Modifier.weight(1f)
                                    }

                                    Text(
                                        text = kost.name,
                                        color = Color(0xFF0F172A),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = titleModifier
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(String.format(Locale.US, "%.1f", avgRating), color = Color(0xFF0F172A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(kost.address, color = Color(0xFF64748B), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    val dist = getDistance(userLat, userLng, kost.lat, kost.lng)
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFEFF6FF), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "📍 %.1f km", dist),
                                            color = Color(0xFF2563EB),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Facilities tags
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    kost.facilities.split(",").take(3).forEach { fac ->
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFFEFF6FF), RoundedCornerShape(6.dp))
                                                .border(0.5.dp, Color(0xFFBFDBFE), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(fac.trim(), color = Color(0xFF2563EB), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TenantBookingsView(viewModel: AppViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val myBookings = bookings.filter { it.tenantId == currentUser?.id }

    var bookingToPay by remember { mutableStateOf<Booking?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text("Daftar Booking Saya", color = Color(0xFF0F172A), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Pantau status penyewaan dan lakukan pembayaran", color = Color(0xFF64748B), fontSize = 13.sp)

        Spacer(modifier = Modifier.height(16.dp))

        if (myBookings.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Belum ada riwayat booking", color = Color(0xFF64748B))
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(myBookings) { booking ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(booking.kostName, color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Box(
                                    modifier = Modifier
                                        .background(
                                            when (booking.status) {
                                                "CONFIRMED" -> Color(0xFFEFF6FF)
                                                "PENDING" -> Color(0xFFFEF3C7)
                                                else -> Color(0xFFFEE2E2)
                                            },
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = when (booking.status) {
                                            "CONFIRMED" -> "Terkonfirmasi"
                                            "PENDING" -> "Menunggu Pembayaran"
                                            else -> "Dibatalkan"
                                        },
                                        color = when (booking.status) {
                                            "CONFIRMED" -> Color(0xFF2563EB)
                                            "PENDING" -> Color(0xFFD97706)
                                            else -> Color(0xFFEF4444)
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Divider(color = Color(0xFFE2E8F0))

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Status Bayar", color = Color(0xFF64748B), fontSize = 12.sp)
                                    Text(
                                        text = if (booking.paymentStatus == "PAID") "Lunas (Dompet)" else "Belum Bayar",
                                        color = if (booking.paymentStatus == "PAID") Color(0xFF2563EB) else Color(0xFFEF4444),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Total Tagihan", color = Color(0xFF64748B), fontSize = 12.sp)
                                    Text(formatRupiah(booking.totalAmount), color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (booking.status == "PENDING" && booking.paymentStatus == "PENDING") {
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.cancelBooking(booking.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Batalkan", color = Color.White)
                                    }
                                    Button(
                                        onClick = { bookingToPay = booking },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Bayar Sekarang", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (bookingToPay != null) {
        val b = bookingToPay!!
        var selectedMethodTab by remember { mutableStateOf(0) } // 0: Dompet, 1: QRIS, 2: Bank Transfer
        var pinInput by remember { mutableStateOf("") }
        var isPayingSimulation by remember { mutableStateOf(false) }
        var paymentStepMsg by remember { mutableStateOf("") }
        var selectedBank by remember { mutableStateOf("BCA") }
        val scope = rememberCoroutineScope()

        AlertDialog(
            onDismissRequest = { if (!isPayingSimulation) bookingToPay = null },
            title = {
                Column {
                    Text("Pilih Metode Pembayaran", color = Color(0xFF0F172A), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Tagihan Sewa Kamar Kost: ${b.kostName}", color = Color(0xFF64748B), fontSize = 12.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Summary billing
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Biaya Sewa", color = Color(0xFF64748B), fontSize = 12.sp)
                                Text(formatRupiah(b.totalAmount - 7000.0), color = Color(0xFF0F172A), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Biaya Aplikasi & Layanan", color = Color(0xFF64748B), fontSize = 12.sp)
                                Text("Rp 5.000", color = Color(0xFF0F172A), fontSize = 12.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Biaya Transaksi", color = Color(0xFF64748B), fontSize = 12.sp)
                                Text("Rp 2.000", color = Color(0xFF0F172A), fontSize = 12.sp)
                            }
                            Divider(color = Color(0xFFE2E8F0))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Tagihan", color = Color(0xFF2563EB), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(formatRupiah(b.totalAmount), color = Color(0xFF2563EB), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Payment Tabs Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("E-Dompet", "QRIS", "Transfer VA").forEachIndexed { index, title ->
                            val isSel = selectedMethodTab == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Color(0xFF2563EB) else Color(0xFFF1F5F9))
                                    .border(1.dp, if (isSel) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                    .clickable { if (!isPayingSimulation) selectedMethodTab = index }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(title, color = if (isSel) Color.White else Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Tab Contents
                    when (selectedMethodTab) {
                        0 -> { // Dompet AppKos Pay
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("SALDO DOMPET APPKOS PAY", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Saldo Tersedia", color = Color(0xFF64748B), fontSize = 12.sp)
                                        Text(formatRupiah(currentUser?.walletBalance ?: 0.0), color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                    
                                    val hasEnough = (currentUser?.walletBalance ?: 0.0) >= b.totalAmount
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (hasEnough) Color(0xFFEFF6FF) else Color(0xFFFEE2E2),
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (hasEnough) "Saldo Cukup" else "Kurang Saldo",
                                            color = if (hasEnough) Color(0xFF2563EB) else Color(0xFFEF4444),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if ((currentUser?.walletBalance ?: 0.0) >= b.totalAmount) {
                                    // PIN Verification field
                                    OutlinedTextField(
                                        value = pinInput,
                                        onValueChange = { if (it.length <= 6 && it.all { char -> char.isDigit() }) pinInput = it },
                                        label = { Text("Masukkan 6-Digit PIN Transaksi", color = Color(0xFF64748B)) },
                                        placeholder = { Text("Contoh: 123456", color = Color(0xFF94A3B8)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color(0xFF0F172A),
                                            unfocusedTextColor = Color(0xFF0F172A),
                                            focusedBorderColor = Color(0xFF2563EB),
                                            unfocusedBorderColor = Color(0xFFCBD5E1)
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                                      Button(
                                        onClick = {
                                            if (pinInput.length < 6) {
                                                viewModel.showMessage("PIN harus berisi 6 digit angka!")
                                                return@Button
                                            }
                                            isPayingSimulation = true
                                            scope.launch {
                                                paymentStepMsg = "Memverifikasi PIN keamanan..."
                                                kotlinx.coroutines.delay(600)
                                                paymentStepMsg = "Melakukan debet aman saldo dompet..."
                                                kotlinx.coroutines.delay(600)
                                                paymentStepMsg = "Pembayaran Berhasil!"
                                                viewModel.payBookingWithMethod(b.id, "DOMPET")
                                                isPayingSimulation = false
                                                bookingToPay = null
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = !isPayingSimulation
                                    ) {
                                        if (isPayingSimulation) {
                                            AppCircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp, primaryColor = Color.White)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(paymentStepMsg, color = Color.White)
                                        } else {
                                            Text("Bayar via Dompet Sekarang", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Text(
                                        "Saldo AppKos Pay Anda tidak cukup. Silakan gunakan metode QRIS atau Transfer Bank, atau isi saldo di tab Dompet.",
                                        color = Color(0xFFEF4444),
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        1 -> { // QRIS
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("PINDAI KODE QRIS BERIKUT", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                
                                Box(
                                    modifier = Modifier
                                        .size(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .border(2.dp, Color(0xFF2563EB), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Custom drawn high contrast QR structure
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        // Quick QR block drawings
                                        drawRect(Color.Black, Offset(0f, 0f), Size(40f, 40f))
                                        drawRect(Color.White, Offset(10f, 10f), Size(20f, 20f))
                                        drawRect(Color.Black, Offset(15f, 15f), Size(10f, 10f))

                                        drawRect(Color.Black, Offset(size.width - 40f, 0f), Size(40f, 40f))
                                        drawRect(Color.White, Offset(size.width - 30f, 10f), Size(20f, 20f))
                                        drawRect(Color.Black, Offset(size.width - 25f, 15f), Size(10f, 10f))

                                        drawRect(Color.Black, Offset(0f, size.height - 40f), Size(40f, 40f))
                                        drawRect(Color.White, Offset(10f, size.height - 30f), Size(20f, 20f))
                                        drawRect(Color.Black, Offset(15f, size.height - 25f), Size(10f, 10f))

                                        // Random matrix simulated blocks
                                        drawRect(Color.Black, Offset(60f, 20f), Size(15f, 15f))
                                        drawRect(Color.Black, Offset(80f, 5f), Size(25f, 15f))
                                        drawRect(Color.Black, Offset(20f, 60f), Size(15f, 25f))
                                        drawRect(Color.Black, Offset(50f, 50f), Size(40f, 40f))
                                        drawRect(Color.Black, Offset(100f, 80f), Size(25f, 25f))
                                        drawRect(Color.Black, Offset(110f, 30f), Size(15f, 35f))
                                        drawRect(Color.Black, Offset(50f, 100f), Size(35f, 15f))
                                        drawRect(Color.Black, Offset(10f, 100f), Size(15f, 15f))
                                    }
                                    
                                    if (isPayingSimulation) {
                                        // Scanning laser overlay
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(2.dp)
                                                .background(Color(0xFF2563EB))
                                                .align(Alignment.Center)
                                        )
                                    }
                                }
                                
                                Text("QRIS Interaktif Berlisensi Bank Indonesia", color = Color(0xFF64748B), fontSize = 10.sp)

                                Button(
                                    onClick = {
                                        isPayingSimulation = true
                                        scope.launch {
                                            paymentStepMsg = "Melakukan inisialisasi QRIS..."
                                            kotlinx.coroutines.delay(500)
                                            paymentStepMsg = "Memindai visual kode QR..."
                                            kotlinx.coroutines.delay(600)
                                            paymentStepMsg = "Menunggu konfirmasi m-banking..."
                                            kotlinx.coroutines.delay(500)
                                            paymentStepMsg = "Pembayaran QRIS Berhasil!"
                                            viewModel.payBookingWithMethod(b.id, "QRIS")
                                            isPayingSimulation = false
                                            bookingToPay = null
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !isPayingSimulation
                                ) {
                                    if (isPayingSimulation) {
                                        AppCircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp, primaryColor = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(paymentStepMsg, color = Color.White)
                                    } else {
                                        Text("Bayar dengan QRIS", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        2 -> { // Bank Transfer VA
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("PILIH BANK TRANSFER", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                
                                // Bank selection cards
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("BCA", "Mandiri", "BNI", "BRI").forEach { bank ->
                                        val isSelectedBank = selectedBank == bank
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelectedBank) Color(0xFFEFF6FF) else Color(0xFFF8FAFC))
                                                .border(1.dp, if (isSelectedBank) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                                .clickable { if (!isPayingSimulation) selectedBank = bank }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(bank, color = if (isSelectedBank) Color(0xFF2563EB) else Color(0xFF0F172A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                val vaNumber = when (selectedBank) {
                                    "BCA" -> "80777" + b.id + "203102"
                                    "Mandiri" -> "89022" + b.id + "183021"
                                    "BNI" -> "82121" + b.id + "903821"
                                    else -> "80121" + b.id + "472891"
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text("NOMOR VIRTUAL ACCOUNT (VA)", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("No. Rekening VA $selectedBank", color = Color(0xFF64748B), fontSize = 10.sp)
                                        Text(vaNumber, color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFEFF6FF), RoundedCornerShape(6.dp))
                                            .clickable {
                                                viewModel.showMessage("Nomor VA $selectedBank disalin ke clipboard!")
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Salin VA", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Text("PETUNJUK TRANSFER:", color = Color(0xFF0F172A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "1. Buka aplikasi M-Banking atau datang ke ATM terdekat.\n" +
                                    "2. Pilih menu Transfer -> Virtual Account / Billing.\n" +
                                    "3. Masukkan nomor VA di atas.\n" +
                                    "4. Pastikan nominal transfer SAMA PERSIS dengan Total Tagihan.\n" +
                                    "5. Transaksi Anda akan diverifikasi otomatis.",
                                    color = Color(0xFF64748B),
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )

                                Button(
                                    onClick = {
                                        isPayingSimulation = true
                                        scope.launch {
                                            paymentStepMsg = "Mencari data VA di bank..."
                                            kotlinx.coroutines.delay(500)
                                            paymentStepMsg = "Mencocokkan nominal billing..."
                                            kotlinx.coroutines.delay(500)
                                            paymentStepMsg = "Sinkronisasi transfer antar-bank..."
                                            kotlinx.coroutines.delay(600)
                                            paymentStepMsg = "Transfer Selesai & Diterima!"
                                            viewModel.payBookingWithMethod(b.id, "VA_$selectedBank")
                                            isPayingSimulation = false
                                            bookingToPay = null
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !isPayingSimulation
                                ) {
                                    if (isPayingSimulation) {
                                        AppCircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp, primaryColor = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(paymentStepMsg, color = Color.White)
                                    } else {
                                        Text("Konfirmasi Transfer", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { bookingToPay = null },
                    enabled = !isPayingSimulation
                ) {
                    Text("Batal", color = Color(0xFF64748B))
                }
            },
            containerColor = Color.White
        )
    }
}

@Composable
fun TenantWalletView(viewModel: AppViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val topups by viewModel.topups.collectAsState()
    val myTopUps = topups.filter { it.userId == currentUser?.id }

    var topUpAmountStr by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("QRIS Admin") }

    val presetAmounts = listOf(50000, 100000, 200000, 500000)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        // Balance Card styled like a Premium Virtual Debit Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, Color(0xFFBFDBFE), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(Color(0xFF1E40AF), Color(0xFF2563EB), Color(0xFF1D4ED8))
                        )
                    )
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AppKost Premium Pay", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("NFC ACTIVE", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }

                Spacer(modifier = Modifier.height(18.dp))

                // EMV Smart Chip
                Box(
                    modifier = Modifier
                        .size(38.dp, 26.dp)
                        .background(Color(0xFFF59E0B), RoundedCornerShape(6.dp))
                        .border(1.dp, Color(0xFFD97706), RoundedCornerShape(6.dp))
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text("SALDO DOMPET", color = Color(0xFFBFDBFE), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                Text(
                    text = formatRupiah(currentUser?.walletBalance ?: 0.0),
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NO. REK: 108${(currentUser?.id ?: 9).toString().padStart(5, '0')}",
                        color = Color(0xFFBFDBFE),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = (currentUser?.name ?: "Penyewa").uppercase(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(18.dp))

            // Top Up Form
            Text("Isi Saldo (Top Up)", color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = topUpAmountStr,
                        onValueChange = { topUpAmountStr = it },
                        label = { Text("Nominal Top Up (Rp)", color = Color(0xFF64748B)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF2563EB),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Preset amount chips with auto highlight
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetAmounts.forEach { amount ->
                            val isPresetSel = topUpAmountStr == amount.toString()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isPresetSel) Color(0xFF2563EB) else Color(0xFFF1F5F9))
                                    .border(1.dp, if (isPresetSel) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                    .clickable {
                                        topUpAmountStr = amount.toString()
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Rp${amount / 1000}k",
                                    color = if (isPresetSel) Color.White else Color(0xFF0F172A),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Metode Pembayaran", color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    val methods = listOf("QRIS Admin", "Transfer Bank Mandiri")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        methods.forEach { method ->
                            val isSel = selectedMethod == method
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Color(0xFF2563EB) else Color(0xFFF1F5F9))
                                    .border(1.dp, if (isSel) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                    .clickable { selectedMethod = method }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(method, color = if (isSel) Color.White else Color(0xFF0F172A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val amt = topUpAmountStr.toDoubleOrNull()
                            if (amt == null || amt < 10000.0) {
                                viewModel.showMessage("Nominal top up minimal Rp10.000")
                                return@Button
                            }
                            viewModel.requestTopUp(amt, selectedMethod)
                            topUpAmountStr = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ajukan Top Up", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Riwayat Top Up", color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            if (myTopUps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Belum ada riwayat top up", color = Color(0xFF64748B))
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    myTopUps.forEach { tp ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(tp.paymentMethod, color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Ref: ${tp.referenceNumber}", color = Color(0xFF64748B), fontSize = 10.sp)
                                    val date = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(tp.timestamp))
                                    Text(date, color = Color(0xFF94A3B8), fontSize = 9.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatRupiah(tp.amount), color = Color(0xFF2563EB), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                when (tp.status) {
                                                    "SUCCESS" -> Color(0xFFEFF6FF)
                                                    "PENDING" -> Color(0xFFFEF3C7)
                                                    else -> Color(0xFFFEE2E2)
                                                },
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = when (tp.status) {
                                                "SUCCESS" -> "Berhasil"
                                                "PENDING" -> "Menunggu"
                                                else -> "Gagal"
                                            },
                                            color = when (tp.status) {
                                                "SUCCESS" -> Color(0xFF2563EB)
                                                "PENDING" -> Color(0xFFD97706)
                                                else -> Color(0xFFEF4444)
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TenantChatListView(viewModel: AppViewModel, onNavigateTo: (Screen) -> Unit) {
    val currentUser by viewModel.currentUser.collectAsState()
    val users by viewModel.users.collectAsState()
    val chats by viewModel.chats.collectAsState()
    var chatSearchQuery by remember { mutableStateOf("") }

    // Filter conversations where currentUser is sender or receiver
    val myConversations = chats.filter {
        it.senderId == currentUser?.id || it.receiverId == currentUser?.id
    }.groupBy {
        if (it.senderId == currentUser?.id) it.receiverId else it.senderId
    }.map { (otherId, msgList) ->
        val lastMsg = msgList.last()
        val otherName = if (lastMsg.senderId == currentUser?.id) lastMsg.receiverName else lastMsg.senderName
        otherId to Pair(otherName, lastMsg)
    }.filter {
        chatSearchQuery.isEmpty() || it.second.first.contains(chatSearchQuery, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text("Pesan Masuk", color = Color(0xFF0F172A), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Tanya jawab langsung & negosiasi dengan pemilik kost secara aman", color = Color(0xFF64748B), fontSize = 13.sp)

        Spacer(modifier = Modifier.height(16.dp))

        // Chat Search Bar
        OutlinedTextField(
            value = chatSearchQuery,
            onValueChange = { chatSearchQuery = it },
            placeholder = { Text("Cari percakapan...", color = Color(0xFF64748B)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF64748B)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF2563EB),
                unfocusedBorderColor = Color(0xFFCBD5E1),
                focusedTextColor = Color(0xFF0F172A),
                unfocusedTextColor = Color(0xFF0F172A)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Featured AI Assistant Banner in Chat
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigateTo(Screen.TenantChatDetail(999, "Asisten AI AppKost")) }
                .border(1.dp, Color(0xFF2563EB), RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2563EB)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🤖", fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Asisten AI AppKost", color = Color(0xFF0F172A), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFEFF6FF), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Gemini AI", color = Color(0xFF2563EB), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Tanyakan rekomendasi kost, sistem bayar, & info sewa 24/7", color = Color(0xFF64748B), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF2563EB))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (myConversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Belum ada pesan chat", color = Color(0xFF64748B), fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(myConversations) { (otherId, info) ->
                    val (name, lastMsg) = info
                    val dateStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastMsg.timestamp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateTo(Screen.TenantChatDetail(otherId, name)) }
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val otherUser = users.find { it.id == otherId }
                            Box {
                                UserAvatar(
                                    user = otherUser,
                                    name = name,
                                    size = 46.dp,
                                    fontSize = 18.sp
                                )
                                // Online Indicator dot
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(Color(0xFF10B981), CircleShape)
                                        .border(2.dp, Color.White, CircleShape)
                                        .align(Alignment.BottomEnd)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(name, color = Color(0xFF0F172A), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text(dateStr, color = Color(0xFF64748B), fontSize = 11.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = lastMsg.message,
                                    color = Color(0xFF64748B),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun TenantKostDetailView(
    viewModel: AppViewModel,
    kostId: Int,
    onNavigateTo: (Screen) -> Unit,
    onBack: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val kosts by viewModel.kosts.collectAsState()
    val reviews by viewModel.reviews.collectAsState()
    val users by viewModel.users.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val kost = kosts.find { it.id == kostId } ?: return

    val hasPaidBooking = remember(currentUser, bookings, kostId) {
        val uid = currentUser?.id ?: return@remember false
        bookings.any { b ->
            b.tenantId == uid &&
            b.kostId == kostId &&
            (b.paymentStatus == "PAID" || b.status == "CONFIRMED" || b.status == "SUCCESS" || b.status == "DISETUJUI" || b.status == "SELESAI")
        }
    }

    val hasAlreadyReviewed = remember(currentUser, reviews, kostId) {
        val uid = currentUser?.id ?: return@remember false
        reviews.any { r -> r.tenantId == uid && r.kostId == kostId }
    }

    val kostReviews = reviews.filter { it.kostId == kostId && !it.isHidden }
    val avgRating = if (kostReviews.isNotEmpty()) kostReviews.map { it.rating }.average() else 4.8

    var showBookingDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var selectedDuration by remember { mutableStateOf(1) } // months

    var isSummarizingReviews by remember { mutableStateOf(false) }
    var aiReviewSummaryText by remember { mutableStateOf("") }

    var userRating by remember { mutableStateOf(5) }
    var userComment by remember { mutableStateOf("") }

    var selectedFacilityPhotoPreview by remember { mutableStateOf<Pair<String, String>?>(null) }
    val facilityPhotosMap = remember(kost.facilityPhotos) {
        if (kost.facilityPhotos.isBlank()) emptyMap()
        else {
            kost.facilityPhotos.split("||").mapNotNull { entry ->
                val parts = entry.split(":::")
                if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
            }.toMap()
        }
    }

    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            // Hero Image Header
            Box(modifier = Modifier.height(240.dp)) {
                val detailImageModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .sharedElement(
                                state = rememberSharedContentState(key = "kost_image_${kost.id}"),
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                    }
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                }

                AsyncImage(
                    model = kost.imageUrls,
                    contentDescription = kost.name,
                    contentScale = ContentScale.Crop,
                    modifier = detailImageModifier
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                val detailTitleModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "kost_title_${kost.id}"),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                    }
                } else {
                    Modifier
                }

                Text(kost.name, color = Color(0xFF0F172A), fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = detailTitleModifier)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(kost.address, color = Color(0xFF64748B), fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Harga Sewa", color = Color(0xFF64748B), fontSize = 12.sp)
                        Text("${formatRupiah(kost.pricePerMonth)}/bulan", color = Color(0xFF2563EB), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Tersedia: ${kost.availableRooms} Kamar", color = Color(0xFF2563EB), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Divider(color = Color(0xFFE2E8F0))
                Spacer(modifier = Modifier.height(16.dp))

                // Owner Info Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val ownerUser = users.find { it.id == kost.ownerId }
                        UserAvatar(
                            user = ownerUser,
                            name = kost.ownerName,
                            size = 36.dp,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Pemilik Kost", color = Color(0xFF64748B), fontSize = 11.sp)
                            Text(kost.ownerName, color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = { onNavigateTo(Screen.TenantChatDetail(kost.ownerId, kost.ownerName)) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEFF6FF)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chat Owner", color = Color(0xFF2563EB), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("Deskripsi", color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(kost.description, color = Color(0xFF475569), fontSize = 13.sp, lineHeight = 18.sp)

                Spacer(modifier = Modifier.height(16.dp))

                Text("Fasilitas Kost", color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                val facilityList = kost.facilities.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    facilityList.forEach { fac ->
                        val photoUrl = facilityPhotosMap[fac]
                        Card(
                            colors = CardDefaults.cardColors(containerColor = if (photoUrl != null) Color(0xFFEFF6FF) else Color(0xFFF1F5F9)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (photoUrl != null) Color(0xFFBFDBFE) else Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .width(if (photoUrl != null) 115.dp else 95.dp)
                                .clickable {
                                    if (photoUrl != null) {
                                        selectedFacilityPhotoPreview = fac to photoUrl
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (photoUrl != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(65.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    ) {
                                        AsyncImage(
                                            model = photoUrl,
                                            contentDescription = fac,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(3.dp)
                                                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text("Foto", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(Color(0xFFE2E8F0), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Tune, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }

                                Text(
                                    text = fac,
                                    color = Color(0xFF0F172A),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                if (photoUrl != null) {
                                    Text(
                                        text = "Klik u/ Lihat",
                                        color = Color(0xFF2563EB),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // LOKASI KOST DETAIL CARD
                Text("Detail Lokasi Properti", color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Alamat Terverifikasi",
                                color = Color(0xFF0F172A),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = kost.address,
                            color = Color(0xFF64748B),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Divider(color = Color(0xFFE2E8F0))
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Koordinat GPS",
                                    color = Color(0xFF0F172A),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Lat: ${kost.lat}, Lng: ${kost.lng}",
                                    color = Color(0xFF2563EB),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFEFF6FF), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Terverifikasi",
                                    color = Color(0xFF2563EB),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Reviews Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ulasan Penyewa (${kostReviews.size})", color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = {
                            if (!hasPaidBooking) {
                                viewModel.showMessage("Hanya penyewa yang telah berhasil melakukan pembayaran yang dapat memberikan ulasan.")
                            } else if (hasAlreadyReviewed) {
                                viewModel.showMessage("Anda sudah memberikan ulasan untuk kost ini. Maksimal 1 ulasan per sewa kos.")
                            } else {
                                showReviewDialog = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasAlreadyReviewed) Color(0xFF94A3B8) else Color(0xFF2563EB)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (hasAlreadyReviewed) "Sudah Diulas" else "Tulis Ulasan",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (kostReviews.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            isSummarizingReviews = true
                            viewModel.summarizeKostReviewsWithAi(kostId) { summary ->
                                aiReviewSummaryText = summary
                                isSummarizingReviews = false
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2563EB)),
                        border = BorderStroke(1.dp, Color(0xFF2563EB)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        if (isSummarizingReviews) {
                            AppCircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp, primaryColor = Color(0xFF2563EB))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Sedang Menganalisis Ulasan...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("✨ Ringkasan AI Ulasan Penyewa")
                        }
                    }

                    if (aiReviewSummaryText.isNotBlank()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(10.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(aiReviewSummaryText, color = Color(0xFF1E3A8A), fontSize = 12.sp, lineHeight = 17.sp)
                            }
                        }
                    }
                }

                if (kostReviews.isEmpty()) {
                    Text("Belum ada ulasan untuk kost ini", color = Color(0xFF64748B), fontSize = 12.sp)
                } else {
                    kostReviews.forEach { review ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(review.tenantName, color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Row {
                                        repeat(review.rating) {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(review.comment, color = Color(0xFF64748B), fontSize = 12.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(80.dp)) // padding for floating buy button
            }
        }

        // Floating Book action footer
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Total Booking", color = Color(0xFF64748B), fontSize = 11.sp)
                    Text(formatRupiah(kost.pricePerMonth), color = Color(0xFF0F172A), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { showBookingDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(10.dp),
                    enabled = kost.availableRooms > 0,
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("book_now_button")
                ) {
                    Text(
                        text = if (kost.availableRooms > 0) "Ajukan Booking" else "Penuh",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Booking Checkout Sheet Dialog
        if (showBookingDialog) {
            AlertDialog(
                onDismissRequest = { showBookingDialog = false },
                title = { Text("Pilih Durasi Sewa", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Sewa kamar kost di ${kost.name}", color = Color(0xFF64748B), fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        val periods = listOf(1, 3, 6, 12)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            periods.forEach { period ->
                                val isSel = selectedDuration == period
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) Color(0xFF2563EB) else Color(0xFFF1F5F9))
                                        .border(1.dp, if (isSel) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                        .clickable { selectedDuration = period }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${period} Bln", color = if (isSel) Color.White else Color(0xFF0F172A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Divider(color = Color(0xFFE2E8F0))
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Harga Bulanan", color = Color(0xFF64748B))
                            Text(formatRupiah(kost.pricePerMonth), color = Color(0xFF0F172A))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Biaya Sewa", color = Color(0xFF64748B))
                            Text(formatRupiah(kost.pricePerMonth * selectedDuration), color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Biaya Layanan (App)", color = Color(0xFF64748B))
                            Text("Rp 5.000", color = Color(0xFF0F172A))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Biaya Transaksi", color = Color(0xFF64748B))
                            Text("Rp 2.000", color = Color(0xFF0F172A))
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.createBooking(kost.id, selectedDuration)
                            showBookingDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text("Konfirmasi Booking", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBookingDialog = false }) {
                        Text("Batal", color = Color(0xFF64748B))
                    }
                },
                containerColor = Color.White
            )
        }

        // Review Submission Dialog
        if (showReviewDialog) {
            AlertDialog(
                onDismissRequest = { showReviewDialog = false },
                title = { Text("Tulis Ulasan Kost", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Berikan rating dan ulasan Anda untuk ${kost.name}", color = Color(0xFF475569), fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..5).forEach { stars ->
                                val active = userRating >= stars
                                Icon(
                                    imageVector = if (active) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = null,
                                    tint = if (active) Color(0xFFF59E0B) else Color(0xFFCBD5E1),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable { userRating = stars }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = userComment,
                            onValueChange = { userComment = it },
                            placeholder = { Text("Tulis ulasan Anda disini...", color = Color(0xFF94A3B8)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF2563EB),
                                unfocusedBorderColor = Color(0xFFCBD5E1),
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedContainerColor = Color(0xFFF8FAFC),
                                unfocusedContainerColor = Color(0xFFF8FAFC)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (userComment.isBlank()) {
                                viewModel.showMessage("Ulasan harus diisi")
                                return@Button
                            }
                            if (!hasPaidBooking) {
                                viewModel.showMessage("Hanya penyewa yang telah berhasil melakukan pembayaran yang dapat memberikan ulasan.")
                                return@Button
                            }
                            if (hasAlreadyReviewed) {
                                viewModel.showMessage("Anda sudah memberikan ulasan untuk kost ini.")
                                return@Button
                            }
                            viewModel.submitReview(kost.id, userRating, userComment)
                            showReviewDialog = false
                            userComment = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Kirim Ulasan", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReviewDialog = false }) {
                        Text("Batal", color = Color(0xFF64748B))
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }

        // Dialog Preview Foto Fasilitas
        if (selectedFacilityPhotoPreview != null) {
            AlertDialog(
                onDismissRequest = { selectedFacilityPhotoPreview = null },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color(0xFF2563EB))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Foto Fasilitas: ${selectedFacilityPhotoPreview!!.first}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }
                },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = selectedFacilityPhotoPreview!!.second,
                                contentDescription = selectedFacilityPhotoPreview!!.first,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Foto kondisi asli fasilitas (${selectedFacilityPhotoPreview!!.first}) yang diunggah oleh pemilik kost.",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { selectedFacilityPhotoPreview = null },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Tutup", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

@Composable
fun TenantChatDetailView(
    viewModel: AppViewModel,
    otherUserId: Int,
    otherUserName: String,
    onBack: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val users by viewModel.users.collectAsState()
    val chats by viewModel.chats.collectAsState()
    
    val partnerUser = users.find { it.id == otherUserId }

    val conversation = chats.filter {
        (it.senderId == currentUser?.id && it.receiverId == otherUserId) ||
        (it.senderId == otherUserId && it.receiverId == currentUser?.id)
    }

    var messageText by remember { mutableStateOf("") }
    var reportDialogReason by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf<ChatMessage?>(null) }

    // JIT Permissions State inside Chat
    val cameraPermission by viewModel.cameraPermission.collectAsState()
    val mediaPermission by viewModel.mediaPermission.collectAsState()
    var activeJitPermissionPrompt by remember { mutableStateOf<String?>(null) } // "CAMERA" or "MEDIA"

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.updatePermission("CAMERA", "GRANTED")
            viewModel.showMessage("Kamera aktif! Silakan jepret foto dokumen / kamar kost.")
        } else {
            viewModel.updatePermission("CAMERA", "DENIED")
            viewModel.showMessage("Izin kamera ditolak.")
        }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.updatePermission("MEDIA", "GRANTED")
            viewModel.showMessage("Galeri terbuka! Pilih foto bukti transfer sewa.")
        } else {
            viewModel.updatePermission("MEDIA", "DENIED")
            viewModel.showMessage("Izin galeri ditolak.")
        }
    }

    val quickReplies = listOf(
        "Halo, apakah kamar masih tersedia?",
        "Bisa nego harga sewa bulanan?",
        "Kapan saya bisa survey lokasi?",
        "Apakah harga sudah termasuk air & listrik?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        // Chat Header (Clean White/Blue Premium Style)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF0F172A))
                }
                
                UserAvatar(
                    user = partnerUser,
                    name = otherUserName,
                    size = 38.dp,
                    fontSize = 15.sp
                )
                
                Spacer(modifier = Modifier.width(10.dp))
                
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = otherUserName,
                        color = Color(0xFF0F172A),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 1.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(Color(0xFF10B981), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Online",
                            color = Color(0xFF10B981),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Header Action Options
                IconButton(onClick = { viewModel.showMessage("Telepon Suara sedang dipersiapkan...") }) {
                    Icon(Icons.Default.Phone, contentDescription = "Call", tint = Color(0xFF64748B))
                }
                IconButton(onClick = { viewModel.showMessage("Panggilan Video akan segera hadir!") }) {
                    Icon(Icons.Default.Videocam, contentDescription = "Video Call", tint = Color(0xFF64748B))
                }
            }
        }

        // Messages List with custom Canvas grid background motif
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Elegant subtle technical blueprint/map dot motif
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dotSpacing = 28.dp.toPx()
                for (x in 0..size.width.toInt() step dotSpacing.toInt()) {
                    for (y in 0..size.height.toInt() step dotSpacing.toInt()) {
                        drawCircle(
                            color = Color(0xFFCBD5E1).copy(alpha = 0.4f),
                            radius = 2.dp.toPx(),
                            center = Offset(x.toFloat(), y.toFloat())
                        )
                    }
                }
            }

            if (conversation.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Belum Ada Percakapan",
                        color = Color(0xFF0F172A),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Ketik pesan di bawah atau gunakan template pesan cepat untuk memulai obrolan dengan pemilik kost.",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(conversation) { msg ->
                        val isMe = msg.senderId == currentUser?.id
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            if (!isMe) {
                                UserAvatar(
                                    user = partnerUser,
                                    name = otherUserName,
                                    size = 28.dp,
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .align(Alignment.Bottom)
                                        .padding(end = 8.dp, bottom = 2.dp)
                                )
                            }

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isMe) Color(0xFF2563EB) else Color.White
                                ),
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isMe) 16.dp else 2.dp,
                                    bottomEnd = if (isMe) 2.dp else 16.dp
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .border(
                                        1.dp,
                                        if (isMe) Color(0xFF2563EB) else Color(0xFFE2E8F0),
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isMe) 16.dp else 2.dp,
                                            bottomEnd = if (isMe) 2.dp else 16.dp
                                        )
                                    )
                                    .clickable {
                                        if (!isMe) {
                                            showReportDialog = msg
                                        }
                                    }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    if (!isMe) {
                                        Text(
                                            text = otherUserName,
                                            color = Color(0xFF2563EB),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(bottom = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = msg.message,
                                        color = if (isMe) Color.White else Color(0xFF0F172A),
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp
                                    )
                                    
                                    Spacer(modifier = Modifier.height(6.dp))
                                    
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val date = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp))
                                        Text(
                                            text = date,
                                            color = if (isMe) Color.White.copy(alpha = 0.8f) else Color(0xFF64748B),
                                            fontSize = 9.sp
                                        )
                                        
                                        if (isMe) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.DoneAll,
                                                contentDescription = "Read status",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.Flag,
                                                contentDescription = "Report message",
                                                tint = Color(0xFF94A3B8),
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Reply Template Chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .border(1.dp, Color(0xFFE2E8F0))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Pesan Cepat",
                    color = Color(0xFF64748B),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Icon(
                    imageVector = Icons.Default.FlashOn,
                    contentDescription = null,
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.size(12.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                quickReplies.forEach { reply ->
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFEFF6FF), RoundedCornerShape(20.dp))
                            .border(
                                width = 1.dp,
                                color = Color(0xFFBFDBFE),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable {
                                viewModel.sendMessage(otherUserId, otherUserName, reply)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = reply,
                            color = Color(0xFF2563EB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Chat Input Bar (Modern, rounded row with integrated JIT Permissions access)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(0.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFE2E8F0))
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // JIT CAMERA Trigger
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEFF6FF))
                        .border(1.dp, Color(0xFFBFDBFE), CircleShape)
                        .clickable {
                            if (cameraPermission != "GRANTED") {
                                cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                            } else {
                                viewModel.showMessage("Kamera aktif! Silakan jepret foto dokumen / kamar kost.")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Take Photo",
                        tint = if (cameraPermission == "GRANTED") Color(0xFF2563EB) else Color(0xFF64748B),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // JIT MEDIA Trigger
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEFF6FF))
                        .border(1.dp, Color(0xFFBFDBFE), CircleShape)
                        .clickable {
                            if (mediaPermission != "GRANTED") {
                                val mediaPermName = if (android.os.Build.VERSION.SDK_INT >= 33) {
                                    android.Manifest.permission.READ_MEDIA_IMAGES
                                } else {
                                    android.Manifest.permission.READ_EXTERNAL_STORAGE
                                }
                                mediaPermissionLauncher.launch(mediaPermName)
                            } else {
                                viewModel.showMessage("Galeri terbuka! Pilih foto bukti transfer sewa.")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AttachFile,
                        contentDescription = "Upload Media",
                        tint = if (mediaPermission == "GRANTED") Color(0xFF2563EB) else Color(0xFF64748B),
                        modifier = Modifier.size(20.dp)
                    )
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = { Text("Tulis pesan...", color = Color(0xFF64748B), fontSize = 13.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF2563EB),
                        unfocusedBorderColor = Color(0xFFCBD5E1),
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A)
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            color = if (messageText.isNotEmpty()) Color(0xFF2563EB) else Color(0xFFCBD5E1)
                        )
                        .testTag("send_chat_button")
                        .clickable {
                            if (messageText.isNotEmpty()) {
                                viewModel.sendMessage(otherUserId, otherUserName, messageText)
                                messageText = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Kirim",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Report Chat Message Dialog
        if (showReportDialog != null) {
            AlertDialog(
                onDismissRequest = { showReportDialog = null },
                title = { Text("Laporkan Pelanggaran?", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Pesan: \"${showReportDialog?.message}\"", color = Color(0xFF64748B), fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = reportDialogReason,
                            onValueChange = { reportDialogReason = it },
                            placeholder = { Text("Alasan (Penipuan, Spam, Sara, Judi)...", color = Color(0xFF64748B)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF2563EB),
                                unfocusedBorderColor = Color(0xFFCBD5E1),
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (reportDialogReason.isEmpty()) {
                                viewModel.showMessage("Harap isi alasan")
                                return@Button
                            }
                            viewModel.reportMessage(showReportDialog!!.id, reportDialogReason)
                            showReportDialog = null
                            reportDialogReason = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text("Laporkan", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReportDialog = null }) {
                        Text("Batal", color = Color(0xFF64748B))
                    }
                },
                containerColor = Color.White
            )
        }
    }
}
