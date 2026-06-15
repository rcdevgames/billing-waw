package net.rcdevgames.billingwaw.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.rcdevgames.billingwaw.data.AppDatabase
import net.rcdevgames.billingwaw.data.AppInfo
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(
    isDeviceOwner: Boolean,
    onSettingsClick: () -> Unit,
    onStopSessionClick: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    var currentTime by remember { mutableStateOf("") }
    var currentDate by remember { mutableStateOf("") }
    var allowedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }

    // Real-time clock and date
    LaunchedEffect(Unit) {
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val dateFormat = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID"))
        while (true) {
            val now = Calendar.getInstance()
            currentTime = timeFormat.format(now.time)
            currentDate = dateFormat.format(now.time)
            delay(1000)
        }
    }

    // Auto-logout: monitor session expiry and navigate back when time runs out
    LaunchedEffect(Unit) {
        while (true) {
            val endTimeStr = withContext(Dispatchers.IO) {
                db.settingsDao().getSetting("active_session_end")
            }
            val endTime = endTimeStr?.toLongOrNull() ?: 0L
            if (endTime <= System.currentTimeMillis()) {
                // Session expired - auto logout
                onStopSessionClick()
                break
            }
            delay(1000)
        }
    }

    var showStopConfirmation by remember { mutableStateOf(false) }

    // Load allowed apps
    LaunchedEffect(Unit) {
        val appsJson = db.settingsDao().getSetting("allowed_apps")
        val allowedPackageNames = mutableSetOf<String>()
        if (appsJson != null) {
            val jsonArray = JSONArray(appsJson)
            for (i in 0 until jsonArray.length()) {
                allowedPackageNames.add(jsonArray.getString(i))
            }
        }
        
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, android.content.pm.PackageManager.MATCH_ALL)
        
        val apps = resolveInfos.mapNotNull { resolveInfo ->
            val pkgName = resolveInfo.activityInfo.packageName
            if (allowedPackageNames.contains(pkgName)) {
                AppInfo(
                    name = resolveInfo.loadLabel(pm).toString(),
                    packageName = pkgName,
                    icon = resolveInfo.loadIcon(pm)
                )
            } else null
        }.sortedBy { it.name }
        
        allowedApps = apps
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF0F4F8))) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF2196F3), Color(0xFF0D47A1))))
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = currentDate, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
                    Text(text = currentTime, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp))
                    ) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                    }
                }
            }
        }
        
        // App Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 100.dp),
            modifier = Modifier.weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(allowedApps) { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                            if (launchIntent != null) {
                                try {
                                    context.startActivity(launchIntent)
                                } catch (e: Exception) {
                                    android.widget.Toast.makeText(context, "Gagal membuka aplikasi: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                android.widget.Toast.makeText(context, "Aplikasi tidak dapat dibuka", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(8.dp)
                ) {
                    Image(
                        bitmap = app.icon.toBitmap(150, 150).asImageBitmap(),
                        contentDescription = app.name,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = app.name,
                        fontSize = 12.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.Medium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = Color.DarkGray
                    )
                }
            }
        }

        if (!isDeviceOwner) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFB300))
                    .padding(vertical = 8.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⚠️ Kiosk Mode belum aktif. Status bar dan tombol navigasi masih dapat diakses.",
                    color = Color.Black,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        }

        Button(
            onClick = { showStopConfirmation = true },
            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .fillMaxWidth(0.8f)
                .height(56.dp)
        ) {
            Text("Stop Bermain", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }

    if (showStopConfirmation) {
        AlertDialog(
            onDismissRequest = { showStopConfirmation = false },
            title = { Text("Konfirmasi Stop Bermain") },
            text = { Text("Apakah Anda yakin ingin berhenti bermain?\n\nSisa waktu akan hangus dan tidak dapat dikembalikan.") },
            confirmButton = {
                Button(
                    onClick = {
                        showStopConfirmation = false
                        onStopSessionClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Ya, Stop Bermain")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopConfirmation = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
