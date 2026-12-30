package com.denchic45.template.core.ui.overlay

import androidx.lifecycle.ViewModel
import com.denchic45.template.core.ui.navigation.router.LatestPhotoIndex
import com.denchic45.template.core.ui.navigation.router.Router

class OverlayImagesViewModel(
    private val router: Router
) : ViewModel() {

    fun onDismiss(currentImageIndex: Int) {
        router.popWithResult(LatestPhotoIndex(currentImageIndex))
    }
}