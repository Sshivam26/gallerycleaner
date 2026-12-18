package dev.swish.cleaner.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.swish.cleaner.SwipeViewModel

private enum class Screen { Welcome, Main, Swipe, Review }

private enum class Tab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Library("Library", Icons.Rounded.PhotoLibrary),
}

private fun mediaPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

/** Full access, or (Android 14+) the "selected photos" subset, both count. */
private fun hasMediaAccess(context: Context): Boolean = mediaPermissions().any {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
}

@Composable
fun SwishApp(vm: SwipeViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var screen by rememberSaveable { mutableStateOf(Screen.Welcome) }
    var reviewReturn by rememberSaveable { mutableStateOf(Screen.Swipe) }
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var libraryTab by rememberSaveable { mutableIntStateOf(0) }
    var permissionDenied by remember { mutableStateOf(false) }

    // Returning users who already granted access skip the welcome screen and resume right away.
    LaunchedEffect(Unit) {
        if (!state.started && screen == Screen.Welcome && hasMediaAccess(context)) {
            vm.start(demo = false)
            screen = Screen.Main
        }
    }
    // After process death the view model is empty; fall back to the welcome screen.
    LaunchedEffect(state.started, screen) {
        if (!state.started && screen != Screen.Welcome) screen = Screen.Welcome
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        if (hasMediaAccess(context)) {
            permissionDenied = false
            vm.start(demo = false)
            screen = Screen.Main
        } else {
            permissionDenied = true
        }
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.commitDeleted()
    }

    fun openReview() {
        reviewReturn = if (screen == Screen.Review) Screen.Swipe else screen
        screen = Screen.Review
    }

    BackHandler(enabled = screen == Screen.Review) { screen = reviewReturn }
    BackHandler(enabled = screen == Screen.Swipe) { screen = Screen.Main }

    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            val forward = targetState.ordinal > initialState.ordinal
            (slideInHorizontally(tween(320)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(320))) togetherWith
                (slideOutHorizontally(tween(320)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(200)))
        },
        label = "screen",
    ) { target ->
        when (target) {
            Screen.Welcome -> WelcomeScreen(
                permissionDenied = permissionDenied,
                onCleanGallery = {
                    if (hasMediaAccess(context)) {
                        vm.start(demo = false)
                        screen = Screen.Main
                    } else {
                        permissionLauncher.launch(mediaPermissions())
                    }
                },
                onTryDemo = {
                    vm.start(demo = true)
                    screen = Screen.Main
                },
            )

            Screen.Main -> MainScreen(
                tab = tab,
                onTab = { tab = it },
                libraryTab = libraryTab,
                onLibraryTab = { libraryTab = it },
                state = state,
                onStart = { scope, sort ->
                    vm.open(scope, sort)
                    screen = Screen.Swipe
                },
                onOpenReview = ::openReview,
                onExitDemo = {
                    vm.exit()
                    screen = Screen.Welcome
                },
            )

            Screen.Swipe -> SwipeScreen(
                state = state,
                onSwipe = vm::swipe,
                onUndo = vm::undo,
                onSort = vm::setSort,
                onOpenReview = ::openReview,
                onHome = { screen = Screen.Main },
            )

            Screen.Review -> ReviewScreen(
                pile = state.pile,
                pileBytes = state.pileBytes,
                onRestore = vm::restoreFromPile,
                onBack = { screen = reviewReturn },
                onConfirm = {
                    if (state.isDemo) {
                        vm.commitDeleted()
                    } else {
                        val sender = vm.trashIntentSender()
                        if (sender != null) {
                            deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                        } else {
                            Toast.makeText(
                                context,
                                "Deleting needs Android 11+ in this prototype",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun MainScreen(
    tab: Tab,
    onTab: (Tab) -> Unit,
    libraryTab: Int,
    onLibraryTab: (Int) -> Unit,
    state: dev.swish.cleaner.SwipeUiState,
    onStart: (dev.swish.cleaner.model.Scope, dev.swish.cleaner.model.SortMode?) -> Unit,
    onOpenReview: () -> Unit,
    onExitDemo: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { onTab(t) },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "tab",
        ) { t ->
            when (t) {
                Tab.Home -> HomeScreen(
                    state = state,
                    contentPadding = padding,
                    onStart = onStart,
                    onOpenReview = onOpenReview,
                    onExitDemo = onExitDemo,
                )

                Tab.Library -> LibraryScreen(
                    state = state,
                    tab = libraryTab,
                    onTab = onLibraryTab,
                    contentPadding = padding,
                    onOpen = { onStart(it, null) },
                )
            }
        }
    }
}
