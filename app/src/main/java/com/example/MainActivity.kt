package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.StudyFlowAiRepository
import com.example.data.local.TimerPrefsStore
import com.example.data.remote.StudyFlowSyncRepository
import com.example.data.remote.StudyGroupRepository
import com.example.data.remote.authStateFlow
import com.example.data.remote.configureAppCheck
import com.example.ui.MainAppShell
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.StudyFlowTheme
import com.example.ui.viewmodel.StudyFlowViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check BEFORE any Firebase AI Logic / Firestore calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            StudyFlowRoot()
        }
    }
}

@Composable
private fun StudyFlowRoot() {
    val authUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val currentUser = authUser
    if (currentUser == null) {
        StudyFlowTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = { /* authStateFlow automatically transitions to authenticated UI */ })
        }
    } else {
        val appContext = LocalContext.current.applicationContext
        key(currentUser.uid) {
            val studyFlowViewModel: StudyFlowViewModel = viewModel(
                key = currentUser.uid,
                factory = viewModelFactory {
                    initializer {
                        StudyFlowViewModel(
                            syncRepo = StudyFlowSyncRepository(appContext),
                            groupRepo = StudyGroupRepository(appContext),
                            aiRepo = StudyFlowAiRepository(),
                            timerPrefs = TimerPrefsStore(appContext),
                            currentUserId = currentUser.uid,
                            defaultDisplayName = currentUser.displayName.orEmpty()
                        )
                    }
                }
            )
            val profile by studyFlowViewModel.profile.collectAsStateWithLifecycle()
            StudyFlowTheme(darkTheme = profile?.darkTheme ?: true) {
                MainAppShell(
                    viewModel = studyFlowViewModel,
                    userEmail = currentUser.email
                )
            }
        }
    }
}
