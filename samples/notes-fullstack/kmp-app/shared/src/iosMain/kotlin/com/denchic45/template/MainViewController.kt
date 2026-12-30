package com.denchic45.template

import androidx.compose.ui.window.ComposeUIViewController
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.core.presentation.MainViewModel
import com.denchic45.template.core.util.initLogging
import org.koin.mp.KoinPlatform.getKoin
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import kotlin.uuid.Uuid

private class IosNotificationDelegate(
    private val onNoteClick: (NoteId) -> Unit
) : NSObject(), UNUserNotificationCenterDelegateProtocol {

    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit
    ) {
        val identifier = didReceiveNotificationResponse.notification.request.identifier
        Uuid.parseOrNull(identifier)?.let { uuid ->
            onNoteClick(NoteId(uuid))
        }
        withCompletionHandler()
    }
}

private var notificationDelegate: IosNotificationDelegate? = null

@OptIn(ExperimentalNativeApi::class)
fun MainViewController() = ComposeUIViewController {
    initLogging(isDebug = Platform.isDebugBinary)
    val mainViewModel = getKoin().get<MainViewModel>()
    if (notificationDelegate == null) {
        val delegate = IosNotificationDelegate { noteId ->
            mainViewModel.onOpenNoteFromNotification(noteId)
        }
        notificationDelegate = delegate
        UNUserNotificationCenter.currentNotificationCenter().delegate = delegate
    }
    App(mainViewModel)
}
