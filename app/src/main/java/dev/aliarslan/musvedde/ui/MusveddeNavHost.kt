package dev.aliarslan.musvedde.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.aliarslan.musvedde.FileEditorActivity
import androidx.navigation.NavDestination.Companion.hasRoute
import dev.aliarslan.musvedde.ui.theme.LocalAppearance
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dev.aliarslan.musvedde.domain.Label
import dev.aliarslan.musvedde.ui.editor.EditorScreen
import dev.aliarslan.musvedde.ui.labels.EditLabelsDialog
import dev.aliarslan.musvedde.ui.errorlog.ErrorLogScreen
import dev.aliarslan.musvedde.ui.history.HistoryScreen
import dev.aliarslan.musvedde.ui.storage.StorageScreen
import dev.aliarslan.musvedde.ui.notes.NotesScreen
import dev.aliarslan.musvedde.ui.settings.SettingsCategory
import dev.aliarslan.musvedde.ui.settings.SettingsCategoryScreen
import dev.aliarslan.musvedde.ui.settings.SettingsHomeScreen
import dev.aliarslan.musvedde.ui.settings.SettingsItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private const val FADE_MILLIS = 150

@Composable
fun MusveddeNavHost(
    labels: ImmutableList<Label>,
    openNoteRequests: Flow<Long>,
    openWebEditorRequests: Flow<Unit>,
    webEditorRunning: Boolean,
    navController: NavHostController = rememberNavController(),
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showEditLabels by rememberSaveable { mutableStateOf(false) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val canGoBack = backStackEntry != null && navController.previousBackStackEntry != null
    val currentNotes = backStackEntry
        ?.takeIf { it.destination.hasRoute(NotesRoute::class) }
        ?.toRoute<NotesRoute>()

    LaunchedEffect(navController, openNoteRequests) {
        openNoteRequests.collect { id ->
            navController.navigate(EditorRoute(id)) { launchSingleTop = true }
        }
    }

    LaunchedEffect(navController, openWebEditorRequests) {
        openWebEditorRequests.collect {
            navController.navigate(SettingsCategoryRoute(SettingsCategory.WEB_EDITOR)) { launchSingleTop = true }
        }
    }

    val context = LocalContext.current
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) context.startActivity(FileEditorActivity.intent(context, uri))
    }

    fun closeDrawerThen(action: () -> Unit) {
        scope.launch { drawerState.close() }
        action()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentNotes != null,
        drawerContent = {
            AppDrawer(
                current = currentNotes,
                labels = labels,
                onNotes = { route ->
                    closeDrawerThen {
                        if (route != currentNotes) {
                            navController.navigate(route) {
                                popUpTo(navController.graph.id) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                },
                onEditLabels = { closeDrawerThen { showEditLabels = true } },
                webEditorRunning = webEditorRunning,
                onWebEditor = { closeDrawerThen { navController.navigate(SettingsCategoryRoute(SettingsCategory.WEB_EDITOR)) } },
                onOpenFile = { closeDrawerThen { openFile.launch(arrayOf("*/*")) } },
                onSettings = { closeDrawerThen { navController.navigate(SettingsRoute) } },
            )
        },
    ) {
        PageHost(
            navController,
            startDestination = NotesRoute(),
            modifier = Modifier.swipeToGoBack(enabled = canGoBack && !drawerState.isOpen),
        ) {
            page<NotesRoute> {
                NotesScreen(
                    onMenu = { scope.launch { drawerState.open() } },
                    onOpenNote = { id -> navController.navigate(EditorRoute(id)) },
                    onNewNote = { secret -> navController.navigate(EditorRoute(secret = secret)) },
                )
            }
            page<EditorRoute> {
                EditorScreen(
                    onBack = { navController.popBackStack() },
                    onOpenHistory = { id -> navController.navigate(HistoryRoute(id)) },
                )
            }
            page<SettingsRoute> {
                SettingsHomeScreen(
                    onBack = { navController.popBackStack() },
                    onOpen = { category, item -> navController.navigate(category.route(item)) },
                )
            }
            page<SettingsCategoryRoute> { entry ->
                val route = entry.toRoute<SettingsCategoryRoute>()
                SettingsCategoryScreen(
                    category = route.category,
                    item = SettingsItem.entries.find { it.name == route.item },
                    onBack = { navController.popBackStack() },
                    onOpen = { category -> navController.navigate(category.route()) },
                )
            }
            page<StorageRoute> {
                StorageScreen(
                    onBack = { navController.popBackStack() },
                    onOpenHistory = { id -> navController.navigate(HistoryRoute(id)) },
                )
            }
            page<HistoryRoute> { HistoryScreen(onBack = { navController.popBackStack() }) }
            page<ErrorLogRoute> { ErrorLogScreen(onBack = { navController.popBackStack() }) }
        }
    }
    if (showEditLabels) EditLabelsDialog(onDismiss = { showEditLabels = false })
}

@Composable
internal fun PageHost(
    navController: NavHostController,
    startDestination: Any,
    modifier: Modifier = Modifier,
    graph: NavGraphBuilder.() -> Unit,
) {
    val appearance = LocalAppearance.current
    val fade = appearance.motionMillis(FADE_MILLIS)
    NavHost(
        navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = { fadeIn(tween(fade)) },
        exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { fadeOut(tween(fade)) },
        predictivePopEnterTransition = { EnterTransition.None },
        predictivePopExitTransition = { appearance.pageLeaving(it) },
        builder = graph,
    )
}

private fun SettingsCategory.route(item: SettingsItem? = null): Any = when (this) {
    SettingsCategory.STORAGE -> StorageRoute
    SettingsCategory.ERROR_LOG -> ErrorLogRoute
    else -> SettingsCategoryRoute(this, item?.name)
}
