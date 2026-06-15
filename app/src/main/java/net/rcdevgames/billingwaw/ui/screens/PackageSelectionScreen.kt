package net.rcdevgames.billingwaw.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import net.rcdevgames.billingwaw.data.AppDatabase
import net.rcdevgames.billingwaw.data.BillingPackage
import net.rcdevgames.billingwaw.data.SettingsEntity
import net.rcdevgames.billingwaw.services.BillingService
import org.json.JSONArray
import android.os.Build

import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.widget.Toast
import net.rcdevgames.billingwaw.utils.DeviceIdentifier

@Composable
fun PackageSelectionScreen(
    isDeviceOwner: Boolean,
    onActivateKiosk: () -> Unit,
    onPackageSelected: () -> Unit,
    onSettingsClick: () -> Unit,
    onScanQrClick: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    val scope = rememberCoroutineScope()
    
    val deviceId = remember { DeviceIdentifier.getShortDeviceId(context) }
    
    // Real-time: activate kiosk mode as soon as device owner is detected
    LaunchedEffect(isDeviceOwner) {
        if (isDeviceOwner) {
            onActivateKiosk()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            onScanQrClick()
        } else {
            Toast.makeText(context, "Izin kamera diperlukan untuk scan QR", Toast.LENGTH_SHORT).show()
        }
    }
    
    var packages by remember { mutableStateOf<List<BillingPackage>>(emptyList()) }

    LaunchedEffect(Unit) {
        val savedJson = db.settingsDao().getSetting("billing_packages")
        if (savedJson != null && savedJson.isNotEmpty()) {
            try {
                val jsonArray = JSONArray(savedJson)
                val list = mutableListOf<BillingPackage>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    list.add(BillingPackage(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        durationMinutes = obj.getInt("durationMinutes"),
                        price = obj.getLong("price")
                    ))
                }
                packages = list
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE3F2FD))
                .padding(24.dp)
        ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(48.dp)
                    .background(Color.White.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp))
            ) {
                Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings", tint = Color(0xFF1976D2))
            }
        }
        
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Pilih Paket Main",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1976D2),
                modifier = Modifier.padding(bottom = 8.dp, top = 16.dp)
            )
            Text(
                text = "Silakan pilih paket billing untuk memulai sesi Anda.",
                fontSize = 16.sp,
                color = Color.DarkGray,
                modifier = Modifier.padding(bottom = 32.dp)
            )
        }

        if (packages.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Tidak ada paket yang tersedia. Hubungi Admin.", color = Color.Red)
            }
        } else {
            // Warning when kiosk not active
            if (!isDeviceOwner) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                ) {
                    Text(
                        text = "⚠ Kiosk Mode belum aktif. Pilih paket dinonaktifkan hingga Device Owner diaktifkan.",
                        color = Color(0xFFE65100),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(packages) { pkg ->
                    Card(
                        onClick = {
                            if (!isDeviceOwner) return@Card
                            scope.launch {
                                // Hitung waktu selesai
                                val endTime = System.currentTimeMillis() + (pkg.durationMinutes * 60 * 1000L)
                                db.settingsDao().saveSetting(SettingsEntity("active_session_end", endTime.toString()))
                                
                                // Mulai Service
                                val intent = Intent(context, BillingService::class.java)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startForegroundService(intent)
                                } else {
                                    context.startService(intent)
                                }
                                
                                onPackageSelected()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDeviceOwner) Color.White else Color(0xFFE0E0E0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isDeviceOwner) 8.dp else 0.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    pkg.name,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDeviceOwner) Color.Black else Color.Gray
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${pkg.durationMinutes} Menit - Rp ${pkg.price}",
                                    fontSize = 16.sp,
                                    color = if (isDeviceOwner) Color(0xFF4CAF50) else Color.Gray
                                )
                            }
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "Pilih",
                                tint = if (isDeviceOwner) Color(0xFF1976D2) else Color.Gray,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }
        }
    }
        
        ExtendedFloatingActionButton(
            onClick = {
                if (!isDeviceOwner) return@ExtendedFloatingActionButton
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            icon = { Icon(Icons.Default.Search, contentDescription = "Scan") },
            text = { Text("Scan untuk bayar di kasir") },
            containerColor = if (isDeviceOwner) Color(0xFF1976D2) else Color(0xFFBDBDBD),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
        )

        // Subtle device ID at bottom
        Text(
            text = "ID: $deviceId",
            fontSize = 11.sp,
            color = Color.Gray.copy(alpha = 0.4f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )
    }
}
