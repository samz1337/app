package com.samuel.appkost.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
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
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboard(
    viewModel: AppViewModel,
    currentScreen: Screen,
    onNavigateTo: (Screen) -> Unit,
    onBack: () -> Unit
) {
    // Left navigation or tab index:
    // 0: Stats, 1: Users, 2: Owners, 3: Kosts, 4: Bookings, 5: Payments, 6: Payouts, 7: TopUps, 8: Settings, 9: Chats, 10: Reviews, 11: Notifications, 12: Audit Logs
    var selectedMenu by remember { mutableStateOf(0) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()

    val menuList = listOf(
        Triple("Dashboard", Icons.Default.Dashboard, 0),
        Triple("Manajemen User", Icons.Default.Person, 1),
        Triple("Verifikasi Pemilik", Icons.Default.VerifiedUser, 2),
        Triple("Persetujuan Kost", Icons.Default.Home, 3),
        Triple("Booking Tenant", Icons.Default.Book, 4),
        Triple("Laporan Keuangan", Icons.Default.Payments, 5),
        Triple("Pencairan Dana", Icons.Default.AccountBalanceWallet, 6),
        Triple("Konfirmasi TopUp", Icons.Default.AddCard, 7),
        Triple("Aduan Obrolan", Icons.Default.Forum, 8),
        Triple("Moderasi Ulasan", Icons.Default.RateReview, 9),
        Triple("Kirim Notifikasi", Icons.Default.Notifications, 10),
        Triple("Pengaturan Sistem", Icons.Default.Settings, 11),
        Triple("Audit Log Aktivitas", Icons.Default.History, 12)
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF1E293B),
                modifier = Modifier.width(280.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    // Header Logo
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 24.dp)
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("ADMIN PANEL", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("AppKost Mobile Console", color = Color(0xFF94A3B8), fontSize = 11.sp)
                        }
                    }

                    Divider(color = Color(0xFF334155), modifier = Modifier.padding(bottom = 16.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(menuList) { (title, icon, index) ->
                            val isSelected = selectedMenu == index
                            NavigationDrawerItem(
                                icon = { Icon(icon, contentDescription = null, tint = if (isSelected) Color.White else Color(0xFF94A3B8)) },
                                label = { Text(title, color = if (isSelected) Color.White else Color(0xFF94A3B8), fontSize = 13.sp) },
                                selected = isSelected,
                                onClick = {
                                    selectedMenu = index
                                    scope.launch { drawerState.close() }
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = Color(0xFF10B981),
                                    unselectedContainerColor = Color.Transparent
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Divider(color = Color(0xFF334155), modifier = Modifier.padding(vertical = 16.dp))

                    // Logged in admin row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(currentUser?.name ?: "Admin", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Role: Super Admin", color = Color(0xFF10B981), fontSize = 10.sp)
                        }
                        IconButton(onClick = { viewModel.logout() }) {
                            Icon(Icons.Default.Logout, contentDescription = "Keluar", tint = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = menuList.find { it.third == selectedMenu }?.first ?: "Admin Dashboard",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu Sidebar", tint = Color.White)
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.logout() }) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F172A))
                )
            },
            containerColor = Color(0xFF0F172A)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = selectedMenu,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                            .togetherWith(fadeOut(animationSpec = tween(120)))
                    },
                    label = "AdminMenuTransition"
                ) { menu ->
                    when (menu) {
                        0 -> AdminStatsView(viewModel)
                        1 -> AdminUsersView(viewModel)
                        2 -> AdminOwnersView(viewModel)
                        3 -> AdminKostsView(viewModel)
                        4 -> AdminBookingsView(viewModel)
                        5 -> AdminPaymentsView(viewModel)
                        6 -> AdminPayoutsView(viewModel)
                        7 -> AdminTopUpsView(viewModel)
                        8 -> AdminChatsView(viewModel)
                        9 -> AdminReviewsView(viewModel)
                        10 -> AdminNotificationsView(viewModel)
                        11 -> AdminSettingsView(viewModel)
                        12 -> AdminAuditLogsView(viewModel)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 0. ADMIN DASHBOARD CORE METRICS & CUSTOM VECTOR GRAPHS
// ----------------------------------------------------
@Composable
fun AdminStatsView(viewModel: AppViewModel) {
    val users by viewModel.users.collectAsState()
    val kosts by viewModel.kosts.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val transactions by viewModel.transactions.collectAsState()

    val totalUsers = users.size
    val totalOwners = users.count { it.role == "PEMILIK" }
    val totalKosts = kosts.size
    val totalBookings = bookings.size
    val totalTransactions = transactions.size

    // Dynamic calculations from real payments
    val successTx = transactions.filter { it.status == "SUCCESS" }
    val totalRevenue = successTx.sumOf { it.amount }
    val commissionRate = viewModel.systemSettings.value.commissionRate / 100.0
    val totalCommision = successTx.filter { it.type == "BOOKING_PAYMENT" }.sumOf { it.commissionAmount }
    val heldFunds = transactions.filter { it.payoutStatus == "PENDING" && it.status == "SUCCESS" }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Stats grid
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Total User", "$totalUsers", Color(0xFF3B82F6), modifier = Modifier.weight(1f))
                StatCard("Pemilik Kost", "$totalOwners", Color(0xFF10B981), modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Total Kost", "$totalKosts", Color(0xFFF59E0B), modifier = Modifier.weight(1f))
                StatCard("Total Booking", "$totalBookings", Color(0xFF8B5CF6), modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Pendapatan Bruto", formatRupiah(totalRevenue), Color(0xFF10B981), modifier = Modifier.weight(1.2f))
                StatCard("Komisi Admin", formatRupiah(totalCommision), Color(0xFFEC4899), modifier = Modifier.weight(1f))
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total Saldo Mengendap (Held Funds)", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    Text(formatRupiah(heldFunds), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Dana penyewa disimpan sementara dan akan disalurkan otomatis ke pemilik kost setelah 24 jam.", color = Color(0xFF10B981), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        // --- GRAPH 1: LINE CHART (PENDAPATAN KOMISI) ---
        Text("Grafik Pertumbuhan Komisi", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            Box(modifier = Modifier.padding(20.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height

                    // Gridlines
                    for (i in 1..4) {
                        val y = (height / 5) * i
                        drawLine(Color(0xFF334155), Offset(0f, y), Offset(width, y), strokeWidth = 1f)
                    }

                    // Mock data points
                    val data = listOf(0.1f, 0.25f, 0.2f, 0.45f, 0.6f, 0.55f, 0.85f, 1.0f)
                    val spacing = width / (data.size - 1)

                    val path = Path()
                    val fillPath = Path()

                    data.forEachIndexed { i, point ->
                        val xCoord = spacing * i
                        val yCoord = height - (height * point)

                        if (i == 0) {
                            path.moveTo(xCoord, yCoord)
                            fillPath.moveTo(xCoord, height)
                            fillPath.lineTo(xCoord, yCoord)
                        } else {
                            path.lineTo(xCoord, yCoord)
                            fillPath.lineTo(xCoord, yCoord)
                        }

                        if (i == data.size - 1) {
                            fillPath.lineTo(xCoord, height)
                            fillPath.close()
                        }
                        // dot
                        drawCircle(Color(0xFF10B981), radius = 6f, center = Offset(xCoord, yCoord))
                    }

                    // Draw area fill gradient
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(listOf(Color(0xFF10B981).copy(alpha = 0.3f), Color.Transparent))
                    )
                    // Draw Line
                    drawPath(path = path, color = Color(0xFF10B981), style = Stroke(width = 6f))
                }
            }
        }

        // --- GRAPH 2: BAR CHART (BOOKINGS PER WEEK) ---
        Text("Frekuensi Booking Mingguan", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Box(modifier = Modifier.padding(20.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    val barCount = 7
                    val barWidth = 40f
                    val spacing = (width - (barWidth * barCount)) / (barCount + 1)

                    val heights = listOf(0.3f, 0.5f, 0.2f, 0.8f, 0.7f, 0.4f, 0.9f)

                    for (i in 0 until barCount) {
                        val x = spacing + (i * (barWidth + spacing))
                        val barH = height * heights[i]
                        val y = height - barH

                        drawRect(
                            color = Color(0xFF3B82F6),
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barH)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, accentColor: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(modifier = Modifier.size(6.dp).background(accentColor, CircleShape))
            Spacer(modifier = Modifier.height(8.dp))
            Text(label, color = Color(0xFF94A3B8), fontSize = 12.sp)
            Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ----------------------------------------------------
// 1. MANAJEMEN USER
// ----------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUsersView(viewModel: AppViewModel) {
    val users by viewModel.users.collectAsState()
    var searchStr by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("ALL") }

    val filtered = users.filter { u ->
        (selectedRole == "ALL" || u.role == selectedRole) &&
        (searchStr.isEmpty() || u.name.contains(searchStr, ignoreCase = true) || u.email.contains(searchStr, ignoreCase = true))
    }

    var editingUser by remember { mutableStateOf<User?>(null) }
    var userToDelete by remember { mutableStateOf<User?>(null) }
    var editName by remember { mutableStateOf("") }
    var editEmail by remember { mutableStateOf("") }
    var editRole by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = searchStr,
            onValueChange = { searchStr = it },
            placeholder = { Text("Cari nama/email user...", color = Color(0xFF94A3B8)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF94A3B8)) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Role selectors
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val roles = listOf("ALL", "PENYEWA", "PEMILIK", "ADMIN")
            roles.forEach { r ->
                val active = selectedRole == r
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(0xFF10B981) else Color(0xFF1E293B))
                        .clickable { selectedRole = r }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(r, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered) { u ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(u.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFF334155), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(u.role, color = Color(0xFFCBD5E1), fontSize = 9.sp)
                                }
                            }
                            Text(u.email, color = Color(0xFF94A3B8), fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(if (u.isSuspended) Color(0xFFEF4444) else Color(0xFF10B981), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (u.isSuspended) "Suspended (Blocked)" else "Aktif", color = Color.White, fontSize = 11.sp)
                            }
                        }

                        Row {
                            IconButton(onClick = {
                                editingUser = u
                                editName = u.name
                                editEmail = u.email
                                editRole = u.role
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.White)
                            }
                            if (u.isSuspended) {
                                IconButton(onClick = { viewModel.activateUser(u.id) }) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Aktifkan", tint = Color(0xFF10B981))
                                }
                            } else {
                                IconButton(onClick = { viewModel.suspendUser(u.id) }) {
                                    Icon(Icons.Default.Block, contentDescription = "Suspend", tint = Color(0xFFEF4444))
                                }
                            }
                            IconButton(onClick = { userToDelete = u }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color(0xFFEF4444))
                            }
                        }
                    }
                }
            }
        }

        // Delete Confirmation Dialog
        if (userToDelete != null) {
            AlertDialog(
                onDismissRequest = { userToDelete = null },
                title = { Text("Hapus User Permanen?", color = Color.White) },
                text = {
                    Text(
                        "Apakah Anda yakin ingin menghapus ${userToDelete?.name} (${userToDelete?.email})? Data akan dihapus secara permanen dari server Firebase dan database lokal.",
                        color = Color(0xFFCBD5E1)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            userToDelete?.let { viewModel.deleteUser(it.id) }
                            userToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text("Hapus Permanen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { userToDelete = null }) {
                        Text("Batal", color = Color(0xFF94A3B8))
                    }
                },
                containerColor = Color(0xFF1E293B)
            )
        }

        // Edit User Dialog
        if (editingUser != null) {
            AlertDialog(
                onDismissRequest = { editingUser = null },
                title = { Text("Edit Detail User", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Nama") },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editEmail,
                            onValueChange = { editEmail = it },
                            label = { Text("Email") },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.editUser(editingUser!!.id, editName, editEmail, editRole)
                            editingUser = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Text("Simpan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingUser = null }) {
                        Text("Batal")
                    }
                },
                containerColor = Color(0xFF1E293B)
            )
        }
    }
}

