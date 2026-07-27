package com.samuel.appkost.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.samuel.appkost.data.entity.User
import com.samuel.appkost.ui.viewmodel.AppViewModel
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val user = currentUser

    var nameState by remember(user) { mutableStateOf(user?.name ?: "") }
    var phoneState by remember(user) { mutableStateOf(user?.phone ?: "") }
    var bioState by remember(user) { mutableStateOf(user?.bio ?: "") }
    var profilePicBase64State by remember(user) { mutableStateOf<String?>(user?.profilePicBase64 ?: user?.photoUrl) }

    // Decode base64 bitmap if profilePicBase64State is raw base64 string
    val profilePicBitmap = remember(profilePicBase64State) {
        val str = profilePicBase64State
        if (!str.isNullOrEmpty() && !com.samuel.appkost.ui.components.isUrlOrFilePath(str)) {
            try {
                val cleanBase64 = if (str.contains(",")) str.substringAfter(",") else str
                val decodedBytes = Base64.decode(cleanBase64, Base64.NO_WRAP)
                BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            } catch (e: Exception) {
                try {
                    val cleanBase64 = if (str.contains(",")) str.substringAfter(",") else str
                    val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                } catch (ex: Exception) {
                    null
                }
            }
        } else {
            null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && user != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                if (inputStream != null) {
                    // 1. Save to local internal storage file for backup
                    val file = File(context.filesDir, "profile_pic_${user.id}_${System.currentTimeMillis()}.jpg")
                    val outputStream = FileOutputStream(file)
                    inputStream.copyTo(outputStream)
                    inputStream.close()
                    outputStream.close()
                    val savedFileUri = file.toURI().toString()

                    // 2. Build compressed base64 backup for persistent storage across app updates
                    val originalBitmap = BitmapFactory.decodeFile(file.absolutePath)
                    var finalPicStr = savedFileUri
                    if (originalBitmap != null) {
                        val maxSize = 350
                        val width = originalBitmap.width
                        val height = originalBitmap.height
                        val (newWidth, newHeight) = if (width > height) {
                            val ratio = height.toFloat() / width.toFloat()
                            maxSize to (maxSize * ratio).toInt()
                        } else {
                            val ratio = width.toFloat() / height.toFloat()
                            (maxSize * ratio).toInt() to maxSize
                        }
                        val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)
                        val baos = ByteArrayOutputStream()
                        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 75, baos)
                        val byteArray = baos.toByteArray()
                        val b64 = Base64.encodeToString(byteArray, Base64.NO_WRAP)
                        if (b64.isNotBlank()) {
                            finalPicStr = "data:image/jpeg;base64,$b64"
                        }
                    }

                    profilePicBase64State = finalPicStr
                    viewModel.updateSelfProfile(
                        newName = nameState,
                        newPhone = phoneState,
                        newBio = bioState,
                        newProfilePicBase64 = finalPicStr
                    )
                    viewModel.showMessage("Foto profil berhasil diperbarui!")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                viewModel.showMessage("Gagal memuat foto profil: ${e.localizedMessage}")
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color(0xFF0F172A)
                        )
                    }
                    Text(
                        text = "Profil Saya",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        if (user == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Pengguna belum masuk.", color = Color(0xFF64748B))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // HEADER CARD WITH AVATAR
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Avatar Circle
                        Box(
                            modifier = Modifier
                                .size(105.dp)
                                .clickable { galleryLauncher.launch("image/*") },
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                val currentPic = profilePicBase64State ?: user.photoUrl
                                if (!currentPic.isNullOrEmpty() && com.samuel.appkost.ui.components.isUrlOrFilePath(currentPic)) {
                                    AsyncImage(
                                        model = currentPic,
                                        contentDescription = "Foto Profil",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else if (profilePicBitmap != null) {
                                    Image(
                                        bitmap = profilePicBitmap.asImageBitmap(),
                                        contentDescription = "Foto Profil",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text(
                                        text = (user.name.ifBlank { "U" }).take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 42.sp
                                    )
                                }
                            }

                            // Camera Edit Badge
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color(0xFF2563EB), CircleShape)
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Ubah Foto",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Text(
                            text = "Ketuk untuk memilih foto profil dari galeri",
                            color = Color(0xFF2563EB),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        // Name & Role Info
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = user.name,
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                textAlign = TextAlign.Center
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified",
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = user.email,
                                    color = Color(0xFF64748B),
                                    fontSize = 13.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = when (user.role) {
                                    "ADMIN" -> Color(0xFFFEF2F2)
                                    "PEMILIK" -> Color(0xFFFFFBEB)
                                    else -> Color(0xFFEFF6FF)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when (user.role) {
                                        "ADMIN" -> Color(0xFFFCA5A5)
                                        "PEMILIK" -> Color(0xFFFCD34D)
                                        else -> Color(0xFFBFDBFE)
                                    }
                                )
                            ) {
                                Text(
                                    text = when (user.role) {
                                        "ADMIN" -> "ADMIN SISTEM"
                                        "PEMILIK" -> "PEMILIK KOST"
                                        else -> "PENYEWA KOST"
                                    },
                                    color = when (user.role) {
                                        "ADMIN" -> Color(0xFFDC2626)
                                        "PEMILIK" -> Color(0xFFD97706)
                                        else -> Color(0xFF2563EB)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // RINGKASAN DATA STATISTIK
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Saldo Dompet", color = Color(0xFF64748B), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatRupiah(user.walletBalance),
                                color = Color(0xFF2563EB),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Status Akun", color = Color(0xFF64748B), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (user.isSuspended) "Suspended" else "Aktif Terverifikasi",
                                color = if (user.isSuspended) Color(0xFFDC2626) else Color(0xFF16A34A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // DATA INFORMATION FORM CARD
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = null,
                                tint = Color(0xFF2563EB)
                            )
                            Text(
                                text = "Informasi Akun",
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        HorizontalDivider(color = Color(0xFFE2E8F0))

                        // Nama Lengkap Field
                        OutlinedTextField(
                            value = nameState,
                            onValueChange = { nameState = it },
                            label = { Text("Nama Lengkap") },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF2563EB))
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF2563EB),
                                unfocusedBorderColor = Color(0xFFCBD5E1),
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedLabelColor = Color(0xFF2563EB),
                                unfocusedLabelColor = Color(0xFF64748B)
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Email Field (Read-Only / Terkunci)
                        OutlinedTextField(
                            value = user.email,
                            onValueChange = { },
                            readOnly = true,
                            enabled = false,
                            label = { Text("Alamat Email (Terkunci)") },
                            leadingIcon = {
                                Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF94A3B8))
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Email tidak dapat diubah",
                                    tint = Color(0xFF94A3B8)
                                )
                            },
                            supportingText = {
                                Text(
                                    text = "Email terhubung ke Google Auth dan tidak dapat diubah.",
                                    color = Color(0xFF64748B),
                                    fontSize = 11.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledBorderColor = Color(0xFFE2E8F0),
                                disabledTextColor = Color(0xFF475569),
                                disabledLabelColor = Color(0xFF94A3B8),
                                disabledLeadingIconColor = Color(0xFF94A3B8),
                                disabledTrailingIconColor = Color(0xFF94A3B8)
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Nomor Telepon / WhatsApp Field
                        OutlinedTextField(
                            value = phoneState,
                            onValueChange = { phoneState = it },
                            label = { Text("Nomor Telepon / WhatsApp") },
                            placeholder = { Text("Contoh: 081234567890", color = Color(0xFF94A3B8)) },
                            leadingIcon = {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = Color(0xFF2563EB))
                            },
                            supportingText = {
                                if (phoneState.isBlank()) {
                                    Text(
                                        text = "Belum diisi. Tambahkan nomor untuk mempermudah komunikasi kost.",
                                        color = Color(0xFFD97706),
                                        fontSize = 11.sp
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF2563EB),
                                unfocusedBorderColor = Color(0xFFCBD5E1),
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedLabelColor = Color(0xFF2563EB),
                                unfocusedLabelColor = Color(0xFF64748B)
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Bio Field
                        OutlinedTextField(
                            value = bioState,
                            onValueChange = { bioState = it },
                            label = { Text("Bio / Catatan Singkat") },
                            placeholder = { Text("Tuliskan bio atau catatan Anda...", color = Color(0xFF94A3B8)) },
                            leadingIcon = {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF2563EB))
                            },
                            supportingText = {
                                if (bioState.isBlank()) {
                                    Text(
                                        text = "Belum diisi. Tulis preferensi atau catatan diri Anda.",
                                        color = Color(0xFF64748B),
                                        fontSize = 11.sp
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF2563EB),
                                unfocusedBorderColor = Color(0xFFCBD5E1),
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedLabelColor = Color(0xFF2563EB),
                                unfocusedLabelColor = Color(0xFF64748B)
                            ),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // SAVE BUTTON
                        Button(
                            onClick = {
                                if (nameState.isNotBlank()) {
                                    viewModel.updateSelfProfile(
                                        newName = nameState,
                                        newPhone = phoneState,
                                        newBio = bioState,
                                        newProfilePicBase64 = profilePicBase64State
                                    )
                                } else {
                                    viewModel.showMessage("Nama Lengkap tidak boleh kosong!")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Simpan Perubahan",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                // TEST NOTIFICATION BUTTON CARD
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color(0xFF2563EB))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Notifikasi HP Status Bar",
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = "Uji coba kirim notifikasi langsung ke status bar HP Anda.",
                            color = Color(0xFF64748B),
                            fontSize = 12.sp
                        )
                        OutlinedButton(
                            onClick = {
                                viewModel.pushNotification(
                                    "AppKost System",
                                    "Halo ${user.name}, notifikasi status bar HP Anda aktif dan berjalan lancar!"
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2563EB)),
                            border = BorderStroke(1.dp, Color(0xFF2563EB))
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tes Notifikasi Ke HP", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // ACCOUNT ACTIONS / LOGOUT CARD
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Pengaturan Akun",
                            color = Color(0xFF64748B),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedButton(
                            onClick = {
                                viewModel.logout()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                            border = BorderStroke(1.dp, Color(0xFFDC2626)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, tint = Color(0xFFDC2626))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Keluar dari Akun", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                        }
                    }
                }
            }
        }
    }
}
