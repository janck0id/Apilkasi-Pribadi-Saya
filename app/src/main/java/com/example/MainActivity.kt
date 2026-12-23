package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import com.example.ui.AsistenDikaRoot
import com.example.ui.state.MainViewModel

class MainActivity : FragmentActivity() {

    private lateinit var viewModel: MainViewModel
    private var wentToBackground = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as AsistenDikaApp
        val factory = MainViewModel.Factory(
            repository = app.repository,
            preferences = app.preferences,
            backupManager = app.backupManager,
            geminiApiClient = app.geminiApiClient
        )
        viewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]

        val biometricAvailable = isBiometricAvailable()

        setContent {
            AsistenDikaRoot(
                viewModel = viewModel,
                biometricAvailable = biometricAvailable,
                onRequestBiometricUnlock = { showBiometricPrompt() }
            )
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            wentToBackground = true
        }
    }

    override fun onStart() {
        super.onStart()
        if (wentToBackground) {
            wentToBackground = false
            viewModel.lockIfEnabled()
        }
    }

    private fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(this)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun showBiometricPrompt() {
        if (!isBiometricAvailable()) return
        val executor = ContextCompat.getMainExecutor(this)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                viewModel.unlockWithBiometric()
            }
        }
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka Asisten Dika")
            .setSubtitle("Gunakan sidik jari untuk masuk")
            .setNegativeButtonText("Gunakan PIN")
            .build()
        BiometricPrompt(this, executor, callback).authenticate(promptInfo)
    }
}
