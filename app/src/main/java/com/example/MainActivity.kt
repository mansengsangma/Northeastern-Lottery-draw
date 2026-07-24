package com.example



import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColor
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.DialogProperties
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.draw.scale
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.UserAccount
import com.example.ui.LotteryViewModel
import com.example.ui.DrawShift
import com.example.data.AdminDrawSettings
import com.example.data.DrawResult
import com.example.ui.theme.MyApplicationTheme
import android.content.Context
import android.content.ClipboardManager
import android.content.ClipData
import android.widget.Toast
import coil.compose.AsyncImage

class MainActivity : ComponentActivity() {
    private var viewModel: LotteryViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: LotteryViewModel = viewModel()
            viewModel = vm

            LaunchedEffect(intent) {
                handleIntent(intent)
            }

            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppBackground {
                        AppNavigation(vm)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        android.util.Log.d("MainActivity", "handleIntent: Processing intent.")
        var codeDetected = false
        intent?.data?.let { uri ->
            android.util.Log.d("MainActivity", "handleIntent: Intent URI data: $uri")
            var code = uri.getQueryParameter("ref") 
                ?: uri.getQueryParameter("code") 
                ?: uri.getQueryParameter("referrer") 
                ?: uri.getQueryParameter("referral")
            
            if (code.isNullOrBlank()) {
                val uriString = uri.toString()
                val match = Regex("(?:/ref[=/]|\\?ref=|ref=)([a-zA-Z0-9_-]+)").find(uriString)
                if (match != null) {
                    code = match.groupValues[1]
                }
            }

            if (!code.isNullOrBlank()) {
                val prefs = getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
                prefs.edit().putString("pending_referral_code", code).apply()
                android.widget.Toast.makeText(this, "Welcome! Referral Code Detected: $code", android.widget.Toast.LENGTH_LONG).show()
                android.util.Log.d("MainActivity", "Referral code detected in intent URI: $code")
                codeDetected = true
            }
        }
        
        if (!codeDetected) {
            // Fallback: check clipboard on startup for newly installed or opened user
            try {
                val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                if (clipboard != null && clipboard.hasPrimaryClip()) {
                    val clipData = clipboard.primaryClip
                    if (clipData != null && clipData.itemCount > 0) {
                        val text = clipData.getItemAt(0).text?.toString()?.trim()
                        if (!text.isNullOrBlank()) {
                            var extractedCode: String? = null
                            
                            if (text.contains("ref=")) {
                                val match = Regex("ref=([a-zA-Z0-9_-]+)").find(text)
                                if (match != null) {
                                    extractedCode = match.groupValues[1]
                                }
                            } else if (text.length in 4..25 && 
                                !text.contains(" ") && 
                                !text.contains("\n") && 
                                !text.contains("/") && 
                                !text.contains(":") && 
                                !text.contains(".") && 
                                !text.contains("?") && 
                                !text.contains("=")) {
                                extractedCode = text
                            }
                            
                            if (!extractedCode.isNullOrBlank()) {
                                val prefs = getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
                                val currentPending = prefs.getString("pending_referral_code", "")
                                if (currentPending.isNullOrBlank()) {
                                    prefs.edit().putString("pending_referral_code", extractedCode).apply()
                                    android.widget.Toast.makeText(this, "Welcome! Referral Code Auto-restored: $extractedCode", android.widget.Toast.LENGTH_LONG).show()
                                    android.util.Log.d("MainActivity", "Referral code auto-restored from clipboard: $extractedCode")
                                } else {
                                    android.util.Log.d("MainActivity", "Clipboard contains $extractedCode, but pending referral is already registered: $currentPending")
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "Error checking clipboard in handleIntent: ${e.message}")
            }
        }
    }
}
@Composable
fun AppBackground(content: @Composable () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "background_movement")
    
    val offsetX by infiniteTransition.animateFloat(
        initialValue = -30f,
        targetValue = 30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offset_x"
    )
    
    val offsetY by infiniteTransition.animateFloat(
        initialValue = -25f,
        targetValue = 25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offset_y"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_hibiscus_background_1784323222066),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(1.25f)
                .offset(x = offsetX.dp, y = offsetY.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
        )

        content()
    }
}

sealed class AppRoute(val route: String) {
    object Login : AppRoute("login")
    object Register : AppRoute("register")
    object ForgotPassword : AppRoute("forgot_password")
    object Main : AppRoute("main")
}
@Composable
fun AppNavigation(viewModel: LotteryViewModel = viewModel()) {
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val isSessionLoaded by viewModel.isSessionLoaded.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    val notificationsList by viewModel.notifications.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var lastMaxNotificationId by remember { mutableStateOf<Int?>(null) }

    // Listens to database notifications and triggers native OS-level status bar notifications
    LaunchedEffect(notificationsList) {
        if (notificationsList.isNotEmpty()) {
            val currentMaxId = notificationsList.maxOf { it.id }
            val previousMaxId = lastMaxNotificationId
            if (previousMaxId == null) {
                // Initialize on first load, so we don't spam historical notifications
                lastMaxNotificationId = currentMaxId
            } else if (currentMaxId > previousMaxId) {
                // There are new notifications! Trigger system notifications
                notificationsList.filter { it.id > previousMaxId }.forEach { notif ->
                    com.example.ui.NotificationHelper.showSystemNotification(context, notif.title, notif.message)
                }
                lastMaxNotificationId = currentMaxId
            }
        }
    }

    // Dynamic notification permission check and request on application startup (Android 13+)
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                Toast.makeText(context, "Live draw notifications enabled!", Toast.LENGTH_SHORT).show()
            }
        }

        LaunchedEffect(Unit) {
            val isGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!isGranted) {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }



    if (!isSessionLoaded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFFFFD700))
        }
        return
    }
    val startDestination = if (userAccount?.isLoggedIn == true) AppRoute.Main.route else AppRoute.Login.route
    NavHost(navController = navController, startDestination = startDestination) {
        composable(AppRoute.Login.route) { 
            LaunchedEffect(userAccount) {
                if (userAccount?.isLoggedIn == true) {
                    navController.navigate(AppRoute.Main.route) {
                        popUpTo(AppRoute.Login.route) { inclusive = true }
                    }
                }
            }
            LoginScreen(
                viewModel = viewModel,
                onLoginSuccess = {
                    navController.navigate(AppRoute.Main.route) {
                        popUpTo(AppRoute.Login.route) { inclusive = true }
                    }
                },
                onRegisterClick = { navController.navigate(AppRoute.Register.route) },
                onForgotPasswordClick = { navController.navigate(AppRoute.ForgotPassword.route) }
            ) 
        }
        composable(AppRoute.Register.route) { 
            RegisterScreen(
                viewModel = viewModel,
                onRegisterSuccess = {
                    navController.navigate(AppRoute.Main.route) {
                        popUpTo(AppRoute.Login.route) { inclusive = true }
                    }
                },
                onBackClick = { navController.popBackStack() }
            ) 
        }
        composable(AppRoute.ForgotPassword.route) { 
            ForgotPasswordScreen(
                viewModel = viewModel,
                onResetSuccess = { navController.popBackStack() },
                onBackClick = { navController.popBackStack() }
            ) 
        }
        composable(AppRoute.Main.route) { 
            MainScreen(
                viewModel = viewModel,
                onLogout = {
                    viewModel.logout()
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            ) 
        }
    }
}
sealed class Screen(val route: String, val title: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Filled.Home, Icons.Outlined.Home)
    object LotteryDraw : Screen("lottery_draw", "Lottery", Icons.Filled.LocalActivity, Icons.Outlined.LocalActivity)
    object History : Screen("history", "History", Icons.Filled.History, Icons.Outlined.History)
    object Referral : Screen("referral", "Invite 🔗", Icons.Filled.Share, Icons.Outlined.Share)
    object Wallet : Screen("wallet", "Wallet", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
    object Account : Screen("account", "Account", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle)
    object RaffleDraw : Screen("raffle_draw", "Raffle", Icons.Filled.ConfirmationNumber, Icons.Outlined.ConfirmationNumber)
    object Admin : Screen("admin", "Admin Panel", Icons.Filled.Settings, Icons.Outlined.Settings)
    object Notifications : Screen("notifications", "Notifications", Icons.Filled.Notifications, Icons.Outlined.Notifications)
    object CustomerService : Screen("customer_service", "Customer Service", Icons.Filled.Headset, Icons.Outlined.Headset)
}

