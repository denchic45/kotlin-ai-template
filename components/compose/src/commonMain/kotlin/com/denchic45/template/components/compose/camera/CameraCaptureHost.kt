// @component: camera-capture
// @module: components:compose
// @targets: common, android, jvm, ios
// @requires: compose-runtime, kotlinx-coroutines-core
// @dependsOn: none
// @docs: components/docs/camera-capture.md

package com.denchic45.template.components.compose.camera

import androidx.compose.runtime.Composable

@Composable
expect fun CameraCaptureHost(cameraCaptureManager: CameraCaptureManager)
