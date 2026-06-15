package net.rcdevgames.billingwaw.ui.screens

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import net.rcdevgames.billingwaw.data.AppDatabase
import net.rcdevgames.billingwaw.data.ScannedQr
import net.rcdevgames.billingwaw.data.SettingsEntity
import net.rcdevgames.billingwaw.services.BillingService
import net.rcdevgames.billingwaw.utils.DeviceIdentifier
import net.rcdevgames.billingwaw.utils.NativeCrypto
import org.json.JSONObject
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(onBackClick: () -> Unit, onScanSuccess: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val db = remember { AppDatabase.getDatabase(context) }
    val scope = rememberCoroutineScope()
    
    val deviceId = remember { DeviceIdentifier.getShortDeviceId(context) }
    var isProcessing by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scan QR Kasir") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1976D2),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        
                        val options = BarcodeScannerOptions.Builder()
                            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                            .build()
                        val scanner = BarcodeScanning.getClient(options)
                        
                        val imageAnalysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            
                        imageAnalysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                            if (isProcessing) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            
                            val mediaImage = imageProxy.image
                            if (mediaImage != null) {
                                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                scanner.process(image)
                                    .addOnSuccessListener { barcodes ->
                                        for (barcode in barcodes) {
                                            val rawValue = barcode.rawValue
                                            if (rawValue != null && !isProcessing) {
                                                isProcessing = true
                                                scope.launch {
                                                    handleScannedQr(rawValue, deviceId, db, context, onScanSuccess) {
                                                        isProcessing = false
                                                    }
                                                }
                                                break
                                            }
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } else {
                                imageProxy.close()
                            }
                        }
                        
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageAnalysis
                            )
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
            
            if (isProcessing) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

private suspend fun handleScannedQr(
    encryptedText: String,
    currentDeviceId: String,
    db: AppDatabase,
    context: android.content.Context,
    onSuccess: () -> Unit,
    onFail: () -> Unit
) {
    try {
        val decryptedStr = NativeCrypto.decrypt(encryptedText)
        if (decryptedStr == null) {
            Toast.makeText(context, "QR Tidak Valid (Dekripsi Gagal)", Toast.LENGTH_SHORT).show()
            onFail()
            return
        }
        
        val json = JSONObject(decryptedStr)
        val durationMinutes = json.getInt("durasi_menit")
        val targetDevice = json.getString("target_device")
        val qrId = json.getString("qr_id")
        val timestamp = json.getLong("timestamp")
        
        // 1. Validasi Target Device
        if (targetDevice != currentDeviceId) {
            Toast.makeText(context, "QR ini bukan untuk tablet ini!", Toast.LENGTH_LONG).show()
            onFail()
            return
        }
        
        // 2. Validasi Timestamp (Maksimal 2 menit / 120000 ms yang lalu)
        val currentTime = System.currentTimeMillis() / 1000
        if (currentTime - timestamp > 120) { // 120 detik
            Toast.makeText(context, "QR Sudah Kadaluarsa", Toast.LENGTH_LONG).show()
            onFail()
            return
        }
        
        // 3. Validasi Replay Attack (Cek DB)
        val isScanned = db.scannedQrDao().isQrScanned(qrId)
        if (isScanned) {
            Toast.makeText(context, "QR ini sudah pernah dipakai!", Toast.LENGTH_LONG).show()
            onFail()
            return
        }
        
        // 4. Sukses! Catat ke DB dan mulai sesi
        db.scannedQrDao().insert(ScannedQr(qrId, currentTime))
        
        val endTimeMillis = System.currentTimeMillis() + (durationMinutes * 60 * 1000L)
        db.settingsDao().saveSetting(SettingsEntity("active_session_end", endTimeMillis.toString()))
        
        val intent = Intent(context, BillingService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
        
        Toast.makeText(context, "Pembayaran Berhasil! Sesi Dimulai", Toast.LENGTH_LONG).show()
        onSuccess()
        
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Format QR Salah", Toast.LENGTH_SHORT).show()
        onFail()
    }
}