@Composable
fun MainHeader(
    userAccount: UserAccount?,
    onMenuClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAvatarClick: () -> Unit,
    profileImageUri: Uri?,
    selectedAvatarIndex: Int,
    colorsList: List<Pair<Color, Color>>,
    onStatusClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        Image(
            painter = painterResource(id = R.drawable.lottery_header_banner_1784349775138),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            contentScale = ContentScale.Crop
        )
        // Dark overlay for readability
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.3f), Color.Black.copy(alpha = 0.1f))
                    )
                )
        )
        Column {
            // Brand Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val headerContext = LocalContext.current

                    val statusDotColor = Color(0xFF00E676) // Bright Green

                    IconButton(
                        onClick = {
                            Toast.makeText(headerContext, "App Status: Active 🟢", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(statusDotColor.copy(alpha = 0.35f), CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(statusDotColor, CircleShape)
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                    }
                    
                    IconButton(onClick = onNotificationsClick) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = Color.White)
                    }
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_app_logo_northeastern_1784464795906),
                        contentDescription = null,
                        modifier = Modifier.size(42.dp).clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            "NORTHEASTERN",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFD700),
                            letterSpacing = 1.sp
                        )
                        Text(
                            "LOTTERY",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD700),
                            letterSpacing = 2.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Profile Image (Clickable)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.9f))
                        .clickable { onAvatarClick() },
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedAvatarIndex == -1 && profileImageUri != null) {
                        AsyncImage(
                            model = profileImageUri,
                            contentDescription = "Profile Picture",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        val avatarData = colorsList.getOrElse(selectedAvatarIndex) { colorsList[0] }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(avatarData.first),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (userAccount?.name?.take(1) ?: "M").uppercase(),
                                color = avatarData.second,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        userAccount?.name ?: "Manseng sangma",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.Red
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Red)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            "UID: 01",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: LotteryViewModel = viewModel(), onLogout: () -> Unit = {}) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    
    val bottomItems = listOf(Screen.Home, Screen.Referral, Screen.History, Screen.Wallet, Screen.Account)
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val isAdmin = userAccount?.phone == "8132036111"
    val drawerItems = if (isAdmin) {
        listOf(Screen.Home, Screen.LotteryDraw, Screen.Admin)
    } else {
        listOf(Screen.Home, Screen.LotteryDraw)
    }
    
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val liveNotice by viewModel.liveNotice.collectAsStateWithLifecycle()

    // Avatar state (moved to MainScreen for shared header)
    var profileImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedAvatarIndex by remember { mutableStateOf(0) }
    var showAvatarDialog by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            profileImageUri = uri
            selectedAvatarIndex = -1
        }
    }

    val colorsList = remember {
        listOf(
            Pair(Color(0xFFFFEBEE), Color(0xFFD32F2F)), // Red
            Pair(Color(0xFFE3F2FD), Color(0xFF1976D2)), // Blue
            Pair(Color(0xFFE8F5E9), Color(0xFF388E3C)), // Green
            Pair(Color(0xFFFFF3E0), Color(0xFFF57C00)), // Orange
            Pair(Color(0xFFF3E5F5), Color(0xFF7B1FA2)), // Purple
            Pair(Color(0xFFE0F7FA), Color(0xFF0097A7)), // Cyan
            Pair(Color(0xFFFFFDE7), Color(0xFFFBC02D)), // Yellow
            Pair(Color(0xFFE0F2F1), Color(0xFF00796B)), // Teal
            Pair(Color(0xFFFCE4EC), Color(0xFFC2185B)), // Pink
            Pair(Color(0xFFEFEBE9), Color(0xFF5D4037))  // Brown
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF131A26),
                drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(24.dp))
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        if (isAdmin) "ADMIN CONTROLS" else "LOTTERY MENU",
                        color = Color(0xFFFFD700),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        if (isAdmin) "Manage your lottery system" else "Northeastern Lottery Portal",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(16.dp), color = Color.White.copy(alpha = 0.1f))
                
                drawerItems.forEach { screen ->
                    NavigationDrawerItem(
                        label = { Text(screen.title, fontWeight = FontWeight.SemiBold) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(if (currentDestination?.hierarchy?.any { it.route == screen.route } == true) screen.selectedIcon else screen.unselectedIcon, contentDescription = null) },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = Color.Transparent,
                            selectedContainerColor = Color(0xFF2E7D32).copy(alpha = 0.2f),
                            unselectedIconColor = Color.White.copy(alpha = 0.7f),
                            selectedIconColor = Color(0xFF2E7D32),
                            unselectedTextColor = Color.White.copy(alpha = 0.7f),
                            selectedTextColor = Color(0xFF2E7D32)
                        ),
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider(modifier = Modifier.padding(16.dp), color = Color.White.copy(alpha = 0.1f))
                NavigationDrawerItem(
                    label = { Text("Logout") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onLogout()
                    },
                    icon = { Icon(Icons.Default.ExitToApp, contentDescription = null) },
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = Color.Transparent,
                        unselectedIconColor = Color.Red.copy(alpha = 0.7f),
                        unselectedTextColor = Color.Red.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White,
                    contentColor = Color(0xFFC2185B),
                    tonalElevation = 8.dp
                ) {
                    bottomItems.forEach { screen ->
                        val isSelected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    if (isSelected) screen.selectedIcon else screen.unselectedIcon,
                                    contentDescription = screen.title
                                )
                            },
                            label = { Text(screen.title, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            selected = isSelected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF2E7D32),
                                selectedTextColor = Color(0xFF2E7D32),
                                unselectedIconColor = Color.Gray,
                                unselectedTextColor = Color.Gray,
                                indicatorColor = Color(0xFFE8F5E9)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            val isDashboard = currentDestination?.route == Screen.Home.route || currentDestination == null
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Color(0xFFFAF9F6))
            ) {
                if (isDashboard) {
                    MainHeader(
                        userAccount = userAccount,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onNotificationsClick = { navController.navigate(Screen.Notifications.route) },
                        onAvatarClick = { showAvatarDialog = true },
                        profileImageUri = profileImageUri,
                        selectedAvatarIndex = selectedAvatarIndex,
                        colorsList = colorsList
                    )
                    NoticeBanner(text = if (liveNotice.isNullOrBlank()) "Welcome to NE Lottery! Huge Jackpots! Play and win big prizes! 🎉" else liveNotice!!)
                }

                NavHost(
                    navController = navController,
                    startDestination = Screen.Home.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Screen.Home.route) {
                        DashboardScreen(
                            viewModel = viewModel,
                            liveNotice = liveNotice,
                            onLotteryClick = { navController.navigate(Screen.LotteryDraw.route) },
                            onRaffleClick = { navController.navigate(Screen.RaffleDraw.route) }
                        )
                    }
                    composable(Screen.RaffleDraw.route) {
                        RaffleDrawScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Screen.LotteryDraw.route) { 
                        LotteryAppScreen(
                            viewModel = viewModel,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onNotificationsClick = { navController.navigate(Screen.Notifications.route) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Screen.History.route) { HistoryScreen(viewModel = viewModel) }
                    composable(Screen.Referral.route) { ReferralScreen(viewModel) }
                    composable(Screen.Wallet.route) { WalletScreen(viewModel = viewModel) }
                    composable(Screen.Account.route) { 
                        AccountScreen(
                            viewModel = viewModel, 
                            onLogout = onLogout,
                            onCustomerServiceClick = { navController.navigate(Screen.CustomerService.route) }
                        ) 
                    }
                    composable(Screen.Admin.route) { 
                        if (isAdmin) {
                            AdminDashboardScreen(
                                viewModel = viewModel,
                                onMenuClick = { scope.launch { drawerState.open() } }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Access Denied",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(64.dp)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = "Access Restricted",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "This dashboard is reserved for the application owner only. Publicity or unauthorized access is strictly prohibited.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(24.dp))
                                        Button(
                                            onClick = { 
                                                navController.navigate(Screen.Home.route) {
                                                    popUpTo(Screen.Home.route) { inclusive = true }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Text("Go Back Home", color = MaterialTheme.colorScheme.onError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    composable(Screen.Notifications.route) {
                        NotificationsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Screen.CustomerService.route) {
                        CustomerServiceScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }

        // Avatar Dialog (Moved here)
        if (showAvatarDialog) {
            Dialog(onDismissRequest = { showAvatarDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Choose Avatar",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF333333)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.height(180.dp),
                            contentPadding = PaddingValues(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(colorsList.size) { index ->
                                val avatarData = colorsList[index]
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(avatarData.first)
                                        .border(
                                            width = if (selectedAvatarIndex == index) 2.dp else 0.dp,
                                            color = if (selectedAvatarIndex == index) Color(0xFF4CAF50) else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            selectedAvatarIndex = index
                                            profileImageUri = null
                                            showAvatarDialog = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = (userAccount?.name?.take(1) ?: "M").uppercase(),
                                        color = avatarData.second,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Button(
                            onClick = {
                                galleryLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                                showAvatarDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pick from Gallery")
                        }
                        
                        TextButton(
                            onClick = { showAvatarDialog = false },
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Text("Cancel", color = Color.Gray)
                        }
                    }
                }
            }
        }

    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun NoticeBanner(text: String) {
    Surface(
        color = Color(0xFFFFD700),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        shape = RoundedCornerShape(8.dp),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.VolumeUp, contentDescription = "Notice", tint = Color.Black)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().basicMarquee()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: LotteryViewModel = viewModel(),
    liveNotice: String?,
    onLotteryClick: () -> Unit,
    onRaffleClick: () -> Unit,
    onStatusClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val isAdmin = userAccount?.phone == "8132036111"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {


        // Hero Promo Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.lottery_promo_banner_1784371223895),
                    contentDescription = "Promo Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)),
                                startY = 300f
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Mega Jackpot Event",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Join now and win up to 100,000 coins!",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Action Buttons Grid
        Text(
            text = "Game Center",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start),
            color = Color(0xFF2E7D32)
        )

        // Raffle Draw Button
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clickable { onRaffleClick() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFCE4EC)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_raffle_logo_1784373950399),
                        contentDescription = "Raffle Logo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Raffle Draw",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32)
                    )
                    Text(
                        text = "Win exclusive weekly prizes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }
        }

        // Lottery Draw Button
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clickable { onLotteryClick() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE8F5E9)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_lottery_logo_1784373964263),
                        contentDescription = "Lottery Logo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Lottery Draw",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32)
                    )
                    Text(
                        text = "85x payout daily rewards",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }
        }

        // Live Announcements Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9C4).copy(alpha = 0.5f)),
            border = BorderStroke(1.dp, Color(0xFFFFF176))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = Color(0xFFF57F17))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Live Announcements",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF57F17)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• Today's jackpot is currently at 50,000 coins!\n" +
                           "• Invite Friends: Share the app link and play together!\n" +
                           "• Weekend Special: 20% cashback on all raffle entries.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF5D4037),
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun LotteryAppScreen(
    viewModel: LotteryViewModel = viewModel(),
    onMenuClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val timeUntilNextDraw by viewModel.timeUntilNextDraw.collectAsStateWithLifecycle()
    val adminDrawSettings by viewModel.adminDrawSettings.collectAsStateWithLifecycle()
    val showDrawResultDialog by viewModel.showDrawResultDialog.collectAsStateWithLifecycle()
    val lastDrawnNumber by viewModel.lastDrawnNumber.collectAsStateWithLifecycle()
    val lastDrawTickets by viewModel.lastDrawTickets.collectAsStateWithLifecycle()
    val lastWonAmount by viewModel.lastWonAmount.collectAsStateWithLifecycle()
    val allTickets by viewModel.allTickets.collectAsStateWithLifecycle()
    val recentDraws by viewModel.recentDraws.collectAsStateWithLifecycle()
    val currentShift by viewModel.currentShift.collectAsStateWithLifecycle()
    val currentTimeString by viewModel.currentTimeString.collectAsStateWithLifecycle()
    val liveNotice by viewModel.liveNotice.collectAsStateWithLifecycle()
    
    var selectedNumberStr by remember { mutableStateOf("") }
    var buyAmount by remember { mutableStateOf("50") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val colorsList = remember {
        listOf(
            Pair(Color(0xFFFFEBEE), Color(0xFFD32F2F)), // Red
            Pair(Color(0xFFE3F2FD), Color(0xFF1976D2)), // Blue
            Pair(Color(0xFFE8F5E9), Color(0xFF388E3C)), // Green
            Pair(Color(0xFFFFF3E0), Color(0xFFF57C00)), // Orange
            Pair(Color(0xFFF3E5F5), Color(0xFF7B1FA2)), // Purple
            Pair(Color(0xFFE0F7FA), Color(0xFF0097A7)), // Cyan
            Pair(Color(0xFFFFFDE7), Color(0xFFFBC02D)), // Yellow
            Pair(Color(0xFFE0F2F1), Color(0xFF00796B)), // Teal
            Pair(Color(0xFFFCE4EC), Color(0xFFC2185B)), // Pink
            Pair(Color(0xFFEFEBE9), Color(0xFF5D4037))  // Brown
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Minimal Top Navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFFC2185B))
                }
                Text(
                    text = "Lottery Draw",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFC2185B),
                    fontSize = 18.sp
                )
            }
            Row {
                IconButton(onClick = onNotificationsClick) {
                    Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = Color(0xFFC2185B))
                }
                IconButton(onClick = onMenuClick) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color(0xFFC2185B))
                }
            }
        }

        // Content starting with Balance Card
        // User Balance and Prize Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF1A1F2C)
            ),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "AVAILABLE BALANCE",
                        color = Color.White.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${userAccount?.credits ?: 0}",
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Surface(
                    color = Color(0xFFFFD700).copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Winners prize 85X",
                        color = Color(0xFF00C853),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Middle line notification notice broadcast
        NoticeBanner(text = if (liveNotice.isNullOrBlank()) "Welcome to NE Lottery! Huge Jackpots! Winners price 85 X! Play and win big prizes! 🎉" else liveNotice!!)

        // Active Shift Status Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (currentShift.isStopped) Color(0xFF3E2723) else Color(0xFF1B5E20)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (currentShift.isStopped) "🌙" else if (currentShift == com.example.ui.DrawShift.MORNING) "🌅" else if (currentShift == com.example.ui.DrawShift.DAY) "☀️" else "🌆",
                                fontSize = 18.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = currentShift.displayName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Shift Time: ${currentShift.rangeText}",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (currentShift.isStopped) Color(0xFFFF5252).copy(alpha = 0.2f) else Color(0xFF00E676).copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (currentShift.isStopped) "PAUSED" else "ACTIVE",
                            color = if (currentShift.isStopped) Color(0xFFFF5252) else Color(0xFF00E676),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Banner Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(150.dp)
                    .border(2.dp, Color.Blue, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_lottery_banner),
                    contentDescription = "Lottery Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Countdown Timer in middle down
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    val hours = timeUntilNextDraw / 3600
                    val minutes = (timeUntilNextDraw % 3600) / 60
                    val seconds = timeUntilNextDraw % 60
                    val timerText = String.format("%02d:%02d:%02d", hours, minutes, seconds)
                    
                    Text(
                        text = if (currentShift.isStopped) "NEXT DRAW IN" else "DRAW COUNTDOWN",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    
                    Surface(
                        color = Color.Black.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = timerText,
                            color = if (currentShift.isStopped) Color(0xFFFF9100) else Color(0xFF00E676),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val displayedResult = adminDrawSettings?.declaredWinningNumber ?: recentDraws.firstOrNull()?.winningNumber
            val latestDrawForFreshness = recentDraws.firstOrNull()
            val isFreshDraw = latestDrawForFreshness != null && (System.currentTimeMillis() - latestDrawForFreshness.timestamp < 3600000)

            if (displayedResult != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .border(BorderStroke(2.dp, if (isFreshDraw) Color(0xFFE53935) else Color.Blue), RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hibiscus_banner_1784323239440),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )

                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        color = Color.White.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, if (isFreshDraw) Color(0xFFE53935) else Color(0xFF800080)),
                        shadowElevation = 4.dp
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                        ) {
                            if (isFreshDraw) {
                                val minutesAgo = ((System.currentTimeMillis() - latestDrawForFreshness!!.timestamp) / 60000).coerceAtLeast(0)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFFE53935), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "JUST DECLARED • $minutesAgo MINS AGO",
                                        color = Color(0xFFE53935),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                            Text(
                                text = "Result: $displayedResult",
                                color = if (isFreshDraw) Color(0xFFE53935) else Color(0xFF800080),
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Buy Section (Amount Selection)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val isClosedForDraw = !currentShift.isStopped && timeUntilNextDraw in 1..1200
                    val isStopped = currentShift.isStopped
                    
                    if (isStopped) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                            border = BorderStroke(1.dp, Color(0xFFEF5350)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🌙", fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Ticket Purchases Paused",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFC62828),
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        "Draws are stopped during the night shift (06:00 PM - 04:59 AM).",
                                        color = Color(0xFFC62828).copy(alpha = 0.8f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    } else if (isClosedForDraw) {
                        val minutesLeft = timeUntilNextDraw / 60
                        val secondsLeft = timeUntilNextDraw % 60
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                            border = BorderStroke(1.dp, Color(0xFFFFB74D)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("⏳", fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Ticket Purchases Closed",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE65100),
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        "Closes 20 minutes before draw. Next draw in $minutesLeft m $secondsLeft s.",
                                        color = Color(0xFFE65100).copy(alpha = 0.8f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        "SELECT BUY AMOUNT (50 - 1000)",
                        color = Color(0xFFC2185B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Quick selection chips
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("50", "100", "500", "1000").forEach { amt ->
                                FilterChip(
                                    selected = buyAmount == amt,
                                    onClick = { 
                                        buyAmount = amt
                                        errorMessage = null
                                    },
                                    label = { Text(amt, fontSize = 10.sp) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF1976D2),
                                        selectedLabelColor = Color.White,
                                        labelColor = Color(0xFF1976D2)
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = buyAmount == amt,
                                        borderColor = Color(0xFF1976D2),
                                        selectedBorderColor = Color(0xFF1976D2)
                                    )
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = { 
                                if (isStopped) {
                                    errorMessage = "Draws are currently paused for the night shift."
                                    return@Button
                                }
                                if (isClosedForDraw) {
                                    errorMessage = "Ticket sales close 20 minutes before draw results."
                                    return@Button
                                }
                                val amt = buyAmount.toIntOrNull() ?: 0
                                val num = selectedNumberStr.toIntOrNull()
                                if (amt < 50 || amt > 1000) {
                                    errorMessage = "Amount must be between 50 and 1000"
                                } else if (num == null) {
                                    errorMessage = "Please select a number first"
                                } else {
                                    errorMessage = null
                                    viewModel.buyTicket(num, amt) { success, msg ->
                                        if (success) {
                                            selectedNumberStr = ""
                                            errorMessage = "Success: $msg"
                                        } else {
                                            errorMessage = msg
                                        }
                                    }
                                }
                            },
                            enabled = !isClosedForDraw && !isStopped,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isClosedForDraw || isStopped) Color.Gray else Color(0xFF2E7D32),
                                disabledContainerColor = Color.Gray.copy(alpha = 0.5f),
                                disabledContentColor = Color.White.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                text = if (isStopped) "PAUSED" else if (isClosedForDraw) "CLOSED" else "BUY",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    
                    if (errorMessage != null) {
                        val isSuccess = errorMessage!!.startsWith("Success:")
                        Text(
                            text = if (isSuccess) errorMessage!!.removePrefix("Success:").trim() else errorMessage!!,
                            color = if (isSuccess) Color(0xFF2E7D32) else Color.Red,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Grid Section
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "SELECT A NUMBER (00 - 99)",
                            color = Color(0xFFC2185B),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        if (selectedNumberStr.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "SELECTED: $selectedNumberStr",
                                color = Color(0xFF2E7D32),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFE91E63)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "5 LINES GRID",
                            color = Color(0xFFE91E63),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(8),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(100) { num ->
                            val numStr = String.format("%02d", num)
                            val isSelected = selectedNumberStr == numStr
                            val colorPair = colorsList[num % 10]
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFF131A26) else colorPair.first)
                                    .border(
                                        if (isSelected) 2.dp else 1.dp,
                                        if (isSelected) Color.White else colorPair.second.copy(alpha = 0.3f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        selectedNumberStr = numStr
                                        errorMessage = null
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    numStr,
                                    color = if (isSelected) Color.White else colorPair.second,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Search / Manual Input at the bottom
                OutlinedTextField(
                    value = selectedNumberStr,
                    onValueChange = { 
                        if (it.length <= 2 && (it.isEmpty() || it.all { char -> char.isDigit() })) {
                            selectedNumberStr = it
                            errorMessage = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search or Enter Number (00-99)") },
                    placeholder = { Text("e.g. 88") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (selectedNumberStr.isNotEmpty()) {
                            IconButton(onClick = { selectedNumberStr = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF6A1B9A),
                        unfocusedBorderColor = Color(0xFF9C27B0),
                        focusedLabelColor = Color(0xFF6A1B9A),
                        unfocusedLabelColor = Color(0xFF7B1FA2)
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                ShiftsResultsBoard(recentDraws = recentDraws, currentShift = currentShift)

                Spacer(modifier = Modifier.height(20.dp))

                // Latest Declared Draw Result Card Box
                val latestDraw = recentDraws.firstOrNull()
                if (latestDraw != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, Color(0xFFC2185B).copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = Color(0xFFC2185B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "DRAW RESULT DECLARED",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = Color(0xFFC2185B),
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Surface(
                                    color = Color(0xFFFFD700).copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFFD700))
                                ) {
                                    Text(
                                        text = "WINNERS 85X",
                                        color = Color(0xFF00C853),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Winning Number Display Box
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFF0F5), RoundedCornerShape(12.dp))
                                    .border(1.dp, Color(0xFFFFC0CB), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(Color(0xFFFFD700), Color(0xFFFFA000))
                                            )
                                        )
                                        .border(2.dp, Color(0xFFD4AF37), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = String.format("%02d", latestDraw.winningNumber),
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "WINNING NUMBER: ${String.format("%02d", latestDraw.winningNumber)}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = Color.Black
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val sdf = remember { java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault()) }
                                    val drawTimeStr = remember(latestDraw.timestamp) { sdf.format(java.util.Date(latestDraw.timestamp)) }
                                    Text(
                                        text = "Declared at: $drawTimeStr",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Tickets list for this draw
                            Text(
                                text = "YOUR TICKETS IN THIS DRAW",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.Gray,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            // Filter drawn tickets
                            val drawnTickets = allTickets.filter { it.isDrawn }
                            if (drawnTickets.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF9F9F9), RoundedCornerShape(10.dp))
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No tickets played in recent draws yet.",
                                        color = Color.Gray,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            } else {
                                val recentToShow = drawnTickets.take(3)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    recentToShow.forEach { ticket ->
                                        val isWinningTicket = ticket.number == latestDraw.winningNumber
                                        val borderCol = if (isWinningTicket) Color(0xFF2E7D32) else Color(0xFFE0E0E0)
                                        val bgCol = if (isWinningTicket) Color(0xFFE8F5E9) else Color(0xFFFAFAFA)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(bgCol, RoundedCornerShape(10.dp))
                                                .border(1.dp, borderCol, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isWinningTicket) Color(0xFF2E7D32) else Color(0xFF757575)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = String.format("%02d", ticket.number),
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = "Ticket ID: #${String.format("%04d", ticket.id)}",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = Color.Black
                                                    )
                                                    Text(
                                                        text = "Invested: ₹${ticket.amount}",
                                                        fontSize = 9.sp,
                                                        color = Color.Gray
                                                    )
                                                }
                                            }

                                            if (isWinningTicket) {
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = "WON 🎉",
                                                        color = Color(0xFF2E7D32),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp
                                                    )
                                                    Text(
                                                        text = "+₹${ticket.amount * 85}",
                                                        color = Color(0xFF2E7D32),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = "MISSED",
                                                    color = Color.Gray,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }

                                    if (drawnTickets.size > 3) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "+${drawnTickets.size - 3} more tickets in History tab",
                                            color = Color(0xFF1976D2),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Official Lottery Draw Rules Section
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(1.dp, Color(0xFFC2185B).copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = "Rules Icon",
                                tint = Color(0xFFC2185B),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "📋 Official Lottery Draw Rules",
                                color = Color(0xFFC2185B),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "1. Game Selection:\nChoose any 2-digit number from 00 to 99 and enter your desired ticket amount (minimum ₹10).",
                            color = Color.DarkGray,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "2. 85X Massive Payout:\nIf your chosen number matches the winning number declared for the current shift, you instantly win 85 times your ticket amount!",
                            color = Color.DarkGray,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "3. Shift-Based Declared Draws:\nDraws are declared based on active daily shifts. Upon declaration, winning funds are immediately credited back to your wallet balance.",
                            color = Color.DarkGray,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

    DrawResultDialog(
        show = showDrawResultDialog,
        winningNumber = lastDrawnNumber,
        wonAmount = lastWonAmount,
        tickets = lastDrawTickets,
        recentDraws = recentDraws,
        currentShift = currentShift,
        onDismiss = { viewModel.dismissWinDialog() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawResultDialog(
    show: Boolean,
    winningNumber: Int?,
    wonAmount: Int,
    tickets: List<com.example.data.Ticket>,
    recentDraws: List<com.example.data.DrawResult>,
    currentShift: com.example.ui.DrawShift,
    onDismiss: () -> Unit
) {
    if (!show || winningNumber == null) return

    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val speech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        speech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                isSpeaking = true
            }
            override fun onDone(utteranceId: String?) {
                isSpeaking = false
            }
            override fun onError(utteranceId: String?) {
                isSpeaking = false
            }
        })
        tts = speech
        onDispose {
            speech.stop()
            speech.shutdown()
        }
    }

    LaunchedEffect(ttsReady, winningNumber) {
        if (ttsReady && winningNumber != null) {
            val shiftLabel = getShiftLabelForDraw(winningNumber, recentDraws)
            val spokenShift = shiftLabel.replace("🌅", "").replace("☀️", "").replace("🌆", "").replace("🎯", "").trim()
            val spokenNumber = getSpokenNumberDescription(winningNumber)
            val textToSpeak = if (wonAmount > 0) {
                "Attention please! $spokenShift is declared! The lucky winning number is $spokenNumber. Congratulations! You won $wonAmount coins!"
            } else {
                "Attention please! $spokenShift is declared! The lucky winning number is $spokenNumber. Better luck next time!"
            }
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "DrawAnnounceTTS")
            }
            tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, "DrawAnnounceTTS")
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "LED Flashing")
    val ledColor1 by infiniteTransition.animateColor(
        initialValue = Color(0xFFFFD700),
        targetValue = Color(0xFFFF5722),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LEDColor1"
    )
    val ledColor2 by infiniteTransition.animateColor(
        initialValue = Color(0xFFFF5722),
        targetValue = Color(0xFFFFD700),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LEDColor2"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .padding(16.dp)
                .ledBorder(ledColor1, ledColor2, 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0A1931),
            tonalElevation = 12.dp,
            border = BorderStroke(2.dp, Color(0xFFFFD700).copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val shiftLabel = getShiftLabelForDraw(winningNumber, recentDraws)
                if (wonAmount > 0) {
                    Text(
                        text = "🎉 YOU WON COINS! 🎉",
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Congratulations! $shiftLabel",
                        color = Color.LightGray,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                } else {
                    Text(
                        text = "📢 DRAW DECLARED",
                        color = Color(0xFFFF5722),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = shiftLabel,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // SoundWave Visualizer on top of winning number
                SoundWaveVisualizer(isSpeaking = isSpeaking)
                Spacer(modifier = Modifier.height(12.dp))

                // Giant Winning Number Sphere
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFFD700), Color(0xFFFFA000))
                            )
                        )
                        .border(4.dp, Color(0xFFD4AF37), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format("%02d", winningNumber),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 44.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "WINNING NUMBER",
                    color = Color(0xFFFFD700),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Text To Speech Replay Button
                OutlinedButton(
                    onClick = {
                        val shiftLabel = getShiftLabelForDraw(winningNumber, recentDraws)
                        val spokenShift = shiftLabel.replace("🌅", "").replace("☀️", "").replace("🌆", "").replace("🎯", "").trim()
                        val spokenNumber = getSpokenNumberDescription(winningNumber)
                        val textToSpeak = if (wonAmount > 0) {
                            "Attention please! $spokenShift is declared! The lucky winning number is $spokenNumber. Congratulations! You won $wonAmount coins!"
                        } else {
                            "Attention please! $spokenShift is declared! The lucky winning number is $spokenNumber. Better luck next time!"
                        }
                        val params = Bundle().apply {
                            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "DrawAnnounceTTS")
                        }
                        tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, "DrawAnnounceTTS")
                    },
                    modifier = Modifier.height(40.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFFFD700)
                    ),
                    border = BorderStroke(1.dp, Color(0xFFFFD700))
                ) {
                    Icon(
                        Icons.Filled.VolumeUp,
                        contentDescription = "Speak Result",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSpeaking) "Announcing..." else "Replay Announcement",
                        color = Color(0xFFFFD700),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Buyer Tickets Section Header
                Text(
                    text = "YOUR TICKETS IN THIS DRAW",
                    color = Color.LightGray,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (tickets.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .background(Color(0xFF15305B), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "You had no active tickets for this draw.",
                            color = Color.LightGray.copy(alpha = 0.7f),
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(tickets) { ticket ->
                                val isTicketWin = ticket.number == winningNumber
                                val borderCol = if (isTicketWin) Color(0xFFFFD700) else Color(0xFFFFD700).copy(alpha = 0.2f)
                                val bgCol = if (isTicketWin) Color(0xFF2E7D32).copy(alpha = 0.3f) else Color(0xFF15305B)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bgCol, RoundedCornerShape(12.dp))
                                        .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isTicketWin) Color(0xFF2E7D32) else Color(0xFF475569)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = String.format("%02d", ticket.number),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Ticket ID: #${String.format("%04d", ticket.id)}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Invested: ₹${ticket.amount}",
                                                fontSize = 10.sp,
                                                color = Color.LightGray.copy(alpha = 0.7f)
                                            )
                                        }
                                    }

                                    if (isTicketWin) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "WON 🎉",
                                                color = Color(0xFFFFD700),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = "+₹${ticket.amount * 85}",
                                                color = Color(0xFFFFD700),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "MISSED",
                                            color = Color.LightGray.copy(alpha = 0.5f),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Wallet/Winnings Banner if wonAmount > 0
                if (wonAmount > 0) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2E7D32).copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2E7D32)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Winnings Credited!",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFD700),
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "₹$wonAmount has been added as coins to your wallet successfully.",
                                    color = Color.LightGray,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Today's Shifts Results Board
                Text(
                    text = "TODAY'S SHIFTS RESULTS",
                    color = Color.LightGray,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(8.dp))
                ShiftsResultsBoardMini(recentDraws = recentDraws, currentShift = currentShift)
                Spacer(modifier = Modifier.height(24.dp))

                // Close Button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2185B))
                ) {
                    Text(
                        text = "CLOSE RESULT",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    viewModel: LotteryViewModel = viewModel(), 
    onLogout: () -> Unit = {},
    onCustomerServiceClick: () -> Unit = {}
) {
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    
    var isNotificationEnabled by remember {
        mutableStateOf(com.example.ui.NotificationHelper.isPermissionGranted(context))
    }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        isNotificationEnabled = isGranted
        if (isGranted) {
            Toast.makeText(context, "System Notifications enabled!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "System Notifications permission denied.", Toast.LENGTH_SHORT).show()
        }
    }
    
    // Periodically sync permission state when the screen composition occurs
    DisposableEffect(Unit) {
        isNotificationEnabled = com.example.ui.NotificationHelper.isPermissionGranted(context)
        onDispose {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Account", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFC2185B),
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = Color(0xFFFAF9F6)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Profile Section
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, Color(0xFFC2185B), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Since MainScreen holds the avatar state, we should ideally pass it down.
                // For now, we'll show a consistent placeholder or the first letter.
                Text(
                    text = (userAccount?.name?.take(1) ?: "M").uppercase(),
                    color = Color(0xFFC2185B),
                    fontWeight = FontWeight.Bold,
                    fontSize = 40.sp
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            val formattedId = userAccount?.id?.let { String.format("%03d", it) } ?: "000"
            Text(
                userAccount?.name.takeIf { !it.isNullOrBlank() } ?: "Player #$formattedId",
                color = Color(0xFF333333),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "UID: $formattedId",
                color = Color.Gray,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                userAccount?.phone.takeIf { !it.isNullOrBlank() } ?: "No Phone Provided",
                color = Color.Gray,
                fontSize = 14.sp
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Settings options
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column {
                    ListItem(
                        headlineContent = { Text("System Notifications", color = Color(0xFF37474F), fontWeight = FontWeight.Medium) },
                        supportingContent = { Text("Get live lottery results & draw alerts", color = Color.Gray, fontSize = 12.sp) },
                        trailingContent = { 
                            Switch(
                                checked = isNotificationEnabled, 
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            isNotificationEnabled = true
                                            Toast.makeText(context, "Notifications enabled for this device.", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                        Toast.makeText(context, "Redirecting to phone App Settings to manage notifications...", Toast.LENGTH_LONG).show()
                                        context.startActivity(intent)
                                    }
                                }
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 16.dp))
                    ListItem(
                        modifier = Modifier.clickable { onCustomerServiceClick() },
                        headlineContent = { Text("Customer Service", color = Color(0xFF37474F), fontWeight = FontWeight.Medium) },
                        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.LightGray) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 16.dp))
                    ListItem(
                        modifier = Modifier.clickable { onLogout() },
                        headlineContent = { Text("Logout", color = Color.Red, fontWeight = FontWeight.Bold) },
                        trailingContent = { Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.Red.copy(alpha = 0.5f)) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Device Permission Guide Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Permission Guide Icon",
                            tint = Color(0xFFC2185B),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Device Permissions Guide",
                            color = Color(0xFFC2185B),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text(
                        "1. System Notifications",
                        color = Color(0xFF37474F),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "If your phone is not receiving status bar alerts or winning draw reminders, turn on the System Notifications switch above. You can also manually configure it via Phone Settings -> Apps -> NE Lottery -> Notifications -> Allow.",
                        color = Color.DarkGray,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        "2. App Installation & Updates",
                        color = Color(0xFF37474F),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "To prevent Android from blocking NE Lottery installations or offline updates from our official portal, you must allow browser installation. Go to Phone Settings -> Apps -> Special access -> Install unknown apps -> select your browser (like Google Chrome) -> toggle 'Allowed'.",
                        color = Color.DarkGray,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerServiceScreen(viewModel: LotteryViewModel = viewModel(), onBack: () -> Unit) {
    var message by remember { mutableStateOf("") }
    val supportMessages by viewModel.supportMessages.collectAsStateWithLifecycle()

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.sendSupportMessage("\uD83D\uDDBC\uFE0F Image uploaded")
        }
    }

    var expandedLanguageMenu by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf("English") }

    Scaffold(
        containerColor = Color(0xFFF0F0F0),
        topBar = {
            TopAppBar(
                title = { Text("Customer Service", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    Box {
                        TextButton(onClick = { expandedLanguageMenu = true }) {
                            Icon(Icons.Default.Language, contentDescription = "Language", tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Language Select: $selectedLanguage", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        DropdownMenu(
                            expanded = expandedLanguageMenu,
                            onDismissRequest = { expandedLanguageMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("English") },
                                onClick = { selectedLanguage = "English"; expandedLanguageMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Hindi") },
                                onClick = { selectedLanguage = "Hindi"; expandedLanguageMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Garo") },
                                onClick = { selectedLanguage = "Garo"; expandedLanguageMenu = false }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFC2185B))
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Refresh Button
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF388E3C))
                            .clickable { /* Refresh */ },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White, modifier = Modifier.size(24.dp))
                            Text("Refresh", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    
                    // Upload Button
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF388E3C))
                            .clickable { galleryLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Upload, contentDescription = "Upload", tint = Color.White, modifier = Modifier.size(24.dp))
                            Text("upload", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    // Text Field
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        placeholder = { Text("Write a message...", color = Color.Gray, fontSize = 14.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Gray,
                            unfocusedBorderColor = Color.Gray,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )

                    // Send Button
                    Button(
                        onClick = {
                            if (message.isNotBlank()) {
                                viewModel.sendSupportMessage(message)
                                message = ""
                            }
                        },
                        modifier = Modifier.height(56.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF03A9F4)),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Text("Send", color = Color.White, fontSize = 16.sp)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp),
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = "Hello! How can we help you today?",
                            modifier = Modifier.padding(12.dp),
                            color = Color.Black,
                            fontSize = 14.sp
                        )
                    }
                }
            }
            items(supportMessages) { msg ->
                val isUser = !msg.isFromAdmin
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser) Color(0xFFE3F2FD) else Color.White
                        ),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        ),
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = msg.message,
                            modifier = Modifier.padding(12.dp),
                            color = Color.Black,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: LotteryViewModel = viewModel()) {
    val allTickets by viewModel.allTickets.collectAsStateWithLifecycle()
    val recentDraws by viewModel.recentDraws.collectAsStateWithLifecycle()
    val currentShift by viewModel.currentShift.collectAsStateWithLifecycle()
    var showShiftWiseResults by remember { mutableStateOf(true) }
    var drawSearchQuery by remember { mutableStateOf("") }
    var selectedShiftFilter by remember { mutableStateOf("ALL") }
    var selectedDateFilter by remember { mutableStateOf("2DAYS") } // Default to Within 2 Days (48 Hours)
    
    fun getDayLabel(dateStr: String, timestamp: Long): String {
        val cal = java.util.Calendar.getInstance()
        val sdfCompare = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val todayStr = sdfCompare.format(cal.time)
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val yesterdayStr = sdfCompare.format(cal.time)
        
        val displaySdf = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
        val dateLabel = displaySdf.format(java.util.Date(timestamp))
        
        return when (dateStr) {
            todayStr -> "Today • $dateLabel"
            yesterdayStr -> "Yesterday • $dateLabel"
            else -> {
                val dayOfWeekSdf = java.text.SimpleDateFormat("EEEE", java.util.Locale.getDefault())
                val dayOfWeek = dayOfWeekSdf.format(java.util.Date(timestamp))
                "$dayOfWeek • $dateLabel"
            }
        }
    }
    
    val colorsList = remember {
        listOf(
            Pair(Color(0xFFFFEBEE), Color(0xFFD32F2F)), // Red
            Pair(Color(0xFFE3F2FD), Color(0xFF1976D2)), // Blue
            Pair(Color(0xFFE8F5E9), Color(0xFF388E3C)), // Green
            Pair(Color(0xFFFFF3E0), Color(0xFFF57C00)), // Orange
            Pair(Color(0xFFF3E5F5), Color(0xFF7B1FA2)), // Purple
            Pair(Color(0xFFE0F7FA), Color(0xFF0097A7)), // Cyan
            Pair(Color(0xFFFFFDE7), Color(0xFFFBC02D)), // Yellow
            Pair(Color(0xFFE0F2F1), Color(0xFF00796B)), // Teal
            Pair(Color(0xFFFCE4EC), Color(0xFFC2185B)), // Pink
            Pair(Color(0xFFEFEBE9), Color(0xFF5D4037))  // Brown
        )
    }

    Scaffold(
        containerColor = Color(0xFFFAF9F6),
        topBar = {
            TopAppBar(
                title = { Text("Declared Draw Results History", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFC2185B),
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Recent Winning Numbers (Top Grid Section)
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🏆 DECLARED DRAW RESULTS HISTORY",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFFC2185B)
                        )
                        Surface(
                            color = Color(0xFFFFD700).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFD700))
                        ) {
                            Text(
                                text = "${recentDraws.size} Declared",
                                color = Color(0xFFB8860B),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    
                    // Segmented Selector for Views
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .background(Color(0xFFF5F5F5), RoundedCornerShape(8.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            Pair("Shift-wise Board", true),
                            Pair("Results History", false)
                        ).forEach { (label, isShiftWise) ->
                            val selected = showShiftWiseResults == isShiftWise
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) Color(0xFFC2185B) else Color.Transparent)
                                    .clickable { showShiftWiseResults = isShiftWise }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else Color.Gray,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    if (showShiftWiseResults) {
                        // Shift-wise results declaration "one and one"
                        val cal = remember { java.util.Calendar.getInstance() }
                        fun findResultForHour(hour24: Int): DrawResult? {
                            return recentDraws.firstOrNull { draw ->
                                cal.timeInMillis = draw.timestamp
                                cal.get(java.util.Calendar.HOUR_OF_DAY) == hour24
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Define the 3 shifts
                            val shiftsData = listOf(
                                Triple(
                                    "Morning Shift 🌅",
                                    "05:00 AM - 09:00 AM",
                                    "4 hours completely (240 min / 14,400 sec)"
                                ) to Pair(9, Color(0xFF2E7D32)), // 09:00 AM draw time, green
                                Triple(
                                    "Day Shift ☀️",
                                    "09:00 AM - 03:00 PM",
                                    "6 hours completely (360 min / 21,600 sec)"
                                ) to Pair(15, Color(0xFFFFA000)), // 03:00 PM (15:00) draw time, amber
                                Triple(
                                    "Evening Shift 🌆",
                                    "03:00 PM - 06:00 PM",
                                    "3 hours completely (180 min / 10,800 sec)"
                                ) to Pair(18, Color(0xFF1976D2)) // 06:00 PM (18:00) draw time, blue
                            )

                            shiftsData.forEach { (info, drawInfo) ->
                                val (title, durationText, lengthText) = info
                                val (drawHour24, accentColor) = drawInfo
                                val result = findResultForHour(drawHour24)
                                
                                val isCurrentShift = when (drawHour24) {
                                    9 -> currentShift == DrawShift.MORNING
                                    15 -> currentShift == DrawShift.DAY
                                    18 -> currentShift == DrawShift.EVENING
                                    else -> false
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (result != null) accentColor.copy(alpha = 0.05f) else Color(0xFFF9F9F9)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isCurrentShift) accentColor else if (result != null) accentColor.copy(alpha = 0.3f) else Color(0xFFE0E0E0)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(accentColor)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = title,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentColor
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = durationText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.DarkGray
                                            )
                                            Text(
                                                text = lengthText,
                                                fontSize = 9.5.sp,
                                                color = Color.Gray,
                                                lineHeight = 12.sp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Draw declares at end of shift",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = accentColor.copy(alpha = 0.8f)
                                            )
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(start = 8.dp)
                                        ) {
                                            if (result != null) {
                                                Text(
                                                    text = "Declared",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF4CAF50),
                                                    modifier = Modifier.padding(bottom = 2.dp)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.radialGradient(
                                                                colors = listOf(Color(0xFFFFD700), Color(0xFFFFA000))
                                                            )
                                                        )
                                                        .border(1.dp, Color(0xFFD4AF37), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = String.format("%02d", result.winningNumber),
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White
                                                    )
                                                }
                                            } else if (isCurrentShift) {
                                                Surface(
                                                    color = Color(0xFFE8F5E9),
                                                    shape = RoundedCornerShape(16.dp),
                                                    border = BorderStroke(1.dp, Color(0xFF81C784))
                                                ) {
                                                    Text(
                                                        text = "Active ⏳",
                                                        color = Color(0xFF2E7D32),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Counting down...",
                                                    fontSize = 8.sp,
                                                    color = Color.Gray
                                                )
                                            } else {
                                                Surface(
                                                    color = Color(0xFFEEEEEE),
                                                    shape = RoundedCornerShape(16.dp),
                                                    border = BorderStroke(1.dp, Color(0xFFE0E0E0))
                                                ) {
                                                    Text(
                                                        text = "Scheduled",
                                                        color = Color.Gray,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (recentDraws.isEmpty()) {
                            Text(
                                text = "No declared draw results available yet.",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            // Search and Filter controls for declared draws history
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                OutlinedTextField(
                                    value = drawSearchQuery,
                                    onValueChange = { drawSearchQuery = it },
                                    placeholder = { Text("Search number (e.g. 05, 42)...", fontSize = 11.sp) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(16.dp)) },
                                    trailingIcon = if (drawSearchQuery.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { drawSearchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    } else null,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = Color(0xFFE0E0E0),
                                        focusedBorderColor = Color(0xFFC2185B)
                                    )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                
                                // Date Filter Chips (2 Days Record, Today, Yesterday, All Time)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "2DAYS" to "Within 2 Days 📅",
                                        "TODAY" to "Today ☀️",
                                        "YESTERDAY" to "Yesterday 🗓️",
                                        "ALL" to "All Time 📜"
                                    ).forEach { (code, label) ->
                                        val isSelected = selectedDateFilter == code
                                        Surface(
                                            color = if (isSelected) Color(0xFF6A1B9A) else Color(0xFFF0F0F0),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, if (isSelected) Color(0xFF6A1B9A) else Color(0xFFE0E0E0)),
                                            modifier = Modifier.clickable { selectedDateFilter = code }
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (isSelected) Color.White else Color.DarkGray,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))

                                // Shift Filter Chips
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "ALL" to "All Shifts",
                                        "9" to "Morning 🌅",
                                        "15" to "Day ☀️",
                                        "18" to "Evening 🌆"
                                    ).forEach { (code, label) ->
                                        val isSelected = selectedShiftFilter == code
                                        Surface(
                                            color = if (isSelected) Color(0xFFC2185B) else Color(0xFFF0F0F0),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, if (isSelected) Color(0xFFC2185B) else Color(0xFFE0E0E0)),
                                            modifier = Modifier.clickable { selectedShiftFilter = code }
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (isSelected) Color.White else Color.DarkGray,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val drawsWithin1Hour = recentDraws.filter { System.currentTimeMillis() - it.timestamp < 3600000 }
                            
                            // Apply date range and shift filters to draw history
                            val nowMs = System.currentTimeMillis()
                            val twoDaysMs = 2 * 24 * 60 * 60 * 1000L
                            
                            val filteredHistory = recentDraws.filter { draw ->
                                val numStr = String.format("%02d", draw.winningNumber)
                                val matchesSearch = drawSearchQuery.isBlank() || numStr.contains(drawSearchQuery)
                                
                                val cal = java.util.Calendar.getInstance()
                                cal.timeInMillis = draw.timestamp
                                val drawHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
                                val matchesShift = when (selectedShiftFilter) {
                                    "ALL" -> true
                                    "9" -> drawHour == 9
                                    "15" -> drawHour == 15
                                    "18" -> drawHour == 18
                                    else -> true
                                }
                                
                                val matchesDate = when (selectedDateFilter) {
                                    "2DAYS" -> (nowMs - draw.timestamp) < twoDaysMs
                                    "TODAY" -> {
                                        val calNow = java.util.Calendar.getInstance()
                                        calNow.get(java.util.Calendar.YEAR) == cal.get(java.util.Calendar.YEAR) &&
                                        calNow.get(java.util.Calendar.DAY_OF_YEAR) == cal.get(java.util.Calendar.DAY_OF_YEAR)
                                    }
                                    "YESTERDAY" -> {
                                        val calYest = java.util.Calendar.getInstance()
                                        calYest.add(java.util.Calendar.DAY_OF_YEAR, -1)
                                        calYest.get(java.util.Calendar.YEAR) == cal.get(java.util.Calendar.YEAR) &&
                                        calYest.get(java.util.Calendar.DAY_OF_YEAR) == cal.get(java.util.Calendar.DAY_OF_YEAR)
                                    }
                                    else -> true
                                }
                                
                                matchesSearch && matchesShift && matchesDate
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // --- SECTION 1: DECLARED WITHIN LAST 1 HOUR ---
                                if (drawSearchQuery.isBlank() && selectedShiftFilter == "ALL") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalActivity,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = Color(0xFFC2185B)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "JUST DECLARED (LAST 1 HOUR)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFC2185B),
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                    
                                    if (drawsWithin1Hour.isEmpty()) {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                                            border = BorderStroke(1.dp, Color(0xFF81C784).copy(alpha = 0.5f)),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("⏰", fontSize = 16.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "No draws declared in last 1 hour. See full history below!",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color(0xFF33691E)
                                                )
                                            }
                                        }
                                    } else {
                                        drawsWithin1Hour.forEach { draw ->
                                            val minutesAgo = ((System.currentTimeMillis() - draw.timestamp) / 60000).coerceAtLeast(0)
                                            val cal = remember { java.util.Calendar.getInstance() }
                                            cal.timeInMillis = draw.timestamp
                                            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
                                            
                                            val (shiftName, shiftIcon, shiftColor) = when (hour) {
                                                9 -> Triple("Morning Shift", "🌅", Color(0xFF2E7D32))
                                                15 -> Triple("Day Shift", "☀️", Color(0xFFFFA000))
                                                18 -> Triple("Evening Shift", "🌆", Color(0xFF1976D2))
                                                else -> Triple("Special Draw", "🎯", Color(0xFFC2185B))
                                            }
                                            
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDE7)),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.5.dp, Color(0xFFFFD54F))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(8.dp)
                                                                    .background(Color(0xFFE53935), CircleShape)
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(
                                                                text = "JUST DECLARED • $minutesAgo min ago",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = Color(0xFFE53935)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(shiftIcon, fontSize = 12.sp)
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = shiftName,
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = shiftColor
                                                            )
                                                        }
                                                    }
                                                    
                                                    Box(
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                Brush.radialGradient(
                                                                    colors = listOf(Color(0xFFFFD700), Color(0xFFFFA000))
                                                                )
                                                            )
                                                            .border(1.5.dp, Color(0xFFD4AF37), CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = String.format("%02d", draw.winningNumber),
                                                            color = Color.White,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 18.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                
                                // --- SECTION 2: ALL DECLARED RESULTS HISTORY ---
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Event,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "FULL DECLARED RESULTS HISTORY (${filteredHistory.size})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Gray,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                
                                if (filteredHistory.isEmpty()) {
                                    Text(
                                        text = "No matching draw results found.",
                                        color = Color.Gray,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                } else {
                                    // Group draws by day
                                    val drawsByDay = filteredHistory.groupBy { draw ->
                                        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                                        sdf.format(java.util.Date(draw.timestamp))
                                    }
                                    
                                    drawsByDay.forEach { (dateStr, dayDraws) ->
                                        val dayLabel = getDayLabel(dateStr, dayDraws.firstOrNull()?.timestamp ?: System.currentTimeMillis())
                                        
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            // Day Header
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color(0xFFEEEEEE), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Event,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(10.dp),
                                                    tint = Color.DarkGray
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = dayLabel,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.DarkGray
                                                )
                                            }
                                            
                                            // Draws for this day
                                            dayDraws.forEach { draw ->
                                                val cal = remember { java.util.Calendar.getInstance() }
                                                cal.timeInMillis = draw.timestamp
                                                val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
                                                
                                                val (shiftName, shiftIcon, shiftColor) = when (hour) {
                                                    9 -> Triple("Morning Shift", "🌅", Color(0xFF2E7D32))
                                                    15 -> Triple("Day Shift", "☀️", Color(0xFFFFA000))
                                                    18 -> Triple("Evening Shift", "🌆", Color(0xFF1976D2))
                                                    else -> Triple("Special Draw", "🎯", Color(0xFFC2185B))
                                                }
                                                
                                                val sdfTime = remember { java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()) }
                                                val timeStr = remember(draw.timestamp) { sdfTime.format(java.util.Date(draw.timestamp)) }
                                                
                                                val hasUserMatchingTicket = allTickets.any { ticket ->
                                                    ticket.number == draw.winningNumber && ticket.isDrawn
                                                }

                                                Card(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    colors = CardDefaults.cardColors(containerColor = if (hasUserMatchingTicket) Color(0xFFFFF8E1) else Color(0xFFFDFDFD)),
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(
                                                        if (hasUserMatchingTicket) 1.5.dp else 0.5.dp,
                                                        if (hasUserMatchingTicket) Color(0xFFFFD54F) else Color(0xFFE0E0E0)
                                                    )
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(10.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Text(shiftIcon, fontSize = 12.sp)
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text(
                                                                    text = shiftName,
                                                                    fontSize = 12.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = shiftColor
                                                                )
                                                                if (hasUserMatchingTicket) {
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                    Surface(
                                                                        color = Color(0xFF4CAF50),
                                                                        shape = RoundedCornerShape(4.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = "🎯 YOU WON",
                                                                            color = Color.White,
                                                                            fontSize = 8.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Text(
                                                                text = "Declared at $timeStr • 85x Multiplier",
                                                                fontSize = 10.sp,
                                                                color = Color.Gray
                                                            )
                                                        }
                                                        
                                                        Box(
                                                            modifier = Modifier
                                                                .size(38.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    Brush.radialGradient(
                                                                        colors = listOf(Color(0xFFFFD700), Color(0xFFFFA000))
                                                                    )
                                                                )
                                                                .border(1.dp, Color(0xFFD4AF37), CircleShape),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = String.format("%02d", draw.winningNumber),
                                                                color = Color.White,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 15.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            Text(
                text = "YOUR PURCHASED TICKETS",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF37474F),
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            if (allTickets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Star,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color.LightGray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No tickets purchased yet",
                            color = Color(0xFF00C853),
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(allTickets) { ticket ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val colorIndex = ticket.number % 10
                                    val colorPair = colorsList[colorIndex]
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(colorPair.first)
                                            .border(1.5.dp, colorPair.second.copy(alpha = 0.5f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = String.format("%02d", ticket.number),
                                            color = colorPair.second,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp
                                        )
                                    }
                                    
                                    Spacer(modifier = Modifier.width(16.dp))
                                    
                                    Column {
                                        Text(
                                            text = "Ticket ID: #${String.format("%04d", ticket.id)}",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Invested: ₹${ticket.amount}",
                                            color = Color(0xFF00C853),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                
                                Column(horizontalAlignment = Alignment.End) {
                                    if (!ticket.isDrawn) {
                                        Surface(
                                            color = Color(0xFFFFF3CD),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "PENDING DRAW",
                                                color = Color(0xFF856404),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    } else {
                                        if (ticket.won) {
                                            val wonAmount = ticket.amount * 85
                                            Surface(
                                                color = Color(0xFFD4EDDA),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "WON 🎉",
                                                    color = Color(0xFF155724),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "+₹$wonAmount (85X)",
                                                color = Color(0xFF2E7D32),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Credited",
                                                color = Color.Gray,
                                                fontSize = 10.sp
                                            )
                                        } else {
                                            Surface(
                                                color = Color(0xFFF8D7DA),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "MISSED",
                                                    color = Color(0xFF721C24),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "₹0",
                                                color = Color.Gray,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(viewModel: LotteryViewModel = viewModel(), onBack: () -> Unit) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    
    Scaffold(
        containerColor = Color(0xFFFAF9F6),
        topBar = {
            TopAppBar(
                title = { Text("Notifications", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFC2185B))
            )
        }
    ) { padding ->
        if (notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.NotificationsNone,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.LightGray
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No notifications yet", color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(notifications) { notification ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(2.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    notification.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color.Black
                                )
                                val sdf = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault())
                                Text(
                                    sdf.format(java.util.Date(notification.timestamp)),
                                    color = Color.Gray,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                notification.message,
                                fontSize = 14.sp,
                                color = Color.DarkGray
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(viewModel: LotteryViewModel = viewModel()) {
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val depositRequests by viewModel.depositRequests.collectAsStateWithLifecycle()
    val withdrawalRequests by viewModel.withdrawalRequests.collectAsStateWithLifecycle()
    
    var holderName by remember { mutableStateOf("") }
    var ifscCode by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    
    var withdrawAmount by remember { mutableStateOf("") }
    var depositAmount by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("GPay") }
    
    var isEditingBankDetails by remember { mutableStateOf(false) }
    
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(userAccount) {
        if (!isEditingBankDetails) {
            holderName = userAccount?.bankHolderName ?: ""
            ifscCode = userAccount?.bankIfscCode ?: ""
            accountNumber = userAccount?.bankAccountNumber ?: ""
        }
    }
    
    Scaffold(
        containerColor = Color(0xFFFAF9F6),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("My Wallet", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFC2185B),
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Balance Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Available Balance", fontSize = 14.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "₹ ${userAccount?.credits ?: 0}.00",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFC2185B)
                    )
                }
            }

            // DEPOSIT SECTION WITH DIRECT QR CODE
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AccountBalanceWallet, 
                                contentDescription = null, 
                                tint = Color(0xFF388E3C),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "QUICK DEPOSIT", 
                                color = Color(0xFF388E3C), 
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                        
                        Surface(
                            color = Color(0xFFE8F5E9),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                "INSTANT CREDITS",
                                color = Color(0xFF2E7D32),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val context = LocalContext.current
                    val upiId = "mansengs53@okhdfcbank"
                    val payeeName = "Manseng Sangma"
                    val currentAmountVal = depositAmount.toIntOrNull() ?: 0
                    
                    val upiUri = if (currentAmountVal > 0) {
                        "upi://pay?pa=$upiId&pn=${java.net.URLEncoder.encode(payeeName, "UTF-8")}&am=$currentAmountVal&cu=INR"
                    } else {
                        "upi://pay?pa=$upiId&pn=${java.net.URLEncoder.encode(payeeName, "UTF-8")}&cu=INR"
                    }
                    
                    val upiQrCodeUrl = try {
                        "https://api.qrserver.com/v1/create-qr-code/?size=350x350&data=" + java.net.URLEncoder.encode(upiUri, "UTF-8")
                    } catch (e: Exception) {
                        ""
                    }

                    // DIRECT QR CODE DISPLAY BOX (Matching Google Pay / UPI Style)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F5F9)),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color(0xFFE0E6ED))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Payee Name & Avatar
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    modifier = Modifier.size(36.dp),
                                    shape = CircleShape,
                                    color = Color(0xFF2E7D32)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "MS",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    payeeName,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1F2937)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // White QR Code Container
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(20.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth(0.85f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (upiQrCodeUrl.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier.size(210.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AsyncImage(
                                                model = upiQrCodeUrl,
                                                contentDescription = "UPI Deposit QR Code",
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Fit
                                            )
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(12.dp))
                                    
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = android.content.ClipData.newPlainText("UPI ID", upiId)
                                                clipboard.setPrimaryClip(clip)
                                                scope.launch { snackbarHostState.showSnackbar("UPI ID Copied: $upiId") }
                                            }
                                            .background(Color(0xFFF3F4F6), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            "UPI ID: $upiId",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF374151)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copy UPI ID",
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Text(
                                "Scan to pay with any UPI app",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF4B5563)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("DEPOSIT AMOUNT", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "Range: ₹100 - ₹50,000", 
                                color = Color(0xFF2E7D32), 
                                fontSize = 11.sp, 
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("100", "500", "1000", "5000", "10000").forEach { amountOption ->
                            Surface(
                                onClick = { depositAmount = amountOption },
                                shape = RoundedCornerShape(8.dp),
                                color = if (depositAmount == amountOption) Color(0xFFE8F5E9) else Color.White,
                                border = BorderStroke(1.dp, if (depositAmount == amountOption) Color(0xFF388E3C) else Color.LightGray.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    "₹$amountOption",
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (depositAmount == amountOption) Color(0xFF388E3C) else Color.Gray
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    OutlinedTextField(
                        value = depositAmount,
                        onValueChange = { if (it.all { char -> char.isDigit() }) depositAmount = it },
                        placeholder = { Text("Enter deposit amount (e.g. 500)", color = Color.LightGray) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = { Text("₹", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            focusedBorderColor = Color(0xFF388E3C),
                            unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Direct Pay via App button
                        Button(
                            onClick = {
                                val amount = depositAmount.toIntOrNull() ?: 0
                                val uri = if (amount > 0) {
                                    "upi://pay?pa=$upiId&pn=${java.net.URLEncoder.encode(payeeName, "UTF-8")}&am=$amount&cu=INR"
                                } else {
                                    "upi://pay?pa=$upiId&pn=${java.net.URLEncoder.encode(payeeName, "UTF-8")}&cu=INR"
                                }
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    scope.launch { snackbarHostState.showSnackbar("No UPI app (GPay/Paytm/PhonePe) found") }
                                }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2))
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pay via UPI App", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        
                        // Submit Deposit Request button
                        Button(
                            onClick = {
                                val amount = depositAmount.toIntOrNull() ?: 0
                                viewModel.deposit(amount) { success, message ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(message)
                                        if (success) depositAmount = ""
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            enabled = depositAmount.isNotBlank() && (depositAmount.toIntOrNull() ?: 0) >= 100,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
                        ) {
                            Text("Submit Deposit", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Main Container Card (White like the image)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.ArrowCircleUp, 
                                contentDescription = null, 
                                tint = Color(0xFFC2185B),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "SECURE WITHDRAWAL", 
                                color = Color(0xFFC2185B), 
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                        
                        IconButton(onClick = { isEditingBankDetails = !isEditingBankDetails }) {
                            Icon(
                                if (isEditingBankDetails) Icons.Default.Close else Icons.Default.Edit,
                                contentDescription = "Edit Bank Details",
                                tint = Color.Gray
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        "Transfer your winnings directly to your linked bank account.",
                        color = Color.Gray,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Linked Bank Destination Section (Light gray background)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "LINKED BANK DESTINATION", 
                                color = Color.Gray, 
                                fontSize = 12.sp, 
                                fontWeight = FontWeight.Bold
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            if (isEditingBankDetails) {
                                Text("1. Account Holder Name", color = Color.DarkGray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = holderName,
                                    onValueChange = { newName -> holderName = newName },
                                    placeholder = { Text("Full Name (as in bank passbook)", color = Color.LightGray) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color.Gray) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = Color.Black,
                                        focusedBorderColor = Color(0xFFC2185B),
                                        unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
                                    )
                                )
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("2. IFSC Code", color = Color.DarkGray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = ifscCode,
                                            onValueChange = { newIfsc -> ifscCode = newIfsc.uppercase() },
                                            placeholder = { Text("SBIN0001234", color = Color.LightGray) },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null, tint = Color.Gray) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.Black,
                                                unfocusedTextColor = Color.Black,
                                                focusedBorderColor = Color(0xFFC2185B),
                                                unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White
                                            )
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("3. Account Number", color = Color.DarkGray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = accountNumber,
                                            onValueChange = { newAcc -> accountNumber = newAcc },
                                            placeholder = { Text("987654321012", color = Color.LightGray) },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            leadingIcon = { Icon(Icons.Default.Numbers, contentDescription = null, tint = Color.Gray) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.Black,
                                                unfocusedTextColor = Color.Black,
                                                focusedBorderColor = Color(0xFFC2185B),
                                                unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White
                                            )
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(20.dp))
                                
                                Button(
                                    onClick = { 
                                        viewModel.updateBankDetails(holderName, ifscCode, accountNumber)
                                        isEditingBankDetails = false
                                        scope.launch { snackbarHostState.showSnackbar("Bank details updated successfully") }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A237E))
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("SAVE ACCOUNT DETAILS", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            } else {
                                // Display mode
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    BankDetailItem(label = "Holder Name", value = userAccount?.bankHolderName ?: "Not Set")
                                    BankDetailItem(label = "IFSC Code", value = userAccount?.bankIfscCode ?: "Not Set")
                                    BankDetailItem(label = "Account Number", value = userAccount?.bankAccountNumber ?: "Not Set")
                                    
                                    if ((userAccount?.bankHolderName ?: "").isBlank()) {
                                        Button(
                                            onClick = { isEditingBankDetails = true },
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A237E)),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("ADD BANK DETAILS", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    // Withdrawal Request Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "WITHDRAWAL REQUEST", 
                            color = Color.Gray, 
                            fontSize = 12.sp, 
                            fontWeight = FontWeight.Bold
                        )
                        
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "Limit: ₹100 - ₹50,000", 
                                color = Color(0xFFC62828), 
                                fontSize = 11.sp, 
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = withdrawAmount,
                            onValueChange = { if (it.all { char -> char.isDigit() }) withdrawAmount = it },
                            placeholder = { Text("Amount (₹100 - ₹50,000)", color = Color.LightGray) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            leadingIcon = { Text("₹", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black,
                                focusedBorderColor = Color(0xFFC2185B),
                                unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            )
                        )
                        
                        Button(
                            onClick = {
                                val amount = withdrawAmount.toIntOrNull() ?: 0
                                viewModel.withdraw(amount) { success, message ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(message)
                                        if (success) withdrawAmount = ""
                                    }
                                }
                            },
                            modifier = Modifier.height(56.dp),
                            shape = RoundedCornerShape(12.dp),
                            enabled = withdrawAmount.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2185B))
                        ) {
                            Text("WITHDRAW", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                "Recent Transactions",
                modifier = Modifier.fillMaxWidth(),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            val userDepositRequests = remember(depositRequests, userAccount) {
                depositRequests.filter { it.userId == userAccount?.id }
            }
            val userWithdrawalRequests = remember(withdrawalRequests, userAccount) {
                withdrawalRequests.filter { it.userId == userAccount?.id }
            }
            
            val allTransactions = remember(userDepositRequests, userWithdrawalRequests) {
                val list = mutableListOf<TransactionUIItem>()
                userDepositRequests.forEach { dep ->
                    list.add(TransactionUIItem(
                        id = dep.id,
                        type = "Deposit",
                        amount = dep.amount,
                        status = dep.status,
                        timestamp = "ID: #${String.format("%03d", dep.id)}"
                    ))
                }
                userWithdrawalRequests.forEach { wit ->
                    list.add(TransactionUIItem(
                        id = wit.id,
                        type = "Withdrawal",
                        amount = wit.amount,
                        status = wit.status,
                        timestamp = "ID: #${String.format("%03d", wit.id)}"
                    ))
                }
                list.sortedByDescending { it.id }
            }
            
            if (allTransactions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No recent transactions", color = Color.LightGray)
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    allTransactions.forEach { tx ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val icon = if (tx.type == "Deposit") Icons.Default.ArrowUpward else Icons.Default.ArrowDownward
                                    val iconTint = if (tx.type == "Deposit") Color(0xFF2E7D32) else Color(0xFFC2185B)
                                    val bgTint = if (tx.type == "Deposit") Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                                    
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(bgTint, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                                    }
                                    
                                    Spacer(modifier = Modifier.width(16.dp))
                                    
                                    Column {
                                        Text(
                                            text = tx.type,
                                            color = Color.Black,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = tx.timestamp,
                                            color = Color.Gray,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                
                                Column(horizontalAlignment = Alignment.End) {
                                    val prefix = if (tx.type == "Deposit") "+" else "-"
                                    val amountColor = if (tx.type == "Deposit") Color(0xFF2E7D32) else Color(0xFFC2185B)
                                    Text(
                                        text = "$prefix ₹${tx.amount}",
                                        color = amountColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    
                                    val badgeColor = when (tx.status) {
                                        "pending" -> Color(0xFF856404)
                                        "success" -> Color(0xFF155724)
                                        else -> Color(0xFF721C24)
                                    }
                                    val badgeBg = when (tx.status) {
                                        "pending" -> Color(0xFFFFF3CD)
                                        "success" -> Color(0xFFD4EDDA)
                                        else -> Color(0xFFF8D7DA)
                                    }
                                    
                                    Surface(
                                        color = badgeBg,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = tx.status.uppercase(),
                                            color = badgeColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BankDetailItem(label: String, value: String) {
    Column {
        Text(label, color = Color.Gray, fontSize = 12.sp)
        Text(value, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun InstallationStepItem(number: String, title: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(Color(0xFFC2185B).copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                color = Color(0xFFC2185B),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color(0xFF37474F),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = Color.DarkGray,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun MetadataCopyRow(
    label: String,
    value: String,
    context: Context
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = Color.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = value,
                color = Color(0xFF37474F),
                fontSize = 13.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            IconButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText(label, value)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "$label Copied!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = Color(0xFFC2185B),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun ReferralLinkItem(
    title: String,
    description: String,
    link: String,
    context: Context
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, Color.LightGray.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = title,
                color = Color(0xFFC2185B),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = Color.DarkGray,
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = link,
                    color = Color(0xFF37474F),
                    fontSize = 11.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText(title, link)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "$title Copied!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = "Copy link",
                        tint = Color(0xFFC2185B),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferralScreen(viewModel: LotteryViewModel = viewModel()) {
    val context = LocalContext.current
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val referralCode = userAccount?.phone ?: ""
    val isAdmin = userAccount?.phone == "8132036111"

    val prefs = remember { context.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE) }
    var savedApkUrl by remember { mutableStateOf(prefs.getString("custom_apk_url", "") ?: "") }
    var editingApkUrl by remember { mutableStateOf(false) }
    var apkUrlInput by remember { mutableStateOf("") }

    val refCode = if (referralCode.isNotBlank()) referralCode else "NE8132"
    val activeAppLink = savedApkUrl.ifBlank { "https://ne-lottery-draw.web.app" }

    val personalInviteLink = if (savedApkUrl.isNotBlank()) {
        val link = savedApkUrl.trim()
        if (link.contains("ref=")) {
            link.replace(Regex("ref=[^&]*"), "ref=$refCode")
        } else if (link.contains("?")) {
            "$link&ref=$refCode"
        } else if (link.endsWith("/")) {
            "${link}?ref=$refCode"
        } else {
            "$link/?ref=$refCode"
        }
    } else {
        "https://ne-lottery-draw.web.app/?ref=$refCode"
    }

    val qrCodeUrl = try {
        "https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=" + java.net.URLEncoder.encode(personalInviteLink, "UTF-8")
    } catch (e: Exception) {
        ""
    }



    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Invite Friends", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFC2185B),
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Filled.GroupAdd,
                contentDescription = "Invite Friends",
                tint = Color(0xFFFFD700),
                modifier = Modifier.size(100.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Invite Friends",
                color = Color(0xFFFFD700),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Invite your friends to join Northeastern Lottery! Share the app download link with them so they can install the app on their devices.",
                color = Color.LightGray,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {


                    // App Link Section
                    Text(
                        "YOUR PERSONAL INVITE LINK",
                        color = Color(0xFFC2185B),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = personalInviteLink,
                        color = Color.Black.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("App Link", personalInviteLink)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Invite Link Copied!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFC2185B))
                        ) {
                            Text("Copy Link", color = Color(0xFFC2185B), fontSize = 12.sp, maxLines = 1)
                        }
                        
                        Button(
                            onClick = { 
                                val shareMessage = "🎰 Join Northeastern Lottery and win big! Click my personal invite link to download the app:\n$personalInviteLink"
                                try {
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, shareMessage)
                                        type = "text/plain"
                                        setPackage("com.whatsapp")
                                    }
                                    context.startActivity(sendIntent)
                                } catch (e: Exception) {
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, shareMessage)
                                        type = "text/plain"
                                    }
                                    val shareIntent = Intent.createChooser(sendIntent, "Share with Friends")
                                    context.startActivity(shareIntent)
                                }
                            },
                            modifier = Modifier.weight(1.1f).height(40.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF25D366),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "WhatsApp", modifier = Modifier.size(14.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }

                        Button(
                            onClick = { 
                                val shareMessage = "🎰 Join Northeastern Lottery and win big! Click my personal invite link to download the app:\n$personalInviteLink"
                                val sendIntent: Intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, shareMessage)
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "Share Invite Link")
                                context.startActivity(shareIntent)
                            },
                            modifier = Modifier.weight(1.1f).height(40.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD700),
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share Link", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    }

                    if (qrCodeUrl.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Spacer(
                            modifier = Modifier
                                .height(1.dp)
                                .fillMaxWidth()
                                .background(Color.LightGray.copy(alpha = 0.5f))
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            "YOUR PERSONAL INVITE QR CODE",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            modifier = Modifier
                                .size(170.dp)
                                .border(1.dp, Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = qrCodeUrl,
                                    contentDescription = "Invite QR Code",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Your friend can scan this QR using their phone's camera to instantly download the app!",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
            



            if (isAdmin) {
                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Verified Icon",
                                tint = Color(0xFFC2185B),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "App Link Configuration",
                                color = Color(0xFFC2185B),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Configure your custom APK download link and referral links to invite friends.",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "CUSTOM APK / APP DOWNLOAD URL",
                            color = Color.Gray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = savedApkUrl.ifBlank { "https://ne-lottery-draw.web.app (Invite: https://ne-lottery-draw.web.app/?ref=NE8132)" },
                                color = if (savedApkUrl.isBlank()) Color.Gray else Color.Black.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { 
                                    apkUrlInput = savedApkUrl
                                    editingApkUrl = true 
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = "Edit APK download URL",
                                    tint = Color(0xFFC2185B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (editingApkUrl) {
                            AlertDialog(
                                onDismissRequest = { editingApkUrl = false },
                                title = { Text("Configure APK Download URL", fontWeight = FontWeight.Bold) },
                                text = {
                                    Column {
                                        Text(
                                            "If you have uploaded your APK file to Google Drive, MediaFire, Dropbox, or your own hosting, enter the direct download link here:",
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        OutlinedTextField(
                                            value = apkUrlInput,
                                            onValueChange = { apkUrlInput = it },
                                            label = { Text("Direct Download URL") },
                                            placeholder = { Text("https://drive.google.com/uc?export=download&id=...") },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            "Leave blank to restore the default link (https://ne-lottery-draw.web.app).",
                                            fontSize = 11.sp,
                                            color = Color(0xFFC2185B),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            prefs.edit().putString("custom_apk_url", apkUrlInput.trim()).apply()
                                            savedApkUrl = apkUrlInput.trim()
                                            editingApkUrl = false
                                            Toast.makeText(context, "APK Download URL saved!", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2185B))
                                    ) {
                                        Text("Save Link")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { editingApkUrl = false }) {
                                        Text("Cancel")
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        MetadataCopyRow(
                            label = "App Package Name (applicationId)",
                            value = context.packageName,
                            context = context
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.PhoneAndroid,
                            contentDescription = "Install Guide Icon",
                            tint = Color(0xFFC2185B),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Step-by-Step Installation Guide",
                            color = Color(0xFFC2185B),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    InstallationStepItem(
                        number = "1",
                        title = "Share Your Personal Invite Link",
                        description = "Click 'Copy Link' or share it via WhatsApp. The link ($personalInviteLink) can be clicked by your friends to download the app!"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    InstallationStepItem(
                        number = "2",
                        title = "Download the APK File",
                        description = "They can download and install the secure Northeastern Lottery app on their mobile device."
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    InstallationStepItem(
                        number = "3",
                        title = "Enable Browser Installation",
                        description = "When Android asks to allow installation from unknown sources, toggle 'Allowed' for Chrome or your web browser."
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    InstallationStepItem(
                        number = "4",
                        title = "Register & Enjoy Playing",
                        description = "Open the installed app, go to Sign Up, register your account, and instantly start playing Northeastern Lottery!"
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    var developerGuideExpanded by remember { mutableStateOf(false) }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { developerGuideExpanded = !developerGuideExpanded }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Developer Config Icon",
                                        tint = Color(0xFFC2185B),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "🛠️ Developer Integration Guide",
                                        color = Color(0xFFC2185B),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Icon(
                                    imageVector = if (developerGuideExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                    contentDescription = "Toggle Expand",
                                    tint = Color.Gray
                                )
                            }

                            if (developerGuideExpanded) {
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                Text(
                                    "This section provides configuration files required to set up Domain-level App Links.",
                                    fontSize = 12.sp,
                                    color = Color.DarkGray,
                                    lineHeight = 16.sp
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                // Digital Asset Links
                                val parsedDomain = try {
                                    android.net.Uri.parse(activeAppLink).host ?: "your-domain.com"
                                } catch (e: Exception) {
                                    "your-domain.com"
                                }
                                Text(
                                    "DIGITAL ASSET LINKS (APP LINK SETUP)",
                                    color = Color(0xFFC2185B),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "To make invite links open the app directly after installation, host the following JSON file on your domain at: https://$parsedDomain/.well-known/assetlinks.json",
                                    fontSize = 11.sp,
                                    color = Color.Gray,
                                    lineHeight = 15.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                val assetLinksJson = "[\n  {\n    \"relation\": [\"delegate_permission/common.handle_all_urls\"],\n    \"target\": {\n      \"namespace\": \"android_app\",\n      \"package_name\": \"${context.packageName}\",\n      \"sha256_cert_fingerprints\": [\n        \"8D:5A:4E:F8:75:35:C4:71:65:C0:8E:CF:35:9B:ED:05:94:0F:3F:C8:8E:10:8C:08:1D:E7:54:82:E2:60:BE:BB\"\n      ]\n    }\n  }\n]"
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFECEFF1),
                                    border = BorderStroke(1.dp, Color(0xFFCFD8DC))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = assetLinksJson,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = Color(0xFF37474F)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = ClipData.newPlainText("AssetLinks JSON", assetLinksJson)
                                                clipboard.setPrimaryClip(clip)
                                                Toast.makeText(context, "AssetLinks JSON Copied!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.align(Alignment.End).height(32.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, Color(0xFFC2185B))
                                        ) {
                                            Text("Copy AssetLinks JSON", color = Color(0xFFC2185B), fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: LotteryViewModel,
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    onForgotPasswordClick: () -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Scaffold(containerColor = Color.Transparent) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 20.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_logo_northeastern_1784464795906),
                    contentDescription = "Logo",
                    modifier = Modifier.size(90.dp).clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "NORTHEASTERN LOTTERY",
                    color = Color(0xFFFFD700),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            
            // Elegant Login Box with thick blue border line ("big size blue line")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.75f),
                border = BorderStroke(4.dp, Color(0xFF2979FF)), // 4dp thick vibrant blue border line
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ACCOUNT LOGIN",
                        color = Color(0xFF2979FF),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number", color = Color.Gray) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF2979FF),
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFF2979FF),
                            focusedLabelColor = Color(0xFF2979FF)
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password", color = Color.Gray) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF2979FF),
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFF2979FF),
                            focusedLabelColor = Color(0xFF2979FF)
                        )
                    )
                    
                    if (error != null) {
                        Text(error!!, color = Color.Red, modifier = Modifier.padding(top = 8.dp))
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            viewModel.login(phone, password) { success ->
                                if (success) {
                                    onLoginSuccess()
                                } else {
                                    error = "Invalid phone or password"
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2979FF), contentColor = Color.White)
                    ) {
                        Text("Login", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            TextButton(onClick = onForgotPasswordClick) {
                Text("Forgot Password?", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onRegisterClick) {
                Text("Don't have an account? Register", color = Color.White)
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    viewModel: LotteryViewModel,
    onRegisterSuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE) }
    val initialReferralCode = remember { prefs.getString("pending_referral_code", "") ?: "" }
    var referralCode by remember { mutableStateOf(initialReferralCode) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Scaffold(containerColor = Color.Transparent) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 20.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_logo_northeastern_1784464795906),
                    contentDescription = "Logo",
                    modifier = Modifier.size(90.dp).clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "NORTHEASTERN LOTTERY",
                    color = Color(0xFFFFD700),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            
            // Elegant Register Box with thick red border line ("big size red line")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.75f),
                border = BorderStroke(4.dp, Color(0xFFFF1744)), // 4dp thick vibrant red border line
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CREATE ACCOUNT",
                        color = Color(0xFFFF1744),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name", color = Color.Gray) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF1744),
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFFFF1744),
                            focusedLabelColor = Color(0xFFFF1744)
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number", color = Color.Gray) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF1744),
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFFFF1744),
                            focusedLabelColor = Color(0xFFFF1744)
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password", color = Color.Gray) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF1744),
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFFFF1744),
                            focusedLabelColor = Color(0xFFFF1744)
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = referralCode,
                        onValueChange = { referralCode = it },
                        label = { Text("Referral Code / Invited By (Optional)", color = Color.Gray) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF1744),
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFFFF1744),
                            focusedLabelColor = Color(0xFFFF1744)
                        )
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank() && phone.isNotBlank() && password.isNotBlank()) {
                                viewModel.register(name, phone, password, referralCode.ifBlank { null }) {
                                    prefs.edit().remove("pending_referral_code").apply()
                                    onRegisterSuccess()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744), contentColor = Color.White)
                    ) {
                        Text("Register", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onBackClick) {
                Text("Back to Login", color = Color.LightGray)
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    viewModel: LotteryViewModel,
    onResetSuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(1) }
    var error by remember { mutableStateOf<String?>(null) }
    Scaffold(containerColor = Color.Transparent) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Reset Password", color = Color(0xFFFFD700), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(32.dp))
            
            if (step == 1) {
                Text(
                    "Enter your phone number to receive a reset code.",
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number", color = Color.Gray) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFFD700),
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = {
                        if (phone.isNotBlank()) {
                            // Simulate sending OTP
                            step = 2
                        } else {
                            error = "Please enter your phone number"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color.Black)
                ) {
                    Text("Send OTP", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            } else {
                Text("An OTP has been sent to $phone. (Any 4-digit code works for prototype)", color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedTextField(
                    value = otp,
                    onValueChange = { otp = it },
                    label = { Text("Enter OTP", color = Color.Gray) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFFD700),
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New Password", color = Color.Gray) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFFD700),
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        if (otp.isNotBlank() && newPassword.isNotBlank()) {
                            viewModel.resetPassword(phone, newPassword) { success ->
                                if (success) {
                                    onResetSuccess()
                                } else {
                                    error = "Phone number not found."
                                }
                            }
                        } else {
                            error = "Please fill all fields"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color.Black)
                ) {
                    Text("Reset Password", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            
            if (error != null) {
                Text(error!!, color = Color.Red, modifier = Modifier.padding(top = 16.dp))
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onBackClick) {
                Text("Back to Login", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AdminDrawSettingsUI(viewModel: LotteryViewModel) {
    val settings by viewModel.adminDrawSettings.collectAsStateWithLifecycle()
    var selectedTimeOption by remember { mutableStateOf(if (settings?.targetTimeHH == 6) "06:00:00" else if (settings?.targetTimeHH == 4) "04:00:00" else "") }
    var hh by remember { mutableStateOf(settings?.targetTimeHH?.toString() ?: "04") }
    var mm by remember { mutableStateOf(settings?.targetTimeMM?.toString() ?: "00") }
    var ss by remember { mutableStateOf(settings?.targetTimeSS?.toString() ?: "00") }
    var winningNumber by remember { mutableStateOf(settings?.declaredWinningNumber?.toString() ?: "") }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Auto Draw Settings", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            
            // Preset Options
            Text("Select Target Time Preset:", color = Color.LightGray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf("04:00:00", "06:00:00").forEach { option ->
                    val isSelected = selectedTimeOption == option
                    OutlinedButton(
                        onClick = { 
                            selectedTimeOption = option
                            if (option == "04:00:00") {
                                hh = "04"
                                mm = "00"
                                ss = "00"
                            } else {
                                hh = "06"
                                mm = "00"
                                ss = "00"
                            }
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (isSelected) Color(0xFFFFD700) else Color.Gray.copy(alpha = 0.5f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSelected) Color(0xFFFFD700).copy(alpha = 0.15f) else Color.Transparent,
                            contentColor = if (isSelected) Color(0xFFFFD700) else Color.White
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (option == "04:00:00") "04:00:00 (4 Hours)" else "06:00:00 (6 Hours)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Manual Inputs
            Text("Or Set Custom Time Manually:", color = Color.LightGray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hh, 
                    onValueChange = { 
                        hh = it
                        selectedTimeOption = "" 
                    }, 
                    label = { Text("HH", color = Color.Gray, fontSize = 11.sp) }, 
                    modifier = Modifier.weight(1f), 
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFFD700), unfocusedBorderColor = Color.Gray
                    )
                )
                OutlinedTextField(
                    value = mm, 
                    onValueChange = { 
                        mm = it
                        selectedTimeOption = "" 
                    }, 
                    label = { Text("MM", color = Color.Gray, fontSize = 11.sp) }, 
                    modifier = Modifier.weight(1f), 
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFFD700), unfocusedBorderColor = Color.Gray
                    )
                )
                OutlinedTextField(
                    value = ss, 
                    onValueChange = { 
                        ss = it
                        selectedTimeOption = "" 
                    }, 
                    label = { Text("SS", color = Color.Gray, fontSize = 11.sp) }, 
                    modifier = Modifier.weight(1f), 
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFFD700), unfocusedBorderColor = Color.Gray
                    )
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = winningNumber,
                onValueChange = { input ->
                    if (input.isEmpty() || (input.length <= 2 && input.all { it.isDigit() })) {
                        winningNumber = input
                    }
                },
                label = { Text("Pre-declared Winning Number (00-99, Optional)", color = Color.Gray, fontSize = 11.sp) },
                placeholder = { Text("Leave empty for auto profit-calculation", color = Color.DarkGray, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFFFFD700), unfocusedBorderColor = Color.Gray
                )
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { 
                    val targetHH = hh.toIntOrNull() ?: 0
                    val targetMM = mm.toIntOrNull() ?: 0
                    val targetSS = ss.toIntOrNull() ?: 0
                    val declaredNum = winningNumber.toIntOrNull()
                    viewModel.updateAdminDrawSettings(targetHH, targetMM, targetSS, true, declaredNum) 
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color.Black)
            ) {
                Text("Schedule Auto Draw", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(viewModel: LotteryViewModel = viewModel(), onMenuClick: () -> Unit) {
    val drawTimeTable by viewModel.drawTimeTable.collectAsStateWithLifecycle()
    val isRaffleAutoDeclared by viewModel.isRaffleAutoDeclared.collectAsStateWithLifecycle()
    val totalMembers by viewModel.totalMembersCount.collectAsStateWithLifecycle()
    val activeUsers by viewModel.activeUsersCount.collectAsStateWithLifecycle()
    val withdrawalRequests by viewModel.withdrawalRequests.collectAsStateWithLifecycle()
    val depositRequests by viewModel.depositRequests.collectAsStateWithLifecycle()
    var newTime by remember { mutableStateOf("") }
    var noticeText by remember { mutableStateOf("") }
    var activeRequestsTab by remember { mutableStateOf("withdrawals") } // "withdrawals" or "deposits"
    var showMenu by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val allSupportMessages by viewModel.allSupportMessages.collectAsStateWithLifecycle(emptyList())
    
    if (showNotificationDialog) {
        var notifTitle by remember { mutableStateOf("") }
        var notifMessage by remember { mutableStateOf("") }
        
        AlertDialog(
            onDismissRequest = { showNotificationDialog = false },
            title = { Text("Send Notification to All Users") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = notifTitle,
                        onValueChange = { notifTitle = it },
                        label = { Text("Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notifMessage,
                        onValueChange = { notifMessage = it },
                        label = { Text("Message") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (notifTitle.isNotBlank() && notifMessage.isNotBlank()) {
                            viewModel.sendNotification(notifTitle, notifMessage)
                            showNotificationDialog = false
                        }
                    }
                ) {
                    Text("Send Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        containerColor = Color(0xFF0F141E),
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onMenuClick) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            offset = DpOffset(0.dp, 0.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add Notification") },
                                onClick = {
                                    showMenu = false
                                    showNotificationDialog = true
                                },
                                leadingIcon = { Icon(Icons.Default.Notifications, contentDescription = null) }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF131A26))
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Live Notice Broadcast", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = noticeText,
                            onValueChange = { noticeText = it },
                            label = { Text("Enter notice text", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFFFD700),
                                unfocusedBorderColor = Color.Gray
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.setLiveNotice(noticeText) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                        ) {
                            Text("Broadcast Notice")
                        }
                    }
                }
            }

            item {
                Text("System Statistics", color = Color(0xFFFFD700), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AdminStatCard("Registered Members", "$totalMembers", Icons.Default.Person, Color(0xFF1976D2), Modifier.weight(1f))
                    AdminStatCard("Active Users", "$activeUsers", Icons.Default.CheckCircle, Color(0xFF2E7D32), Modifier.weight(1f))
                }
            }
            
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val totalDeposits = depositRequests.filter { it.status == "success" }.sumOf { it.amount }
                    val totalWithdrawals = withdrawalRequests.filter { it.status == "success" }.sumOf { it.amount }
                    AdminStatCard("Total Deposits", "₹$totalDeposits", Icons.Default.TrendingUp, Color(0xFF4CAF50), Modifier.weight(1f))
                    AdminStatCard("Total Withdrawals", "₹$totalWithdrawals", Icons.Default.TrendingDown, Color(0xFFF44336), Modifier.weight(1f))
                }
            }
            
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val pendingDeposits = depositRequests.count { it.status == "pending" }
                    val pendingWithdrawals = withdrawalRequests.count { it.status == "pending" }
                    AdminStatCard("Pending Deposits", "$pendingDeposits", Icons.Default.AddCircle, Color(0xFFFFD700), Modifier.weight(1f))
                    AdminStatCard("Pending Withdrawals", "$pendingWithdrawals", Icons.Default.AccountBalanceWallet, Color(0xFFE91E63), Modifier.weight(1f))
                }
            }
            
            item {
                Text("Lottery Controls", color = Color(0xFFFFD700), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            
            item {
                AdminDrawSettingsUI(viewModel)
            }
            
            item {
                var manualLotteryNumber by remember { mutableStateOf("") }
                val context = androidx.compose.ui.platform.LocalContext.current

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Lottery Draw Management", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Declare or replace the lottery winning number manually, or leave empty to auto-select based on pool profit guidelines.",
                            color = Color.LightGray.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = manualLotteryNumber,
                            onValueChange = { input ->
                                if (input.isEmpty() || (input.length <= 2 && input.all { it.isDigit() })) {
                                    manualLotteryNumber = input
                                }
                            },
                            label = { Text("Winning Number (00-99)", color = Color.Gray, fontSize = 12.sp) },
                            placeholder = { Text("Leave empty for auto-select", color = Color.DarkGray, fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFFFD700),
                                unfocusedBorderColor = Color.Gray
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                val forcedNum = manualLotteryNumber.toIntOrNull()
                                if (manualLotteryNumber.isNotEmpty() && (forcedNum == null || forcedNum !in 0..99)) {
                                    android.widget.Toast.makeText(context, "Please enter a valid number between 00 and 99", android.widget.Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.triggerManualDraw(forcedNum) { declaredNumber ->
                                        val paddedNum = declaredNumber.toString().padStart(2, '0')
                                        android.widget.Toast.makeText(context, "Lottery Draw Result Declared: $paddedNum!", android.widget.Toast.LENGTH_LONG).show()
                                        manualLotteryNumber = ""
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Declare / Replace Lottery Result Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text("Raffle Controls", color = Color(0xFFFFD700), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            item {
                var manualRaffleNumber by remember { mutableStateOf("") }
                val context = androidx.compose.ui.platform.LocalContext.current
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Raffle Draw Management", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Declare the raffle winning number manually, or leave it empty to auto-select based on pool profit guidelines.",
                            color = Color.LightGray.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Switch for Auto-Declare Setting
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Declare Raffle Results", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    if (isRaffleAutoDeclared) "Automatic draw is ACTIVE (runs every 3 mins)" else "Automatic draw is DISABLED (manual trigger required)",
                                    color = if (isRaffleAutoDeclared) Color(0xFFFFD700) else Color.LightGray,
                                    fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = isRaffleAutoDeclared,
                                onCheckedChange = { viewModel.setRaffleAutoDeclared(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFFFFD700),
                                    checkedTrackColor = Color(0xFFFFD700).copy(alpha = 0.4f),
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color.DarkGray
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = manualRaffleNumber,
                            onValueChange = { input ->
                                if (input.isEmpty() || (input.length <= 2 && input.all { it.isDigit() })) {
                                    manualRaffleNumber = input
                                }
                            },
                            label = { Text("Winning Number (00-99)", color = Color.Gray, fontSize = 12.sp) },
                            placeholder = { Text("Leave empty for auto-select", color = Color.DarkGray, fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFFFD700),
                                unfocusedBorderColor = Color.Gray
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                val forcedNum = manualRaffleNumber.toIntOrNull()
                                if (manualRaffleNumber.isNotEmpty() && (forcedNum == null || forcedNum !in 0..99)) {
                                    android.widget.Toast.makeText(context, "Please enter a valid number between 00 and 99", android.widget.Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.triggerManualRaffleDraw(forcedNum) { declaredNumber ->
                                        val paddedNum = declaredNumber.toString().padStart(2, '0')
                                        android.widget.Toast.makeText(context, "Raffle Draw Result Declared: $paddedNum!", android.widget.Toast.LENGTH_LONG).show()
                                        manualRaffleNumber = ""
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Declare Raffle Result Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text("Manual Draw Time Table", color = Color(0xFFFFD700), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Configure Active Draw Times", color = Color.White, fontWeight = FontWeight.Bold)
                            TextButton(
                                onClick = { viewModel.resetDrawTimeTableToShifts() },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFFD700))
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset Shifts", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Configure active draw times manually, or click 'Reset Shifts' to apply standard shift times.",
                            color = Color.LightGray.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("💡 Shift Schedule Rules:", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("• Morning Draw: 05:00 AM - 08:59 AM (Active 🌅)", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                                Text("• Day Draw: 09:00 AM - 02:59 PM (Active ☀️)", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                                Text("• Evening Draw: 03:00 PM - 05:59 PM (Active 🌆)", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                                Text("• Night Pause: 06:00 PM - 04:59 AM (Stopped 🌙)", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf("05:00:00", "12:00:00", "16:00:00").forEach { time ->
                                val isCurrentlyActive = drawTimeTable.contains(time)
                                OutlinedButton(
                                    onClick = {
                                        if (isCurrentlyActive) {
                                            viewModel.removeDrawTime(time)
                                        } else {
                                            viewModel.addDrawTime(time)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = if (isCurrentlyActive) Color(0xFF2E7D32) else Color.Gray.copy(alpha = 0.5f)
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isCurrentlyActive) Color(0xFF2E7D32).copy(alpha = 0.15f) else Color.Transparent,
                                        contentColor = if (isCurrentlyActive) Color(0xFF2E7D32) else Color.White
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentlyActive) Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (time == "05:00:00") "05:00 (🌅)" else if (time == "12:00:00") "12:00 (☀️)" else "16:00 (🌆)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text("Or Set Custom Time Manually:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newTime,
                                onValueChange = { newTime = it },
                                placeholder = { Text("e.g., 05:30:00, 10:00, or just 08", color = Color.Gray, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFFFFD700),
                                    unfocusedBorderColor = Color.Gray
                                )
                            )
                            Button(
                                onClick = {
                                    if (newTime.isNotBlank()) {
                                        viewModel.addDrawTime(newTime)
                                        newTime = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color.Black)
                            ) {
                                Text("Add", fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text("Active Scheduled Draws:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        if (drawTimeTable.isEmpty()) {
                            Text("No draws scheduled", color = Color.Gray, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontSize = 12.sp)
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                drawTimeTable.forEach { time ->
                                    SuggestionChip(
                                        onClick = { viewModel.removeDrawTime(time) },
                                        label = { Text(time) },
                                        icon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp)) },
                                        colors = SuggestionChipDefaults.suggestionChipColors(
                                            containerColor = Color(0xFF2E7D32).copy(alpha = 0.2f),
                                            labelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when(activeRequestsTab) {
                            "withdrawals" -> "Withdrawal Requests"
                            "deposits" -> "Deposit Requests"
                            else -> "Broadcast History"
                        },
                        color = Color(0xFFFFD700),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    
                    // Styled toggle tabs
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF131A26), RoundedCornerShape(8.dp))
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    if (activeRequestsTab == "withdrawals") Color(0xFFFFD700) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { activeRequestsTab = "withdrawals" }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            val count = withdrawalRequests.count { it.status == "pending" }
                            Text(
                                if (count > 0) "Withdrawals ($count)" else "Withdrawals",
                                color = if (activeRequestsTab == "withdrawals") Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    if (activeRequestsTab == "deposits") Color(0xFFFFD700) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { activeRequestsTab = "deposits" }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            val count = depositRequests.count { it.status == "pending" }
                            Text(
                                if (count > 0) "Deposits ($count)" else "Deposits",
                                color = if (activeRequestsTab == "deposits") Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    if (activeRequestsTab == "notifications") Color(0xFFFFD700) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { activeRequestsTab = "notifications" }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "Notifications",
                                color = if (activeRequestsTab == "notifications") Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    if (activeRequestsTab == "support") Color(0xFFFFD700) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { activeRequestsTab = "support" }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "Support",
                                color = if (activeRequestsTab == "support") Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            
            when (activeRequestsTab) {
                "withdrawals" -> {
                    if (withdrawalRequests.isEmpty()) {
                        item {
                            Text(
                                "No withdrawal requests found", 
                                color = Color.Gray, 
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(withdrawalRequests) { request ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Request #${String.format("%03d", request.id)}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "User ID: #${String.format("%03d", request.userId)}",
                                                color = Color.Red,
                                                fontSize = 12.sp
                                            )
                                        }
                                        
                                        val badgeColor = when (request.status) {
                                            "pending" -> Color(0xFFFFD700) // Gold
                                            "success" -> Color(0xFF2E7D32) // Green
                                            else -> Color(0xFFC62828) // Red
                                        }
                                        Surface(
                                            color = badgeColor.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, badgeColor)
                                        ) {
                                            Text(
                                                text = request.status.uppercase(),
                                                color = badgeColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("Requester", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                                            Text(request.userName.takeIf { it.isNotBlank() } ?: "Player #${String.format("%03d", request.userId)}", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                            Text(request.userPhone.takeIf { it.isNotBlank() } ?: "N/A", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Amount", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                                            Text("₹${request.amount}", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        }
                                    }
                                    
                                    if (request.status == "pending") {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { viewModel.updateWithdrawalRequestStatus(request.id, "success") },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Approve", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.updateWithdrawalRequestStatus(request.id, "failed") },
                                                border = BorderStroke(1.dp, Color(0xFFC62828)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Reject", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "deposits" -> {
                    if (depositRequests.isEmpty()) {
                        item {
                            Text(
                                "No deposit requests found", 
                                color = Color.Gray, 
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(depositRequests) { request ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Deposit #${String.format("%03d", request.id)}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "User ID: #${String.format("%03d", request.userId)}",
                                                color = Color.Red,
                                                fontSize = 12.sp
                                            )
                                        }
                                        
                                        val badgeColor = when (request.status) {
                                            "pending" -> Color(0xFFFFD700) // Gold
                                            "success" -> Color(0xFF2E7D32) // Green
                                            else -> Color(0xFFC62828) // Red
                                        }
                                        Surface(
                                            color = badgeColor.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, badgeColor)
                                        ) {
                                            Text(
                                                text = request.status.uppercase(),
                                                color = badgeColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("Depositor", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                                            Text(request.userName.takeIf { it.isNotBlank() } ?: "Player #${String.format("%03d", request.userId)}", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                            Text(request.userPhone.takeIf { it.isNotBlank() } ?: "N/A", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Rupees Added", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                                            Text("₹${request.amount} = ₹${request.amount}", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        }
                                    }
                                    
                                    if (request.status == "pending") {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        val context = LocalContext.current
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { 
                                                    viewModel.updateDepositRequestStatus(request.id, "success") 
                                                    Toast.makeText(context, "Deposit approved! ₹${request.amount} coins credited to User #${request.userId} 🎉", Toast.LENGTH_SHORT).show()
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Approve & Add", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = { 
                                                    viewModel.updateDepositRequestStatus(request.id, "failed") 
                                                    Toast.makeText(context, "Deposit rejected", Toast.LENGTH_SHORT).show()
                                                },
                                                border = BorderStroke(1.dp, Color(0xFFC62828)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Reject", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "notifications" -> {
                    if (notifications.isEmpty()) {
                        item {
                            Text(
                                "No broadcast notifications found", 
                                color = Color.Gray, 
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(notifications) { notification ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            notification.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                        IconButton(onClick = { viewModel.deleteNotification(notification.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        notification.message,
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val sdf = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault())
                                    Text(
                                        sdf.format(java.util.Date(notification.timestamp)),
                                        color = Color.White.copy(alpha = 0.4f),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
                "support" -> {
                    val groupedMessages = allSupportMessages.groupBy { it.userId }
                    
                    if (groupedMessages.isEmpty()) {
                        item {
                            Text(
                                "No support messages found", 
                                color = Color.Gray, 
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(groupedMessages.keys.toList()) { userId ->
                            val userMessages = groupedMessages[userId] ?: emptyList()
                            val latestMessage = userMessages.maxByOrNull { it.timestamp }
                            
                            var replyText by remember { mutableStateOf("") }
                            var isReplying by remember { mutableStateOf(false) }
                            
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "User: ${latestMessage?.userName} (ID: $userId)",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                        TextButton(onClick = { isReplying = !isReplying }) {
                                            Text(if (isReplying) "Cancel" else "Reply")
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Last Msg: ${latestMessage?.message ?: ""}",
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "Total Messages: ${userMessages.size}",
                                        color = Color.White.copy(alpha = 0.4f),
                                        fontSize = 12.sp
                                    )
                                    
                                    if (isReplying) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = replyText,
                                            onValueChange = { replyText = it },
                                            placeholder = { Text("Write a reply...") },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedTextColor = Color.White,
                                                focusedTextColor = Color.White
                                            )
                                        )
                                        Button(
                                            onClick = {
                                                if (replyText.isNotBlank()) {
                                                    viewModel.sendSupportMessage(
                                                        message = replyText,
                                                        isFromAdmin = true,
                                                        targetUserId = userId,
                                                        targetUserName = latestMessage?.userName ?: "Unknown"
                                                    )
                                                    replyText = ""
                                                    isReplying = false
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF03A9F4))
                                        ) {
                                            Text("Send Reply")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Text("Select a tab", color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminStatCard(title: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

data class TransactionUIItem(
    val id: Int,
    val type: String,
    val amount: Int,
    val status: String,
    val timestamp: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RaffleDrawScreen(viewModel: LotteryViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val raffleTimeRemaining by viewModel.raffleTimeRemaining.collectAsStateWithLifecycle()
    val lastRaffleResult by viewModel.lastRaffleResult.collectAsStateWithLifecycle()
    val raffleHistory by viewModel.raffleHistory.collectAsStateWithLifecycle()
    val selectedTicket by viewModel.selectedRaffleTicket.collectAsStateWithLifecycle()
    val purchasedTickets by viewModel.selectedRaffleTickets.collectAsStateWithLifecycle()
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val showRaffleResultDialog by viewModel.showRaffleResultDialog.collectAsStateWithLifecycle()
    
    val lastRaffleTicket by viewModel.lastRaffleTicket.collectAsStateWithLifecycle()
    val lastRaffleAmount by viewModel.lastRaffleAmount.collectAsStateWithLifecycle()
    val lastRaffleWon by viewModel.lastRaffleWon.collectAsStateWithLifecycle()
    val lastRafflePrize by viewModel.lastRafflePrize.collectAsStateWithLifecycle()
    val lastRaffleTickets by viewModel.lastRaffleTickets.collectAsStateWithLifecycle()
    
    var selectedAmount by remember { mutableIntStateOf(50) }
    val amounts = listOf(50, 100, 200, 500, 1000, 2000)
    
    val totalCost = selectedAmount
    
    var searchNumber by remember { mutableStateOf("") }
    var localSelectedNumber by remember { mutableStateOf<String?>(null) }
    
    val minutes = raffleTimeRemaining / 60
    val seconds = raffleTimeRemaining % 60
    val timerString = String.format("%02d:%02d", minutes, seconds)
    

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Raffle Draw", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack, 
                                contentDescription = "Back",
                                tint = Color(0xFF2E7D32)
                            )
                        }
                    },
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF2E7D32).copy(alpha = 0.1f))
                                .clickable { /* Navigate to wallet or add balance */ }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${userAccount?.credits ?: 0}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF2E7D32)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.AddCircle,
                                contentDescription = "Add Balance",
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = { /* Handle notifications */ }) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF2E7D32)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White,
                        titleContentColor = Color(0xFF2E7D32)
                    )
                )
                HorizontalDivider(thickness = 1.dp, color = Color.LightGray.copy(alpha = 0.5f))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF5F5F5))
                .verticalScroll(rememberScrollState())
        ) {
            // New Full-Width Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_raffle_banner_new_1784379830957),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent, Color.Black.copy(alpha = 0.6f))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    // Logo in top right
                    Image(
                        painter = painterResource(id = R.drawable.img_raffle_logo_1784373950399),
                        contentDescription = "Raffle Logo",
                        modifier = Modifier
                            .size(70.dp)
                            .align(Alignment.TopEnd)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, Color(0xFF00E676), RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )

                    // Timer and Balance in bottom left
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart)
                    ) {
                        Text(
                            text = "Next Draw Starts In",
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = timerString,
                            color = Color(0xFF00E676),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = Color.Black.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color(0xFF00E676),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Balance: ${userAccount?.credits ?: 0}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Ticket Amount Selection
                Text(
                    text = "Choose Buy Amount",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start),
                    color = Color.Gray
                )
                
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(amounts) { amount ->
                        FilterChip(
                            selected = selectedAmount == amount,
                            onClick = { selectedAmount = amount },
                            label = { Text("$amount", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF2E7D32),
                                selectedLabelColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.2f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (localSelectedNumber != null) {
                                "Selected: #$localSelectedNumber"
                            } else if (purchasedTickets.isNotEmpty()) {
                                "Purchased: " + purchasedTickets.groupBy { it.first }
                                    .map { (num, list) ->
                                        val totalAmt = list.sumOf { it.second }
                                        if (list.size > 1) "#$num (x${list.size}, $totalAmt cr)" else "#$num ($totalAmt cr)"
                                    }.joinToString(", ")
                            } else {
                                "No Ticket Selected"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (purchasedTickets.isNotEmpty() || localSelectedNumber != null) Color(0xFF2E7D32) else Color.Gray,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Cost: $totalCost Credits",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                    Button(
                        onClick = { 
                            if (localSelectedNumber != null) {
                                if ((userAccount?.credits ?: 0) >= totalCost) {
                                    viewModel.selectRaffleTicket(localSelectedNumber!!, totalCost)
                                    Toast.makeText(context, "Ticket #$localSelectedNumber confirmed! Cost: $totalCost credits 🎉", Toast.LENGTH_SHORT).show()
                                    // Reset local selection for next ticket
                                    localSelectedNumber = null
                                    searchNumber = ""
                                } else {
                                    Toast.makeText(context, "Insufficient credits!", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "Please select a number first!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("BUY TICKET", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Choose Number Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_lucky_tickets_1784379220673),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp).clip(CircleShape)
                )
                Text(
                    text = "Choose Your Number (00-99)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )
            }

            OutlinedTextField(
                value = searchNumber,
                onValueChange = { 
                    if (it.length <= 2 && it.all { char -> char.isDigit() }) {
                        searchNumber = it
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Enter number (e.g. 05)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF2E7D32)) },
                trailingIcon = {
                    if (searchNumber.isNotEmpty()) {
                        IconButton(onClick = { 
                            if (searchNumber.length == 1) searchNumber = "0$searchNumber"
                            if (searchNumber.length == 2) {
                                    localSelectedNumber = searchNumber
                                    Toast.makeText(context, "Number $searchNumber selected! Click BUY TICKET to purchase. 🎟️", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Select", tint = Color(0xFF2E7D32))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF2E7D32),
                    unfocusedBorderColor = Color.LightGray
                )
            )

            Box(modifier = Modifier.height(300.dp)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(100) { index ->
                        val numberStr = String.format("%02d", index)
                        val count = purchasedTickets.count { it.first == numberStr }
                        val sumAmt = purchasedTickets.filter { it.first == numberStr }.sumOf { it.second }
                        val isPurchased = count > 0
                        val isSelected = localSelectedNumber == numberStr
                        
                        val gridColors = listOf(
                            Color(0xFF2196F3), // Blue
                            Color(0xFFF44336), // Red
                            Color(0xFFE91E63), // Pink
                            Color(0xFF4CAF50)  // Green
                        )
                        val itemColor = gridColors[index % gridColors.size]
                        
                        Surface(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clickable { 
                                    localSelectedNumber = numberStr
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) {
                                itemColor
                            } else if (isPurchased) {
                                Color(0xFFE8F5E9)
                            } else {
                                Color.White
                            },
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else if (isPurchased) 1.5.dp else 1.dp,
                                color = if (isSelected) itemColor else if (isPurchased) Color(0xFF2E7D32) else itemColor.copy(alpha = 0.5f)
                            ),
                            shadowElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = numberStr,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = if (isSelected) Color.White else if (isPurchased) Color(0xFF1B5E20) else itemColor
                                    )
                                    if (count > 0) {
                                        Text(
                                            text = "x$count (${sumAmt}cr)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 8.sp,
                                            color = if (isSelected) Color.White.copy(alpha = 0.8f) else Color(0xFF2E7D32)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (purchasedTickets.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    border = BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🎟️ YOUR TICKETS FOR THIS ROUND 🎟️",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            purchasedTickets.forEach { (num, amt) ->
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, Color(0xFF2E7D32))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#$num",
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF2E7D32),
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "($amt cr)",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.DarkGray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // History Section
            if (raffleHistory.isNotEmpty()) {
                Text(
                    text = "Recent Results",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start),
                    color = Color(0xFF333333)
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        raffleHistory.reversed().forEach { result ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE8F5E9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = String.format("%02d", result),
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
    if (lastRaffleResult != null) {
        RaffleResultBoardDialog(
            winningNumber = lastRaffleResult!!,
            lastTicket = lastRaffleTicket,
            lastAmount = lastRaffleAmount,
            lastWon = lastRaffleWon,
            lastPrize = lastRafflePrize,
            lastTickets = lastRaffleTickets,
            onDismiss = {
                viewModel.clearRaffleResult()
                localSelectedNumber = null
            }
        )
    }
}

@Composable
fun RaffleResultBoardDialog(
    winningNumber: Int,
    lastTicket: String?,
    lastAmount: Int,
    lastWon: Boolean,
    lastPrize: Int,
    lastTickets: List<Pair<String, Int>>,
    onDismiss: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(15) }
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val speech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        speech.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                isSpeaking = true
            }
            override fun onDone(utteranceId: String?) {
                isSpeaking = false
            }
            override fun onError(utteranceId: String?) {
                isSpeaking = false
            }
        })
        tts = speech
        onDispose {
            speech.stop()
            speech.shutdown()
        }
    }

    LaunchedEffect(ttsReady, winningNumber) {
        if (ttsReady) {
            val spokenNumber = getSpokenNumberDescription(winningNumber)
            val textToSpeak = if (lastWon) {
                "Attention please! Raffle Draw result is declared! The lucky winning number is $spokenNumber. Congratulations! You won $lastPrize credits!"
            } else {
                "Attention please! Raffle Draw result is declared! The lucky winning number is $spokenNumber. Better luck next time!"
            }
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "DrawAnnounceTTS")
            }
            tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, "DrawAnnounceTTS")
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "LED Flashing")
    val ledColor1 by infiniteTransition.animateColor(
        initialValue = Color(0xFFFFD700),
        targetValue = Color(0xFFFF5722),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LEDColor1"
    )
    val ledColor2 by infiniteTransition.animateColor(
        initialValue = Color(0xFFFF5722),
        targetValue = Color(0xFFFFD700),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LEDColor2"
    )

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .padding(16.dp)
                .ledBorder(ledColor1, ledColor2, 28.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0A1931),
            tonalElevation = 12.dp,
            border = BorderStroke(2.dp, Color(0xFFFFD700).copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "NORTHEASTERN LOTTERY",
                    color = Color(0xFFFFD700),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "🎟️ RAFFLE RESULTS BOARD 🎟️",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                SoundWaveVisualizer(isSpeaking = isSpeaking)
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFFD700), Color(0xFFFFA000))
                            )
                        )
                        .border(4.dp, Color(0xFFD4AF37), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format("%02d", winningNumber),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 48.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "WINNING NUMBER",
                    color = Color(0xFFFFD700),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedButton(
                    onClick = {
                        val spokenNumber = getSpokenNumberDescription(winningNumber)
                        val textToSpeak = if (lastWon) {
                            "Attention please! Raffle Draw result is declared! The lucky winning number is $spokenNumber. Congratulations! You won $lastPrize credits!"
                        } else {
                            "Attention please! Raffle Draw result is declared! The lucky winning number is $spokenNumber. Better luck next time!"
                        }
                        val params = Bundle().apply {
                            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "DrawAnnounceTTS")
                        }
                        tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, "DrawAnnounceTTS")
                    },
                    modifier = Modifier.height(40.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFFFD700)
                    ),
                    border = BorderStroke(1.dp, Color(0xFFFFD700))
                ) {
                    Icon(
                        Icons.Filled.VolumeUp,
                        contentDescription = "Replay",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSpeaking) "Announcing..." else "Replay Announcement",
                        color = Color(0xFFFFD700),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF15305B)),
                    border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (lastTickets.isNotEmpty()) {
                            Text(
                                text = "Your Purchased Tickets (${lastTickets.size})",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                lastTickets.forEach { (num, amt) ->
                                    val isMatch = num.toIntOrNull() == winningNumber
                                    val rowBg = if (isMatch) Color(0xFF2E7D32).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.03f)
                                    val rowBorder = if (isMatch) BorderStroke(1.dp, Color(0xFFFFD700)) else BorderStroke(0.5.dp, Color.White.copy(alpha = 0.15f))
                                    
                                    Surface(
                                        color = rowBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = rowBorder,
                                        modifier = Modifier.fillMaxWidth(0.95f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "#$num",
                                                    color = if (isMatch) Color(0xFFFFD700) else Color.White,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "($amt cr)",
                                                    color = Color.LightGray,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Normal
                                                )
                                            }
                                            if (isMatch) {
                                                Text(
                                                    text = "WON +${amt * 15} cr! 🎉",
                                                    color = Color(0xFF00E676),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            } else {
                                                Text(
                                                    text = "Missed",
                                                    color = Color.Gray,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Total Investment: $lastAmount Credits",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            if (lastWon) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF2E7D32))
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "🎉 TOTAL WON: +$lastPrize CREDITS! 🎉",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFD32F2F))
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "❌ MISSED (Better Luck Next Time)",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFFFFD700).copy(alpha = 0.7f),
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No Ticket Bought for this Round",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Buy tickets to participate in the next draw!",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Closing board in $secondsLeft seconds...",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { secondsLeft / 5f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Color(0xFFFFD700),
                    trackColor = Color(0xFFFFD700).copy(alpha = 0.1f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(onClick = onDismiss) {
                    Text(
                        text = "CLOSE NOW",
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

fun Modifier.ledBorder(color1: Color, color2: Color, cornerRadius: androidx.compose.ui.unit.Dp = 0.dp) = this.drawBehind {
    val width = size.width
    val height = size.height
    val bulbRadius = 3.5.dp.toPx()
    val spacing = 18.dp.toPx()
    
    // Draw Alternating bulbs along top
    var x = spacing / 2
    var toggle = false
    while (x < width) {
        drawCircle(
            color = if (toggle) color1 else color2,
            radius = bulbRadius,
            center = Offset(x, bulbRadius + 2.dp.toPx())
        )
        x += spacing
        toggle = !toggle
    }
    
    // Bottom
    x = spacing / 2
    while (x < width) {
        drawCircle(
            color = if (toggle) color1 else color2,
            radius = bulbRadius,
            center = Offset(x, height - bulbRadius - 2.dp.toPx())
        )
        x += spacing
        toggle = !toggle
    }
    
    // Left
    var y = spacing / 2
    while (y < height) {
        drawCircle(
            color = if (toggle) color1 else color2,
            radius = bulbRadius,
            center = Offset(bulbRadius + 2.dp.toPx(), y)
        )
        y += spacing
        toggle = !toggle
    }
    
    // Right
    y = spacing / 2
    while (y < height) {
        drawCircle(
            color = if (toggle) color1 else color2,
            radius = bulbRadius,
            center = Offset(width - bulbRadius - 2.dp.toPx(), y)
        )
        y += spacing
        toggle = !toggle
    }
}

@Composable
fun SoundWaveVisualizer(isSpeaking: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "SoundWave")
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 6) {
            val animatedHeight by infiniteTransition.animateFloat(
                initialValue = 0.2f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 200 + i * 45, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "wave_$i"
            )
            val heightMultiplier = if (isSpeaking) animatedHeight else 0.2f
            
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(20.dp * heightMultiplier)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFFFD700))
            )
        }
    }
}

fun getSpokenNumberDescription(number: Int): String {
    val numStr = String.format("%02d", number)
    val d1 = numStr[0]
    val d2 = numStr[1]
    val getSpokenDigit = { c: Char ->
        when (c) {
            '0' -> "zero"
            '1' -> "one"
            '2' -> "two"
            '3' -> "three"
            '4' -> "four"
            '5' -> "five"
            '6' -> "six"
            '7' -> "seven"
            '8' -> "eight"
            '9' -> "nine"
            else -> ""
        }
    }
    return "$number! That is, ${getSpokenDigit(d1)}, ${getSpokenDigit(d2)}!"
}

fun getShiftLabelForDraw(winningNumber: Int, recentDraws: List<com.example.data.DrawResult>): String {
    val draw = recentDraws.firstOrNull { it.winningNumber == winningNumber }
    val timestamp = draw?.timestamp ?: System.currentTimeMillis()
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
    return when (hour) {
        9 -> "Morning Shift Result (1st Result) 🌅"
        15 -> "Day Shift Result (2nd Result) ☀️"
        18 -> "Evening Shift Result (3rd Result) 🌆"
        else -> {
            when (hour) {
                in 5..10 -> "Morning Shift Result (1st Result) 🌅"
                in 11..16 -> "Day Shift Result (2nd Result) ☀️"
                in 17..20 -> "Evening Shift Result (3rd Result) 🌆"
                else -> "Special Shift Result 🎯"
            }
        }
    }
}

@Composable
fun ShiftsResultsBoard(
    recentDraws: List<com.example.data.DrawResult>,
    currentShift: com.example.ui.DrawShift
) {
    var selectedDayTab by remember { mutableStateOf(0) } // 0 = Today, 1 = Yesterday (2 Days Record)
    
    fun findResultForDayAndHour(dayOffset: Int, hour24: Int): com.example.data.DrawResult? {
        val calTarget = java.util.Calendar.getInstance()
        calTarget.add(java.util.Calendar.DAY_OF_YEAR, -dayOffset)
        val targetYear = calTarget.get(java.util.Calendar.YEAR)
        val targetDay = calTarget.get(java.util.Calendar.DAY_OF_YEAR)
        
        val calDraw = java.util.Calendar.getInstance()
        return recentDraws.firstOrNull { draw ->
            calDraw.timeInMillis = draw.timestamp
            calDraw.get(java.util.Calendar.YEAR) == targetYear &&
            calDraw.get(java.util.Calendar.DAY_OF_YEAR) == targetDay &&
            calDraw.get(java.util.Calendar.HOUR_OF_DAY) == hour24
        }
    }
    
    val morningResult = findResultForDayAndHour(selectedDayTab, 9)
    val dayResult = findResultForDayAndHour(selectedDayTab, 15)
    val eveningResult = findResultForDayAndHour(selectedDayTab, 18)
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, Color(0xFFFFD700).copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedDayTab == 0) "TODAY'S SHIFTS" else "YESTERDAY'S SHIFTS",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = Color.White,
                        letterSpacing = 0.5.sp
                    )
                }
                
                // Day Switcher Tabs (Today / Yesterday 2-Day Record)
                Row(
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                        .padding(2.dp)
                ) {
                    listOf("Today ☀️", "Yesterday 🗓️").forEachIndexed { index, title ->
                        val isSelected = selectedDayTab == index
                        Surface(
                            color = if (isSelected) Color(0xFFFFD700) else Color.Transparent,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.clickable { selectedDayTab = index }
                        ) {
                            Text(
                                text = title,
                                color = if (isSelected) Color.Black else Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isMorningActive = selectedDayTab == 0 && currentShift == com.example.ui.DrawShift.MORNING
                ShiftResultItem(
                    modifier = Modifier.weight(1f),
                    title = "1st: Morning 🌅",
                    timeText = "05 AM - 09 AM",
                    result = morningResult,
                    isActive = isMorningActive,
                    accentColor = Color(0xFF2E7D32)
                )
                
                val isDayActive = selectedDayTab == 0 && currentShift == com.example.ui.DrawShift.DAY
                ShiftResultItem(
                    modifier = Modifier.weight(1f),
                    title = "2nd: Day ☀️",
                    timeText = "09 AM - 03 PM",
                    result = dayResult,
                    isActive = isDayActive,
                    accentColor = Color(0xFFFFA000)
                )
                
                val isEveningActive = selectedDayTab == 0 && currentShift == com.example.ui.DrawShift.EVENING
                ShiftResultItem(
                    modifier = Modifier.weight(1f),
                    title = "3rd: Evening 🌆",
                    timeText = "03 PM - 06 PM",
                    result = eveningResult,
                    isActive = isEveningActive,
                    accentColor = Color(0xFF1976D2)
                )
            }
        }
    }
}

@Composable
fun ShiftResultItem(
    modifier: Modifier,
    title: String,
    timeText: String,
    result: com.example.data.DrawResult?,
    isActive: Boolean,
    accentColor: Color
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) accentColor else Color.White.copy(alpha = 0.15f)
        )
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isActive) accentColor else Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = timeText,
                fontSize = 9.sp,
                color = Color.LightGray,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            if (result != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFFD700), Color(0xFFFFA000))
                            )
                        )
                        .border(1.dp, Color(0xFFD4AF37), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format("%02d", result.winningNumber),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isActive) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Active ⏳",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E676)
                            )
                            Text(
                                text = "Buying...",
                                fontSize = 8.sp,
                                color = Color.Gray
                            )
                        }
                    } else {
                        Text(
                            text = "Awaiting",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShiftsResultsBoardMini(
    recentDraws: List<com.example.data.DrawResult>,
    currentShift: com.example.ui.DrawShift
) {
    val cal = remember { java.util.Calendar.getInstance() }
    fun findResultForHour(hour24: Int): com.example.data.DrawResult? {
        val now = System.currentTimeMillis()
        val twentyFourHoursInMillis = 24 * 60 * 60 * 1000
        
        return recentDraws.firstOrNull { draw ->
            cal.timeInMillis = draw.timestamp
            val isWithin24Hours = (now - draw.timestamp) < twentyFourHoursInMillis
            isWithin24Hours && cal.get(java.util.Calendar.HOUR_OF_DAY) == hour24
        }
    }
    
    val morningResult = findResultForHour(9)
    val dayResult = findResultForHour(15)
    val eveningResult = findResultForHour(18)
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(
            Triple("1st: Morning 🌅", morningResult, Color(0xFF2E7D32)),
            Triple("2nd: Day ☀️", dayResult, Color(0xFFFFA000)),
            Triple("3rd: Evening 🌆", eveningResult, Color(0xFF1976D2))
        ).forEach { (title, result, color) ->
            Surface(
                modifier = Modifier.weight(1f),
                color = Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(title, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (result != null) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFFFFD700), Color(0xFFFFA000))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format("%02d", result.winningNumber),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    } else {
                        Text(
                            text = "Awaiting",
                            fontSize = 9.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

