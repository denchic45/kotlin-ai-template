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
import com.denchic45.template.core.audio.DesktopAudioPlayer
import com.denchic45.template.core.audio.DesktopAudioRecorder
import com.denchic45.template.core.camera.CameraCaptureManager
import com.denchic45.template.core.camera.DesktopCameraCaptureManager
import com.denchic45.template.core.crypto.JvmCryptoManager
import com.denchic45.template.core.crypto.Tink
import com.denchic45.template.core.lifecycle.AppLifecycleObserver
import com.denchic45.template.core.network.DesktopNetworkObserver
import com.denchic45.template.core.network.NetworkObserver
import com.denchic45.template.core.notifications.DesktopNotificationPermissionManager
import com.denchic45.template.core.notifications.DesktopReminderScheduler
import com.denchic45.template.core.notifications.NotificationPermissionManager
import com.denchic45.template.core.notifications.ReminderScheduler
import com.denchic45.template.core.permissions.DesktopPermissionManager
import com.denchic45.template.core.permissions.PermissionManager
import com.denchic45.template.core.presentation.handlers.UrlHandler
import com.denchic45.template.core.storage.AttachmentFileStorage
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.storage.AuthSettings
import com.google.crypto.tink.Aead
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.io.File

actual val platformModule: Module = module {
    single {
        val dbFile = File(System.getProperty("java.io.tmpdir"), "app_database.db")
        Room.databaseBuilder<AppDatabase>(
            name = dbFile.absolutePath
        )
    }
    single<DataStore<Preferences>> {
        val dsFile = File(System.getProperty("java.io.tmpdir"), "app_settings.preferences_pb")
        PreferenceDataStoreFactory.createWithPath(
            produceFile = { dsFile.absolutePath.toPath() }
        )
    }
    single<Aead> { Tink.createAead() }
    singleOf(::JvmCryptoManager)
    single<DataStore<AuthSettings>>(named("auth_datastore")) {
        DataStoreFactory.create(
            storage = OkioStorage(
                fileSystem = FileSystem.SYSTEM,
                serializer = get<OkioSerializer<AuthSettings>>(),
                producePath = {
                    File(
                        System.getProperty("java.io.tmpdir"),
                        "auth_settings.pb"
                    ).absolutePath.toPath()
                }
            )
        )
    }
    singleOf(::UrlHandler)
    singleOf(::AppLifecycleObserver)
    singleOf(::DesktopNetworkObserver) { bind<NetworkObserver>() }
    single<ReminderScheduler> { DesktopReminderScheduler(get()) }
    single<NotificationPermissionManager> { DesktopNotificationPermissionManager() }
    single<PermissionManager> { DesktopPermissionManager() }
    single<CameraCaptureManager> { DesktopCameraCaptureManager() }
    factory<AudioRecorder> { DesktopAudioRecorder() }
    factory<AudioPlayer> { DesktopAudioPlayer(get()) }
    single {
        AttachmentFileStorage(
            attachmentsDirPath = File(System.getProperty("java.io.tmpdir"), "notes_attachments").absolutePath,
            fileSystem = FileSystem.SYSTEM
        )
    }
}
