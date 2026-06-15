package net.rcdevgames.billingwaw

import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.UserManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.json.JSONArray
import android.provider.Settings
import android.net.Uri
import android.content.Intent
import kotlinx.coroutines.launch
import net.rcdevgames.billingwaw.data.AppDatabase
import net.rcdevgames.billingwaw.ui.screens.*
import net.rcdevgames.billingwaw.ui.theme.BillingwawTheme

class MainActivity : ComponentActivity() {

    private lateinit var dpm: DevicePolicyManager
    private lateinit var adminComponentName: ComponentName

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isTablet = resources.configuration.smallestScreenWidthDp >= 600
        requestedOrientation = if (isTablet) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponentName = ComponentName(this, KioskDeviceAdminReceiver::class.java)

        setContent {
            BillingwawTheme {
                val navController = rememberNavController()
                val context = LocalContext.current
                val scope = androidx.compose.runtime.rememberCoroutineScope()
                val db = remember { AppDatabase.getDatabase(context) }
                
                var startDestination by remember { mutableStateOf<String?>(null) }
                var isOwner by remember { mutableStateOf(dpm.isDeviceOwnerApp(packageName)) }

                val allowedAppsJson by db.settingsDao().getSettingFlow("allowed_apps").collectAsState(initial = null)
                val allowedApps = remember(allowedAppsJson) {
                    if (allowedAppsJson != null) {
                        try {
                            val jsonArray = JSONArray(allowedAppsJson)
                            val list = mutableListOf<String>()
                            for (i in 0 until jsonArray.length()) {
                                list.add(jsonArray.getString(i))
                            }
                            list
                        } catch (e: Exception) {
                            emptyList()
                        }
                    } else emptyList()
                }

                LaunchedEffect(allowedApps, isOwner) {
                    if (isOwner) {
                        val packages = mutableListOf(packageName)
                        packages.addAll(allowedApps)
                        try {
                            dpm.setLockTaskPackages(adminComponentName, packages.toTypedArray())
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    val pin = db.settingsDao().getSetting("kiosk_pin")
                    val apps = db.settingsDao().getSetting("allowed_apps")
                    isOwner = dpm.isDeviceOwnerApp(packageName)
                    
                    if (pin != null && apps != null) {
                        if (isOwner) {
                            setupDeviceOwner()
                        }
                        
                        val endTimeStr = db.settingsDao().getSetting("active_session_end")
                        val endTime = endTimeStr?.toLongOrNull() ?: 0L
                        if (endTime > System.currentTimeMillis()) {
                            // Resume session
                            val intent = android.content.Intent(context, net.rcdevgames.billingwaw.services.BillingService::class.java)
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                context.startForegroundService(intent)
                            } else {
                                context.startService(intent)
                            }
                            startDestination = "home"
                        } else {
                            startDestination = "package_selection"
                        }
                    } else {
                        startDestination = "onboarding1"
                    }
                }

                if (startDestination != null) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination!!,
                        enterTransition = { slideInHorizontally(animationSpec = tween(500)) { it } + fadeIn(animationSpec = tween(500)) },
                        exitTransition = { slideOutHorizontally(animationSpec = tween(500)) { -it } + fadeOut(animationSpec = tween(500)) },
                        popEnterTransition = { slideInHorizontally(animationSpec = tween(500)) { -it } + fadeIn(animationSpec = tween(500)) },
                        popExitTransition = { slideOutHorizontally(animationSpec = tween(500)) { it } + fadeOut(animationSpec = tween(500)) }
                    ) {
                        composable("onboarding1") {
                            OnboardingSlide1(
                                onNextClick = { navController.navigate("onboarding2") }
                            )
                        }
                        composable("onboarding2") {
                            OnboardingSlide2(
                                onNextClick = { navController.navigate("onboarding3") }
                            )
                        }
                        composable("onboarding3") {
                            OnboardingSlide3(
                                onNextClick = { navController.navigate("onboarding4") }
                            )
                        }
                        composable("onboarding4") {
                            OnboardingSlide4(
                                onNextClick = { navController.navigate("onboarding5") }
                            )
                        }
                        composable("onboarding5") {
                            OnboardingSlide5(
                                onFinishClick = {
                                    // Re-check device owner status (may have changed during onboarding)
                                    isOwner = dpm.isDeviceOwnerApp(packageName)
                                    if (isOwner) {
                                        setupDeviceOwner()
                                    }
                                    navController.navigate("package_selection") {
                                        popUpTo("onboarding1") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("set_pin/{flow}") { backStackEntry ->
                            val flow = backStackEntry.arguments?.getString("flow") ?: "settings"
                            SetPinScreen(
                                onNextClick = { pin ->
                                    navController.navigate("confirm_pin/$flow/$pin")
                                }
                            )
                        }
                        composable("confirm_pin/{flow}/{pin}") { backStackEntry ->
                            val flow = backStackEntry.arguments?.getString("flow") ?: "settings"
                            val pin = backStackEntry.arguments?.getString("pin") ?: ""
                            ConfirmPinScreen(
                                originalPin = pin,
                                onConfirmSuccess = {
                                    navController.navigate("settings") {
                                        popUpTo("settings") { inclusive = true }
                                    }
                                    Toast.makeText(context, "PIN Berhasil Diubah", Toast.LENGTH_SHORT).show()
                                },
                                onConfirmFailed = {
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable("package_selection") {
                            PackageSelectionScreen(
                                isDeviceOwner = isOwner,
                                onActivateKiosk = { setupDeviceOwner() },
                                onPackageSelected = {
                                    navController.navigate("home") {
                                        popUpTo("package_selection") { inclusive = true }
                                    }
                                },
                                onSettingsClick = {
                                    navController.navigate("pin_auth") {
                                        launchSingleTop = true
                                    }
                                },
                                onScanQrClick = {
                                    navController.navigate("scanner") {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        composable("scanner") {
                            ScannerScreen(
                                onBackClick = { navController.popBackStack() },
                                onScanSuccess = {
                                    navController.navigate("home") {
                                        popUpTo("package_selection") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("home") {
                            HomeScreen(
                                isDeviceOwner = isOwner,
                                onSettingsClick = { 
                                    navController.navigate("pin_auth") {
                                        launchSingleTop = true
                                    } 
                                },
                                onStopSessionClick = {
                                    scope.launch {
                                        db.settingsDao().saveSetting(net.rcdevgames.billingwaw.data.SettingsEntity("active_session_end", ""))
                                        val intent = android.content.Intent(context, net.rcdevgames.billingwaw.services.BillingService::class.java).apply {
                                            action = "STOP_SERVICE"
                                        }
                                        context.startService(intent)
                                        navController.navigate("package_selection") {
                                            popUpTo("home") { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }
                        composable("pin_auth") {
                            PinAuthScreen(
                                onAuthSuccess = {
                                    navController.navigate("settings") {
                                        popUpTo("pin_auth") { inclusive = true }
                                    }
                                },
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                isDeviceOwner = isOwner,
                                onChangePinClick = { 
                                    navController.navigate("set_pin/settings") {
                                        launchSingleTop = true
                                    }
                                },
                                onChangeAppListClick = { 
                                    navController.navigate("manage_apps") {
                                        launchSingleTop = true
                                    }
                                },
                                onManagePackagesClick = {
                                    navController.navigate("manage_packages") {
                                        launchSingleTop = true
                                    }
                                },
                                onCheckPermissionsClick = {
                                    navController.navigate("permission_check") {
                                        launchSingleTop = true
                                    }
                                },
                                onExitKioskClick = {
                                    exitKioskMode()
                                },
                                onRevokeAuthClick = {
                                    revokeDeviceOwner()
                                },
                                onBackClick = {
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable("manage_apps") {
                            ManageAppsScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("manage_packages") {
                            ManagePackagesScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("permission_check") {
                            PermissionCheckScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun setupDeviceOwner() {
        try {
            dpm.setLockTaskPackages(adminComponentName, arrayOf(packageName))
            applyKioskPolicies(true)
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) {
                startLockTask()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun exitKioskMode() {
        try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            if (am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) {
                stopLockTask()
                Toast.makeText(this, "Exited Kiosk Mode", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Not in Kiosk Mode", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to exit Kiosk Mode: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    @Suppress("DEPRECATION")
    private fun revokeDeviceOwner() {
        try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            if (am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) {
                stopLockTask()
            }
            dpm.clearDeviceOwnerApp(packageName)
            Toast.makeText(this, "Hak Device Owner Berhasil Dicabut!", Toast.LENGTH_LONG).show()
            recreate() // Restart activity so it goes back to setup screen
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal mencabut hak: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyKioskPolicies(active: Boolean) {
        val restrictions = arrayOf(
            UserManager.DISALLOW_FACTORY_RESET,
            UserManager.DISALLOW_SAFE_BOOT,
            UserManager.DISALLOW_MOUNT_PHYSICAL_MEDIA,
            UserManager.DISALLOW_ADD_USER,
            UserManager.DISALLOW_SYSTEM_ERROR_DIALOGS,
            UserManager.DISALLOW_APPS_CONTROL,
            UserManager.DISALLOW_CONFIG_DATE_TIME
        )

        for (restriction in restrictions) {
            if (active) {
                dpm.addUserRestriction(adminComponentName, restriction)
            } else {
                dpm.clearUserRestriction(adminComponentName, restriction)
            }
        }

        if (active) {
            dpm.setLockTaskFeatures(adminComponentName, DevicePolicyManager.LOCK_TASK_FEATURE_NONE)
        }
    }
}