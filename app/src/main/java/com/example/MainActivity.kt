package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.ai.CarRecognitionEngine
import com.example.auth.AuthService
import com.example.data.FirestoreCollectionService
import com.example.model.UserWallet
import com.example.ui.CarSpotterViewModel
import com.example.ui.TabDestination
import com.example.ui.components.CarDetailSheet
import com.example.ui.components.PassShopSheet
import com.example.ui.components.SkeletonBox
import com.example.ui.components.TrophyRevealDialog
import com.example.ui.screens.CameraCaptureScreen
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.MapSpotScreen
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CarSpotterTheme
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MistSurface
import com.example.ui.theme.OutfitDisplayFont
import com.example.ui.theme.PorcelainSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingRedSoft
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldDark
import com.example.ui.theme.WarmGoldSoft
import com.example.util.configureAppCheck
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory App Check configuration with launch intent before UI/Firebase
        configureAppCheck(this, intent)

        // Purge any legacy un-scoped local garage database off the main thread so first frame never stalls
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (applicationContext.getDatabasePath("carspotter_db").exists()) {
                    applicationContext.deleteDatabase("carspotter_db")
                }
            } catch (_: Exception) {
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )

        setContent {
            CarSpotterTheme {
                CarSpotterRoot()
            }
        }
    }
}

@Composable
fun CarSpotterRoot() {
    val context = LocalContext.current
    val activityScope = rememberCoroutineScope()
    val authService = remember(context) { AuthService(context) }

    val authUser by authService.authStateFlow.collectAsStateWithLifecycle(initialValue = authService.currentUser)
    var isCheckingSession by remember { mutableStateOf(authService.currentUser == null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (authService.currentUser == null) {
            withFrameNanos { }
            authService.attemptAutoSignIn()
        }
        isCheckingSession = false
    }

    val currentUser = authUser
    if (currentUser == null) {
        AuthGateScreen(
            isCheckingSession = isCheckingSession,
            isSigningIn = isSigningIn,
            errorMessage = authError,
            onSignInClick = {
                activityScope.launch {
                    isSigningIn = true
                    authError = null
                    val result = authService.signInWithGoogle()
                    isSigningIn = false
                    if (result.isFailure) {
                        val ex = result.exceptionOrNull()
                        if (ex !is GetCredentialCancellationException) {
                            authError = ex?.localizedMessage ?: "Google Sign-In failed"
                        }
                    }
                }
            }
        )
    } else {
        key(currentUser.uid) {
            val appContext = context.applicationContext
            val viewModel: CarSpotterViewModel = viewModel(
                key = "car_spotter_vm_${currentUser.uid}",
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return CarSpotterViewModel(
                            appContext = appContext,
                            recognitionEngine = CarRecognitionEngine(appContext),
                            firestoreService = FirestoreCollectionService(appContext),
                            currentUserId = currentUser.uid,
                            userDisplayName = currentUser.displayName,
                            userAvatarUrl = currentUser.photoUrl?.toString()
                        ) as T
                    }
                }
            )

            CarSpotterApp(
                viewModel = viewModel,
                authUser = currentUser,
                onSignOut = {
                    activityScope.launch {
                        authService.signOut()
                    }
                },
                onDeleteAccount = { onError ->
                    viewModel.deleteAccountData(
                        onReadyForAuthDeletion = {
                            activityScope.launch {
                                val res = authService.deleteCurrentUser()
                                viewModel.finishAccountDeletionAttempt()
                                if (res.isFailure) {
                                    onError(res.exceptionOrNull()?.localizedMessage ?: "Failed deleting account login")
                                }
                            }
                        },
                        onError = { msg -> onError(msg) }
                    )
                }
            )
        }
    }
}

