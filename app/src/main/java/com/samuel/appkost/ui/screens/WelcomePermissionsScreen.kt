package com.samuel.appkost.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.appkost.ui.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomePermissionsScreen(
    viewModel: AppViewModel,
    onContinue: () -> Unit
) {
    val locationPerm by viewModel.locationPermission.collectAsState()
    val cameraPerm by viewModel.cameraPermission.collectAsState()
    val mediaPerm by viewModel.mediaPermission.collectAsState()
    val notifPerm by viewModel.notificationPermission.collectAsState()
    val biometricPerm by viewModel.biometricPermission.collectAsState()
    val isGpsActive by viewModel.isGpsActive.collectAsState()

    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Real Android System Permission Launchers (Android 13-15 compatible)
    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineGranted = results[android.Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = results[android.Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            viewModel.updatePermission("LOCATION", "GRANTED")
            viewModel.showMessage("Izin Lokasi Presisi diizinkan!")
        } else {
            viewModel.updatePermission("LOCATION", "DENIED")
            viewModel.showMessage("Izin Lokasi Presisi ditolak.")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.updatePermission("CAMERA", "GRANTED")
            viewModel.showMessage("Izin Kamera diizinkan!")
        } else {
            viewModel.updatePermission("CAMERA", "DENIED")
            viewModel.showMessage("Izin Kamera ditolak.")
        }
    }

    val mediaPermissionToRequest = if (android.os.Build.VERSION.SDK_INT >= 33) {
        android.Manifest.permission.READ_MEDIA_IMAGES
    } else {
        android.Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val mediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.updatePermission("MEDIA", "GRANTED")
            viewModel.showMessage("Izin Galeri Foto diizinkan!")
        } else {
            viewModel.updatePermission("MEDIA", "DENIED")
            viewModel.showMessage("Izin Galeri Foto ditolak.")
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.updatePermission("NOTIFICATION", "GRANTED")
            viewModel.showMessage("Izin Notifikasi diizinkan!")
        } else {
            viewModel.updatePermission("NOTIFICATION", "DENIED")
            viewModel.showMessage("Izin Notifikasi ditolak.")
        }
    }

    // Sync State with current physical Android OS permissions on display
    LaunchedEffect(Unit) {
        val fineLocationGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        val coarseLocationGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        if (fineLocationGranted || coarseLocationGranted) {
            viewModel.updatePermission("LOCATION", "GRANTED")
        }

        val cameraGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (cameraGranted) {
            viewModel.updatePermission("CAMERA", "GRANTED")
        }

        val mediaGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            mediaPermissionToRequest
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (mediaGranted) {
            viewModel.updatePermission("MEDIA", "GRANTED")
        }

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            val notificationGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (notificationGranted) {
                viewModel.updatePermission("NOTIFICATION", "GRANTED")
            }
        } else {
            viewModel.updatePermission("NOTIFICATION", "GRANTED")
        }

        val biometricGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.USE_BIOMETRIC
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (biometricGranted) {
            viewModel.updatePermission("BIOMETRIC", "GRANTED")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A),
                        Color(0xFF1E1B4B),
                        Color(0xFF0B0F19)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Logo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color(0xFF10B981).copy(alpha = 0.15f), CircleShape)
                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Security",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Selamat Datang di KostApp",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Aplikasi Cari & Sewa Kost Terbaik Khusus Wilayah Sumatera.\nHarap aktifkan izin di bawah untuk kelancaran & keamanan transaksi Anda.",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            // Permissions list (with explanation cards)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "IZIN YANG DIBUTUHKAN:",
                    color = Color(0xFF10B981),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )

                // 1. LOCATION (ACCESS_FINE_LOCATION)
                PermissionExplanationRow(
                    title = "Akses Lokasi Presisi (Penting)",
                    benefit = "Mencari kos terdekat di Sumatera, mengukur jarak real-time, & menampilkan rute perjalanan ke properti kost.",
                    icon = Icons.Default.LocationOn,
                    status = locationPerm,
                    gpsStatus = if (!isGpsActive && locationPerm == "GRANTED") "GPS MATI" else null,
                    onClick = {
                        locationLauncher.launch(
                            arrayOf(
                                android.Manifest.permission.ACCESS_FINE_LOCATION,
                                android.Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                )

                // 2. CAMERA (CAMERA)
                PermissionExplanationRow(
                    title = "Akses Kamera (Just-in-Time)",
                    benefit = "Mengambil foto profil baru secara langsung, memfoto bukti transfer pembayaran sewa, & memfoto kondisi kamar kost.",
                    icon = Icons.Default.CameraAlt,
                    status = cameraPerm,
                    onClick = {
                        cameraLauncher.launch(android.Manifest.permission.CAMERA)
                    }
                )

                // 3. STORAGE/MEDIA (READ_MEDIA_IMAGES)
                PermissionExplanationRow(
                    title = "Galeri Foto & Media (Just-in-Time)",
                    benefit = "Memilih gambar dari album galeri ponsel untuk mengunggah berkas identitas (KTP), foto profil, & dokumen sewa.",
                    icon = Icons.Default.PhotoLibrary,
                    status = mediaPerm,
                    onClick = {
                        mediaLauncher.launch(mediaPermissionToRequest)
                    }
                )

                // 4. NOTIFICATIONS (POST_NOTIFICATIONS)
                PermissionExplanationRow(
                    title = "Layanan Notifikasi Real-time",
                    benefit = "Menerima pengingat jatuh tempo sewa, balasan pesan chat dari pemilik kost, & bukti konfirmasi pemesanan sukses.",
                    icon = Icons.Default.NotificationsActive,
                    status = notifPerm,
                    onClick = {
                        if (android.os.Build.VERSION.SDK_INT >= 33) {
                            notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.updatePermission("NOTIFICATION", "GRANTED")
                            viewModel.showMessage("Notifikasi aktif!")
                        }
                    }
                )

                // 5. BIOMETRICS (USE_BIOMETRIC)
                PermissionExplanationRow(
                    title = "Keamanan Biometrik (Opsional)",
                    benefit = "Melindungi login akun & mengonfirmasi transaksi penarikan saldo dompet menggunakan sidik jari/sensor wajah.",
                    icon = Icons.Default.Fingerprint,
                    status = biometricPerm,
                    onClick = {
                        viewModel.updatePermission("BIOMETRIC", "GRANTED")
                        viewModel.showMessage("Keamanan Biometrik Berhasil Diaktifkan!")
                    }
                )
            }

            // Bottom CTA Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = {
                        if (locationPerm != "GRANTED") {
                            viewModel.showMessage("Izin Lokasi sangat disarankan untuk memulai pencarian kost!")
                        }
                        viewModel.setFirstLaunch(false)
                        onContinue()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("welcome_permissions_continue_button")
                ) {
                    Text(
                        text = if (locationPerm == "GRANTED") "Mulai Jelajahi KostApp" else "Lanjutkan dengan Batasan",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionExplanationRow(
    title: String,
    benefit: String,
    icon: ImageVector,
    status: String,
    gpsStatus: String? = null,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF10B981).copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Badges for states
                    if (gpsStatus != null) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFEF4444).copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(gpsStatus, color = Color(0xFFEF4444), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = when (status) {
                                        "GRANTED" -> Color(0xFF10B981).copy(alpha = 0.15f)
                                        "DENIED" -> Color(0xFFEF4444).copy(alpha = 0.15f)
                                        "PERMANENTLY_DENIED" -> Color(0xFFF59E0B).copy(alpha = 0.15f)
                                        else -> Color(0xFF475569)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = when (status) {
                                        "GRANTED" -> Color(0xFF10B981).copy(alpha = 0.4f)
                                        "DENIED" -> Color(0xFFEF4444).copy(alpha = 0.4f)
                                        "PERMANENTLY_DENIED" -> Color(0xFFF59E0B).copy(alpha = 0.4f)
                                        else -> Color(0xFF475569)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = when (status) {
                                    "GRANTED" -> "AKTIF"
                                    "DENIED" -> "DITOLAK"
                                    "PERMANENTLY_DENIED" -> "BLOCKED"
                                    else -> "MINTA"
                                },
                                color = when (status) {
                                    "GRANTED" -> Color(0xFF10B981)
                                    "DENIED" -> Color(0xFFEF4444)
                                    "PERMANENTLY_DENIED" -> Color(0xFFF59E0B)
                                    else -> Color(0xFF94A3B8)
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = benefit,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}
