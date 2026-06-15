package net.rcdevgames.billingwaw.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import net.rcdevgames.billingwaw.data.AppDatabase
import net.rcdevgames.billingwaw.data.BillingPackage
import net.rcdevgames.billingwaw.data.SettingsEntity
import net.rcdevgames.billingwaw.ui.components.OnboardingIndicator
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Composable
fun OnboardingSlide5(onFinishClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context) }

    var name by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var hasSavedPackage by remember { mutableStateOf(false) }

    // Check if packages already exist
    LaunchedEffect(Unit) {
        val savedJson = db.settingsDao().getSetting("billing_packages")
        if (savedJson != null && savedJson.isNotEmpty()) {
            hasSavedPackage = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB))))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Indicator
        OnboardingIndicator(totalSlides = 5, currentSlide = 5, modifier = Modifier.padding(top = 16.dp, bottom = 24.dp))

        Text(
            text = "Setting Paket",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF1976D2),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = "Buat minimal 1 paket billing untuk memulai",
            fontSize = 14.sp,
            color = Color.DarkGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        // Form fields
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nama Paket (Cth: 1 Jam)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF1976D2),
                unfocusedBorderColor = Color(0xFFBDBDBD)
            )
        )

        OutlinedTextField(
            value = duration,
            onValueChange = { duration = it.filter { c -> c.isDigit() } },
            label = { Text("Durasi (Menit)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF1976D2),
                unfocusedBorderColor = Color(0xFFBDBDBD)
            )
        )

        OutlinedTextField(
            value = price,
            onValueChange = { price = it.filter { c -> c.isDigit() } },
            label = { Text("Harga (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF1976D2),
                unfocusedBorderColor = Color(0xFFBDBDBD)
            )
        )

        // Simpan Button
        Button(
            onClick = {
                val d = duration.toIntOrNull() ?: 0
                val p = price.toLongOrNull() ?: 0L
                if (name.isNotBlank() && d > 0) {
                    val newPkg = BillingPackage(UUID.randomUUID().toString(), name, d, p)

                    scope.launch {
                        // Load existing packages
                        val existingJson = db.settingsDao().getSetting("billing_packages")
                        val jsonArray = if (existingJson != null && existingJson.isNotEmpty()) {
                            JSONArray(existingJson)
                        } else JSONArray()

                        val obj = JSONObject()
                        obj.put("id", newPkg.id)
                        obj.put("name", newPkg.name)
                        obj.put("durationMinutes", newPkg.durationMinutes)
                        obj.put("price", newPkg.price)
                        jsonArray.put(obj)

                        db.settingsDao().saveSetting(SettingsEntity("billing_packages", jsonArray.toString()))
                        hasSavedPackage = true
                        Toast.makeText(context, "Paket berhasil disimpan", Toast.LENGTH_SHORT).show()

                        // Clear form
                        name = ""
                        duration = ""
                        price = ""
                    }
                } else {
                    Toast.makeText(context, "Isi semua field dengan benar", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Simpan Paket", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }

        // Status if package saved
        if (hasSavedPackage) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
                Text(
                    text = "Paket sudah tersimpan",
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF388E3C),
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Selesai Button
        Button(
            onClick = onFinishClick,
            enabled = hasSavedPackage,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (hasSavedPackage) Color(0xFF4CAF50) else Color.LightGray,
                disabledContainerColor = Color.LightGray
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Selesai", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}
