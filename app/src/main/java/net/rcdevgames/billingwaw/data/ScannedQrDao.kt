package net.rcdevgames.billingwaw.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ScannedQrDao {
    @Query("SELECT EXISTS(SELECT 1 FROM scanned_qrs WHERE qrId = :qrId)")
    suspend fun isQrScanned(qrId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(scannedQr: ScannedQr)
}
