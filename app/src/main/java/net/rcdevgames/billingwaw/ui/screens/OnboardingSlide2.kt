package net.rcdevgames.billingwaw.ui.screens

import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.rcdevgames.billingwaw.KioskDeviceAdminReceiver
import net.rcdevgames.billingwaw.ui.components.OnboardingIndicator

@Composable
fun OnboardingSlide2(onNextClick: () -> Unit) {
    val context = LocalContext.current
    val adbCommand = "adb shell dpm set-device-owner net.rcdevgames.billingwaw/.KioskDeviceAdminReceiver"

    var isDeviceOwner by remember { mutableStateOf(false) }

    // Real-time check every 2 seconds
    LaunchedEffect(Unit) {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        while (true) {
            isDeviceOwner = dpm.isDeviceOwnerApp(context.packageName)
            if (isDeviceOwner) break
            delay(2000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB))))
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Indicator
        OnboardingIndicator(totalSlides = 5, currentSlide = 2, modifier = Modifier.padding(top = 16.dp, bottom = 24.dp))

        Text(
            text = "Device Admin Owner",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF1976D2),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = "Aktifkan Device Owner agar Kiosk Mode dapat berjalan penuh",
            fontSize = 14.sp,
            color = Color.DarkGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Status badge
        if (isDeviceOwner) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .padding(bottom = 16.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(24.dp))
                Text("Device Owner Aktif", fontWeight = FontWeight.Bold, color = Color(0xFF388E3C))
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .background(Color(0xFFFFF3E0), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .padding(bottom = 16.dp)
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFFFA000), modifier = Modifier.size(24.dp))
                Text("Belum Aktif", fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Step instructions (no card)
        Text(
            text = "Langkah Setup via PC:",
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1976D2),
            fontSize = 16.sp,
            modifier = Modifier.align(Alignment.Start).padding(bottom = 12.dp)
        )

        val steps = listOf(
            "Aktifkan USB Debugging di HP.",
            "Hapus semua akun Google dari HP sementara waktu.",
            "Sambungkan ke PC via kabel USB.",
            "Jalankan perintah di bawah ini di terminal PC:"
        )
        steps.forEachIndexed { index, step ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${index + 1}.",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1976D2),
                    fontSize = 14.sp
                )
                Text(
                    text = step,
                    fontSize = 14.sp,
                    color = Color.DarkGray,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Code editor-style box with copy button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1E1E), RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            // Copy button top-right
            IconButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("ADB Command", adbCommand))
                    Toast.makeText(context, "Perintah disalin ke clipboard", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.align(Alignment.TopEnd).size(32.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Salin", tint = Color(0xFFBBBBBB), modifier = Modifier.size(18.dp))
            }

            // Command text
            Text(
                text = adbCommand,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                color = Color(0xFFDCDCDC),
                modifier = Modifier.padding(top = 32.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Hint text
        if (!isDeviceOwner) {
            Text(
                text = "Setelah menjalankan perintah, halaman ini akan otomatis mendeteksi perubahan.",
                fontSize = 12.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        // Next Button
        Button(
            onClick = onNextClick,
            enabled = isDeviceOwner,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDeviceOwner) Color(0xFF4CAF50) else Color.LightGray,
                disabledContainerColor = Color.LightGray
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Lanjut", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}
