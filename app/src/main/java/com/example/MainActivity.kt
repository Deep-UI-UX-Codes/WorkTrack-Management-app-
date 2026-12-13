package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DemoWorkTrackRepository
import com.example.data.FirestoreWorkTrackRepository
import com.example.data.attemptAutoSignIn
import com.example.data.signOutUser
import com.example.model.WorkspaceRole
import com.example.ui.screens.AuthAndWelcomeScreen
import com.example.ui.screens.WorkTrackMainScaffold
import com.example.ui.theme.WorkTrackProTheme
import com.example.viewmodel.WorkTrackViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class DemoSession(
  val role: WorkspaceRole,
  val employeeId: String?,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      WorkTrackProTheme {
        WorkTrackAppRoot()
      }
    }
  }
}

@Composable
fun WorkTrackAppRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  var demoSession by remember { mutableStateOf<DemoSession?>(null) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null && demoSession == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  when {
    demoSession != null -> {
      val session = demoSession!!
      key("demo_${session.role.name}_${session.employeeId ?: "admin"}") {
        val demoViewModel: WorkTrackViewModel = viewModel(
          key = "demo_workspace",
          factory = viewModelFactory {
            initializer {
              WorkTrackViewModel(
                repository = DemoWorkTrackRepository(),
                currentUserId = "demo_user",
                isDemoMode = true,
                initialRole = session.role,
                initialDemoEmployeeId = session.employeeId,
              )
            }
          },
        )
        LaunchedEffect(session) {
          demoViewModel.setRole(session.role)
          if (session.employeeId != null) {
            demoViewModel.setSelectedEmployeeId(session.employeeId)
          }
        }
        WorkTrackMainScaffold(
          viewModel = demoViewModel,
          userEmail = "demo@worktrackpro.in",
          userDisplayName = "Demo HR Admin",
          onExitDemoOrSignOut = { demoSession = null },
        )
      }
    }

    currentUser != null -> {
      val user = currentUser!!
      val uid = user.uid
      key(uid) {
        val liveViewModel: WorkTrackViewModel = viewModel(
          key = uid,
          factory = viewModelFactory {
            initializer {
              val app = checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
              val databaseId = app.getString(R.string.firestore_database_id)
              val db = FirebaseFirestore.getInstance(databaseId)
              WorkTrackViewModel(
                repository = FirestoreWorkTrackRepository(db, Firebase.auth),
                currentUserId = uid,
                isDemoMode = false,
                initialRole = WorkspaceRole.HR_ADMIN,
              )
            }
          },
        )
        WorkTrackMainScaffold(
          viewModel = liveViewModel,
          userEmail = user.email.orEmpty(),
          userDisplayName = user.displayName.orEmpty(),
          onExitDemoOrSignOut = {
            signOutUser(credentialManager = credentialManager, scope = scope)
          },
          onSwitchToDemoFromExpired = {
            demoSession = DemoSession(WorkspaceRole.HR_ADMIN, null)
          },
        )
      }
    }

    else -> {
      AuthAndWelcomeScreen(
        onStartDemo = { role, empId ->
          demoSession = DemoSession(role, empId)
        },
        onAuthSuccess = {
          currentUser = Firebase.auth.currentUser
        },
      )
    }
  }
}
