# Keep JNI native methods
-keepclasseswithmembernames class net.rcdevgames.billingwaw.utils.NativeCrypto {
    native <methods>;
}

# Keep Room entities
-keep class net.rcdevgames.billingwaw.data.SettingsEntity { *; }
-keep class net.rcdevgames.billingwaw.data.ScannedQr { *; }
-keep class net.rcdevgames.billingwaw.data.BillingPackage { *; }

# Keep Room DAOs and Database
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep DeviceAdminReceiver (referenced in AndroidManifest)
-keep class net.rcdevgames.billingwaw.KioskDeviceAdminReceiver { *; }

# Keep data classes used with JSON serialization
-keep class net.rcdevgames.billingwaw.data.AppInfo { *; }

# Keep BillingService
-keep class net.rcdevgames.billingwaw.services.BillingService { *; }

# Keep line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
