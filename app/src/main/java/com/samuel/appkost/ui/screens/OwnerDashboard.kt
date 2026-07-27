package com.samuel.appkost.ui.screens

import com.samuel.appkost.ui.components.HotbarItem
import com.samuel.appkost.ui.components.ModernFloatingHotbar
import com.samuel.appkost.ui.components.AppCircularProgressIndicator
import com.samuel.appkost.ui.components.UserAvatar

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.samuel.appkost.data.entity.*
import com.samuel.appkost.ui.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboard(
    viewModel: AppViewModel,
    currentScreen: Screen,
    onNavigateTo: (Screen) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Home/Overview, 1: My Kosts, 2: Bookings, 3: Wallet, 4: Chats

    val currentUser by viewModel.currentUser.collectAsState()

    // IF NOT VERIFIED: Show Pending Verification Lock Screen
    if (currentUser?.isVerifiedOwner == false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Pending Verification",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier
                        .size(96.dp)
                        .background(Color(0xFF1E293B), CircleShape)
                        .padding(20.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Verifikasi Sedang Diproses",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Halo ${currentUser?.name}, akun Anda sebagai pemilik kost sedang ditinjau oleh Admin. Anda akan mendapatkan akses penuh setelah akun Anda terverifikasi.",
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = { viewModel.logout() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.width(200.dp)
                ) {
                    Icon(Icons.Default.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Keluar (Logout)")
                }
            }
        }
        return
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentScreen == Screen.OwnerHome) {
                ModernFloatingHotbar(
                    items = listOf(
                        HotbarItem("Mulai", Icons.Default.Dashboard),
                        HotbarItem("Kost Saya", Icons.Default.Home),
                        HotbarItem("Booking", Icons.Default.ListAlt),
                        HotbarItem("Pencairan", Icons.Default.AccountBalanceWallet),
                        HotbarItem("Chat", Icons.Default.Chat)
                    ),
                    selectedIndex = selectedTab,
                    onItemSelected = { selectedTab = it }
                )
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    if (targetState is Screen.OwnerHome) {
                        (slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)))
                            .togetherWith(slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)))
                    } else {
                        (slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)))
                            .togetherWith(slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)))
                    }
                },
                label = "OwnerScreenTransition"
            ) { screen ->
                when (screen) {
                    is Screen.OwnerHome -> {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220, delayMillis = 80)) + scaleIn(initialScale = 0.95f, animationSpec = tween(220, delayMillis = 80)))
                                    .togetherWith(fadeOut(animationSpec = tween(120)))
                            },
                            label = "OwnerTabTransition"
                        ) { tab ->
                            when (tab) {
                                0 -> OwnerHomeOverview(viewModel, onNavigateTo)
                                1 -> OwnerKostsView(viewModel, onNavigateTo)
                                2 -> OwnerBookingsView(viewModel)
                                3 -> OwnerWalletView(viewModel)
                                4 -> OwnerChatListView(viewModel, onNavigateTo)
                            }
                        }
                    }
                    is Screen.OwnerAddKost -> {
                        OwnerAddKostScreen(viewModel = viewModel, onBack = onBack)
                    }
                    is Screen.OwnerChatDetail -> {
                        OwnerChatDetailView(viewModel, screen.otherUserId, screen.otherUserName, onBack)
                    }
                    else -> {}
                }
            }

            // Floating Button Tambah Kost with icon only, placed nicely right above hotbar
            if (currentScreen is Screen.OwnerHome && selectedTab == 0) {
                FloatingActionButton(
                    onClick = { onNavigateTo(Screen.OwnerAddKost) },
                    containerColor = Color(0xFF2563EB),
                    contentColor = Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp, pressedElevation = 10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 16.dp)
                        .size(56.dp)
                        .testTag("fab_add_kost")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Tambah Kost",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OwnerHomeOverview(viewModel: AppViewModel, onNavigateTo: (Screen) -> Unit = {}) {
    val currentUser by viewModel.currentUser.collectAsState()
    val kosts by viewModel.kosts.collectAsState()
    val bookings by viewModel.bookings.collectAsState()

    val myKosts = kosts.filter { it.ownerId == currentUser?.id }
    val myBookings = bookings.filter { it.ownerId == currentUser?.id }
    val activeBookings = myBookings.filter { it.status == "CONFIRMED" }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    val notifications by viewModel.notifications.collectAsState()

    // --- EDIT PROFILE DIALOG ---
    if (showEditProfileDialog) {
        var newName by remember { mutableStateOf(currentUser?.name ?: "") }
        val currentEmail = currentUser?.email ?: ""
        var newPhone by remember { mutableStateOf(currentUser?.phone ?: "") }
        var newBio by remember { mutableStateOf(currentUser?.bio ?: "") }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = {
                Text(
                    text = "Edit Profil Anda",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Perbarui nama lengkap, nomor HP, dan bio Anda.", color = Color(0xFF94A3B8), fontSize = 12.sp)

                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nama Lengkap") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF10B981),
                            unfocusedBorderColor = Color(0xFF475569),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Color(0xFF10B981),
                            unfocusedLabelColor = Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = currentEmail,
                        onValueChange = { },
                        readOnly = true,
                        enabled = false,
                        label = { Text("Email (Terkunci)") },
                        trailingIcon = { Icon(Icons.Default.Lock, contentDescription = "Email terkunci", tint = Color(0xFF64748B)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledBorderColor = Color(0xFF334155),
                            disabledTextColor = Color(0xFFCBD5E1),
                            disabledLabelColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it },
                        label = { Text("Nomor Telepon / WhatsApp") },
                        placeholder = { Text("081234567890", color = Color(0xFF64748B)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF10B981),
                            unfocusedBorderColor = Color(0xFF475569),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Color(0xFF10B981),
                            unfocusedLabelColor = Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newBio,
                        onValueChange = { newBio = it },
                        label = { Text("Bio Singkat") },
                        placeholder = { Text("Tuliskan bio Anda...", color = Color(0xFF64748B)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF10B981),
                            unfocusedBorderColor = Color(0xFF475569),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Color(0xFF10B981),
                            unfocusedLabelColor = Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            viewModel.updateSelfProfile(newName = newName, newPhone = newPhone, newBio = newBio)
                            showEditProfileDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Batal", color = Color(0xFF94A3B8))
                }
            },
            containerColor = Color(0xFF1E293B),
            shape = RoundedCornerShape(16.dp)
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
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = Color(0xFF10B981))
                    Text(
                        text = "Notifikasi Masuk",
                        color = Color.White,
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
                            Text("Tidak ada notifikasi baru", color = Color(0xFF94A3B8), fontSize = 14.sp)
                        }
                    } else {
                        notifications.reversed().forEach { notify ->
                            val parts = notify.split("] ", limit = 2)
                            val tag = if (parts.size > 1) parts[0].removePrefix("[") else "INFO"
                            val content = if (parts.size > 1) parts[1] else notify

                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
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
                                                    if (tag == "SISTEM") Color(0xFFEF4444).copy(alpha = 0.2f) else Color(0xFF10B981).copy(alpha = 0.2f),
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = tag,
                                                color = if (tag == "SISTEM") Color(0xFFEF4444) else Color(0xFF10B981),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text("Baru", color = Color(0xFF10B981), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(text = content, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showNotificationsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Text("Tutup")
                }
            },
            containerColor = Color(0xFF1E293B),
            shape = RoundedCornerShape(16.dp)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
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
                    name = currentUser?.name ?: "Pemilik Kost",
                    size = 44.dp,
                    fontSize = 18.sp
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Dashboard Pemilik Kost", color = Color(0xFF64748B), fontSize = 12.sp)
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Profil",
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = currentUser?.name ?: "Pemilik Kost",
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
                Box {
                    IconButton(onClick = { showNotificationsDialog = true }) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifikasi", tint = Color(0xFF0F172A))
                    }
                    if (notifications.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFFEF4444), CircleShape)
                                .align(Alignment.TopEnd)
                                .offset(x = (-4).dp, y = 4.dp)
                        )
                    }
                }

                IconButton(onClick = { viewModel.logout() }) {
                    Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color(0xFF64748B))
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Balance Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Saldo Siap Dicairkan (E-Wallet)", color = Color(0xFF64748B), fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(formatRupiah(currentUser?.walletBalance ?: 0.0), color = Color(0xFF0F172A), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Pencairan dana otomatis diproses admin dalam 24 jam setelah penyewa membayar sewa.", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grid stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total Kost Saya", color = Color(0xFF64748B), fontSize = 12.sp)
                    Text("${myKosts.size}", color = Color(0xFF0F172A), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("${myKosts.filter { it.isApproved }.size} disetujui admin", color = Color(0xFF2563EB), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Penyewa Aktif", color = Color(0xFF64748B), fontSize = 12.sp)
                    Text("${activeBookings.size}", color = Color(0xFF0F172A), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("${myBookings.filter { it.status == "PENDING" }.size} pending tagihan", color = Color(0xFFD97706), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("Aktivitas Terbaru", color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(10.dp))

        if (myBookings.isEmpty()) {
            Text("Belum ada pengajuan booking baru", color = Color(0xFF64748B), fontSize = 13.sp)
        } else {
            myBookings.take(3).forEach { bk ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(bk.tenantName, color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(bk.kostName, color = Color(0xFF64748B), fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    if (bk.status == "CONFIRMED") Color(0xFFEFF6FF) else Color(0xFFFEF3C7),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                if (bk.status == "CONFIRMED") "Sukses" else "Menunggu",
                                color = if (bk.status == "CONFIRMED") Color(0xFF2563EB) else Color(0xFFD97706),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerKostsView(viewModel: AppViewModel, onNavigateTo: (Screen) -> Unit = {}) {
    val currentUser by viewModel.currentUser.collectAsState()
    val kosts by viewModel.kosts.collectAsState()
    val myKosts = kosts.filter { it.ownerId == currentUser?.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Daftar Properti Kost", color = Color(0xFF0F172A), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Kelola properti sewaan Anda yang terdaftar", color = Color(0xFF64748B), fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (myKosts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada kost terdaftar.", color = Color(0xFF64748B))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(myKosts) { kost ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    ) {
                        Column {
                            Box(modifier = Modifier.height(140.dp)) {
                                AsyncImage(
                                    model = kost.imageUrls,
                                    contentDescription = kost.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                )
                                // Approval Status Badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                        .background(
                                            when {
                                                kost.isApproved -> Color(0xFF2563EB)
                                                kost.isRejected -> Color(0xFFEF4444)
                                                else -> Color(0xFFD97706)
                                            },
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = when {
                                            kost.isApproved -> "Aktif (Approved)"
                                            kost.isRejected -> "Ditolak Admin"
                                            else -> "Pending Review"
                                        },
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(kost.name, color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(kost.address, color = Color(0xFF64748B), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Harga Sewa: ${formatRupiah(kost.pricePerMonth)}/bln", color = Color(0xFF2563EB), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Sisa Kamar: ${kost.availableRooms} / ${kost.roomCount} Kamar", color = Color(0xFF0F172A), fontSize = 11.sp)

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { viewModel.deleteKost(kost.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color(0xFFEF4444))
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
fun OwnerBookingsView(viewModel: AppViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val myBookings = bookings.filter { it.ownerId == currentUser?.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text("Booking Masuk", color = Color(0xFF0F172A), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Daftar pesanan kamar kost dari penyewa", color = Color(0xFF64748B), fontSize = 12.sp)

        Spacer(modifier = Modifier.height(16.dp))

        if (myBookings.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada pemesanan masuk", color = Color(0xFF64748B))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(myBookings) { booking ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(booking.tenantName, color = Color(0xFF0F172A), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text(booking.kostName, color = Color(0xFF64748B), fontSize = 12.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .background(
                                            when (booking.status) {
                                                "CONFIRMED" -> Color(0xFFEFF6FF)
                                                "PENDING" -> Color(0xFFFEF3C7)
                                                else -> Color(0xFFFEE2E2)
                                            },
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = when (booking.status) {
                                            "CONFIRMED" -> "Selesai"
                                            "PENDING" -> "Menunggu Bayar"
                                            else -> "Dibatalkan"
                                        },
                                        color = when (booking.status) {
                                            "CONFIRMED" -> Color(0xFF2563EB)
                                            "PENDING" -> Color(0xFFD97706)
                                            else -> Color(0xFFEF4444)
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Divider(color = Color(0xFFE2E8F0))
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    val start = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(booking.startDate))
                                    Text("Tanggal Mulai", color = Color(0xFF64748B), fontSize = 10.sp)
                                    Text(start, color = Color(0xFF0F172A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Harga Total", color = Color(0xFF64748B), fontSize = 10.sp)
                                    Text(formatRupiah(booking.totalAmount), color = Color(0xFF2563EB), fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
fun OwnerWalletView(viewModel: AppViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val transactions by viewModel.transactions.collectAsState()

    val myPayoutLogs = transactions.filter { it.userId == currentUser?.id || it.notes.contains("disburse", ignoreCase = true) }

    var withdrawAmountStr by remember { mutableStateOf("") }
    val presetWithdrawalAmounts = listOf(100000, 250000, 500000, 1000000)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        // Balance Card styled like a Premium Owner Business Virtual Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF1E1E2F))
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
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AppKost Business Card", color = Color(0xFF10B981), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("BUSINESS ACTIVE", color = Color(0xFF10B981).copy(alpha = 0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }

                Spacer(modifier = Modifier.height(18.dp))

                // EMV Smart Chip
                Box(
                    modifier = Modifier
                        .size(38.dp, 26.dp)
                        .background(Color(0xFFEAB308), RoundedCornerShape(6.dp))
                        .border(1.dp, Color(0xFFCA8A04), RoundedCornerShape(6.dp))
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text("SALDO DOMPET PEMILIK", color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                Text(
                    text = formatRupiah(currentUser?.walletBalance ?: 0.0),
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text("Sewa terkumpul akan tertahan 24 jam sebelum cair ke saldo ini.", color = Color(0xFF64748B), fontSize = 10.sp)

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NO. REK: 109${(currentUser?.id ?: 5).toString().padStart(5, '0')}",
                        color = Color(0xFF94A3B8),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = (currentUser?.name ?: "Pemilik Kost").uppercase(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text("Ajukan Penarikan Dana (Withdrawal)", color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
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
                    value = withdrawAmountStr,
                    onValueChange = { withdrawAmountStr = it },
                    label = { Text("Nominal Penarikan (Rp)", color = Color(0xFF64748B)) },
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

                // Preset amount chips for quick withdraw selection with highlight
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetWithdrawalAmounts.forEach { amount ->
                        val isPresetSel = withdrawAmountStr == amount.toString()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isPresetSel) Color(0xFF2563EB) else Color(0xFFF1F5F9))
                                .border(1.dp, if (isPresetSel) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                .clickable {
                                    withdrawAmountStr = amount.toString()
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val textStr = if (amount >= 1000000) "Rp${amount / 1000000}jt" else "Rp${amount / 1000}k"
                            Text(
                                text = textStr,
                                color = if (isPresetSel) Color.White else Color(0xFF475569),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        val amt = withdrawAmountStr.toDoubleOrNull()
                        if (amt == null || amt < 50000.0) {
                            viewModel.showMessage("Nominal penarikan minimal Rp50.000")
                            return@Button
                        }
                        if (currentUser!!.walletBalance < amt) {
                            viewModel.showMessage("Saldo Anda tidak mencukupi")
                            return@Button
                        }
                        viewModel.requestWithdrawal(amt)
                        withdrawAmountStr = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tarik Dana", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text("Riwayat Saldo", color = Color(0xFF0F172A), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        if (myPayoutLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada riwayat transaksi", color = Color(0xFF64748B))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(myPayoutLogs) { tx ->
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
                                Text(tx.notes, color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                val date = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(tx.timestamp))
                                Text(date, color = Color(0xFF64748B), fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (tx.type == "WITHDRAWAL") "-${formatRupiah(tx.amount)}" else "+${formatRupiah(tx.amount)}",
                                    color = if (tx.type == "WITHDRAWAL") Color(0xFFEF4444) else Color(0xFF2563EB),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (tx.status == "SUCCESS") Color(0xFFEFF6FF) else Color(0xFFFEF3C7),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (tx.status == "SUCCESS") "Sukses" else "Menunggu",
                                        color = if (tx.status == "SUCCESS") Color(0xFF2563EB) else Color(0xFFD97706),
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

@Composable
fun OwnerChatListView(viewModel: AppViewModel, onNavigateTo: (Screen) -> Unit) {
    val currentUser by viewModel.currentUser.collectAsState()
    val users by viewModel.users.collectAsState()
    val chats by viewModel.chats.collectAsState()

    val conversations = chats.filter {
        it.senderId == currentUser?.id || it.receiverId == currentUser?.id
    }.groupBy {
        if (it.senderId == currentUser?.id) it.receiverId else it.senderId
    }.map { (otherId, msgList) ->
        val lastMsg = msgList.last()
        val otherName = if (lastMsg.senderId == currentUser?.id) lastMsg.receiverName else lastMsg.senderName
        otherId to Pair(otherName, lastMsg)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text("Pesan Chat Tenant", color = Color(0xFF0F172A), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Hubungi calon penyewa kost Anda", color = Color(0xFF64748B), fontSize = 12.sp)

        Spacer(modifier = Modifier.height(16.dp))

        if (conversations.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada chat masuk", color = Color(0xFF64748B))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(conversations) { (otherId, info) ->
                    val (name, lastMsg) = info
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .clickable { onNavigateTo(Screen.OwnerChatDetail(otherId, name)) }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val otherUser = users.find { it.id == otherId }
                            UserAvatar(
                                user = otherUser,
                                name = name,
                                size = 42.dp,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(lastMsg.message, color = Color(0xFF64748B), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color(0xFF94A3B8))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerChatDetailView(
    viewModel: AppViewModel,
    otherUserId: Int,
    otherUserName: String,
    onBack: () -> Unit
) {
    // Reuses the identical message layouts for consistent and flawless user interaction.
    TenantChatDetailView(viewModel, otherUserId, otherUserName, onBack)
}
