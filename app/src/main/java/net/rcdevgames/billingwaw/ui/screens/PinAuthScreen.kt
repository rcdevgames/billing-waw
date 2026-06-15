package net.rcdevgames.billingwaw.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import net.rcdevgames.billingwaw.ui.components.RandomizedKeyboard
import net.rcdevgames.billingwaw.utils.CryptoUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinAuthScreen(
    onAuthSuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context) }
    
    var pin by remember { mutableStateOf("") }
    
    val prefs = context.getSharedPreferences("kiosk_prefs", Context.MODE_PRIVATE)
    var lockoutEndTime by remember { mutableLongStateOf(prefs.getLong("lockout_end_time", 0L)) }
    var failedAttempts by remember { mutableIntStateOf(prefs.getInt("failed_attempts", 0)) }
    
    var lockoutSecondsRemaining by remember { mutableIntStateOf(0) }

    LaunchedEffect(lockoutEndTime) {
        while (true) {
            val now = System.currentTimeMillis()
            if (now < lockoutEndTime) {
                lockoutSecondsRemaining = ((lockoutEndTime - now) / 1000).toInt()
            } else {
                lockoutSecondsRemaining = 0
            }
            kotlinx.coroutines.delay(1000)
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Autentikasi", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.Black
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFFDFDFD), Color(0xFFF0F4F8))))
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF1976D2), modifier = Modifier.size(48.dp).padding(bottom = 8.dp))
                
                Text(
                    text = "Masukkan PIN",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1976D2),
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                if (lockoutSecondsRemaining > 0) {
                    Text(
                        text = "Terlalu banyak percobaan gagal.\nCoba lagi dalam $lockoutSecondsRemaining detik.",
                        color = Color.Red,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                } else {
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
            }
            
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                RandomizedKeyboard(
                        onNumberClick = { number ->
                            if (lockoutSecondsRemaining > 0) {
                                Toast.makeText(context, "Tunggu waktu habis", Toast.LENGTH_SHORT).show()
                                return@RandomizedKeyboard
                            }
                            
                            if (pin.length < 6) {
                                pin += number
                                if (pin.length == 6) {
                                    scope.launch {
                                        val savedPinHash = db.settingsDao().getSetting("kiosk_pin")
                                        if (savedPinHash != null && CryptoUtils.verifyPin(pin, savedPinHash)) {
                                            prefs.edit().putInt("failed_attempts", 0).apply()
                                            failedAttempts = 0
                                            onAuthSuccess()
                                        } else {
                                            failedAttempts++
                                            prefs.edit().putInt("failed_attempts", failedAttempts).apply()
                                            
                                            if (failedAttempts >= 3) {
                                                val lockoutMins = when {
                                                    failedAttempts == 3 -> 1
                                                    failedAttempts in 4..5 -> 5
                                                    else -> 10
                                                }
                                                val lockEnd = System.currentTimeMillis() + (lockoutMins * 60 * 1000)
                                                prefs.edit().putLong("lockout_end_time", lockEnd).apply()
                                                lockoutEndTime = lockEnd
                                            }
                                            
                                            Toast.makeText(context, "PIN Salah!", Toast.LENGTH_SHORT).show()
                                            pin = ""
                                        }
                                    }
                                }
                            }
                        },
                        onDeleteClick = {
                            if (lockoutSecondsRemaining == 0 && pin.isNotEmpty()) {
                                pin = pin.dropLast(1)
                            }
                        }
                    )
                }
        }
    }
}