// ----------------------------------------------------
// 2. VERIFIKASI PEMILIK KOST
// ----------------------------------------------------
@Composable
fun AdminOwnersView(viewModel: AppViewModel) {
    val users by viewModel.users.collectAsState()
    val owners = users.filter { it.role == "PEMILIK" }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Daftar Pemilik Kost", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Verifikasi kelengkapan pemilik kost untuk menerbitkan properti", color = Color(0xFF94A3B8), fontSize = 12.sp)

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(owners) { owner ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(owner.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(owner.email, color = Color(0xFF94A3B8), fontSize = 12.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (owner.isVerifiedOwner) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFF59E0B).copy(alpha = 0.2f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    if (owner.isVerifiedOwner) "Terverifikasi" else "Pending Review",
                                    color = if (owner.isVerifiedOwner) Color(0xFF10B981) else Color(0xFFF59E0B),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (!owner.isVerifiedOwner) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.verifyOwner(owner.id, false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Tolak", color = Color.White)
                                }
                                Button(
                                    onClick = { viewModel.verifyOwner(owner.id, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Verifikasi Manual", color = Color.White)
                                }
                            }
                        } else {
                            Button(
                                onClick = { viewModel.verifyOwner(owner.id, false) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cabut Verifikasi", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 3. PERSETUJUAN KOST (APPROVE/REJECT LISTINGS)
// ----------------------------------------------------
@Composable
fun AdminKostsView(viewModel: AppViewModel) {
    val kosts by viewModel.kosts.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Persetujuan Kost Baru", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Daftar properti yang menunggu verifikasi penerbitan", color = Color(0xFF94A3B8), fontSize = 12.sp)

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(kosts) { kost ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                    Column {
                        AsyncImage(
                            model = kost.imageUrls,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        )
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(kost.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Alamat: ${kost.address}", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            Text("Pemilik: ${kost.ownerName}", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            Text("Harga: ${formatRupiah(kost.pricePerMonth)}/bulan", color = Color(0xFF10B981), fontSize = 13.sp, fontWeight = FontWeight.Bold)

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!kost.isApproved) {
                                    Button(
                                        onClick = { viewModel.approveKost(kost.id, false) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Reject")
                                    }
                                    Button(
                                        onClick = { viewModel.approveKost(kost.id, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Approve")
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.deleteKost(kost.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Hapus Kost", color = Color.White)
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

// ----------------------------------------------------
// 4. BOOKINGS DIRECTORY
// ----------------------------------------------------
@Composable
fun AdminBookingsView(viewModel: AppViewModel) {
    val bookings by viewModel.bookings.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Seluruh Booking Penyewa", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(bookings) { booking ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(booking.kostName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(booking.status, color = if (booking.status == "CONFIRMED") Color(0xFF10B981) else Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                        }
                        Text("Penyewa: ${booking.tenantName} (ID: ${booking.tenantId})", color = Color(0xFF94A3B8), fontSize = 12.sp)
                        Text("Total Biaya: ${formatRupiah(booking.totalAmount)}", color = Color(0xFF10B981), fontSize = 12.sp, fontWeight = FontWeight.Bold)

                        if (booking.status == "PENDING") {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.cancelBooking(booking.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Batalkan Booking")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 5. LAPORAN KEUANGAN (PAYMENTS LOGS & FORMATTED SIMULATORS)
// ----------------------------------------------------
@Composable
fun AdminPaymentsView(viewModel: AppViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    var showExportOverlay by remember { mutableStateOf(false) }
    var mockFormat by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Laporan Keuangan", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Semua riwayat transaksi di platform", color = Color(0xFF94A3B8), fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        mockFormat = "PDF"
                        showExportOverlay = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        mockFormat = "EXCEL"
                        showExportOverlay = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Excel", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(transactions) { tx ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(tx.notes.ifEmpty { tx.type }, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("User: ${tx.userName} (ID: ${tx.userId})", color = Color(0xFF94A3B8), fontSize = 11.sp)
                            val date = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(tx.timestamp))
                            Text(date, color = Color(0xFF64748B), fontSize = 9.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatRupiah(tx.amount), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (tx.status == "SUCCESS") Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFF59E0B).copy(alpha = 0.2f),
                                        RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(tx.status, color = if (tx.status == "SUCCESS") Color(0xFF10B981) else Color(0xFFF59E0B), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Export Excel/PDF Pop-up modal
        if (showExportOverlay) {
            AlertDialog(
                onDismissRequest = { showExportOverlay = false },
                title = { Text("Export Laporan Berhasil", color = Color.White) },
                text = {
                    Column {
                        Text("Dokumen LAPORAN_TRANSAKSI_PLATFORM.$mockFormat sedang diunduh ke ponsel Anda.", color = Color(0xFF94A3B8))
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Format: $mockFormat", color = Color.White, fontWeight = FontWeight.Bold)
                                Text("Total Transaksi: ${transactions.size}", color = Color.White)
                                Text("Total Volume: ${formatRupiah(transactions.sumOf { it.amount })}", color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { showExportOverlay = false }) {
                        Text("Tutup")
                    }
                },
                containerColor = Color(0xFF1E293B)
            )
        }
    }
}

// ----------------------------------------------------
// 6. PENCAIRAN DANA (DISBURSEMENT WORKFLOWS & COUNTER)
// ----------------------------------------------------
@Composable
fun AdminPayoutsView(viewModel: AppViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    val payoutRequests = transactions.filter { it.payoutStatus == "PENDING" && it.status == "SUCCESS" }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Pencairan Saldo & Dana Tertahan", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Daftar dana sewa tertahan (24 Jam) atau permintaan penarikan saldo pemilik", color = Color(0xFF94A3B8), fontSize = 12.sp)

        Spacer(modifier = Modifier.height(16.dp))

        if (payoutRequests.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Seluruh pencairan dana terselesaikan", color = Color(0xFF94A3B8))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(payoutRequests) { tx ->
                    val isWithdrawal = tx.type == "WITHDRAWAL"
                    val currentTime = System.currentTimeMillis()
                    val canRelease = currentTime >= tx.payoutTime

                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(if (isWithdrawal) "Permintaan Penarikan" else "Dana Sewa Tertahan", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("Penerima: ${tx.userName} (ID: ${tx.userId})", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                                Text(formatRupiah(tx.amount), color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Divider(color = Color(0xFF334155))
                            Spacer(modifier = Modifier.height(10.dp))

                            if (isWithdrawal) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.approveWithdrawal(tx.id, false) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Tolak")
                                    }
                                    Button(
                                        onClick = { viewModel.approveWithdrawal(tx.id, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Setujui")
                                    }
                                }
                            } else {
                                Text(
                                    text = if (canRelease) "Status: Siap dicairkan otomatis" else "Tertahan hingga: 24 jam sejak sewa",
                                    color = if (canRelease) Color(0xFF10B981) else Color(0xFFF59E0B),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { viewModel.releasePayoutManually(tx.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Cairkan Manual")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 7. KONFIRMASI TOP UP
// ----------------------------------------------------
@Composable
fun AdminTopUpsView(viewModel: AppViewModel) {
    val topups by viewModel.topups.collectAsState()
    val pending = topups.filter { it.status == "PENDING" }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Persetujuan Top Up Saldo", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Konfirmasi pengiriman dana penyewa ke admin", color = Color(0xFF94A3B8), fontSize = 12.sp)

        Spacer(modifier = Modifier.height(16.dp))

        if (pending.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Tidak ada top up pending", color = Color(0xFF94A3B8))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(pending) { tp ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(tp.userName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text("Metode: ${tp.paymentMethod}", color = Color(0xFF94A3B8), fontSize = 12.sp)
                                    Text("Ref: ${tp.referenceNumber}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                                Text(formatRupiah(tp.amount), color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.approveTopUp(tp.id, false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Tolak")
                                }
                                Button(
                                    onClick = { viewModel.approveTopUp(tp.id, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Verifikasi & Approve")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 8. ADUAN OBROLAN CHAT
// ----------------------------------------------------
@Composable
fun AdminChatsView(viewModel: AppViewModel) {
    val chats by viewModel.chats.collectAsState()
    val reported = chats.filter { it.isReported }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Laporan Penyalahgunaan Obrolan", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        if (reported.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Tidak ada aduan chat masuk", color = Color(0xFF94A3B8))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(reported) { msg ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Dilaporkan oleh: ${msg.receiverName}", color = Color(0xFFEF4444), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Alasan: ${msg.reportReason}", color = Color.White, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF334155))) {
                                Text(
                                    text = "Pengirim (${msg.senderName}): \"${msg.message}\"",
                                    color = Color.White,
                                    modifier = Modifier.padding(12.dp),
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.suspendUser(msg.senderId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Suspend Pelaku")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 9. MODERASI REVIEW
// ----------------------------------------------------
@Composable
fun AdminReviewsView(viewModel: AppViewModel) {
    val reviews by viewModel.reviews.collectAsState()
    val reportedReviews = reviews.filter { it.isReported }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Moderasi Ulasan Penyewa", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        if (reportedReviews.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Tidak ada aduan ulasan", color = Color(0xFF94A3B8))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(reportedReviews) { rv ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Kost: ${rv.kostName}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Penyewa: ${rv.tenantName}", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            Text("Rating: ${rv.rating} Bintang", color = Color(0xFFF59E0B), fontSize = 12.sp)
                            Text("Isi: \"${rv.comment}\"", color = Color.White, fontSize = 13.sp)

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.hideReview(rv.id, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Sembunyikan")
                                }
                                Button(
                                    onClick = { viewModel.deleteReview(rv.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Hapus Permanen")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 10. NOTIFIKASI SENDER
// ----------------------------------------------------
@Composable
fun AdminNotificationsView(viewModel: AppViewModel) {
    var recipientType by remember { mutableStateOf("ALL_USERS") }
    var specificIdStr by remember { mutableStateOf("") }
    var notifTitle by remember { mutableStateOf("") }
    var notifContent by remember { mutableStateOf("") }

    val notifications by viewModel.notifications.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Kirim Push & Pengumuman", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pilih Penerima", color = Color.White, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val types = listOf("ALL_USERS", "ALL_OWNERS", "SPECIFIC")
                    types.forEach { t ->
                        val active = recipientType == t
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) Color(0xFF10B981) else Color(0xFF334155))
                                .clickable { recipientType = t }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(t, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (recipientType == "SPECIFIC") {
                    OutlinedTextField(
                        value = specificIdStr,
                        onValueChange = { specificIdStr = it },
                        label = { Text("User ID Penerima") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notifTitle,
                    onValueChange = { notifTitle = it },
                    label = { Text("Judul Notifikasi/Email") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notifContent,
                    onValueChange = { notifContent = it },
                    label = { Text("Konten Isi Pesan") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (notifTitle.isEmpty() || notifContent.isEmpty()) {
                            viewModel.showMessage("Judul dan isi harus diisi")
                            return@Button
                        }
                        viewModel.sendNotification(
                            recipientType,
                            specificIdStr.toIntOrNull(),
                            notifTitle,
                            notifContent
                        )
                        notifTitle = ""
                        notifContent = ""
                        specificIdStr = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Kirim Push & Email", fontWeight = FontWeight.Bold)
                }
            }
        }

        Text("Log Pengiriman Notifikasi", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        notifications.reversed().forEach { notif ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                Text(notif, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
        }
    }
}

// ----------------------------------------------------
// 11. PENGATURAN SISTEM
// ----------------------------------------------------
@Composable
fun AdminSettingsView(viewModel: AppViewModel) {
    val settings by viewModel.systemSettings.collectAsState()

    var appName by remember { mutableStateOf(settings.appName) }
    var phone by remember { mutableStateOf(settings.contactPhone) }
    var email by remember { mutableStateOf(settings.contactEmail) }
    var bank by remember { mutableStateOf(settings.adminBankAccount) }
    var commRateStr by remember { mutableStateOf(settings.commissionRate.toString()) }
    var holdPeriodHoursStr by remember { mutableStateOf(settings.holdPeriodHours.toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Konfigurasi Sistem Platform", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = appName,
                    onValueChange = { appName = it },
                    label = { Text("Nama Aplikasi") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor WhatsApp Admin (CS)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Kontak Support") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it },
                    label = { Text("Rekening Penampung Payout Admin") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = commRateStr,
                    onValueChange = { commRateStr = it },
                    label = { Text("Komisi Platform (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = holdPeriodHoursStr,
                    onValueChange = { holdPeriodHoursStr = it },
                    label = { Text("Lama Penahanan Dana (Jam)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val rate = commRateStr.toDoubleOrNull()
                        val hours = holdPeriodHoursStr.toIntOrNull()
                        if (rate == null || hours == null) {
                            viewModel.showMessage("Komisi dan Lama penahanan harus berformat angka valid")
                            return@Button
                        }
                        viewModel.updateSettings(appName, phone, email, bank, rate, hours)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Perbarui Pengaturan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ----------------------------------------------------
// 12. AUDIT LOGS HISTORY
// ----------------------------------------------------
@Composable
fun AdminAuditLogsView(viewModel: AppViewModel) {
    val auditLogs by viewModel.auditLogs.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Audit Log Keamanan Admin", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Mencatat seluruh aktivitas perubahan data sensitif super-admin", color = Color(0xFF94A3B8), fontSize = 12.sp)

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(auditLogs) { log ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Aktivitas: ${log.action}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            val time = SimpleDateFormat("dd MMM, HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
                            Text(time, color = Color(0xFF64748B), fontSize = 10.sp)
                        }
                        Text("Target: ${log.target}", color = Color(0xFF94A3B8), fontSize = 12.sp)
                        Text("Oleh Admin: ${log.adminName} (ID: ${log.adminId})", color = Color(0xFF10B981), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
