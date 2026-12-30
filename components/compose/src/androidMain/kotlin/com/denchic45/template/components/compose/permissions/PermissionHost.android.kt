// @component: permissions
// @module: components:compose
// @targets: android
// @requires: compose-runtime, kotlinx-coroutines-core, androidx-activity-compose
// @dependsOn: none
// @docs: components/docs/permissions.md

package com.denchic45.template.components.compose.permissions

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun PermissionHost(permissionManager: PermissionManager) {
    val androidManager = permissionManager as? AndroidPermissionManager ?: return
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        androidManager.onPermissionsResult(results)
    }

    DisposableEffect(androidManager, context, launcher) {
        androidManager.attach(
            activity = context.findActivity(),
            launcher = launcher::launch,
        )
        onDispose {
            androidManager.detach()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