@Composable
fun AuthGateScreen(
    isCheckingSession: Boolean,
    isSigningIn: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("auth_gate_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.carspotter_cartoon_car_logo_1794609260359),
                    contentDescription = "Auto Spotter Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp))
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(CardSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    tint = CobaltAccent,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "ACCOUNT-SYNCED GARAGE",
                    color = InkSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Auto Spotter",
                fontFamily = OutfitDisplayFont,
                color = InkPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Sign in with your Google account to save spotted cars to your cloud garage, add friends, and view community standings.",
                color = InkMuted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (!errorMessage.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = RacingRedSoft),
                    border = BorderStroke(1.dp, RacingRed.copy(alpha = 0.28f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = errorMessage,
                        color = RacingRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (isCheckingSession || isSigningIn) {
                SkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("google_signin_button"),
                    cornerRadius = 6.dp
                )
            } else {
                Button(
                    onClick = onSignInClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltAccent,
                        contentColor = CardSurface
                    ),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("google_signin_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Continue with Google",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CarSpotterApp(
    viewModel: CarSpotterViewModel,
    authUser: FirebaseUser,
    onSignOut: () -> Unit,
    onDeleteAccount: ((String) -> Unit) -> Unit = {}
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val showTrophyDialog by viewModel.showTrophyRevealDialog.collectAsStateWithLifecycle()
    val latestResult by viewModel.latestRecognitionResult.collectAsStateWithLifecycle()
    val inspectedSighting by viewModel.inspectedSighting.collectAsStateWithLifecycle()
    val latestCapturedBitmap by viewModel.latestCapturedBitmap.collectAsStateWithLifecycle()
    val incomingRequests by viewModel.incomingFriendRequests.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()
    val userWallet by viewModel.userWallet.collectAsStateWithLifecycle()
    val showPassShopSheet by viewModel.showPassShopSheet.collectAsStateWithLifecycle()
    val shopActionBusy by viewModel.shopActionBusy.collectAsStateWithLifecycle()
    val shopMessage by viewModel.shopMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val appScope = rememberCoroutineScope()

    LaunchedEffect(syncError) {
        val msg = syncError
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSyncError()
        }
    }

    LaunchedEffect(shopMessage, showPassShopSheet) {
        val msg = shopMessage
        if (!msg.isNullOrBlank() && !showPassShopSheet) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearShopMessage()
        }
    }

    // Handle back button: return to SPOT tab if on another screen
    BackHandler(enabled = currentTab != TabDestination.SPOT) {
        viewModel.setTab(TabDestination.SPOT)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .windowInsetsPadding(WindowInsets.statusBars),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (currentTab != TabDestination.SPOT) {
                CarSpotterTopBar(
                    authUser = authUser,
                    userWallet = userWallet,
                    onOpenShopClick = { viewModel.openPassShop() },
                    onProfileClick = { viewModel.setTab(TabDestination.COMMUNITY) }
                )
            }
        },
        bottomBar = {
            CarSpotterBottomBar(
                currentTab = currentTab,
                incomingRequestsCount = incomingRequests.size,
                onTabSelected = { viewModel.setTab(it) }
            )
        },
        containerColor = PureWhite
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureWhite)
                .padding(innerPadding)
        ) {
            when (currentTab) {
                TabDestination.COLLECTION -> CollectionScreen(viewModel = viewModel)
                TabDestination.MAP -> MapSpotScreen(viewModel = viewModel)
                TabDestination.SPOT -> CameraCaptureScreen(viewModel = viewModel)
                TabDestination.FRIENDS -> FriendsScreen(viewModel = viewModel)
                TabDestination.COMMUNITY -> CommunityScreen(
                    viewModel = viewModel,
                    authUser = authUser,
                    onSignOut = onSignOut,
                    onDeleteAccount = {
                        onDeleteAccount { errMsg ->
                            appScope.launch {
                                snackbarHostState.showSnackbar(errMsg)
                            }
                        }
                    }
                )
            }
        }
    }

    if (showTrophyDialog && latestResult != null) {
        TrophyRevealDialog(
            result = latestResult!!,
            capturedBitmap = latestCapturedBitmap,
            onRetry = { viewModel.retryLastAnalysis() },
            onDismiss = { viewModel.dismissTrophyDialog() }
        )
    }

    val activeSighting = inspectedSighting
    if (activeSighting != null) {
        CarDetailSheet(
            car = activeSighting.carSpot,
            onDismiss = { viewModel.inspectSighting(null) },
            onDelete = { car -> viewModel.deleteCar(car) },
            canDelete = activeSighting.isOwnSpot,
            spottedByLabel = if (activeSighting.isOwnSpot) {
                null
            } else {
                "Spotted by ${activeSighting.spotterName} (${activeSighting.spotterHandle})"
            }
        )
    }

    if (showPassShopSheet) {
        PassShopSheet(
            userWallet = userWallet,
            isBusy = shopActionBusy,
            shopMessage = shopMessage,
            onBuyBooster = { pack -> viewModel.buySnapBoosterWithCoins(pack) },
            onDismissMessage = { viewModel.clearShopMessage() },
            onDismiss = { viewModel.dismissPassShop() }
        )
    }
}

@Composable
fun CarSpotterBottomBar(
    currentTab: TabDestination,
    incomingRequestsCount: Int = 0,
    onTabSelected: (TabDestination) -> Unit
) {
    Column(modifier = Modifier.background(CardSurface)) {
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
        NavigationBar(
            modifier = Modifier
                .navigationBarsPadding()
                .testTag("carspotter_bottom_nav"),
            containerColor = CardSurface,
            tonalElevation = 0.dp
        ) {
            NavigationBarItem(
                selected = currentTab == TabDestination.COLLECTION,
                onClick = { onTabSelected(TabDestination.COLLECTION) },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.DirectionsCar,
                        contentDescription = "Garage Collection",
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = {
                    Text(
                        text = "Garage",
                        fontSize = 10.sp,
                        fontWeight = if (currentTab == TabDestination.COLLECTION) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CobaltAccent,
                    selectedTextColor = CobaltAccent,
                    indicatorColor = CobaltSoft,
                    unselectedIconColor = InkMuted,
                    unselectedTextColor = InkMuted
                ),
                modifier = Modifier.testTag("nav_item_garage")
            )

            NavigationBarItem(
                selected = currentTab == TabDestination.MAP,
                onClick = { onTabSelected(TabDestination.MAP) },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = "Radar Map",
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = {
                    Text(
                        text = "Radar",
                        fontSize = 10.sp,
                        fontWeight = if (currentTab == TabDestination.MAP) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CobaltAccent,
                    selectedTextColor = CobaltAccent,
                    indicatorColor = CobaltSoft,
                    unselectedIconColor = InkMuted,
                    unselectedTextColor = InkMuted
                ),
                modifier = Modifier.testTag("nav_item_map")
            )

            NavigationBarItem(
                selected = currentTab == TabDestination.SPOT,
                onClick = { onTabSelected(TabDestination.SPOT) },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (currentTab == TabDestination.SPOT) CobaltAccent else PorcelainSurface)
                            .border(
                                1.dp,
                                if (currentTab == TabDestination.SPOT) CobaltAccent else HairlineBorder,
                                RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = "Spot Car",
                            tint = if (currentTab == TabDestination.SPOT) CardSurface else InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                label = {
                    Text(
                        text = "Spot",
                        fontSize = 10.sp,
                        color = if (currentTab == TabDestination.SPOT) CobaltAccent else InkMuted,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CardSurface,
                    selectedTextColor = CobaltAccent,
                    indicatorColor = Color.Transparent,
                    unselectedIconColor = InkPrimary,
                    unselectedTextColor = InkMuted
                ),
                modifier = Modifier.testTag("nav_item_spot")
            )

            NavigationBarItem(
                selected = currentTab == TabDestination.FRIENDS,
                onClick = { onTabSelected(TabDestination.FRIENDS) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (incomingRequestsCount > 0) {
                                Badge(
                                    containerColor = CobaltAccent,
                                    contentColor = CardSurface
                                ) {
                                    Text(
                                        text = if (incomingRequestsCount > 9) "9+" else "$incomingRequestsCount",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.People,
                            contentDescription = "Friends",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                label = {
                    Text(
                        text = "Friends",
                        fontSize = 10.sp,
                        fontWeight = if (currentTab == TabDestination.FRIENDS) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CobaltAccent,
                    selectedTextColor = CobaltAccent,
                    indicatorColor = CobaltSoft,
                    unselectedIconColor = InkMuted,
                    unselectedTextColor = InkMuted
                ),
                modifier = Modifier.testTag("nav_item_friends")
            )

            NavigationBarItem(
                selected = currentTab == TabDestination.COMMUNITY,
                onClick = { onTabSelected(TabDestination.COMMUNITY) },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = "Community",
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = {
                    Text(
                        text = "Community",
                        fontSize = 10.sp,
                        fontWeight = if (currentTab == TabDestination.COMMUNITY) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CobaltAccent,
                    selectedTextColor = CobaltAccent,
                    indicatorColor = CobaltSoft,
                    unselectedIconColor = InkMuted,
                    unselectedTextColor = InkMuted
                ),
                modifier = Modifier.testTag("nav_item_community")
            )
        }
    }
}

@Composable
fun CarSpotterTopBar(
    authUser: FirebaseUser,
    userWallet: UserWallet,
    onOpenShopClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Column(modifier = Modifier.background(CardSurface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardSurface)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onProfileClick)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(PorcelainSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.carspotter_cartoon_car_logo_1794609260359),
                        contentDescription = "Auto Spotter Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Auto Spotter",
                        fontFamily = OutfitDisplayFont,
                        color = InkPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "GARAGE EDITION",
                        color = InkMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(PorcelainSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenShopClick)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("topbar_wallet_pill")
                ) {
                    Icon(
                        imageVector = Icons.Default.Stars,
                        contentDescription = "Spot Coins and Daily Snaps",
                        tint = CobaltAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${userWallet.coinBalance} • ${userWallet.remainingSnapsToday}/${userWallet.totalDailyLimit}",
                        color = InkPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CardSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                        .clickable(onClick = onProfileClick)
                        .padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                        .testTag("topbar_user_profile")
                ) {
                    if (authUser.photoUrl != null) {
                        AsyncImage(
                            model = authUser.photoUrl,
                            contentDescription = "Avatar",
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(CobaltSoft)
                                .border(1.dp, CobaltAccent.copy(alpha = 0.25f), RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = authUser.displayName?.take(1)?.uppercase() ?: "S",
                                color = CobaltAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = authUser.displayName?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Spotter",
                        color = InkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
    }
}
