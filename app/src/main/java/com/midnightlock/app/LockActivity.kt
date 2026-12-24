package com.midnightlock.app

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.fragment.app.FragmentActivity
import com.midnightlock.app.ui.MidnightTheme
import com.midnightlock.app.ui.PinDots
import com.midnightlock.app.ui.PinPad
import kotlinx.coroutines.delay

class LockActivity : FragmentActivity() {

    private lateinit var prefs: Prefs
    private lateinit var pkg: String
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(applicationContext)
        pkg = intent.getStringExtra(EXTRA_PKG).orEmpty()

        if (!prefs.hasPin() || pkg.isEmpty()) {
            finish()
            return
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })

        val useBiometric = prefs.biometricEnabled && Permissions.biometricAvailable(this)

        biometricPrompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlock()
                }
            }
        )
        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.unlock_title))
            .setNegativeButtonText(getString(R.string.use_pin))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()

        val appLabel = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            pkg
        }
        val appIcon = try {
            packageManager.getApplicationIcon(pkg).toBitmap(160, 160).asImageBitmap()
        } catch (e: Exception) {
            null
        }

        setContent {
            MidnightTheme {
                var entered by remember { mutableStateOf("") }
                var error by remember { mutableStateOf(false) }
                var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

                LaunchedEffect(Unit) {
                    if (useBiometric) biometricPrompt.authenticate(promptInfo)
                }
                LaunchedEffect(Unit) {
                    while (true) {
                        now = System.currentTimeMillis()
                        delay(500)
                    }
                }

                val remainingSec = ((LockState.lockedUntil - now) / 1000L).toInt() + 1
                val blocked = now < LockState.lockedUntil

                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (appIcon != null) {
                            Image(
                                bitmap = appIcon,
                                contentDescription = appLabel,
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                        Text(
                            text = stringResource(R.string.locked_app, appLabel),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(24.dp))
                        PinDots(length = Prefs.PIN_LENGTH, filled = entered.length, error = error)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = when {
                                blocked -> stringResource(R.string.too_many, remainingSec)
                                error -> stringResource(R.string.wrong_pin)
                                else -> ""
                            },
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.height(24.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        PinPad(
                            enabled = !blocked,
                            onDigit = { d ->
                                if (entered.length < Prefs.PIN_LENGTH) {
                                    error = false
                                    entered += d
                                    if (entered.length == Prefs.PIN_LENGTH) {
                                        if (prefs.verifyPin(entered)) {
                                            unlock()
                                        } else {
                                            LockState.registerFailure(System.currentTimeMillis())
                                            error = true
                                            entered = ""
                                        }
                                    }
                                }
                            },
                            onDelete = {
                                if (entered.isNotEmpty()) entered = entered.dropLast(1)
                            },
                            bioLabel = if (useBiometric) stringResource(R.string.fingerprint) else null,
                            onBio = if (useBiometric) ({ biometricPrompt.authenticate(promptInfo) }) else null
                        )
                    }
                }
            }
        }
    }

    private fun unlock() {
        LockState.unlock(pkg)
        finish()
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
        finish()
    }

    companion object {
        const val EXTRA_PKG = "pkg"
    }
}
