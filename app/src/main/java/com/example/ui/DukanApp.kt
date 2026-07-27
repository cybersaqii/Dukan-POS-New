package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.repository.FirebaseRepository
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodels.AdminViewModel
import com.example.ui.viewmodels.AuthState
import com.example.ui.viewmodels.AuthViewModel
import com.example.ui.viewmodels.ShopViewModel

enum class ShopNavTab(val title: String, val icon: ImageVector) {
    DASHBOARD("Home", Icons.Default.Dashboard),
    POS("POS", Icons.Default.PointOfSale),
    INVENTORY("Inventory", Icons.Default.Inventory2),
    KHATA("Khata", Icons.Default.MenuBook),
    EXPENSES("Expenses", Icons.Default.ReceiptLong),
    REPORTS("Reports", Icons.Default.Analytics),
    SUBSCRIPTION("Plans", Icons.Default.Star)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DukanApp(
    authViewModel: AuthViewModel = viewModel()
) {
    val authState by authViewModel.authState.collectAsState()

    var isSuperAdminView by remember { mutableStateOf(false) }

    when (authState) {
        is AuthState.Idle, is AuthState.Loading, is AuthState.Error -> {
            AuthScreen(
                viewModel = authViewModel,
                onAdminLoginTriggered = {
                    isSuperAdminView = true
                }
            )
        }
        is AuthState.NeedsVerification -> {
            val user = (authState as AuthState.NeedsVerification).user
            VerifyEmailScreen(
                user = user,
                viewModel = authViewModel,
                onLogoutClicked = {
                    isSuperAdminView = false
                    authViewModel.logout()
                }
            )
        }
        is AuthState.Authenticated -> {
            val user = (authState as AuthState.Authenticated).user
            val repository = remember { FirebaseRepository() }

            if (isSuperAdminView || user.role == "admin" || repository.isSuperAdminEmail(user.email)) {
                val adminViewModel: AdminViewModel = viewModel()
                AdminDashboardScreen(
                    adminViewModel = adminViewModel,
                    onLogoutClicked = {
                        isSuperAdminView = false
                        authViewModel.logout()
                    }
                )
            } else {
                val shopViewModel = remember(user.uid) { ShopViewModel(repository, user.uid) }
                var currentTab by remember { mutableStateOf(ShopNavTab.DASHBOARD) }
                var showLowStockInInventory by remember { mutableStateOf(false) }

                val userProfile by shopViewModel.userProfile.collectAsState()
                val isSubActive by shopViewModel.isSubscriptionActive.collectAsState()

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = PurpleLight,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Storefront,
                                                contentDescription = null,
                                                tint = PurplePrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column {
                                        Text(
                                            text = userProfile?.shopName ?: "DukanPOS",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = TextPrimaryLight
                                        )
                                        Text(
                                            text = userProfile?.email ?: "",
                                            fontSize = 11.sp,
                                            color = TextMutedLight
                                        )
                                    }
                                }
                            },
                            actions = {
                                // Status Pill
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (isSubActive) SuccessGreenLight else DangerRedLight,
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (isSubActive) SuccessGreen else DangerRed)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isSubActive) "Active" else "Expired",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSubActive) SuccessGreen else DangerRed
                                        )
                                    }
                                }

                                IconButton(onClick = { currentTab = ShopNavTab.SUBSCRIPTION }) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Subscription",
                                        tint = PurplePrimary
                                    )
                                }

                                IconButton(onClick = { authViewModel.logout() }) {
                                    Icon(
                                        imageVector = Icons.Default.ExitToApp,
                                        contentDescription = "Logout",
                                        tint = TextMutedLight
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceLight)
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = SurfaceLight,
                            tonalElevation = 6.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            ShopNavTab.entries.forEach { tab ->
                                val isSelected = currentTab == tab
                                val iconScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.15f else 1.0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    ),
                                    label = "nav_icon_scale"
                                )

                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.title,
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                        )
                                    },
                                    label = { Text(tab.title, fontSize = 10.sp, maxLines = 1, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PurplePrimary,
                                        selectedTextColor = PurplePrimary,
                                        indicatorColor = PurpleLight,
                                        unselectedIconColor = TextMutedLight,
                                        unselectedTextColor = TextMutedLight
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            label = "ScreenTransition",
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220)) + slideInHorizontally(initialOffsetX = { 40 }, animationSpec = tween(220)))
                                    .togetherWith(fadeOut(animationSpec = tween(180)) + slideOutHorizontally(targetOffsetX = { -40 }, animationSpec = tween(180)))
                            }
                        ) { targetTab ->
                            when (targetTab) {
                                ShopNavTab.DASHBOARD -> DashboardScreen(
                                    viewModel = shopViewModel,
                                    onNavigateToPos = { currentTab = ShopNavTab.POS },
                                    onNavigateToInventory = { showLowStock ->
                                        showLowStockInInventory = showLowStock
                                        currentTab = ShopNavTab.INVENTORY
                                    },
                                    onNavigateToKhata = { currentTab = ShopNavTab.KHATA },
                                    onNavigateToExpenses = { currentTab = ShopNavTab.EXPENSES },
                                    onNavigateToSubscription = { currentTab = ShopNavTab.SUBSCRIPTION }
                                )
                                ShopNavTab.POS -> PosScreen(viewModel = shopViewModel)
                                ShopNavTab.INVENTORY -> InventoryScreen(
                                    viewModel = shopViewModel,
                                    initialFilterLowStock = showLowStockInInventory
                                )
                                ShopNavTab.KHATA -> KhataScreen(viewModel = shopViewModel)
                                ShopNavTab.EXPENSES -> ExpensesScreen(viewModel = shopViewModel)
                                ShopNavTab.REPORTS -> ReportsScreen(viewModel = shopViewModel)
                                ShopNavTab.SUBSCRIPTION -> SubscriptionScreen(viewModel = shopViewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
