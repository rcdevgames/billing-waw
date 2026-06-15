package net.rcdevgames.billingwaw.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import android.app.ActivityManager
import android.content.Context
import net.rcdevgames.billingwaw.utils.DeviceIdentifier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDeviceOwner: Boolean,
    onChangePinClick: () -> Unit,
    onChangeAppListClick: () -> Unit,
    onManagePackagesClick: () -> Unit,
    onCheckPermissionsClick: () -> Unit,
    onExitKioskClick: () -> Unit,
    onRevokeAuthClick: () -> Unit,
    onBackClick: () -> Unit
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var showRevokeDialog by remember { mutableStateOf(false) }
    
    var revokeSecondsRemaining by remember { mutableIntStateOf(15) }
    
    val context = LocalContext.current
    val am = remember { context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager }
    var isKioskActive by remember { mutableStateOf(am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) }

    val deviceId = remember { DeviceIdentifier.getShortDeviceId(context) }

    LaunchedEffect(showRevokeDialog) {
        if (showRevokeDialog) {
            revokeSecondsRemaining = 15
            while (revokeSecondsRemaining > 0) {
                delay(1000)
                revokeSecondsRemaining--
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.Black
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFFDFDFD), Color(0xFFF0F4F8))))
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Device ID Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1976D2)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Device ID",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = deviceId,
                            fontSize = 24.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                    }
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    TextButton(
                        onClick = onChangePinClick,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF2196F3))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("Ubah PIN", fontSize = 16.sp, color = Color.Black, modifier = Modifier.weight(1f))
                        }
                    }
                    HorizontalDivider(color = Color(0xFFEEEEEE))
                    TextButton(
                        onClick = onChangeAppListClick,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = Color(0xFF4CAF50))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("Ubah Daftar Aplikasi", fontSize = 16.sp, color = Color.Black, modifier = Modifier.weight(1f))
                        }
                    }
                    HorizontalDivider(color = Color(0xFFEEEEEE))
                    TextButton(
                        onClick = onManagePackagesClick,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFC107))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("Kelola Paket Billing", fontSize = 16.sp, color = Color.Black, modifier = Modifier.weight(1f))
                        }
                    }
                    HorizontalDivider(color = Color(0xFFEEEEEE))
                    TextButton(
                        onClick = onCheckPermissionsClick,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF9C27B0))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("Cek Izin Aplikasi", fontSize = 16.sp, color = Color.Black, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = { showExitDialog = true },
                        enabled = isKioskActive && isDeviceOwner,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA500)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp).padding(bottom = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Exit Kiosk Mode", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { showRevokeDialog = true },
                        enabled = isDeviceOwner,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cabut Device Owner", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Konfirmasi Exit Kiosk") },
            text = { Text("Apakah Anda yakin ingin keluar dari Kiosk Mode? Status bar dan navigasi sistem akan kembali normal.") },
            confirmButton = {
                Button(onClick = {
                    onExitKioskClick()
                    isKioskActive = false
                    showExitDialog = false
                }) {
                    Text("Ya, Keluar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showRevokeDialog) {
        AlertDialog(
            onDismissRequest = { showRevokeDialog = false },
            title = { Text("PERINGATAN: Cabut Device Owner", color = Color.Red, fontWeight = FontWeight.Bold) },
            text = { 
                Text("Tindakan ini akan menghapus hak akses Device Owner dari aplikasi ini. Aplikasi tidak akan bisa lagi mengunci layar atau masuk ke Kiosk Mode tanpa disetup ulang via PC (ADB).\n\n" +
                     "Apakah Anda benar-benar yakin ingin melanjutkan?") 
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRevokeDialog = false
                        onRevokeAuthClick()
                    },
                    enabled = revokeSecondsRemaining == 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red,
                        disabledContainerColor = Color(0xFFFFCDD2)
                    )
                ) {
                    Text(if (revokeSecondsRemaining > 0) "Tunggu ($revokeSecondsRemaining)" else "Ya, Cabut Akses", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRevokeDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
