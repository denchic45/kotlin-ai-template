package com.denchic45.template.core.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room3.Room
import com.denchic45.template.core.audio.AndroidAudioPlayer
import com.denchic45.template.core.audio.AndroidAudioRecorder
import com.denchic45.template.core.audio.AudioPlayer
import com.denchic45.template.core.audio.AudioRecorder
import com.denchic45.template.core.camera.AndroidCameraCaptureManager
import com.denchic45.template.core.camera.CameraCaptureManager
import com.denchic45.template.core.crypto.AndroidCryptoManager
import com.denchic45.template.core.crypto.CryptoManager
import com.denchic45.template.core.crypto.Tink
import com.denchic45.template.core.lifecycle.AppLifecycleObserver
import com.denchic45.template.core.network.AndroidNetworkObserver
import com.denchic45.template.core.network.NetworkObserver
import com.denchic45.template.core.notifications.AndroidNotificationPermissionManager
import com.denchic45.template.core.notifications.AndroidReminderScheduler
import com.denchic45.template.core.notifications.NotificationPermissionManager
import com.denchic45.template.core.notifications.ReminderScheduler
import com.denchic45.template.core.permissions.AndroidPermissionManager
import com.denchic45.template.core.permissions.PermissionManager
import com.denchic45.template.core.presentation.handlers.UrlHandler
import com.denchic45.template.core.storage.AttachmentFileStorage
import com.denchic45.template.core.ui.components.ToastManager
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.storage.AuthSettings
import com.google.crypto.tink.Aead
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

actual val platformModule: Module = module {
    single {
        Room.databaseBuilder(
            context = androidContext(),
            klass = AppDatabase::class.java,
            name = "database"
        )
    }
    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.createWithPath(
            produceFile = {
                androidContext().filesDir.resolve("app_settings.preferences_pb").absolutePath.toPath()
            }
        )
    }
    single<Aead> { Tink.createAead(androidContext()) }
    single<CryptoManager> { AndroidCryptoManager(get()) }
    single<DataStore<AuthSettings>>(named("auth_datastore")) {
        DataStoreFactory.create(
            storage = OkioStorage(
                fileSystem = FileSystem.SYSTEM,
                serializer = get<OkioSerializer<AuthSettings>>(),
                producePath = {
                    androidContext().filesDir.resolve("auth_settings.pb").absolutePath.toPath()
                }
            )
        )
    }
    singleOf(::UrlHandler)
    singleOf(::ToastManager)
    singleOf(::AppLifecycleObserver)
    single<NetworkObserver> { AndroidNetworkObserver(androidContext(), get()) }
    single<ReminderScheduler> { AndroidReminderScheduler(androidContext()) }
    single { AndroidNotificationPermissionManager(androidContext()) }
    single<NotificationPermissionManager> { get<AndroidNotificationPermissionManager>() }
    single<PermissionManager> { AndroidPermissionManager(androidContext()) }
    single<CameraCaptureManager> { AndroidCameraCaptureManager(androidContext()) }
    factory<AudioRecorder> { AndroidAudioRecorder(androidContext(), get()) }
    factory<AudioPlayer> { AndroidAudioPlayer(get()) }
    single {
        AttachmentFileStorage(
            attachmentsDirPath = androidContext().filesDir.resolve("attachments").absolutePath,
            fileSystem = FileSystem.SYSTEM
        )
    }
}
