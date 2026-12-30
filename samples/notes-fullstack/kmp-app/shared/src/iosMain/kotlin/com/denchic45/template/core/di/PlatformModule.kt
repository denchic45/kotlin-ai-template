package com.denchic45.template.core.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room3.Room
import com.denchic45.template.core.audio.AudioPlayer
import com.denchic45.template.core.audio.AudioRecorder
import com.denchic45.template.core.audio.IosAudioPlayer
import com.denchic45.template.core.audio.IosAudioRecorder
import com.denchic45.template.core.camera.CameraCaptureManager
import com.denchic45.template.core.camera.IosCameraCaptureManager
import com.denchic45.template.core.crypto.CryptoManager
import com.denchic45.template.core.crypto.IosCryptoManager
import com.denchic45.template.core.lifecycle.AppLifecycleObserver
import com.denchic45.template.core.network.IosNetworkObserver
import com.denchic45.template.core.network.NetworkObserver
import com.denchic45.template.core.notifications.IosNotificationPermissionManager
import com.denchic45.template.core.notifications.IosReminderScheduler
import com.denchic45.template.core.notifications.NotificationPermissionManager
import com.denchic45.template.core.notifications.ReminderScheduler
import com.denchic45.template.core.permissions.IosPermissionManager
import com.denchic45.template.core.permissions.PermissionManager
import com.denchic45.template.core.storage.AttachmentFileStorage
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.storage.AuthSettings
import kotlinx.cinterop.ExperimentalForeignApi
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
actual val platformModule: Module = module {
    single {
        val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )
        val dbFilePath = requireNotNull(documentDirectory?.path) + "/app_database.db"
        Room.databaseBuilder<AppDatabase>(
            name = dbFilePath
        )
    }

    single<DataStore<Preferences>> {
        val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )
        val path = requireNotNull(documentDirectory?.path) + "/app_settings.preferences_pb"
        PreferenceDataStoreFactory.createWithPath(
            produceFile = { path.toPath() }
        )
    }

    single<CryptoManager> { IosCryptoManager() }

    single<DataStore<AuthSettings>>(named("auth_datastore")) {
        val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )
        val path = requireNotNull(documentDirectory?.path) + "/auth_settings.pb"
        DataStoreFactory.create(
            storage = OkioStorage(
                fileSystem = FileSystem.SYSTEM,
                serializer = get<OkioSerializer<AuthSettings>>(),
                producePath = { path.toPath() }
            )
        )
    }

    single { AppLifecycleObserver() }
    single<NetworkObserver> { IosNetworkObserver() }
    single<ReminderScheduler> { IosReminderScheduler() }
    single<NotificationPermissionManager> { IosNotificationPermissionManager() }
    single<PermissionManager> { IosPermissionManager() }
    single<CameraCaptureManager> { IosCameraCaptureManager() }
    factory<AudioRecorder> { IosAudioRecorder(get()) }
    factory<AudioPlayer> { IosAudioPlayer(get()) }
    single {
        val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )
        AttachmentFileStorage(
            attachmentsDirPath = requireNotNull(documentDirectory?.path) + "/attachments",
            fileSystem = FileSystem.SYSTEM
        )
    }
}
