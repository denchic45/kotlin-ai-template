package com.denchic45.template

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.denchic45.template.core.notifications.AndroidNotificationPermissionManager
import com.denchic45.template.core.notifications.ReminderNotificationConstants
import com.denchic45.template.core.presentation.MainViewModel
import kotlinx.coroutines.CompletableDeferred
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by inject()
    private val permissionManager: AndroidNotificationPermissionManager by inject()

    private var permissionDeferred: CompletableDeferred<Boolean>? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionDeferred?.complete(granted)
        permissionDeferred = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        permissionManager.setPermissionRequester {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val deferred = CompletableDeferred<Boolean>()
                permissionDeferred = deferred
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                deferred.await()
            } else {
                true
            }
        }

        splashScreen.setKeepOnScreenCondition {
            viewModel.isAuthorized.value == null
        }

        handleNotificationIntent(intent)

        enableEdgeToEdge()

        setContent {
            App(viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    override fun onDestroy() {
        permissionManager.clearPermissionRequester()
        permissionDeferred?.cancel()
        permissionDeferred = null
        super.onDestroy()
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val rawNoteId = intent?.getStringExtra(ReminderNotificationConstants.EXTRA_NOTE_ID)
            ?: return
        intent.removeExtra(ReminderNotificationConstants.EXTRA_NOTE_ID)
        viewModel.onOpenNoteFromNotification(rawNoteId)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
