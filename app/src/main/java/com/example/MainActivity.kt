package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.configureAppCheck
import com.example.data.AppPreferences
import com.example.localization.BlexyonStrings
import com.example.localization.LocalBlexyonStrings
import com.example.ui.BlexyonMainShell
import com.example.ui.SharedRadarPayload
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.BlexyonTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private lateinit var appPreferences: AppPreferences
    private val pendingShareFlow = MutableStateFlow<SharedRadarPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        appPreferences = AppPreferences(applicationContext)
        extractShareIntent(intent)

        setContent {
            val currentLanguage by appPreferences.language.collectAsStateWithLifecycle()
            val currentThemeMode by appPreferences.themeMode.collectAsStateWithLifecycle()
            val onboardingCompleted by appPreferences.onboardingCompleted.collectAsStateWithLifecycle()
            val pendingShare by pendingShareFlow.collectAsStateWithLifecycle()

            val strings = remember(currentLanguage) { BlexyonStrings.forLanguage(currentLanguage) }
            val layoutDirection = if (currentLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDirection,
                LocalBlexyonStrings provides strings
            ) {
                BlexyonTheme(
                    themeMode = currentThemeMode,
                    isArabic = currentLanguage.isRtl
                ) {
                    when {
                        !onboardingCompleted -> {
                            OnboardingScreen(
                                currentLanguage = currentLanguage,
                                onSelectLanguage = appPreferences::setLanguage,
                                onFinishOnboarding = appPreferences::markOnboardingCompleted
                            )
                        }
                        currentUser == null -> {
                            AuthScreen(
                                currentLanguage = currentLanguage,
                                onSelectLanguage = appPreferences::setLanguage,
                                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                            )
                        }
                        else -> {
                            val user = currentUser!!
                            key(user.uid) {
                                BlexyonMainShell(
                                    currentUser = user,
                                    currentLanguage = currentLanguage,
                                    currentThemeMode = currentThemeMode,
                                    pendingShare = pendingShare,
                                    onConsumeShare = { pendingShareFlow.value = null },
                                    onSelectLanguage = appPreferences::setLanguage,
                                    onSelectThemeMode = appPreferences::setThemeMode
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractShareIntent(intent)
    }

    private fun extractShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
        if (sharedText.isEmpty() && sharedSubject.isEmpty()) return

        val urlMatch = Regex("""https?://\S+""").find(sharedText)?.value ?: ""
        val promptText = if (sharedSubject.isNotBlank() && urlMatch.isNotBlank()) {
            "$sharedSubject — $urlMatch"
        } else {
            sharedText.ifBlank { sharedSubject }
        }
        pendingShareFlow.value = SharedRadarPayload(
            url = urlMatch,
            title = sharedSubject.take(60),
            prompt = promptText.take(2000)
        )
    }
}
