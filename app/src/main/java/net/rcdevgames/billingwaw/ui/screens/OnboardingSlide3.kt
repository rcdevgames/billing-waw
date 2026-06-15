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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import net.rcdevgames.billingwaw.data.AppDatabase
import net.rcdevgames.billingwaw.data.SettingsEntity
import net.rcdevgames.billingwaw.ui.components.OnboardingIndicator
import net.rcdevgames.billingwaw.ui.components.RandomizedKeyboard
import net.rcdevgames.billingwaw.utils.CryptoUtils

@Composable
fun OnboardingSlide3(onNextClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context) }

    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isConfirmMode by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val currentPin = if (isConfirmMode) confirmPin else pin

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB))))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Indicator
        OnboardingIndicator(totalSlides = 5, currentSlide = 3, modifier = Modifier.padding(top = 16.dp, bottom = 24.dp))

        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            tint = if (isConfirmMode) Color(0xFF4CAF50) else Color(0xFF1976D2),
            modifier = Modifier.size(48.dp).padding(bottom = 8.dp)
        )

        Text(
            text = if (isConfirmMode) "Konfirmasi PIN" else "Buat PIN Baru",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isConfirmMode) Color(0xFF4CAF50) else Color(0xFF1976D2),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = if (isConfirmMode) "Masukkan kembali 6 digit PIN Anda"
                   else "Masukkan 6 digit angka untuk mengunci aplikasi",
            fontSize = 14.sp,
            color = Color.DarkGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Dot indicators
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            for (i in 0 until 6) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            if (i < currentPin.length) {
                                if (isConfirmMode) Color(0xFF4CAF50) else Color(0xFF1976D2)
                            } else Color(0xFFE0E0E0),
                            shape = RoundedCornerShape(12.dp)
                        )
                )
            }
        }

        // Error message
        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = Color.Red,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Keyboard
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            RandomizedKeyboard(
                onNumberClick = { number ->
                    if (currentPin.length < 6) {
                        if (isConfirmMode) {
                            confirmPin += number
                            if (confirmPin.length == 6) {
                                if (confirmPin == pin) {
                                    // Match - save and auto advance
                                    scope.launch {
                                        val hashedPin = CryptoUtils.hashPin(confirmPin)
                                        db.settingsDao().saveSetting(SettingsEntity("kiosk_pin", hashedPin))
                                        onNextClick()
                                    }
                                } else {
                                    // Mismatch - reset both
                                    errorMessage = "PIN tidak cocok, ulangi lagi!"
                                    Toast.makeText(context, "PIN tidak cocok!", Toast.LENGTH_SHORT).show()
                                    pin = ""
                                    confirmPin = ""
                                    isConfirmMode = false
                                    errorMessage = null
                                }
                            }
                        } else {
                            pin += number
                            if (pin.length == 6) {
                                isConfirmMode = true
                                errorMessage = null
                            }
                        }
                    }
                },
                onDeleteClick = {
                    if (isConfirmMode) {
                        if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                    } else {
                        if (pin.isNotEmpty()) pin = pin.dropLast(1)
                    }
                    errorMessage = null
                }
            )
        }
    }
}
