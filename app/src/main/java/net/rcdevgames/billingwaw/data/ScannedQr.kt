package net.rcdevgames.billingwaw.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scanned_qrs")
data class ScannedQr(
    @PrimaryKey
    val qrId: String,
    val scannedAt: Long
)
