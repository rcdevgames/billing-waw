package net.rcdevgames.billingwaw.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import net.rcdevgames.billingwaw.ui.components.OnboardingIndicator

enum class PermissionStatus {
    NOT_REQUESTED, GRANTED, DENIED
}

@Composable
fun OnboardingSlide1(onNextClick: () -> Unit) {
    val context = LocalContext.current

    var cameraStatus by remember { mutableStateOf(PermissionStatus.NOT_REQUESTED) }
    var overlayStatus by remember { mutableStateOf(PermissionStatus.NOT_REQUESTED) }
    var notificationStatus by remember { mutableStateOf(PermissionStatus.NOT_REQUESTED) }

    // Check initial status
    LaunchedEffect(Unit) {
        cameraStatus = if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            PermissionStatus.GRANTED
        } else PermissionStatus.NOT_REQUESTED

        overlayStatus = if (Settings.canDrawOverlays(context)) {
            PermissionStatus.GRANTED
        } else PermissionStatus.NOT_REQUESTED

        notificationStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                PermissionStatus.GRANTED
            } else PermissionStatus.NOT_REQUESTED
        } else PermissionStatus.GRANTED
    }

    // Camera permission launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        cameraStatus = if (isGranted) PermissionStatus.GRANTED else PermissionStatus.DENIED
    }

    // Notification permission launcher
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        notificationStatus = if (isGranted) PermissionStatus.GRANTED else PermissionStatus.DENIED
    }

    // Overlay permission launcher
    val overlayLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        overlayStatus = if (Settings.canDrawOverlays(context)) PermissionStatus.GRANTED else PermissionStatus.DENIED
    }

    val allGranted = cameraStatus == PermissionStatus.GRANTED &&
            overlayStatus == PermissionStatus.GRANTED &&
            notificationStatus == PermissionStatus.GRANTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB))))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Indicator at top
        OnboardingIndicator(totalSlides = 5, currentSlide = 1, modifier = Modifier.padding(top = 16.dp, bottom = 24.dp))

        Text(
            text = "Izin Aplikasi",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF1976D2),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = "Berikan semua izin di bawah ini untuk melanjutkan",
            fontSize = 14.sp,
            color = Color.DarkGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        // Camera Permission Button
        PermissionButton(
            title = "Izin Kamera",
            description = "Digunakan untuk scan QR Code pembayaran",
            status = cameraStatus,
            onClick = {
                if (cameraStatus == PermissionStatus.DENIED) {
                    Toast.makeText(context, "Buka Pengaturan untuk mengizinkan Kamera secara manual", Toast.LENGTH_LONG).show()
                } else {
                    cameraLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Overlay Permission Button
        PermissionButton(
            title = "Izin Overlay",
            description = "Agar timer billing bisa tampil melayang di atas aplikasi lain",
            status = overlayStatus,
            onClick = {
                if (overlayStatus == PermissionStatus.GRANTED) return@PermissionButton
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                overlayLauncher.launch(intent)
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Notification Permission Button (only show on Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionButton(
                title = "Izin Notifikasi",
                description = "Untuk menampilkan notifikasi status billing",
                status = notificationStatus,
                onClick = {
                    if (notificationStatus == PermissionStatus.DENIED) {
                        Toast.makeText(context, "Buka Pengaturan untuk mengizinkan Notifikasi secara manual", Toast.LENGTH_LONG).show()
                    } else {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Next Button
        Button(
            onClick = onNextClick,
            enabled = allGranted,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (allGranted) Color(0xFF4CAF50) else Color.LightGray,
                disabledContainerColor = Color.LightGray
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Lanjut", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
fun PermissionButton(
    title: String,
    description: String,
    status: PermissionStatus,
    onClick: () -> Unit
) {
    val containerColor = when (status) {
        PermissionStatus.NOT_REQUESTED -> Color(0xFFFF9800)
        PermissionStatus.GRANTED -> Color(0xFF4CAF50)
        PermissionStatus.DENIED -> Color(0xFFF44336)
    }

    val statusText = when (status) {
        PermissionStatus.NOT_REQUESTED -> "Belum Diminta"
        PermissionStatus.GRANTED -> "Diberikan"
        PermissionStatus.DENIED -> "Ditolak"
    }

    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(80.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (status == PermissionStatus.GRANTED) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                } else if (status == PermissionStatus.DENIED) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = statusText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }
    }
}
