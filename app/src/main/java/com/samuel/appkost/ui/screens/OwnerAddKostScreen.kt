package com.samuel.appkost.ui.screens

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.samuel.appkost.ui.components.AppCircularProgressIndicator
import com.samuel.appkost.ui.viewmodel.AppViewModel

private fun saveUriToInternalStorage(context: Context, uri: Uri): String {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return uri.toString()
        val file = java.io.File(context.filesDir, "kost_img_${System.currentTimeMillis()}_${(1000..9999).random()}.jpg")
        val outputStream = java.io.FileOutputStream(file)
        inputStream.copyTo(outputStream)
        inputStream.close()
        outputStream.close()
        file.toURI().toString()
    } catch (e: Exception) {
        uri.toString()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OwnerAddKostScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var kName by remember { mutableStateOf("") }
    var kAddress by remember { mutableStateOf("") }
    var kDesc by remember { mutableStateOf("") }
    var kPriceStr by remember { mutableStateOf("") }
    var kRoomsStr by remember { mutableStateOf("") }
    var kFacilities by remember { mutableStateOf("") }
    var kImageUrlInput by remember { mutableStateOf("") }
    var isGeneratingAiDesc by remember { mutableStateOf(false) }

    // Main property gallery images selected from phone
    val mainGalleryImages = remember { mutableStateListOf<String>() }

    // Facility photos map: Facility Name -> Photo Path / URI
    val facilityPhotosMap = remember { mutableStateMapOf<String, String>() }
    var currentTargetFacility by remember { mutableStateOf<String?>(null) }

    // Launchers for picking images from HP gallery
    val mainGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { uri ->
            val imgStr = saveUriToInternalStorage(context, uri)
            if (!mainGalleryImages.contains(imgStr)) {
                mainGalleryImages.add(imgStr)
            }
        }
    }

    val facilityPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val imgStr = saveUriToInternalStorage(context, it)
            currentTargetFacility?.let { fac ->
                facilityPhotosMap[fac] = imgStr
            }
        }
    }

    val primaryBlue = Color(0xFF2563EB)
    val lightBlueBg = Color(0xFFEFF6FF)
    val borderGray = Color(0xFFE2E8F0)
    val textDark = Color(0xFF0F172A)
    val textMuted = Color(0xFF64748B)

    val quickFacilities = listOf("AC", "WiFi", "Kamar Mandi Dalam", "Kasur", "Lemari", "Parkir Motor", "Dapur Bersama")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Daftarkan Kost Baru",
                            color = textDark,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Lengkapi data & foto fasilitas untuk penyewa",
                            color = textMuted,
                            fontSize = 12.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Kembali",
                            tint = primaryBlue
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                ),
                modifier = Modifier.shadow(2.dp)
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // CARD 1: INFORMASI PROPERTI
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, borderGray),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(lightBlueBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.HomeWork,
                                contentDescription = null,
                                tint = primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "INFORMASI PROPERTI",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryBlue,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Divider(color = borderGray, thickness = 1.dp)

                    OutlinedTextField(
                        value = kName,
                        onValueChange = { kName = it },
                        label = { Text("Nama Kost") },
                        placeholder = { Text("Contoh: Kost Executive Cilandak") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBlue,
                            unfocusedBorderColor = borderGray,
                            focusedTextColor = textDark,
                            unfocusedTextColor = textDark,
                            focusedLabelColor = primaryBlue,
                            unfocusedLabelColor = textMuted,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_kost_name_input")
                    )

                    OutlinedTextField(
                        value = kAddress,
                        onValueChange = { kAddress = it },
                        label = { Text("Alamat Lengkap") },
                        placeholder = { Text("Jl. Melati No. 12, Cilandak, Jakarta Selatan") },
                        leadingIcon = {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = primaryBlue)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBlue,
                            unfocusedBorderColor = borderGray,
                            focusedTextColor = textDark,
                            unfocusedTextColor = textDark,
                            focusedLabelColor = primaryBlue,
                            unfocusedLabelColor = textMuted,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_kost_address_input")
                    )

                    OutlinedTextField(
                        value = kDesc,
                        onValueChange = { kDesc = it },
                        label = { Text("Deskripsi Properti") },
                        placeholder = { Text("Jelaskan keunggulan, akses transportasi, dan peraturan kost...") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBlue,
                            unfocusedBorderColor = borderGray,
                            focusedTextColor = textDark,
                            unfocusedTextColor = textDark,
                            focusedLabelColor = primaryBlue,
                            unfocusedLabelColor = textMuted,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_kost_desc_input")
                    )

                    // Gemini AI Assistant Banner Button
                    Surface(
                        color = lightBlueBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = primaryBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Asisten AI Gemini",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = primaryBlue
                                    )
                                }
                                Text(
                                    text = "Buat deskripsi menarik secara otomatis dari nama & fasilitas.",
                                    fontSize = 11.sp,
                                    color = textMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val price = kPriceStr.toDoubleOrNull() ?: 0.0
                                    isGeneratingAiDesc = true
                                    viewModel.generateKostDescriptionWithAi(kName, price, kAddress, kFacilities) { generated ->
                                        kDesc = generated
                                        isGeneratingAiDesc = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (isGeneratingAiDesc) {
                                    AppCircularProgressIndicator(size = 14.dp, strokeWidth = 2.dp, primaryColor = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Proses...", fontSize = 11.sp)
                                } else {
                                    Text("Generate AI", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // CARD 2: HARGA & KAMAR
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, borderGray),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(lightBlueBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = null,
                                tint = primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "HARGA & KETERSEDIAAN KAMAR",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryBlue,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Divider(color = borderGray, thickness = 1.dp)

                    OutlinedTextField(
                        value = kPriceStr,
                        onValueChange = { kPriceStr = it },
                        label = { Text("Harga Bulanan (Rp)") },
                        placeholder = { Text("1500000") },
                        prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = primaryBlue) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBlue,
                            unfocusedBorderColor = borderGray,
                            focusedTextColor = textDark,
                            unfocusedTextColor = textDark,
                            focusedLabelColor = primaryBlue,
                            unfocusedLabelColor = textMuted,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_kost_price_input")
                    )

                    OutlinedTextField(
                        value = kRoomsStr,
                        onValueChange = { kRoomsStr = it },
                        label = { Text("Total Jumlah Kamar") },
                        placeholder = { Text("10") },
                        leadingIcon = {
                            Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = primaryBlue)
                        },
                        suffix = { Text("Kamar", color = textMuted, fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBlue,
                            unfocusedBorderColor = borderGray,
                            focusedTextColor = textDark,
                            unfocusedTextColor = textDark,
                            focusedLabelColor = primaryBlue,
                            unfocusedLabelColor = textMuted,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_kost_rooms_input")
                    )
                }
            }

            // CARD 3: FOTO PROPERTI UTAMA (UNGGAH DARI GALERI HP)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, borderGray),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(lightBlueBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Collections,
                                contentDescription = null,
                                tint = primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "FOTO PROPERTI UTAMA (GALERI HP)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryBlue,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Divider(color = borderGray, thickness = 1.dp)

                    Text(
                        text = "Pilih foto bangungan / tampak depan / lorong dari galeri smartphone Anda:",
                        fontSize = 12.sp,
                        color = textMuted
                    )

                    Button(
                        onClick = { mainGalleryLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pilih Foto Utama dari Galeri HP",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    OutlinedTextField(
                        value = kImageUrlInput,
                        onValueChange = { kImageUrlInput = it },
                        label = { Text("Atau Masukkan Link URL Foto (Opsional)") },
                        placeholder = { Text("https://images.unsplash.com/...") },
                        leadingIcon = {
                            Icon(Icons.Default.Image, contentDescription = null, tint = primaryBlue)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBlue,
                            unfocusedBorderColor = borderGray,
                            focusedTextColor = textDark,
                            unfocusedTextColor = textDark,
                            focusedLabelColor = primaryBlue,
                            unfocusedLabelColor = textMuted,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_kost_image_url_input")
                    )

                    // Display list of selected main images
                    val combinedMainImages = (mainGalleryImages + if (kImageUrlInput.isNotBlank()) listOf(kImageUrlInput) else emptyList())

                    if (combinedMainImages.isNotEmpty()) {
                        Column {
                            Text(
                                text = "Daftar Foto Properti yang Dipilih (${combinedMainImages.size}):",
                                fontSize = 11.sp,
                                color = textMuted,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(combinedMainImages) { img ->
                                    Box(
                                        modifier = Modifier
                                            .size(110.dp, 90.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.5.dp, Color(0xFFBFDBFE), RoundedCornerShape(12.dp))
                                    ) {
                                        AsyncImage(
                                            model = img,
                                            contentDescription = "Main Photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(24.dp)
                                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                                .clickable {
                                                    if (mainGalleryImages.contains(img)) {
                                                        mainGalleryImages.remove(img)
                                                    } else if (img == kImageUrlInput) {
                                                        kImageUrlInput = ""
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // CARD 4: FASILITAS & FOTO KHUSUS FASILITAS
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, borderGray),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(lightBlueBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "FASILITAS & FOTO PER FASILITAS",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryBlue,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Divider(color = borderGray, thickness = 1.dp)

                    Text(
                        text = "Pilih / Ketik Fasilitas Properti:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = textMuted
                    )

                    // Quick Chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickFacilities.forEach { tag ->
                            val isSelected = kFacilities.contains(tag, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        kFacilities = if (kFacilities.isEmpty()) tag else "$kFacilities, $tag"
                                    } else {
                                        kFacilities = kFacilities
                                            .split(",")
                                            .map { it.trim() }
                                            .filter { !it.equals(tag, ignoreCase = true) }
                                            .joinToString(", ")
                                    }
                                },
                                label = { Text(tag, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primaryBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFFF1F5F9),
                                    labelColor = textDark
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = borderGray,
                                    selectedBorderColor = primaryBlue,
                                    enabled = true,
                                    selected = isSelected
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = kFacilities,
                        onValueChange = { kFacilities = it },
                        label = { Text("Daftar Fasilitas (Pisahkan Komma)") },
                        placeholder = { Text("AC, WiFi, Kamar Mandi Dalam, Kasur, Lemari") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBlue,
                            unfocusedBorderColor = borderGray,
                            focusedTextColor = textDark,
                            unfocusedTextColor = textDark,
                            focusedLabelColor = primaryBlue,
                            unfocusedLabelColor = textMuted,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_kost_facilities_input")
                    )

                    // SECTION: FOTO KHUSUS PER FASILITAS
                    val activeFacilitiesList = kFacilities
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }

                    if (activeFacilitiesList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Divider(color = Color(0xFFE2E8F0))
                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "UNGGAH FOTO MODEL FASILITAS (UNTUK PENYEWA)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2563EB)
                            )
                        }
                        Text(
                            text = "Unggah foto kondisi asli untuk tiap fasilitas (misal foto bentuk AC, model Kasur, Kamar Mandi) agar penyewa bisa melihat langsung:",
                            fontSize = 11.sp,
                            color = textMuted,
                            lineHeight = 16.sp
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            activeFacilitiesList.forEach { fac ->
                                val existingPhoto = facilityPhotosMap[fac]

                                Surface(
                                    color = Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (existingPhoto != null) Color(0xFFBFDBFE) else borderGray),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (existingPhoto != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(54.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .border(1.dp, primaryBlue, RoundedCornerShape(8.dp))
                                                ) {
                                                    AsyncImage(
                                                        model = existingPhoto,
                                                        contentDescription = fac,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(54.dp)
                                                        .background(Color(0xFFE2E8F0), RoundedCornerShape(8.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AddAPhoto,
                                                        contentDescription = null,
                                                        tint = Color(0xFF94A3B8),
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }

                                            Column {
                                                Text(
                                                    text = fac,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = textDark
                                                )
                                                Text(
                                                    text = if (existingPhoto != null) "✓ Foto Terunggah" else "Belum ada foto",
                                                    fontSize = 10.sp,
                                                    color = if (existingPhoto != null) Color(0xFF10B981) else textMuted,
                                                    fontWeight = if (existingPhoto != null) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (existingPhoto != null) {
                                                IconButton(
                                                    onClick = { facilityPhotosMap.remove(fac) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Hapus",
                                                        tint = Color(0xFFEF4444),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    currentTargetFacility = fac
                                                    facilityPhotoLauncher.launch("image/*")
                                                },
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = primaryBlue
                                                ),
                                                border = BorderStroke(1.dp, primaryBlue),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PhotoLibrary,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (existingPhoto != null) "Ganti" else "Unggah Foto",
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

            Spacer(modifier = Modifier.height(8.dp))

            // MAIN SUBMIT BUTTON
            Button(
                onClick = {
                    val price = kPriceStr.toDoubleOrNull()
                    val rooms = kRoomsStr.toIntOrNull()
                    if (kName.isEmpty() || kAddress.isEmpty() || price == null || rooms == null) {
                        viewModel.showMessage("Harap isi kolom wajib: Nama Kost, Alamat, Harga, dan Jumlah Kamar.")
                        return@Button
                    }
                    val lat = -6.2 + (Math.random() * 0.1)
                    val lng = 106.8 + (Math.random() * 0.1)

                    // Combine all selected main images
                    val combinedMainList = (mainGalleryImages + if (kImageUrlInput.isNotBlank()) listOf(kImageUrlInput) else emptyList())
                    val finalImageUrls = if (combinedMainList.isNotEmpty()) {
                        combinedMainList.joinToString(",")
                    } else {
                        "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?q=80&w=400"
                    }

                    // Encode facility photos: "AC:::photoUri||WiFi:::photoUri"
                    val encodedFacilityPhotos = facilityPhotosMap.entries
                        .filter { it.value.isNotBlank() }
                        .joinToString("||") { "${it.key.trim()}:::${it.value.trim()}" }

                    viewModel.createKost(
                        name = kName,
                        description = kDesc,
                        address = kAddress,
                        price = price,
                        rooms = rooms,
                        facilities = kFacilities,
                        lat = lat,
                        lng = lng,
                        imageUrl = finalImageUrls,
                        facilityPhotos = encodedFacilityPhotos
                    )
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                shape = RoundedCornerShape(14.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_add_kost_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Simpan & Ajukan Properti Kost Baru",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
