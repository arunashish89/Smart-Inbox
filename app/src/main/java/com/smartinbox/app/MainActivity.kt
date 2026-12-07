package com.smartinbox.app

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Telephony
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.smartinbox.app.ui.screens.FinanceScreen
import com.smartinbox.app.ui.screens.HomeScreen
import com.smartinbox.app.ui.theme.SmartInboxTheme
import com.smartinbox.app.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val requestDefaultSmsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* handled via recomposition */ }

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SmartInboxTheme {
                val viewModel: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(
                        (application as SmartInboxApp).database.messageDao(),
                        applicationContext
                    )
                )

                val messages by viewModel.messages.collectAsState()
                val selectedCategory by viewModel.selectedCategory.collectAsState()
                val isLoading by viewModel.isLoading.collectAsState()
                val isDefault by viewModel.isDefaultSmsApp.collectAsState()

                var currentTab by remember { mutableIntStateOf(0) } // 0 = Inbox, 1 = Finance

                val permissionsState = rememberMultiplePermissionsState(
                    listOf(
                        android.Manifest.permission.READ_SMS,
                        android.Manifest.permission.RECEIVE_SMS
                    )
                )

                LaunchedEffect(permissionsState.allPermissionsGranted) {
                    if (permissionsState.allPermissionsGranted) {
                        viewModel.refresh()
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.checkDefaultSmsStatus()
                }

                when {
                    !permissionsState.allPermissionsGranted -> {
                        PermissionScreen(
                            onRequest = { permissionsState.launchMultiplePermissionRequest() }
                        )
                    }
                    else -> {
                        Scaffold(
                            bottomBar = {
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = currentTab == 0,
                                        onClick = { currentTab = 0 },
                                        icon = { Icon(Icons.Default.Inbox, contentDescription = null) },
                                        label = { Text("Inbox") }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == 1,
                                        onClick = { currentTab = 1 },
                                        icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
                                        label = { Text("Finance") }
                                    )
                                }
                            }
                        ) { padding ->
                            Box(modifier = Modifier.padding(padding)) {
                                when (currentTab) {
                                    0 -> HomeScreen(
                                        messages = messages,
                                        selectedCategory = selectedCategory,
                                        onCategorySelected = { viewModel.selectCategory(it) },
                                        onMessageClick = { /* TODO */ },
                                        onRefresh = { viewModel.refresh() },
                                        isLoading = isLoading,
                                        isDefaultSmsApp = isDefault,
                                        onRequestDefaultSms = { requestDefaultSmsRole() }
                                    )
                                    1 -> FinanceScreen(
                                        messages = messages,
                                        onBack = { currentTab = 0 }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun requestDefaultSmsRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager.isRoleAvailable(RoleManager.ROLE_SMS) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_SMS)
            ) {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
                requestDefaultSmsLauncher.launch(intent)
            }
        } else {
            val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
            intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, packageName)
            startActivity(intent)
        }
    }
}

@Composable
fun PermissionScreen(onRequest: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "SMS Permission Required",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Smart Inbox needs access to your messages\nto organize them into categories.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onRequest) {
                Text("Grant Permission")
            }
        }
    }
}
