package net.rcdevgames.billingwaw.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.launch
import net.rcdevgames.billingwaw.data.AppDatabase
import net.rcdevgames.billingwaw.data.AppInfo
import net.rcdevgames.billingwaw.data.SettingsEntity
import net.rcdevgames.billingwaw.ui.components.OnboardingIndicator
import org.json.JSONArray

@Composable
fun OnboardingSlide4(onNextClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context) }

    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    val selectedApps = remember { mutableStateMapOf<String, Boolean>() }
    var allSelected by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, android.content.pm.PackageManager.MATCH_ALL)

        val apps = resolveInfos.map { resolveInfo ->
            AppInfo(
                name = resolveInfo.loadLabel(pm).toString(),
                packageName = resolveInfo.activityInfo.packageName,
                icon = resolveInfo.loadIcon(pm)
            )
        }.filter { it.packageName != context.packageName }
         .sortedBy { it.name }

        installedApps = apps

        // Load existing
        val savedAppsJson = db.settingsDao().getSetting("allowed_apps")
        if (savedAppsJson != null) {
            val jsonArray = JSONArray(savedAppsJson)
            for (i in 0 until jsonArray.length()) {
                selectedApps[jsonArray.getString(i)] = true
            }
            allSelected = selectedApps.filterValues { it }.size == apps.size
        }
    }

    val selectedCount = selectedApps.filterValues { it }.size
    val canProceed = selectedCount >= 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB))))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Indicator
        OnboardingIndicator(totalSlides = 5, currentSlide = 4, modifier = Modifier.padding(top = 16.dp, bottom = 24.dp))

        Text(
            text = "Pilih Aplikasi",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF1976D2),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = "Pilih minimal 1 aplikasi untuk ditampilkan di Home Screen ($selectedCount dipilih)",
            fontSize = 14.sp,
            color = Color.DarkGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Pilih Semua button
        Button(
            onClick = {
                allSelected = !allSelected
                installedApps.forEach { app ->
                    selectedApps[app.packageName] = allSelected
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (allSelected) Color(0xFF4CAF50) else Color(0xFF1976D2)
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            Text(
                text = if (allSelected) "Batal Pilih Semua" else "Pilih Semua",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        // Grid of apps
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(installedApps) { app ->
                    val isSelected = selectedApps[app.packageName] == true
                    AppGridItem(
                        app = app,
                        isSelected = isSelected,
                        onClick = {
                            selectedApps[app.packageName] = !isSelected
                            allSelected = selectedApps.filterValues { it }.size == installedApps.size
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Next Button
        Button(
            onClick = {
                val selectedList = selectedApps.filterValues { it }.keys.toList()
                val jsonArray = JSONArray()
                selectedList.forEach { jsonArray.put(it) }

                scope.launch {
                    db.settingsDao().saveSetting(SettingsEntity("allowed_apps", jsonArray.toString()))
                    Toast.makeText(context, "Daftar Aplikasi Disimpan", Toast.LENGTH_SHORT).show()
                    onNextClick()
                }
            },
            enabled = canProceed,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (canProceed) Color(0xFF4CAF50) else Color.LightGray,
                disabledContainerColor = Color.LightGray
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Lanjut", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
fun AppGridItem(
    app: AppInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) Color(0xFFE8F5E9) else Color.White)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) Color(0xFF4CAF50) else Color(0xFFE0E0E0),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Image(
                bitmap = app.icon.toBitmap(120, 120).asImageBitmap(),
                contentDescription = app.name,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
            )
            if (isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 8.dp, y = (-8).dp)
                        .size(20.dp)
                        .background(Color.White, shape = RoundedCornerShape(10.dp))
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = app.name,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) Color(0xFF388E3C) else Color.DarkGray,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
