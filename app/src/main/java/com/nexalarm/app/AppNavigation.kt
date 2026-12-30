package com.nexalarm.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nexalarm.app.data.AuthRepository
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.receiver.AlarmReceiver
import com.nexalarm.app.service.AlarmService
import com.nexalarm.app.ui.components.ActiveRingingBanner
import com.nexalarm.app.ui.components.BottomTab
import com.nexalarm.app.ui.components.NexThemedFab
import com.nexalarm.app.ui.components.PagerBottomBar
import com.nexalarm.app.ui.components.settings.NexThemeGallerySheet
import com.nexalarm.app.ui.components.settings.ThemeGalleryScreen
import com.nexalarm.app.ui.screens.*
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AppSettingsProvider
import com.nexalarm.app.util.FeatureFlags
import com.nexalarm.app.viewmodel.AlarmViewModel
import com.nexalarm.app.viewmodel.FolderViewModel
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private data class DrawerNavItem(
    val label: String,
    val selectedIcon: ThemeIconAsset,
    val unselectedIcon: ThemeIconAsset,
    val route: String,
    val tabIndex: Int? = null
)

private fun primaryDrawerItems(icons: CustomIconPackSpec, isPremium: Boolean): List<DrawerNavItem> =
    if (isPremium) {
        listOf(
            DrawerNavItem(
                S.home,
                ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Home)),
                ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Home)),
                "home",
            ),
            DrawerNavItem(S.alarm, icons.navAlarm.selected, icons.navAlarm.unselected, "tabs", 0),
            DrawerNavItem(S.calendar, icons.navCalendar.selected, icons.navCalendar.unselected, "tabs", 1),
            DrawerNavItem(S.folders, icons.navFolders.selected, icons.navFolders.unselected, "tabs", 2),
            DrawerNavItem(S.timeTools, icons.navTimer.selected, icons.navTimer.unselected, "tabs", 3),
        )
    } else {
        listOf(
            DrawerNavItem(
                S.home,
                ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Home)),
                ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Home)),
                "home",
            ),
            DrawerNavItem(S.alarm, icons.navAlarm.selected, icons.navAlarm.unselected, "tabs", 0),
            DrawerNavItem(S.folders, icons.navFolders.selected, icons.navFolders.unselected, "tabs", 1),
            DrawerNavItem(S.stopwatch, icons.navStopwatch.selected, icons.navStopwatch.unselected, "tabs", 2),
            DrawerNavItem(S.timer, icons.navTimer.selected, icons.navTimer.unselected, "tabs", 3),
        )
    }

private fun secondaryDrawerItems(icons: CustomIconPackSpec): List<DrawerNavItem> = listOf(
    DrawerNavItem(S.settings, icons.settings, icons.settings, "settings"),
    DrawerNavItem(
        S.account,
        ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Person)),
        ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Person)),
        "account",
    ),
)

