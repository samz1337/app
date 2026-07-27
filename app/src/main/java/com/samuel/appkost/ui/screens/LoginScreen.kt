package com.samuel.appkost.ui.screens

import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.samuel.appkost.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.samuel.appkost.ui.components.AppCircularProgressIndicator
import com.samuel.appkost.ui.viewmodel.AppViewModel
import com.samuel.appkost.utils.NotificationHelper
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AuthScreenMode {
    LOGIN,
    REGISTER,
    VERIFY_EMAIL,
    FORGOT_PASSWORD
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: AppViewModel,
    onNavigateTo: (Screen) -> Unit
) {
    var mode by remember { mutableStateOf(AuthScreenMode.LOGIN) }
    var role by remember { mutableStateOf("PENYEWA") } // "PENYEWA", "PEMILIK"
    
    // Login / Register state
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var fullNameInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }

    // PIN Verification state
    var pinValue by remember { mutableStateOf("") }
    var currentGeneratedPin by remember { mutableStateOf("") }
    var pendingEmail by remember { mutableStateOf("") }
    var pendingPassword by remember { mutableStateOf("") }
    var pendingFullName by remember { mutableStateOf("") }
    var pendingRole by remember { mutableStateOf("PENYEWA") }
    var isPinFromForgotPassword by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isGoogleAuthLoading by remember { mutableStateOf(false) }
    var loadingMessage by remember { mutableStateOf("Menghubungkan...") }

    // Rate Limiting Cooldown State for Resend Verification
    var cooldownSeconds by remember { mutableIntStateOf(0) }
    var resendAttempts by remember { mutableIntStateOf(0) }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            kotlinx.coroutines.delay(1000L)
            cooldownSeconds -= 1
        }
    }

    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val pinFocusRequester = remember { FocusRequester() }

    // Handle back button on sub-screens
    BackHandler(enabled = mode != AuthScreenMode.LOGIN) {
        errorMessage = ""
        successMessage = ""
        mode = AuthScreenMode.LOGIN
    }

    // Helper to send Email Verification Notification via Firebase Auth
    fun sendEmailVerificationNotification(targetEmail: String, isReset: Boolean = false) {
        val title = if (isReset) "Firebase Reset Password Sent" else "Firebase Email Verification Sent"
        val message = if (isReset) {
            "Link reset password telah dikirimkan ke $targetEmail via Firebase Authentication. Silakan periksa inbox email Anda."
        } else {
            "Link verifikasi email telah dikirimkan dari Firebase Authentication (noreply@appkost.firebaseapp.com) ke $targetEmail. Buka email & klik link verifikasi."
        }

        NotificationHelper.showSystemNotification(context, title, message)
        viewModel.pushNotification(title, message)
        Toast.makeText(context, "Link verifikasi email telah dikirim ke $targetEmail", Toast.LENGTH_LONG).show()
    }

    // Helper to perform successful Google Login
    fun performGoogleLogin(
        uid: String,
        email: String,
        name: String,
        photoUrl: String?
    ) {
        isGoogleAuthLoading = true
        loadingMessage = "Menyimpan session & data akun..."
        viewModel.loginWithGoogle(
            uid = uid,
            googleEmail = email,
            googleName = name,
            photoUrl = photoUrl,
            role = role
        ) { success, msg ->
            isGoogleAuthLoading = false
            if (success) {
                viewModel.showMessage(msg)
                val user = viewModel.currentUser.value ?: return@loginWithGoogle
                when (user.role) {
                    "ADMIN" -> onNavigateTo(Screen.AdminHome)
                    "PEMILIK" -> onNavigateTo(Screen.OwnerHome)
                    else -> onNavigateTo(Screen.TenantHome)
                }
            } else {
                errorMessage = msg
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.Start
        ) {
            // Header Action / Back button for REGISTER, VERIFY_PIN, FORGOT_PASSWORD
            if (mode != AuthScreenMode.LOGIN) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0084FF))
                        .clickable {
                            errorMessage = ""
                            successMessage = ""
                            mode = AuthScreenMode.LOGIN
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Kembali",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            } else {
                Spacer(modifier = Modifier.height(20.dp))
            }

            // AppKost Logo Branding
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1B5E20),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color(0xFF2E7D32), Color(0xFF1B5E20))
                                    )
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Apartment,
                                contentDescription = "AppKost Logo",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "APPKOST",
                            color = Color(0xFF1B5E20),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "Hunian Kost Terpercaya",
                            color = Color(0xFF388E3C),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Screen Header Title & Subtitle based on active mode
            when (mode) {
                AuthScreenMode.LOGIN -> {
                    Text(
                        text = "Welcome Back to AppKost",
                        color = Color(0xFF0F172A),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Cari & Kelola Kost Lebih Mudah.",
                        color = Color(0xFF64748B),
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 28.dp)
                    )
                }
                AuthScreenMode.REGISTER -> {
                    Text(
                        text = "Create Your AppKost Account",
                        color = Color(0xFF0F172A),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Cari & Kelola Kost Lebih Mudah.",
                        color = Color(0xFF64748B),
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 28.dp)
                    )
                }
                AuthScreenMode.VERIFY_EMAIL -> {
                    Text(
                        text = "Verifikasi Email Firebase",
                        color = Color(0xFF0F172A),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Kami telah mengirimkan link verifikasi email ke $pendingEmail via Firebase Authentication (noreply@...firebaseapp.com).",
                        color = Color(0xFF64748B),
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 28.dp)
                    )
                }
                AuthScreenMode.FORGOT_PASSWORD -> {
                    Text(
                        text = "Reset Password AppKost",
                        color = Color(0xFF0F172A),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Masukkan email terdaftar Anda untuk menerima kode PIN verifikasi reset password.",
                        color = Color(0xFF64748B),
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 28.dp)
                    )
                }
            }

            // Error Banner
            if (errorMessage.isNotEmpty()) {
                Surface(
                    color = Color(0xFFFEF2F2),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = errorMessage,
                            color = Color(0xFF991B1B),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Success Banner
            if (successMessage.isNotEmpty()) {
                Surface(
                    color = Color(0xFFECFDF5),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF6EE7B7)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircleOutline,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = successMessage,
                            color = Color(0xFF065F46),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // SCREEN CONTENT BASED ON MODE
            when (mode) {
                AuthScreenMode.LOGIN -> {
                    // Role Selector
                    Text("Role / Peran Akun", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { role = "PENYEWA" },
                            shape = RoundedCornerShape(12.dp),
                            color = if (role == "PENYEWA") Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                            border = BorderStroke(
                                width = if (role == "PENYEWA") 2.dp else 1.dp,
                                color = if (role == "PENYEWA") Color(0xFF0084FF) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = role == "PENYEWA",
                                    onClick = { role = "PENYEWA" },
                                    colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF0084FF))
                                )
                                Text("Penyewa Kost", color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        Surface(
                            onClick = { role = "PEMILIK" },
                            shape = RoundedCornerShape(12.dp),
                            color = if (role == "PEMILIK") Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                            border = BorderStroke(
                                width = if (role == "PEMILIK") 2.dp else 1.dp,
                                color = if (role == "PEMILIK") Color(0xFF0084FF) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = role == "PEMILIK",
                                    onClick = { role = "PEMILIK" },
                                    colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF0084FF))
                                )
                                Text("Pemilik Kost", color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Email Field
                    Text("Email", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    CustomDarkInputField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        placeholder = "Enter Email",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Password Field
                    Text("Password", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    CustomDarkInputField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        placeholder = "Enter Password",
                        isPassword = true,
                        isPasswordVisible = isPasswordVisible,
                        onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
                    )

                    // Forgot Password link
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Text(
                            text = "Forgot Password?",
                            color = Color(0xFF475569),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .clickable {
                                    errorMessage = ""
                                    successMessage = ""
                                    pendingEmail = emailInput
                                    mode = AuthScreenMode.FORGOT_PASSWORD
                                }
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Divider "Or"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFCBD5E1))
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .background(Color(0xFF1E293B), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Or", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFCBD5E1))
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Social Login Buttons
                    // 1. Google
                    Button(
                        onClick = {
                            errorMessage = ""
                            isGoogleAuthLoading = true
                            loadingMessage = "Membuka Google Account Picker..."

                            coroutineScope.launch {
                                try {
                                    val webClientId = "520493612985-o2athb2pf3r3r0k68c5pi4ddpno6ugoe.apps.googleusercontent.com"
                                    val googleIdOption = GetGoogleIdOption.Builder()
                                        .setFilterByAuthorizedAccounts(false)
                                        .setServerClientId(webClientId)
                                        .setAutoSelectEnabled(false)
                                        .build()

                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(googleIdOption)
                                        .build()

                                    val result = credentialManager.getCredential(request = request, context = context)
                                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)

                                    val idToken = googleIdTokenCredential.idToken
                                    loadingMessage = "Memverifikasi dengan Firebase Auth..."

                                    val auth = FirebaseAuth.getInstance()
                                    val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                                    auth.signInWithCredential(firebaseCredential)
                                    
                                    val firebaseUser = auth.currentUser
                                    if (firebaseUser != null) {
                                        val uid = firebaseUser.uid
                                        val gEmail = firebaseUser.email ?: googleIdTokenCredential.id
                                        val gName = firebaseUser.displayName 
                                            ?: googleIdTokenCredential.displayName 
                                            ?: googleIdTokenCredential.givenName 
                                            ?: gEmail.substringBefore("@")
                                        val photoUrl = firebaseUser.photoUrl?.toString() 
                                            ?: googleIdTokenCredential.profilePictureUri?.toString()

                                        performGoogleLogin(uid, gEmail, gName, photoUrl)
                                    } else {
                                        val gEmail = googleIdTokenCredential.id
                                        val gName = googleIdTokenCredential.displayName ?: googleIdTokenCredential.givenName ?: gEmail.substringBefore("@")
                                        val photoUrl = googleIdTokenCredential.profilePictureUri?.toString()
                                        performGoogleLogin("google_${gEmail.hashCode()}", gEmail, gName, photoUrl)
                                    }
                                } catch (e: GetCredentialCancellationException) {
                                    isGoogleAuthLoading = false
                                    errorMessage = "Login Google dibatalkan oleh pengguna"
                                } catch (e: Exception) {
                                    isGoogleAuthLoading = false
                                    errorMessage = "Gagal otentikasi Google: ${e.localizedMessage ?: "Terjadi kesalahan"}"
                                }
                            }
                        },
                        enabled = !isGoogleAuthLoading && !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27272A)),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_login_button")
                    ) {
                        if (isGoogleAuthLoading) {
                            AppCircularProgressIndicator(size = 20.dp, primaryColor = Color.White)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Memproses Google...", color = Color.White, fontWeight = FontWeight.SemiBold)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Black, fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Continue with Google", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. Apple
                    Button(
                        onClick = {
                            Toast.makeText(context, "Masuk dengan Apple saat ini tersedia untuk perangkat iOS. Silakan gunakan Email / Google.", Toast.LENGTH_SHORT).show()
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27272A)),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PhoneIphone, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Continue with Apple", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Primary Login Button
                    Button(
                        onClick = {
                            errorMessage = ""
                            if (emailInput.isBlank() || passwordInput.isBlank()) {
                                errorMessage = "Silakan isi Email dan Password Anda"
                                return@Button
                            }

                            isLoading = true
                            viewModel.login(emailInput.trim(), passwordInput.trim()) { success, msg ->
                                isLoading = false
                                if (success) {
                                    viewModel.showMessage(msg)
                                    val user = viewModel.currentUser.value ?: return@login
                                    when (user.role) {
                                        "ADMIN" -> onNavigateTo(Screen.AdminHome)
                                        "PEMILIK" -> onNavigateTo(Screen.OwnerHome)
                                        else -> onNavigateTo(Screen.TenantHome)
                                    }
                                } else {
                                    errorMessage = msg
                                }
                            }
                        },
                        enabled = !isLoading && !isGoogleAuthLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0084FF)),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("main_login_button")
                    ) {
                        if (isLoading) {
                            AppCircularProgressIndicator(size = 22.dp, primaryColor = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Memproses Login...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        } else {
                            Text("Masuk", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Quick Demo Accounts Section
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.FlashOn,
                                    contentDescription = "Quick Demo",
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Akses Cepat (Demo Akun)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF1E293B)
                                )
                            }
                            Text(
                                text = "Klik salah satu tombol di bawah untuk langsung masuk tanpa perlu mengetik:",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Demo Penyewa
                                Surface(
                                    onClick = {
                                        emailInput = "andi@appkost.com"
                                        passwordInput = "andi123"
                                        role = "PENYEWA"
                                        errorMessage = ""
                                        isLoading = true
                                        viewModel.login("andi@appkost.com", "andi123") { success, msg ->
                                            isLoading = false
                                            if (success) {
                                                viewModel.showMessage("Masuk sebagai Penyewa Demo (Andi)")
                                                onNavigateTo(Screen.TenantHome)
                                            } else {
                                                errorMessage = msg
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFDBEAFE),
                                    border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("👨‍🎓 Penyewa", color = Color(0xFF1E40AF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }

                                // Demo Pemilik
                                Surface(
                                    onClick = {
                                        emailInput = "budi@appkost.com"
                                        passwordInput = "budi123"
                                        role = "PEMILIK"
                                        errorMessage = ""
                                        isLoading = true
                                        viewModel.login("budi@appkost.com", "budi123") { success, msg ->
                                            isLoading = false
                                            if (success) {
                                                viewModel.showMessage("Masuk sebagai Pemilik Kost Demo (Budi)")
                                                onNavigateTo(Screen.OwnerHome)
                                            } else {
                                                errorMessage = msg
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFDCFCE7),
                                    border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("🏠 Pemilik", color = Color(0xFF166534), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }

                                // Demo Admin
                                Surface(
                                    onClick = {
                                        emailInput = "admin@appkost.com"
                                        passwordInput = "admin123"
                                        errorMessage = ""
                                        isLoading = true
                                        viewModel.login("admin@appkost.com", "admin123") { success, msg ->
                                            isLoading = false
                                            if (success) {
                                                viewModel.showMessage("Masuk sebagai Super Admin")
                                                onNavigateTo(Screen.AdminHome)
                                            } else {
                                                errorMessage = msg
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF3E8FF),
                                    border = BorderStroke(1.dp, Color(0xFFD8B4FE)),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("👑 Admin", color = Color(0xFF6B21A8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Bottom Sign Up link
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Don’t have an account? ", color = Color(0xFF334155), fontSize = 14.sp)
                        Text(
                            text = "Sign Up",
                            color = Color(0xFF0084FF),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.clickable {
                                errorMessage = ""
                                successMessage = ""
                                mode = AuthScreenMode.REGISTER
                            }
                        )
                    }
                }

                AuthScreenMode.REGISTER -> {
                    // Full Name
                    Text("Full Name", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    CustomDarkInputField(
                        value = fullNameInput,
                        onValueChange = { fullNameInput = it },
                        placeholder = "Enter Full Name",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Email
                    Text("Email", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    CustomDarkInputField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        placeholder = "Enter Email",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Password
                    Text("Password", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    CustomDarkInputField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        placeholder = "Enter Password",
                        isPassword = true,
                        isPasswordVisible = isPasswordVisible,
                        onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Role Selector
                    Text("Peran Akun", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { role = "PENYEWA" },
                            shape = RoundedCornerShape(12.dp),
                            color = if (role == "PENYEWA") Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                            border = BorderStroke(
                                width = if (role == "PENYEWA") 2.dp else 1.dp,
                                color = if (role == "PENYEWA") Color(0xFF0084FF) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = role == "PENYEWA", onClick = { role = "PENYEWA" }, colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF0084FF)))
                                Text("Penyewa Kost", color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        Surface(
                            onClick = { role = "PEMILIK" },
                            shape = RoundedCornerShape(12.dp),
                            color = if (role == "PEMILIK") Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                            border = BorderStroke(
                                width = if (role == "PEMILIK") 2.dp else 1.dp,
                                color = if (role == "PEMILIK") Color(0xFF0084FF) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = role == "PEMILIK", onClick = { role = "PEMILIK" }, colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF0084FF)))
                                Text("Pemilik Kost", color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(36.dp))

                    // Sign Up Button
                    Button(
                        onClick = {
                            errorMessage = ""
                            if (fullNameInput.isBlank() || emailInput.isBlank() || passwordInput.isBlank()) {
                                errorMessage = "Silakan lengkapi Nama Lengkap, Email, dan Password"
                                return@Button
                            }
                            if (!emailInput.contains("@") || !emailInput.contains(".")) {
                                errorMessage = "Format email tidak valid"
                                return@Button
                            }
                            if (passwordInput.length < 4) {
                                errorMessage = "Password minimal 4 karakter"
                                return@Button
                            }

                            pendingFullName = fullNameInput.trim()
                            pendingEmail = emailInput.trim()
                            pendingPassword = passwordInput.trim()
                            pendingRole = role
                            isPinFromForgotPassword = false

                            isLoading = true
                            val firebaseAuth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            firebaseAuth.createUserWithEmailAndPassword(pendingEmail, pendingPassword)
                                .addOnCompleteListener { task ->
                                    val user = firebaseAuth.currentUser
                                    user?.sendEmailVerification()
                                    sendEmailVerificationNotification(pendingEmail, isReset = false)
                                    isLoading = false
                                    mode = AuthScreenMode.VERIFY_EMAIL
                                }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0084FF)),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("sign_up_button")
                    ) {
                        if (isLoading) {
                            AppCircularProgressIndicator(size = 22.dp, primaryColor = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Mengirim Email Verifikasi...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        } else {
                            Text("Sign Up", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Already have an account? Log In
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Already have an account? ", color = Color(0xFF334155), fontSize = 14.sp)
                        Text(
                            text = "Log In",
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.clickable {
                                errorMessage = ""
                                successMessage = ""
                                mode = AuthScreenMode.LOGIN
                            }
                        )
                    }
                }

                AuthScreenMode.VERIFY_EMAIL -> {
                    // Firebase Verification Banner & Flow Info
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.MarkEmailRead,
                                    contentDescription = "Email Verification",
                                    tint = Color(0xFF0084FF),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Firebase Authentication", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
                                    Text("noreply@appkost.firebaseapp.com", fontSize = 12.sp, color = Color(0xFF64748B))
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Divider(color = Color(0xFFE2E8F0))
                            Spacer(modifier = Modifier.height(14.dp))

                            Text("Alur Verifikasi Email:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF334155))
                            Spacer(modifier = Modifier.height(8.dp))

                            val steps = listOf(
                                "1. Register Email & Password" to true,
                                "2. sendEmailVerification() oleh Firebase" to true,
                                "3. Email dikirim ke $pendingEmail" to true,
                                "4. Klik link di email untuk verifikasi" to false
                            )

                            steps.forEach { (stepText, isDone) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isDone) Color(0xFF10B981) else Color(0xFF94A3B8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stepText,
                                        fontSize = 13.sp,
                                        color = if (isDone) Color(0xFF0F172A) else Color(0xFF64748B),
                                        fontWeight = if (isDone) FontWeight.Medium else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Resend link section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Belum menerima email? ", color = Color(0xFF334155), fontSize = 14.sp)

                        val isCooldownActive = cooldownSeconds > 0
                        val resendLabel = if (isCooldownActive) {
                            if (cooldownSeconds > 60) "Tunggu ${cooldownSeconds / 60}m ${cooldownSeconds % 60}s"
                            else "Kirim ulang (${cooldownSeconds}s)"
                        } else {
                            "Kirim ulang email"
                        }

                        Text(
                            text = resendLabel,
                            color = if (isCooldownActive) Color(0xFF94A3B8) else Color(0xFF0084FF),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.clickable(enabled = !isCooldownActive) {
                                errorMessage = ""
                                successMessage = ""
                                if (resendAttempts >= 3) {
                                    cooldownSeconds = 3600
                                    errorMessage = "Batas pengiriman email tercapai (Spam Protection). Silakan tunggu 1 jam sebelum mencoba lagi."
                                } else {
                                    resendAttempts += 1
                                    cooldownSeconds = 60
                                    val firebaseAuth = com.google.firebase.auth.FirebaseAuth.getInstance()
                                    firebaseAuth.currentUser?.sendEmailVerification()
                                    sendEmailVerificationNotification(pendingEmail, isReset = false)
                                    successMessage = "Link verifikasi telah dikirim ulang ke $pendingEmail. Mohon periksa inbox atau folder spam Gmail Anda."
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Verify Status Check Button
                    Button(
                        onClick = {
                            errorMessage = ""
                            successMessage = ""
                            isLoading = true

                            val firebaseAuth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            val firebaseUser = firebaseAuth.currentUser

                            fun completeRegistration() {
                                viewModel.register(
                                    name = pendingFullName,
                                    email = pendingEmail,
                                    passwordHash = pendingPassword,
                                    role = pendingRole
                                ) { success, msg ->
                                    if (success) {
                                        viewModel.login(pendingEmail, pendingPassword) { loginSuccess, loginMsg ->
                                            isLoading = false
                                            if (loginSuccess) {
                                                viewModel.showMessage("Verifikasi email berhasil! Selamat datang di AppKost.")
                                                val user = viewModel.currentUser.value ?: return@login
                                                when (user.role) {
                                                    "ADMIN" -> onNavigateTo(Screen.AdminHome)
                                                    "PEMILIK" -> onNavigateTo(Screen.OwnerHome)
                                                    else -> onNavigateTo(Screen.TenantHome)
                                                }
                                            } else {
                                                errorMessage = loginMsg
                                            }
                                        }
                                    } else {
                                        isLoading = false
                                        errorMessage = msg
                                    }
                                }
                            }

                            if (firebaseUser != null) {
                                firebaseUser.reload().addOnCompleteListener { task ->
                                    val reloadedUser = firebaseAuth.currentUser
                                    if (reloadedUser != null && reloadedUser.isEmailVerified) {
                                        completeRegistration()
                                    } else {
                                        isLoading = false
                                        errorMessage = "Email Anda belum terverifikasi! Silakan buka inbox/spam email Gmail Anda ($pendingEmail), klik link verifikasi dari Firebase, lalu tekan tombol ini lagi."
                                    }
                                }
                            } else {
                                isLoading = false
                                errorMessage = "Sesi akun Firebase tidak ditemukan. Silakan registrasi ulang."
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0084FF)),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("check_email_verification_button")
                    ) {
                        if (isLoading) {
                            AppCircularProgressIndicator(size = 22.dp, primaryColor = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Memeriksa Verifikasi...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        } else {
                            Text("Cek Status Verifikasi Email", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }

                AuthScreenMode.FORGOT_PASSWORD -> {
                    Text("Email Terdaftar", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    CustomDarkInputField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        placeholder = "Enter Email",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    Button(
                        onClick = {
                            errorMessage = ""
                            if (emailInput.isBlank()) {
                                errorMessage = "Silakan masukkan email terdaftar Anda"
                                return@Button
                            }

                            val targetEmail = emailInput.trim()
                            val firebaseAuth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            firebaseAuth.sendPasswordResetEmail(targetEmail)
                            sendEmailVerificationNotification(targetEmail, isReset = true)
                            successMessage = "Link reset password dari Firebase Authentication telah dikirim ke $targetEmail"
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0084FF)),
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Text("Kirim Link Reset Password", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomDarkInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    isPasswordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = Color(0xFF94A3B8),
                        fontSize = 15.sp
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = Color(0xFF0F172A),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    visualTransformation = if (isPassword && !isPasswordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = keyboardOptions,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isPassword && onTogglePasswordVisibility != null) {
                Icon(
                    imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = "Toggle Password",
                    tint = Color(0xFF64748B),
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onTogglePasswordVisibility() }
                )
            }
        }
    }
}
