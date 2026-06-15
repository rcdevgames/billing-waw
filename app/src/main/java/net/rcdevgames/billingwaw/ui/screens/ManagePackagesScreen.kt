package net.rcdevgames.billingwaw.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import net.rcdevgames.billingwaw.data.AppDatabase
import net.rcdevgames.billingwaw.data.BillingPackage
import net.rcdevgames.billingwaw.data.SettingsEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagePackagesScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    val scope = rememberCoroutineScope()
    
    var packages by remember { mutableStateOf<List<BillingPackage>>(emptyList()) }
    var showAddDialog by remember { mutableStateOf(false) }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kelola Paket Billing", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1976D2),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Color(0xFF4CAF50)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Paket", tint = Color.White)
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF0F4F8)).padding(padding).padding(16.dp)) {
            if (packages.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada paket. Silakan tambah paket baru.", color = Color.Gray)
                }
            } else {
                LazyColumn {
                    items(packages) { pkg ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pkg.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text("${pkg.durationMinutes} Menit - Rp ${pkg.price}", color = Color.DarkGray)
                                }
                                IconButton(onClick = {
                                    val newList = packages.filter { it.id != pkg.id }
                                    packages = newList
                                    scope.launch {
                                        val jsonArray = JSONArray()
                                        newList.forEach {
                                            val obj = JSONObject()
                                            obj.put("id", it.id)
                                            obj.put("name", it.name)
                                            obj.put("durationMinutes", it.durationMinutes)
                                            obj.put("price", it.price)
                                            jsonArray.put(obj)
                                        }
                                        db.settingsDao().saveSetting(SettingsEntity("billing_packages", jsonArray.toString()))
                                    }
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color.Red)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var duration by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Paket Baru") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Paket (Cth: 1 Jam)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it },
                        label = { Text("Durasi (Menit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Harga (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val d = duration.toIntOrNull() ?: 0
                    val p = price.toLongOrNull() ?: 0L
                    if (name.isNotBlank() && d > 0) {
                        val newPkg = BillingPackage(UUID.randomUUID().toString(), name, d, p)
                        val newList = packages + newPkg
                        packages = newList
                        scope.launch {
                            val jsonArray = JSONArray()
                            newList.forEach {
                                val obj = JSONObject()
                                obj.put("id", it.id)
                                obj.put("name", it.name)
                                obj.put("durationMinutes", it.durationMinutes)
                                obj.put("price", it.price)
                                jsonArray.put(obj)
                            }
                            db.settingsDao().saveSetting(SettingsEntity("billing_packages", jsonArray.toString()))
                        }
                        showAddDialog = false
                    }
                }) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
