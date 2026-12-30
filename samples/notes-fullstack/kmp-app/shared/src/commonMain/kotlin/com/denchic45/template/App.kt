package com.denchic45.template

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberSupportingPaneSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import io.ktor.client.HttpClient
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import com.denchic45.template.core.camera.CameraCaptureHost
import com.denchic45.template.core.camera.CameraCaptureManager
import com.denchic45.template.core.permissions.PermissionHost
import com.denchic45.template.core.permissions.PermissionManager
import com.denchic45.template.core.presentation.MainViewModel
import com.denchic45.template.core.theme.AppTheme
import com.denchic45.template.core.ui.components.AppEventHandlerHost
import com.denchic45.template.core.ui.components.LoadingHost
import com.denchic45.template.core.ui.dialog.ConfirmDialog
import com.denchic45.template.core.ui.navigation.AppNavDisplay
import com.denchic45.template.core.ui.navigation.Auth
import com.denchic45.template.core.ui.navigation.Confirmation
import com.denchic45.template.core.ui.navigation.ContextPickerModal
import com.denchic45.template.core.ui.navigation.Home
import com.denchic45.template.core.ui.navigation.NoteEditor
import com.denchic45.template.core.ui.navigation.OverlayImages
import com.denchic45.template.core.ui.navigation.ProjectEditor
import com.denchic45.template.core.ui.navigation.ProjectPicker
import com.denchic45.template.core.ui.navigation.Register
import com.denchic45.template.core.ui.navigation.Settings
import com.denchic45.template.core.ui.navigation.SimpleOverlaySceneStrategy
import com.denchic45.template.core.ui.navigation.Splash
import com.denchic45.template.core.ui.navigation.TagEditor
import com.denchic45.template.core.ui.navigation.TagPicker
import com.denchic45.template.core.ui.navigation.TagPickerModal
import com.denchic45.template.core.ui.navigation.router.Confirmed
import com.denchic45.template.core.ui.navigation.router.Destination
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.pop
import com.denchic45.template.core.ui.overlay.OverlayImagesScreen
import com.denchic45.template.data.storage.ThemeMode
import com.denchic45.template.features.auth.AuthScreen
import com.denchic45.template.features.auth.RegisterScreen
import com.denchic45.template.features.home.HomeScreen
import com.denchic45.template.features.noteeditor.NoteEditorScreen
import com.denchic45.template.features.projects.ContextPickerSheet
import com.denchic45.template.features.projects.ProjectEditorDialog
import com.denchic45.template.features.projects.ProjectPickerScreen
import com.denchic45.template.features.settings.SettingsScreen
import com.denchic45.template.features.tags.TagEditorDialog
import com.denchic45.template.features.tags.TagPickerScreen
import com.denchic45.template.features.tags.TagPickerSheet
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.common_action_confirm
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
@Preview
fun App(
    viewModel: MainViewModel = koinViewModel(),
    permissionManager: PermissionManager = koinInject(),
    cameraCaptureManager: CameraCaptureManager = koinInject(),
    httpClient: HttpClient = koinInject()
) {
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .components {
                add(KtorNetworkFetcherFactory(httpClient = { httpClient }))
            }
            .build()
    }

    PermissionHost(permissionManager)
    CameraCaptureHost(cameraCaptureManager)

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val navigationState by viewModel.navigationState.collectAsState()

    val isDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    AppTheme(isDarkTheme = isDarkTheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            AppNavigation(
                backStack = navigationState.flattenedBackStack,
                onBack = viewModel::onBack
            )
        }
    }

    AppEventHandlerHost()
    LoadingHost()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun AppNavigation(
    backStack: List<Destination>,
    onBack: () -> Unit,
    router: Router = koinInject()
) {
    val simpleOverlaySceneStrategy = SimpleOverlaySceneStrategy<Destination>()
    val listDetailStrategy = rememberListDetailSceneStrategy<Destination>()
    val supportingPaneSceneStrategy = rememberSupportingPaneSceneStrategy<Destination>()

    AppNavDisplay(
        backstack = backStack,
        onBack = onBack,
        sceneStrategies = listOf(
            simpleOverlaySceneStrategy,
            listDetailStrategy,
            supportingPaneSceneStrategy
        ),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<Splash> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            entry<Auth> {
                AuthScreen()
            }
            entry<Register> {
                RegisterScreen()
            }
            entry<Home>(metadata = ListDetailSceneStrategy.listPane()) {
                HomeScreen()
            }
            entry<NoteEditor>(metadata = ListDetailSceneStrategy.detailPane()) { details: NoteEditor ->
                NoteEditorScreen(details.noteId)
            }
            entry<ProjectPicker> { picker: ProjectPicker ->
                ProjectPickerScreen(picker.selectedProjectId)
            }
            entry<TagPicker> { picker: TagPicker ->
                TagPickerScreen(picker.selectedTagIds)
            }
            entry<TagPickerModal>(metadata = SimpleOverlaySceneStrategy.overlay()) { picker: TagPickerModal ->
                TagPickerSheet(
                    initialTagIds = picker.selectedTagIds,
                    onDismiss = {}
                )
            }
            entry<ContextPickerModal>(metadata = SimpleOverlaySceneStrategy.overlay()) { picker: ContextPickerModal ->
                ContextPickerSheet(
                    initialContext = picker.initialContext,
                    onDismiss = { router.pop() }
                )
            }
            entry<Settings> {
                SettingsScreen()
            }
            entry<ProjectEditor>(metadata = SimpleOverlaySceneStrategy.overlay()) { editor: ProjectEditor ->
                ProjectEditorDialog(editor.projectId)
            }
            entry<TagEditor>(metadata = SimpleOverlaySceneStrategy.overlay()) { editor: TagEditor ->
                TagEditorDialog(editor.tagId)
            }
            entry<Confirmation>(metadata = SimpleOverlaySceneStrategy.overlay()) { conf: Confirmation ->
                ConfirmDialog(
                    title = conf.title,
                    text = conf.text,
                    onConfirm = {
                        router.popWithResult(Confirmed(true))
                    },
                    onDismiss = {
                        router.popWithResult(Confirmed(false))
                    },
                    isDestructive = conf.isDestructive,
                    confirmText = conf.confirmText ?: stringResource(Res.string.common_action_confirm),
                    dismissText = conf.dismissText ?: stringResource(Res.string.common_action_cancel)
                )
            }
            entry<OverlayImages>(metadata = SimpleOverlaySceneStrategy.overlay()) { images: OverlayImages ->
                OverlayImagesScreen(images.urls, images.initialIndex)
            }
        }
    )
}
