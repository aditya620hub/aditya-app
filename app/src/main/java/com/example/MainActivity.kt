package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.FactoryRepository
import com.example.data.SessionRole
import com.example.data.UiState
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.CustomerLinkScreen
import com.example.ui.screens.CustomerPortalScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ShreeDurgaTheme
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.CustomerViewModel
import com.example.viewmodel.SessionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShreeDurgaTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        WelcomeAuthScreen(
            onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedRoot(
                currentUserId = uid,
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedRoot(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val sessionViewModel: SessionViewModel = viewModel(
        key = "session_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SessionViewModel(FactoryRepository(db), currentUserId)
            }
        }
    )

    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    val linkBusy by sessionViewModel.linkBusy.collectAsStateWithLifecycle()
    val linkMessage by sessionViewModel.linkMessage.collectAsStateWithLifecycle()

    when (val state = sessionState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CreamBackground),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = CrimsonPrimary)
                    Text(
                        text = "SHREE DURGA FOOD PRODUCT\nKhata Load Ho Raha Hai...",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonPrimary,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CreamBackground)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { sessionViewModel.refreshRole() },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                    ) {
                        Text("Dobara Koshish Karein")
                    }
                    OutlinedButton(onClick = { signOut(credentialManager, scope) }) {
                        Text("Logout Karein")
                    }
                }
            }
        }

        is UiState.Success -> {
            when (val role = state.data) {
                is SessionRole.UnlinkedCustomer -> {
                    CustomerLinkScreen(
                        userEmail = userEmail,
                        isBusy = linkBusy,
                        errorMessage = linkMessage,
                        onLinkSubmit = { code, mobile, pin ->
                            sessionViewModel.linkCustomer(code, mobile, pin)
                        },
                        onRetryRoleCheck = {
                            sessionViewModel.clearLinkMessage()
                            sessionViewModel.refreshRole()
                        }
                    )
                }

                is SessionRole.Admin -> {
                    val adminViewModel: AdminViewModel = viewModel(
                        key = "admin_$currentUserId",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                AdminViewModel(FactoryRepository(db), currentUserId)
                            }
                        }
                    )
                    AdminPortalScreen(
                        userProfile = role.profile,
                        viewModel = adminViewModel
                    )
                }

                is SessionRole.Customer -> {
                    val customerViewModel: CustomerViewModel = viewModel(
                        key = "cust_$currentUserId",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                CustomerViewModel(FactoryRepository(db), currentUserId)
                            }
                        }
                    )
                    CustomerPortalScreen(
                        userProfile = role.profile,
                        viewModel = customerViewModel
                    )
                }
            }
        }
    }
}
