package net.rcdevgames.billingwaw.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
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
import kotlinx.coroutines.launch
import net.rcdevgames.billingwaw.data.AppDatabase
import net.rcdevgames.billingwaw.data.SettingsEntity
import net.rcdevgames.billingwaw.ui.components.RandomizedKeyboard
import net.rcdevgames.billingwaw.utils.CryptoUtils

@Composable
fun ConfirmPinScreen(
    originalPin: String,
    onConfirmSuccess: () -> Unit,
    onConfirmFailed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context) }
    var confirmPin by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB))))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(48.dp).padding(bottom = 8.dp))
            
            Text(
                text = "Konfirmasi PIN",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF4CAF50),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Text(
                text = "Masukkan kembali 6 digit PIN Anda",
                fontSize = 14.sp,
                color = Color.DarkGray,
                modifier = Modifier.padding(bottom = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            // Dots indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                for (i in 0 until 6) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                if (i < confirmPin.length) Color(0xFF4CAF50) else Color(0xFFE0E0E0),
                                shape = RoundedCornerShape(12.dp)
                            )
                    )
                }
            }
        }
        
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            RandomizedKeyboard(
                onNumberClick = { number ->
                    if (confirmPin.length < 6) {
                        confirmPin += number
                        if (confirmPin.length == 6) {
                            if (confirmPin == originalPin) {
                                scope.launch {
                                    val hashedPin = CryptoUtils.hashPin(confirmPin)
                                    db.settingsDao().saveSetting(SettingsEntity("kiosk_pin", hashedPin))
                                    onConfirmSuccess()
                                }
                            } else {
                                Toast.makeText(context, "PIN tidak cocok, ulangi lagi!", Toast.LENGTH_SHORT).show()
                                onConfirmFailed()
                            }
                        }
                    }
                },
                onDeleteClick = {
                    if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                }
            )
        }
    }
}