@Composable
fun NexAlarmMainContent(
    onFirstAlarmCreated: () -> Unit = {},
    onAlarmActivated: () -> Unit = {},
    requestedTab: String? = null,
    openAddAlarmRequestId: Int = 0,
) {
    val navController = rememberNavController()
    val alarmViewModel: AlarmViewModel = viewModel()
    val folderViewModel: FolderViewModel = viewModel()

    val alarms by alarmViewModel.allAlarms.collectAsState()
    val folders by folderViewModel.allFolders.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val billingManager = remember { (context.applicationContext as NexAlarmApp).billingManager }
    val isPremium by billingManager.isPremium.collectAsState()

    val settingsManager = remember { SettingsManager(context) }
    var authTick by remember { mutableIntStateOf(0) }
    val authUsername: String? = remember(authTick) { settingsManager.authUsername }
    val authDisplayName: String? = remember(authTick) { settingsManager.authDisplayName }

    LaunchedEffect(folderViewModel) {
        folderViewModel.errorMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(alarmViewModel) {
        alarmViewModel.alarmLimitError.collect {
            snackbarHostState.showSnackbar(S.alarmLimitReached)
        }
    }

    LaunchedEffect(alarmViewModel) {
        alarmViewModel.alarmDuplicateError.collect {
            snackbarHostState.showSnackbar(S.alarmTimeDuplicate)
        }
    }

    var showFolderDialog by remember { mutableStateOf(false) }
    var showDrawerThemeGallery by remember { mutableStateOf(false) }

    val alarmCountMap = remember(alarms, folders) {
        folders.associate { folder -> folder.id to alarms.count { it.folderId == folder.id } }
    }

    val activeTabs = remember(isPremium) { BottomTab.tabsFor(isPremium) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { activeTabs.size })
    var timeToolsSubTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPremium) {
        if (pagerState.currentPage >= activeTabs.size) {
            pagerState.scrollToPage(0)
        }
    }

    var consumedRequestedTab by remember { mutableStateOf<String?>(null) }
    var consumedAddAlarmRequestId by remember { mutableIntStateOf(0) }

    LaunchedEffect(openAddAlarmRequestId) {
        if (openAddAlarmRequestId > 0 && openAddAlarmRequestId != consumedAddAlarmRequestId) {
            consumedAddAlarmRequestId = openAddAlarmRequestId
            navController.navigate("alarm_edit/-1") {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(requestedTab) {
        if (requestedTab == null || requestedTab == consumedRequestedTab) return@LaunchedEffect
        when (requestedTab) {
            "stopwatch" -> {
                val targetIndex = if (isPremium) activeTabs.indexOf(BottomTab.TIME_TOOLS) else activeTabs.indexOf(BottomTab.STOPWATCH)
                if (isPremium) timeToolsSubTab = 0
                if (targetIndex >= 0) {
                    if (currentRoute != "tabs") {
                        navController.navigate("tabs") {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                    pagerState.scrollToPage(targetIndex)
                }
                consumedRequestedTab = requestedTab
            }
            "timer" -> {
                val targetIndex = if (isPremium) activeTabs.indexOf(BottomTab.TIME_TOOLS) else activeTabs.indexOf(BottomTab.TIMER)
                if (isPremium) timeToolsSubTab = 1
                if (targetIndex >= 0) {
                    if (currentRoute != "tabs") {
                        navController.navigate("tabs") {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                    pagerState.scrollToPage(targetIndex)
                }
                consumedRequestedTab = requestedTab
            }
            else -> return@LaunchedEffect
        }
    }

    val showBottomBar = currentRoute == "tabs" || currentRoute in listOf("home", "settings", "account")
    val openMenu: () -> Unit = { scope.launch { drawerState.open() } }

    val navigateDrawerItem: (DrawerNavItem) -> Unit = { item ->
        scope.launch { drawerState.close() }
        if (item.tabIndex != null) {
            if (currentRoute != "tabs") {
                navController.navigate("tabs") {
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            scope.launch { pagerState.animateScrollToPage(item.tabIndex) }
        } else if (currentRoute != item.route) {
            navController.navigate(item.route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val currentTab = activeTabs.getOrNull(pagerState.currentPage)
    val backgroundSlot = when {
        currentRoute == "home" -> NexBackgroundSlot.HOME_HERO
        currentRoute == "tabs" && currentTab == BottomTab.FOLDERS -> NexBackgroundSlot.GROUPS
        currentRoute == "tabs" && currentTab in setOf(BottomTab.STOPWATCH, BottomTab.TIMER, BottomTab.TIME_TOOLS) -> NexBackgroundSlot.TIME_TOOL
        else -> NexBackgroundSlot.MAIN_LIST
    }

    val scrollProgressProvider: () -> Float = remember(pagerState, activeTabs.size) {
        val maxPage = (activeTabs.size - 1).coerceAtLeast(1).toFloat()
        ({
            ((pagerState.currentPage + pagerState.currentPageOffsetFraction) / maxPage)
                .coerceIn(0f, 1f)
        })
    }

    CompositionLocalProvider(LocalMenuAction provides openMenu) {
        NexBackground(slot = backgroundSlot, scrollProgressProvider = scrollProgressProvider) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = DarkSurface,
                        modifier = Modifier.width(292.dp)
                    ) {
                        val drawerPack = LocalThemePack.current
                        val drawerBg = drawerPack.background
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val bannerSource = drawerBg.heroImage ?: drawerBg.mainImage
                            if (drawerBg.isLiving) {
                                LivingAmbientBackdrop(
                                    scene = drawerBg.livingScene,
                                    colors = drawerPack.colors,
                                    isPreview = true,
                                    modifier = Modifier.matchParentSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to DarkSurface.copy(alpha = 0.45f),
                                                0.68f to DarkSurface.copy(alpha = 0.65f),
                                                1.0f to DarkSurface
                                            )
                                        )
                                )
                            } else if (bannerSource != null) {
                                ThemeAssetImage(
                                    source = bannerSource,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.Center,
                                    modifier = Modifier.matchParentSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to DarkSurface.copy(alpha = 0.56f),
                                                0.68f to DarkSurface.copy(alpha = 0.68f),
                                                1.0f to DarkSurface
                                            )
                                        )
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "NexAlarm",
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    if (isPremium) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AccentDim
                                        ) {
                                            Text(
                                                text = "PRO",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryBlue,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (drawerBg.hasAtmosphericBackdrop) {
                                        Surface(
                                            onClick = {
                                                scope.launch { drawerState.close() }
                                                showDrawerThemeGallery = true
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = DarkCard.copy(alpha = 0.85f)
                                        ) {
                                            Text(
                                                text = if (isAppEnglish) {
                                                    drawerPack.displayNameEn
                                                } else {
                                                    drawerPack.displayNameZh
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PrimaryBlue,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                val accountLine = authDisplayName?.takeIf { it.isNotBlank() }
                                    ?: authUsername
                                    ?: S.notLoggedIn
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = accountLine,
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }

                        HorizontalDivider(color = DarkBorder.copy(alpha = 0.5f))
                        Spacer(Modifier.height(8.dp))

                        primaryDrawerItems(drawerPack.icons, isPremium).forEach { item ->
                            val isSelected = if (item.tabIndex != null) {
                                currentRoute == "tabs" && pagerState.currentPage == item.tabIndex
                            } else {
                                currentRoute == item.route
                            }
                            DrawerEntry(item = item, isSelected = isSelected, onClick = { navigateDrawerItem(item) })
                        }

                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(
                            color = DarkBorder.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(Modifier.height(8.dp))

                        secondaryDrawerItems(drawerPack.icons).forEach { item ->
                            val isSelected = currentRoute == item.route
                            DrawerEntry(item = item, isSelected = isSelected, onClick = { navigateDrawerItem(item) })
                        }
                    }
                }
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.statusBars,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showBottomBar) {
                            PagerBottomBar(
                                tabs = activeTabs,
                                pagerState = pagerState,
                                currentRoute = currentRoute,
                                onTabClick = { index ->
                                    if (currentRoute != "tabs") {
                                        navController.navigate("tabs") {
                                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                            )
                        }
                    },
                    floatingActionButton = {
                        val fabTab = activeTabs.getOrNull(pagerState.currentPage)
                        val showFab = currentRoute == "tabs" && (
                            fabTab == BottomTab.ALARM ||
                                fabTab == BottomTab.FOLDERS ||
                                fabTab == BottomTab.CALENDAR
                            )
                        if (showFab) {
                            NexThemedFab(
                                onClick = {
                                    when (fabTab) {
                                        BottomTab.ALARM -> navController.navigate("alarm_edit/-1")
                                        BottomTab.CALENDAR -> {
                                            val appZone = com.nexalarm.app.util.FolderScheduleController
                                                .resolveTimeZone(settingsManager)
                                                .toZoneId()
                                            val todayIso = java.time.LocalDate.now(appZone).toString()
                                            navController.navigate("alarm_edit/-1?prefillDate=$todayIso")
                                        }
                                        BottomTab.FOLDERS -> {
                                            if (FeatureFlags.canCreateFolder(folders.count { !it.isSystem })) {
                                                showFolderDialog = true
                                            } else {
                                                scope.launch { snackbarHostState.showSnackbar(S.folderLimitReached) }
                                            }
                                        }
                                        else -> Unit
                                    }
                                },
                                contentDescription = if (fabTab == BottomTab.FOLDERS) S.newFolder else S.newAlarm,
                                modifier = Modifier.graphicsLayer {
                                    val lastFabPage = if (isPremium) 2f else 1f
                                    val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                                    val scale = when {
                                        pos < 0f -> 1f
                                        pos <= lastFabPage -> 1f - 0.18f * sin(PI * (pos - kotlin.math.floor(pos.toDouble()))).toFloat()
                                        pos < lastFabPage + 0.5f -> (1f - (pos - lastFabPage) * 2f).coerceIn(0f, 1f)
                                        else -> 0f
                                    }
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = scale
                                },
                            )
                        }
                    }
                ) { padding ->
                    val ringingAlarm by AlarmService.ringingState.collectAsState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        ActiveRingingBanner(
                            ringingState = ringingAlarm,
                            onOpenFullScreen = { state ->
                                context.startActivity(
                                    AlarmRingingActivity.createIntent(
                                        context = context,
                                        alarmId = state.alarmId,
                                        title = state.customLabel.orEmpty(),
                                    )
                                )
                            },
                            onSnooze = { state ->
                                AlarmReceiver.snoozeAlarm(context, state.alarmId)
                            },
                            onDismiss = { state ->
                                AlarmReceiver.dismissAlarm(context, state.alarmId)
                            },
                        )

                        NavHost(
                            navController = navController,
                            startDestination = "home",
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(
                                route = "login?onboarding={onboarding}",
                                arguments = listOf(
                                    navArgument("onboarding") { type = NavType.BoolType; defaultValue = false }
                                )
                            ) { backStackEntry ->
                                val isOnboarding = backStackEntry.arguments?.getBoolean("onboarding") ?: false
                                LoginScreen(
                                    isOnboarding = isOnboarding,
                                    onSuccess = { user ->
                                        settingsManager.authToken = user.token
                                        settingsManager.authUserId = user.id
                                        settingsManager.authUsername = user.username ?: user.email
                                        settingsManager.authDisplayName = user.displayName
                                        settingsManager.isFirstLaunch = false
                                        billingManager.syncPremiumStatusFromAccount(user.isPremium)
                                        com.nexalarm.app.data.AiDeviceRepository.enqueue(context)
                                        authTick++
                                        if (isOnboarding) {
                                            navController.navigate("home") {
                                                popUpTo("login?onboarding=true") { inclusive = true }
                                            }
                                        } else {
                                            navController.popBackStack()
                                        }
                                    },
                                    onSkip = {
                                        settingsManager.isFirstLaunch = false
                                        navController.navigate("home") {
                                            popUpTo("login?onboarding=true") { inclusive = true }
                                        }
                                    },
                                    onBack = if (!isOnboarding) {
                                        { navController.popBackStack() }
                                    } else null
                                )
                            }

                            composable("tabs") {
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize(),
                                    userScrollEnabled = true
                                ) { page ->
                                    when (activeTabs.getOrNull(page)) {
                                        BottomTab.ALARM -> AlarmScreen(
                                            alarms = alarms,
                                            folders = folders,
                                            isPremium = isPremium,
                                            onAlarmClick = { alarm -> navController.navigate("alarm_edit/${alarm.id}") },
                                            onAlarmToggle = { alarm ->
                                                if (!alarm.isEnabled) {
                                                    onAlarmActivated()
                                                }
                                                alarmViewModel.toggleAlarm(alarm)
                                            }
                                        )
                                        BottomTab.CALENDAR -> CalendarScreen(
                                            alarms = alarms,
                                            folders = folders,
                                            onAlarmClick = { alarm -> navController.navigate("alarm_edit/${alarm.id}") },
                                            onAlarmToggle = { alarm ->
                                                if (!alarm.isEnabled) {
                                                    onAlarmActivated()
                                                }
                                                alarmViewModel.toggleAlarm(alarm)
                                            },
                                            onAddAlarmForDate = { date ->
                                                navController.navigate("alarm_edit/-1?prefillDate=$date")
                                            },
                                            onToggleFolder = { id ->
                                                val folder = folders.find { it.id == id }
                                                if (folder != null && !folder.isEnabled) {
                                                    onAlarmActivated()
                                                }
                                                folderViewModel.toggleFolder(id)
                                            },
                                            onUpdateFolderAutoSchedule = { id, autoEnabled, autoDays, mode, autoDates ->
                                                folderViewModel.updateFolderAutoSchedule(
                                                    folderId = id,
                                                    enabled = autoEnabled,
                                                    activeDays = autoDays,
                                                    mode = mode,
                                                    activeDates = autoDates,
                                                )
                                            },
                                        )
                                        BottomTab.FOLDERS -> FolderManageScreen(
                                            folders = folders,
                                            alarmCountMap = alarmCountMap,
                                            isPremium = isPremium,
                                            onAddFolder = { name, color, emoji, autoEnabled, autoDays ->
                                                folderViewModel.addFolder(
                                                    name = name,
                                                    color = color,
                                                    emoji = emoji,
                                                    autoScheduleEnabled = autoEnabled,
                                                    autoActiveDays = autoDays,
                                                )
                                            },
                                            onUpdateFolderAutoSchedule = { id, autoEnabled, autoDays, mode, autoDates ->
                                                folderViewModel.updateFolderAutoSchedule(
                                                    folderId = id,
                                                    enabled = autoEnabled,
                                                    activeDays = autoDays,
                                                    mode = mode,
                                                    activeDates = autoDates,
                                                )
                                            },
                                            onToggleFolder = { id ->
                                                val folder = folders.find { it.id == id }
                                                if (folder != null && !folder.isEnabled) {
                                                    onAlarmActivated()
                                                }
                                                folderViewModel.toggleFolder(id)
                                            },
                                            onDuplicateFolder = { folder -> folderViewModel.duplicateFolder(folder) },
                                            onDeleteFolder = { folder -> folderViewModel.deleteFolder(folder) },
                                            onFolderClick = { folder -> navController.navigate("folder_detail/${folder.id}") },
                                            showAddDialog = showFolderDialog,
                                            onAddDialogDismiss = { showFolderDialog = false },
                                            onAddFolderClick = { showFolderDialog = true }
                                        )
                                        BottomTab.STOPWATCH -> StopwatchScreen()
                                        BottomTab.TIMER -> TimerScreen()
                                        BottomTab.TIME_TOOLS -> TimeToolsScreen(
                                            selectedSubTab = timeToolsSubTab,
                                            onSelectSubTab = { timeToolsSubTab = it },
                                        )
                                        null -> Unit
                                    }
                                }
                            }

                            composable("home") {
                                HomeScreen(
                                    alarms = alarms,
                                    groups = folders,
                                    onGoToAlarms = {
                                        navController.navigate("tabs") {
                                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                        scope.launch { pagerState.animateScrollToPage(0) }
                                    },
                                    onGoToGroups = {
                                        val groupsIndex = activeTabs.indexOf(BottomTab.FOLDERS).coerceAtLeast(0)
                                        navController.navigate("tabs") {
                                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                        scope.launch { pagerState.animateScrollToPage(groupsIndex) }
                                    },
                                    onAlarmClick = { alarm -> navController.navigate("alarm_edit/${alarm.id}") },
                                    onAlarmToggle = { alarm ->
                                        if (!alarm.isEnabled) {
                                            onAlarmActivated()
                                        }
                                        alarmViewModel.toggleAlarm(alarm)
                                    },
                                    onFolderClick = { folder -> navController.navigate("folder_detail/${folder.id}") },
                                    onFolderToggle = { folderId ->
                                        val folder = folders.find { it.id == folderId }
                                        if (folder != null && !folder.isEnabled) {
                                            onAlarmActivated()
                                        }
                                        folderViewModel.toggleFolder(folderId)
                                    },
                                )
                            }

                            composable("settings") {
                                SettingsScreen(
                                    onOpenThemeStudio = { navController.navigate("theme_gallery") },
                                    onOpenReliability = { navController.navigate("settings/reliability") },
                                    onOpenFocusMode = { navController.navigate("settings/focus_mode") },
                                )
                            }

                            composable("settings/reliability") {
                                SettingsReliabilityScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable("settings/focus_mode") {
                                SettingsFocusModeScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable("theme_gallery") {
                                ThemeGalleryScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable("account") {
                                AccountScreen(
                                    folderUsed = folders.count { !it.isSystem },
                                    alarmUsed = alarms.size,
                                    billingManager = billingManager,
                                    onPremiumStatusChanged = { newValue ->
                                        if (newValue) billingManager.activatePremiumFromPromo()
                                    },
                                    authUsername = authUsername,
                                    authDisplayName = authDisplayName,
                                    authToken = settingsManager.authToken,
                                    onLoginClick = { navController.navigate("login") },
                                    onLogout = {
                                        val token = settingsManager.authToken
                                        settingsManager.clearAuth()
                                        authTick++
                                        if (token != null) {
                                            scope.launch(Dispatchers.IO) {
                                                AuthRepository.logout(token)
                                            }
                                        }
                                    }
                                )
                            }

                            composable(
                                route = "alarm_edit/{alarmId}?folderId={folderId}&prefillDate={prefillDate}",
                                arguments = listOf(
                                    navArgument("alarmId") { type = NavType.LongType },
                                    navArgument("folderId") { type = NavType.LongType; defaultValue = -1L },
                                    navArgument("prefillDate") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                )
                            ) { backStackEntry ->
                                val alarmId = backStackEntry.arguments?.getLong("alarmId") ?: -1L
                                val folderIdArg = backStackEntry.arguments?.getLong("folderId") ?: -1L
                                val prefillDate = backStackEntry.arguments?.getString("prefillDate")
                                val defaultFolderId = if (folderIdArg > 0) folderIdArg else null
                                var alarm by remember { mutableStateOf<AlarmEntity?>(null) }
                                var isLoading by remember { mutableStateOf(alarmId > 0) }

                                LaunchedEffect(alarmId) {
                                    if (alarmId > 0) {
                                        alarm = kotlinx.coroutines.withContext(Dispatchers.IO) {
                                            alarmViewModel.getAlarmById(alarmId)
                                        }
                                    }
                                    isLoading = false
                                }

                                if (!isLoading) {
                                    AlarmEditScreen(
                                        alarm = if (alarmId > 0) alarm else null,
                                        folders = folders,
                                        defaultFolderId = defaultFolderId,
                                        isPremium = isPremium,
                                        prefillDate = prefillDate,
                                        onSave = { result ->
                                            val isFirstAlarmCreation = alarmId <= 0 && alarms.isEmpty()
                                            if (alarmId > 0) {
                                                alarmViewModel.updateAlarm(result)
                                            } else {
                                                alarmViewModel.saveAlarm(result)
                                            }
                                            if (isFirstAlarmCreation) {
                                                onFirstAlarmCreated()
                                            } else if (result.isEnabled || result.folderId != null) {
                                                onAlarmActivated()
                                            }
                                            navController.popBackStack()
                                        },
                                        onBack = { navController.popBackStack() },
                                        onDelete = { alarmToDelete ->
                                            alarmViewModel.deleteAlarm(alarmToDelete)
                                            navController.popBackStack()
                                        }
                                    )
                                }
                            }

                            composable(
                                route = "folder_detail/{folderId}",
                                arguments = listOf(navArgument("folderId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val folderId = backStackEntry.arguments?.getLong("folderId") ?: -1L
                                val folder = folders.find { it.id == folderId }

                                FolderDetailScreen(
                                    folder = folder,
                                    alarms = alarms,
                                    isPremium = isPremium,
                                    onBack = { navController.popBackStack() },
                                    onToggleFolder = {
                                        if (folder != null) folderViewModel.toggleFolder(folder.id)
                                    },
                                    onAddAlarm = { navController.navigate("alarm_edit/-1?folderId=${folderId}") },
                                    onAlarmClick = { alarm -> navController.navigate("alarm_edit/${alarm.id}") },
                                    onUpdateAutoSchedule = { autoEnabled, autoDays, mode, autoDates ->
                                        if (folder != null) {
                                            folderViewModel.updateFolderAutoSchedule(
                                                folderId = folder.id,
                                                enabled = autoEnabled,
                                                activeDays = autoDays,
                                                mode = mode,
                                                activeDates = autoDates,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            if (showDrawerThemeGallery) {
                NexThemeGallerySheet(
                    currentTheme = AppSettingsProvider.currentThemeMutableState.value.toSupportedTheme(),
                    onSelectTheme = { AppSettingsProvider.setTheme(it) },
                    onDismiss = { showDrawerThemeGallery = false }
                )
            }
        }
    }
}

@Composable
private fun DrawerEntry(
    item: DrawerNavItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            val iconAsset = if (isSelected) item.selectedIcon else item.unselectedIcon
            ThemeAssetIcon(
                asset = iconAsset,
                contentDescription = item.label,
                tint = if (isSelected) PrimaryBlue else TextSecondary,
                modifier = Modifier.size(21.dp)
            )
        },
        label = {
            Text(
                item.label,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .height(48.dp),
        shape = RoundedCornerShape(NexCornerRadius.control),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = AccentDim,
            unselectedContainerColor = Color.Transparent,
            selectedIconColor = PrimaryBlue,
            unselectedIconColor = TextSecondary,
            selectedTextColor = PrimaryBlue,
            unselectedTextColor = TextPrimary
        )
    )
}
