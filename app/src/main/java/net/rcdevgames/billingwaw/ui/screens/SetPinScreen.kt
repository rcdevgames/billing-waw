package net.rcdevgames.billingwaw.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.rcdevgames.billingwaw.ui.components.RandomizedKeyboard

@Composable
fun SetPinScreen(onNextClick: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }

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
            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF1976D2), modifier = Modifier.size(48.dp).padding(bottom = 8.dp))
            
            Text(
                text = "Buat PIN Baru",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1976D2),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Text(
                text = "Masukkan 6 digit angka untuk mengunci aplikasi",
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
                                if (i < pin.length) Color(0xFF1976D2) else Color(0xFFE0E0E0),
                                shape = RoundedCornerShape(12.dp)
                            )
                    )
                }
            }
        }
        
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            RandomizedKeyboard(
                onNumberClick = { number ->
                    if (pin.length < 6) {
                        pin += number
                        if (pin.length == 6) {
                            onNextClick(pin)
                        }
                    }
                },
                onDeleteClick = {
                    if (pin.isNotEmpty()) pin = pin.dropLast(1)
                }
            )
        }
    }
}
