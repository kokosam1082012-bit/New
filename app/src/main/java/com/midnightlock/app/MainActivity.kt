package com.midnightlock.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.midnightlock.app.ui.MidnightTheme
import com.midnightlock.app.ui.Root

class MainActivity : ComponentActivity() {

    private lateinit var prefs: Prefs
    private var tick by mutableIntStateOf(0)
    private var authed by mutableStateOf(false)
    private var stoppedAt = 0L

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(applicationContext)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (prefs.protectionEnabled && prefs.hasPin() &&
            Permissions.hasUsageAccess(this) && Permissions.hasOverlay(this)
        ) {
            LockService.start(this)
        }

        setContent {
            MidnightTheme {
                Root(prefs = prefs, tick = tick, authed = authed, onAuthed = { authed = true })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Ask for the PIN again if the app was away for more than a minute.
        if (stoppedAt != 0L && System.currentTimeMillis() - stoppedAt > 60_000L) {
            authed = false
        }
    }

    override fun onResume() {
        super.onResume()
        tick++
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = System.currentTimeMillis()
    }
}
