package com.kgudel.locking_recorder

import android.Manifest
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.kgudel.locking_recorder.ui.HomeScreen
import com.kgudel.locking_recorder.ui.InformationScreen
import com.kgudel.locking_recorder.ui.RecordingScreen
import com.kgudel.locking_recorder.ui.SettingsScreen
import com.kgudel.locking_recorder.ui.theme.ImBeingArrestedTheme

class MainActivity : ComponentActivity() {

    private lateinit var devicePolicyManager: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    private var recordingService: RecordingService? = null
    private var isBound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            val binder = service as RecordingService.LocalBinder
            recordingService = binder.getService()
            isBound = true
            
            if (recordingService?.isRecordingActive() == true) {
                isRecordingStarted = true
            }
        }

        override fun onServiceDisconnected(arg0: ComponentName) {
            isBound = false
            recordingService = null
        }
    }

    private var segment_video by mutableStateOf(true)
    private var show_script by mutableStateOf(true)
    private val segmentDurationMs = 30000L
    private var isRecordingStarted by mutableStateOf(false)

    private val adminLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (devicePolicyManager.isAdminActive(adminComponent)) {
                lockAndShow()
            } else {
                Toast.makeText(this, "Device Admin activation failed", Toast.LENGTH_SHORT).show()
            }
        }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        super.onCreate(savedInstanceState)

        devicePolicyManager = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, MyDeviceAdminReceiver::class.java)

        setupLockScreenVisibility()

        enableEdgeToEdge()
        setContent {
            ImBeingArrestedTheme {
                val context = LocalContext.current
                val keyguardManager =
                    remember { context.getSystemService(KEYGUARD_SERVICE) as KeyguardManager }
                var isLocked by remember { mutableStateOf<Boolean>(keyguardManager.isKeyguardLocked) }
                var showSettings by remember { mutableStateOf(false) }
                var showInfo by remember { mutableStateOf(false) }

                val sharedPrefs =
                    remember { context.getSharedPreferences("app_prefs", MODE_PRIVATE) }
                var hasOpenedInfo by remember {
                    mutableStateOf(sharedPrefs.getBoolean("has_opened_info", false))
                }

                LaunchedEffect(Unit) {
                    show_script = sharedPrefs.getBoolean("show_script", true)
                    segment_video = sharedPrefs.getBoolean("segment_video", true)
                }

                LaunchedEffect(isLocked) {
                    if (!isLocked && isRecordingStarted) {
                        showSettings = false
                        showInfo = false
                    }
                }

                DisposableEffect(context) {
                    val receiver = object : BroadcastReceiver() {
                        override fun onReceive(context: Context?, intent: Intent?) {
                            isLocked = keyguardManager.isKeyguardLocked
                            if (intent?.action == Intent.ACTION_USER_PRESENT && isRecordingStarted) {
                                showSettings = false
                                showInfo = false
                                // Bring activity to front upon unlock
                                val startIntent = Intent(context, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                }
                                context?.startActivity(startIntent)
                            }
                        }
                    }
                    val filter = IntentFilter().apply {
                        addAction(Intent.ACTION_SCREEN_ON)
                        addAction(Intent.ACTION_SCREEN_OFF)
                        addAction(Intent.ACTION_USER_PRESENT)
                    }
                    context.registerReceiver(receiver, filter)
                    onDispose {
                        context.unregisterReceiver(receiver)
                    }
                }

                var hasPermissions by remember {
                    mutableStateOf(checkAllPermissions())
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                    onResult = { permissions ->
                        hasPermissions = permissions.all { it.value }
                    }
                )

                LaunchedEffect(key1 = true) {
                    if (!hasPermissions) {
                        val permissions = mutableListOf(
                            Manifest.permission.CAMERA,
                            Manifest.permission.RECORD_AUDIO
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        permissionLauncher.launch(permissions.toTypedArray())
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        if (showSettings || showInfo) {
                            TopAppBar(
                                title = { Text(if (showSettings) "Settings" else "Information") },
                                navigationIcon = {
                                    IconButton(onClick = {
                                        showSettings = false
                                        showInfo = false
                                    }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back"
                                        )
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    when {
                        showSettings -> {
                            SettingsScreen(
                                segmentVideo = segment_video,
                                onSegmentVideoChange = { newValue ->
                                    segment_video = newValue
                                    sharedPrefs.edit().putBoolean("segment_video", newValue).apply()
                                },
                                showScript = show_script,
                                onShowScriptChange = { newValue ->
                                    show_script = newValue
                                    sharedPrefs.edit().putBoolean("show_script", newValue).apply()
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        showInfo -> {
                            LaunchedEffect(Unit) {
                                if (!hasOpenedInfo) {
                                    hasOpenedInfo = true
                                    sharedPrefs.edit().putBoolean("has_opened_info", true).apply()
                                }
                            }
                            InformationScreen(innerPadding = innerPadding)
                        }

                        !isRecordingStarted -> {
                            HomeScreen(
                                onStartRecording = {
                                    if (hasPermissions) {
                                        isRecordingStarted = true
                                        startRecordingService()
                                    } else {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Permissions required",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onShowInfo = { showInfo = true },
                                onShowSettings = { showSettings = true },
                                hasOpenedInfo = hasOpenedInfo
                            )
                        }

                        else -> {
                            RecordingScreen(
                                showScript = show_script,
                                isLocked = isLocked,
                                onStopRecording = {
                                    isRecordingStarted = false
                                    stopRecordingService()
                                },
                                onSurfaceProviderReady = { surfaceProvider ->
                                    recordingService?.setSurfaceProvider(surfaceProvider)
                                },
                                innerPadding = innerPadding
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!isBound) {
            Intent(this, RecordingService::class.java).also { intent ->
                bindService(intent, connection, Context.BIND_AUTO_CREATE)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isRecordingStarted) {
            if (isBound) {
                recordingService?.setSurfaceProvider(null)
                unbindService(connection)
                isBound = false
            }
        }
    }

    private fun checkAllPermissions(): Boolean {
        val camera = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val audio = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        return camera && audio && notifications
    }

    private fun startRecordingService() {
        val intent = Intent(this, RecordingService::class.java).apply {
            action = RecordingService.ACTION_START_RECORDING
            putExtra(RecordingService.EXTRA_SEGMENT_VIDEO, segment_video)
            putExtra(RecordingService.EXTRA_SEGMENT_DURATION_MS, segmentDurationMs)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        
        Handler(Looper.getMainLooper()).postDelayed({
            if (isRecordingStarted) {
                requestDeviceAdminAndLock()
            }
        }, 1200)
    }

    private fun stopRecordingService() {
        val intent = Intent(this, RecordingService::class.java).apply {
            action = RecordingService.ACTION_STOP_RECORDING
        }
        startService(intent)
        
        isRecordingStarted = false
        if (isBound) {
            recordingService?.setSurfaceProvider(null)
            unbindService(connection)
            isBound = false
        }
    }

    private fun setupLockScreenVisibility() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON)
    }

    private fun requestDeviceAdminAndLock() {
        if (!devicePolicyManager.isAdminActive(adminComponent)) {
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Required to secure the device during recording."
                )
            }
            adminLauncher.launch(intent)
        } else {
            lockAndShow()
        }
    }

    private fun lockAndShow() {
        setupLockScreenVisibility()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON)
        
        devicePolicyManager.lockNow()

        val handler = Handler(Looper.getMainLooper())
        val wakeupAction = object : Runnable {
            var retries = 0
            override fun run() {
                if (isRecordingStarted && retries < 3) {
                    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
                    @Suppress("DEPRECATION")
                    val screenLock = powerManager.newWakeLock(
                        PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                        "ImBeingArrested:WakeUp"
                    )
                    screenLock.acquire(1000)
                    screenLock.release()
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        setShowWhenLocked(false)
                        setShowWhenLocked(true)
                        setTurnScreenOn(false)
                        setTurnScreenOn(true)
                    }
                    
                    retries++
                    handler.postDelayed(this, 1500)
                }
            }
        }
        
        handler.postDelayed(wakeupAction, 500)
        handler.postDelayed(wakeupAction, 1500)
    }
}
