package com.denchic45.template

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.denchic45.template.core.theme.AppTheme
import com.denchic45.template.core.ui.components.AppEventHandlerHost
import com.denchic45.template.core.ui.components.LoadingHost
import com.denchic45.template.core.ui.navigation.AppNavDisplay

@Composable
fun App() {
    AppTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppNavDisplay()
                AppEventHandlerHost(modifier = Modifier.align(Alignment.BottomCenter))
                LoadingHost()
            }
        }
    }
}
