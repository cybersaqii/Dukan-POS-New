package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.*
import com.example.ui.theme.*
import com.example.ui.viewmodels.ShopViewModel
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

fun formatRupee(amount: Double): String {
    val safeAmount = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return try {
        "Rs. " + String.format(Locale.US, "%,.0f", safeAmount)
    } catch (e: Throwable) {
        "Rs. ${safeAmount.toLong()}"
    }
}

fun formatDate(timestamp: Long): String {
    return try {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(timestamp))
    } catch (e: Throwable) {
        "N/A"
    }
}

// -------------------------------------------------------------------------------------
// 1. DASHBOARD SCREEN
// -------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: ShopViewModel,
    onNavigateToPos: () -> Unit,
    onNavigateToInventory: (showLowStock: Boolean) -> Unit,
    onNavigateToKhata: () -> Unit,
    onNavigateToExpenses: () -> Unit,
    onNavigateToSubscription: () -> Unit
) {
    val userProfile by viewModel.userProfile.collectAsState()
    val todaySales by viewModel.todaySales.collectAsState()
    val totalStockValue by viewModel.totalCurrentStockValue.collectAsState()
    val lowStockCount by viewModel.lowStockCount.collectAsState()
    val totalUdhaar by viewModel.totalUdhaarOwed.collectAsState()
    val isSubActive by viewModel.isSubscriptionActive.collectAsState()
    val daysLeft by viewModel.daysRemaining.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val products by viewModel.products.collectAsState()

    val lowStockProducts = remember(products) { products.filter { it.stockQuantity <= it.minStockThreshold } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp)
    ) {
        // Welcome Header Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome back 👋",
                            fontSize = 13.sp,
                            color = TextMutedLight
                        )
                        Text(
                            text = userProfile?.shopName ?: "My Dukan",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimaryLight
                        )
                        Text(
                            text = "Owner: ${userProfile?.name ?: "Shop Owner"}",
                            fontSize = 12.sp,
                            color = TextMutedLight
                        )
                    }

                    Surface(
                        color = if (isSubActive) SuccessGreenLight else DangerRedLight,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.clickable { onNavigateToSubscription() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSubActive) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (isSubActive) SuccessGreen else DangerRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isSubActive) "$daysLeft Days Left" else "Expired",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSubActive) SuccessGreen else DangerRed
                            )
                        }
                    }
                }
            }
        }

        // Hero Metric Card: Today's Sales
        item {
            StaggeredAnimatedItem(index = 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PurplePrimary)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(PurplePrimary, PurpleAccent)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.TrendingUp,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Today's Total Sales",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "Live Billing",
                                        fontSize = 11.sp,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            AnimatedCurrencyText(
                                targetAmount = todaySales,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Real-time checkout billing revenue",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // Secondary Metrics Grid
        item {
            StaggeredAnimatedItem(index = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Inventory Value Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick { onNavigateToInventory(false) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 88.dp)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = PurplePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "View Inventory",
                                    tint = TextMutedLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Inventory Value",
                                fontSize = 11.sp,
                                color = TextMutedLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            AnimatedCurrencyText(
                                targetAmount = totalStockValue,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimaryLight
                                )
                            )
                        }
                    }

                    // 2. Udhaar / Khata Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick { onNavigateToKhata() },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 88.dp)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = DangerRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "View Khata",
                                    tint = TextMutedLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Udhaar / Khata",
                                fontSize = 11.sp,
                                color = TextMutedLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            AnimatedCurrencyText(
                                targetAmount = totalUdhaar,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DangerRed
                                )
                            )
                        }
                    }

                    // 3. Low Stock Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick { onNavigateToInventory(true) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 88.dp)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "View Low Stock",
                                    tint = TextMutedLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Low Stock",
                                fontSize = 11.sp,
                                color = TextMutedLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            AnimatedCountText(
                                targetValue = lowStockCount,
                                suffix = " Items",
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningAmber
                                )
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Column {
                Text("Quick Actions", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimaryLight)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionButton("New POS Sale", Icons.Default.PointOfSale, PurplePrimary, Modifier.weight(1f), onNavigateToPos)
                    QuickActionButton("Add Product", Icons.Default.AddBox, PurplePrimary, Modifier.weight(1f)) { onNavigateToInventory(false) }
                    QuickActionButton("Khata", Icons.Default.MenuBook, PurplePrimary, Modifier.weight(1f), onNavigateToKhata)
                    QuickActionButton("Expense", Icons.Default.ReceiptLong, PurplePrimary, Modifier.weight(1f), onNavigateToExpenses)
                }
            }
        }

        // Low Stock Alert Banner
        if (lowStockProducts.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = WarningAmberLight),
                    border = androidx.compose.foundation.BorderStroke(1.dp, WarningAmber)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = WarningAmber)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Low Stock Alert (${lowStockProducts.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimaryLight)
                            }
                            TextButton(onClick = { onNavigateToInventory(true) }) {
                                Text("Manage", color = PurplePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lowStockProducts.take(3).joinToString(", ") { "${it.name} (${it.stockQuantity} left)" },
                            fontSize = 12.sp,
                            color = TextMutedLight,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Recent Transactions Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent POS Transactions", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimaryLight)
                TextButton(onClick = onNavigateToPos) {
                    Text("New Sale", color = PurplePrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLight)
                ) {
                    Box(modifier = Modifier.padding(24.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FloatingEmptyStateIcon(
                                imageVector = Icons.Default.Receipt,
                                contentDescription = null,
                                tint = TextMutedLight,
                                iconSize = 38.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No transactions recorded yet today", color = TextMutedLight, fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            items(transactions.take(5)) { tx ->
                TransactionRowCard(tx)
            }
        }
    }
}

@Composable
fun QuickActionButton(title: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.bounceClick(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = PurpleLight,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextPrimaryLight, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
fun TransactionRowCard(tx: Transaction) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (tx.paymentMethod == "udhaar") DangerRedLight else SuccessGreenLight,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (tx.paymentMethod == "udhaar") Icons.Default.MenuBook else Icons.Default.Check,
                        contentDescription = null,
                        tint = if (tx.paymentMethod == "udhaar") DangerRed else SuccessGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(tx.billNo.ifEmpty { "Bill #${tx.id.take(6)}" }, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimaryLight)
                Text("${tx.items.size} Items • ${tx.paymentMethod.uppercase()}", fontSize = 12.sp, color = TextMutedLight)
                Text(formatDate(tx.timestamp), fontSize = 11.sp, color = TextMutedLight)
            }

            Text(
                formatRupee(tx.total),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (tx.paymentMethod == "udhaar") DangerRed else SuccessGreen
            )
        }
    }
}

// -------------------------------------------------------------------------------------
// 2. POS / BILLING SCREEN
// -------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(viewModel: ShopViewModel) {
    val products by viewModel.products.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val cartTotal by viewModel.cartTotal.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val lastTx by viewModel.lastCompletedTransaction.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showCartSheet by remember { mutableStateOf(false) }

    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { prod ->
            val matchesSearch = prod.name.contains(searchQuery, ignoreCase = true) || prod.barcode.contains(searchQuery)
            val matchesCat = selectedCategory == "All" || prod.category.equals(selectedCategory, ignoreCase = true)
            matchesSearch && matchesCat
        }
    }

    Scaffold { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(BackgroundLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search product name or scan barcode...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PurplePrimary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = null)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = DukanInputDefaults.inputTextStyle,
                    colors = DukanInputDefaults.outlinedTextFieldColors(
                        focusedBorderColor = PurplePrimary,
                        focusedLabelColor = PurplePrimary
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Category Filter Pills
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == "All",
                            onClick = { selectedCategory = "All" },
                            label = { Text("All Products") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurplePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = { selectedCategory = cat.name },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurplePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Product Grid
                if (filteredProducts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FloatingEmptyStateIcon(
                                imageVector = Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = TextMutedLight,
                                iconSize = 52.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No products found", color = TextMutedLight, fontSize = 14.sp)
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        items(filteredProducts) { product ->
                            PosProductCard(
                                product = product,
                                onAddToCart = { viewModel.addToCart(product) }
                            )
                        }
                    }
                }
            }

            // Floating Bottom Cart Bar
            AnimatedVisibility(
                visible = cartItems.isNotEmpty(),
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PurplePrimary,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { showCartSheet = true }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = "${cartItems.sumOf { it.quantity }}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Total Amount", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                                AnimatedCurrencyText(
                                    targetAmount = cartTotal,
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Checkout", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Cart Modal Sheet
    if (showCartSheet) {
        CartCheckoutModal(
            cartItems = cartItems,
            cartTotal = cartTotal,
            customers = customers,
            onDismiss = { showCartSheet = false },
            onUpdateQty = { prod, qty -> viewModel.updateCartQuantity(prod, qty) },
            onCompleteSale = { paymentMethod, cust ->
                showCartSheet = false
                viewModel.completeCheckout(paymentMethod, cust, cartTotal)
            }
        )
    }

    // Printable/Shareable Receipt Modal
    lastTx?.let { tx ->
        ReceiptDialog(
            transaction = tx,
            onDismiss = { viewModel.clearReceiptDialog() }
        )
    }
}

@Composable
fun PosProductCard(product: Product, onAddToCart: () -> Unit) {
    val isOut = product.stockQuantity <= 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(enabled = !isOut, onClick = onAddToCart),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PurpleLight,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(20.dp))
                    }
                }

                Surface(
                    color = if (isOut) DangerRedLight else if (product.stockQuantity <= product.minStockThreshold) WarningAmberLight else SuccessGreenLight,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (isOut) "Out" else "${product.stockQuantity} Left",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOut) DangerRed else if (product.stockQuantity <= product.minStockThreshold) WarningAmber else SuccessGreen,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                product.name,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = TextPrimaryLight
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(formatRupee(product.sellingPrice), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PurplePrimary)

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onAddToCart,
                modifier = Modifier.fillMaxWidth().height(34.dp),
                enabled = !isOut,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(if (isOut) "Out of Stock" else "+ Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutModal(
    cartItems: List<CartItem>,
    cartTotal: Double,
    customers: List<Customer>,
    onDismiss: () -> Unit,
    onUpdateQty: (Product, Int) -> Unit,
    onCompleteSale: (String, Customer?) -> Unit
) {
    var paymentMethod by remember { mutableStateOf("cash") } // cash, card, udhaar
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("POS Checkout Cart", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimaryLight) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Cart Line Items
                LazyColumn(
                    modifier = Modifier.heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(cartItems) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                Text(formatRupee(item.product.sellingPrice * item.quantity), fontSize = 12.sp, color = PurplePrimary)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.bounceClick { onUpdateQty(item.product, item.quantity - 1) }) {
                                    Icon(Icons.Default.RemoveCircle, contentDescription = "Decrease", tint = DangerRed, modifier = Modifier.padding(6.dp))
                                }
                                Text("${item.quantity}", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 4.dp))
                                Box(modifier = Modifier.bounceClick { onUpdateQty(item.product, item.quantity + 1) }) {
                                    Icon(Icons.Default.AddCircle, contentDescription = "Increase", tint = SuccessGreen, modifier = Modifier.padding(6.dp))
                                }
                            }
                        }
                        HorizontalDivider(color = SurfaceVariantLight)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Payment Method Selector
                Text("Select Payment Method:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = paymentMethod == "cash",
                        onClick = { paymentMethod = "cash" },
                        label = { Text("Cash") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White)
                    )
                    FilterChip(
                        selected = paymentMethod == "card",
                        onClick = { paymentMethod = "card" },
                        label = { Text("Card") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White)
                    )
                    FilterChip(
                        selected = paymentMethod == "udhaar",
                        onClick = { paymentMethod = "udhaar" },
                        label = { Text("Udhaar") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DangerRed, selectedLabelColor = Color.White)
                    )
                }

                if (paymentMethod == "udhaar") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Select Khata Customer:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(customers) { cust ->
                            FilterChip(
                                selected = selectedCustomer?.id == cust.id,
                                onClick = { selectedCustomer = cust },
                                label = { Text(cust.name) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DangerRed, selectedLabelColor = Color.White)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Payable Amount:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(formatRupee(cartTotal), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PurplePrimary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCompleteSale(paymentMethod, selectedCustomer)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Complete & Print Bill", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ReceiptDialog(transaction: Transaction, onDismiss: () -> Unit) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Receipt - ${transaction.billNo}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimaryLight) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("DukanPOS Digital Bill", fontSize = 12.sp, color = TextMutedLight)
                Text(formatDate(transaction.timestamp), fontSize = 11.sp, color = TextMutedLight)

                Spacer(modifier = Modifier.height(12.dp))

                transaction.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${item.quantity}x ${item.product.name}", fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(formatRupee(item.product.sellingPrice * item.quantity), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Amount Paid:", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(formatRupee(transaction.total), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PurplePrimary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Receipt #${transaction.billNo}")
                        putExtra(Intent.EXTRA_TEXT, "DukanPOS Receipt #${transaction.billNo}\nTotal: ${formatRupee(transaction.total)}\nThank you for shopping!")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Receipt"))
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share Bill")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

// -------------------------------------------------------------------------------------
// 3. INVENTORY / PRODUCTS SCREEN
// -------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    viewModel: ShopViewModel,
    initialFilterLowStock: Boolean = false
) {
    val products by viewModel.products.collectAsState()
    val categories by viewModel.categories.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showLowStockOnly by remember(initialFilterLowStock) { mutableStateOf(initialFilterLowStock) }
    var showAddProductModal by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showAddCategoryModal by remember { mutableStateOf(false) }

    val filteredProducts = remember(products, searchQuery, selectedCategory, showLowStockOnly) {
        products.filter { prod ->
            val matchesSearch = prod.name.contains(searchQuery, ignoreCase = true) || prod.barcode.contains(searchQuery)
            val matchesCat = selectedCategory == "All" || prod.category.equals(selectedCategory, ignoreCase = true)
            val matchesLowStock = !showLowStockOnly || (prod.stockQuantity <= prod.minStockThreshold)
            matchesSearch && matchesCat && matchesLowStock
        }.let { list ->
            if (showLowStockOnly) list.sortedBy { it.stockQuantity } else list
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    showAddProductModal = true
                },
                containerColor = PurplePrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Product")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(BackgroundLight)
                .padding(16.dp)
        ) {
            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search product, barcode...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PurplePrimary) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                textStyle = DukanInputDefaults.inputTextStyle,
                colors = DukanInputDefaults.outlinedTextFieldColors(
                    focusedBorderColor = PurplePrimary,
                    focusedLabelColor = PurplePrimary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Categories Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == "All",
                            onClick = { selectedCategory = "All" },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White)
                        )
                    }
                    item {
                        FilterChip(
                            selected = showLowStockOnly,
                            onClick = { showLowStockOnly = !showLowStockOnly },
                            label = { Text(if (showLowStockOnly) "⚠️ Low Stock Only" else "⚠️ Low Stock") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WarningAmber,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = { selectedCategory = cat.name },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White)
                        )
                    }
                }

                IconButton(onClick = { showAddCategoryModal = true }) {
                    Icon(Icons.Default.AddCircle, contentDescription = "Add Category", tint = PurplePrimary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Products List View
            if (filteredProducts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = TextMutedLight, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No products in inventory", color = TextMutedLight)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredProducts) { prod ->
                        InventoryProductRow(
                            product = prod,
                            onEdit = {
                                editingProduct = prod
                                showAddProductModal = true
                            },
                            onDelete = { viewModel.deleteProduct(prod.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddProductModal) {
        AddEditProductDialog(
            existingProduct = editingProduct,
            categories = categories,
            onDismiss = { showAddProductModal = false },
            onSave = { newProd ->
                viewModel.saveProduct(newProd)
                showAddProductModal = false
            }
        )
    }

    if (showAddCategoryModal) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryModal = false },
            onSave = { name ->
                viewModel.addCategory(name)
                showAddCategoryModal = false
            }
        )
    }
}

@Composable
fun InventoryProductRow(product: Product, onEdit: () -> Unit, onDelete: () -> Unit) {
    val isLow = product.stockQuantity <= product.minStockThreshold
    val isOut = product.stockQuantity <= 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PurpleLight,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(22.dp))
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimaryLight)
                Text("${product.category} • SKU: ${product.barcode.ifEmpty { "N/A" }}", fontSize = 11.sp, color = TextMutedLight)
                Text("Buy: ${formatRupee(product.costPrice)} • Sell: ${formatRupee(product.sellingPrice)}", fontSize = 12.sp, color = PurplePrimary, fontWeight = FontWeight.SemiBold)
            }

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    color = if (isOut) DangerRedLight else if (isLow) WarningAmberLight else SuccessGreenLight,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (isOut) "Out of Stock" else "${product.stockQuantity} in stock",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOut) DangerRed else if (isLow) WarningAmber else SuccessGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = PurplePrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditProductDialog(
    existingProduct: Product?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(existingProduct?.name ?: "") }
    var category by remember { mutableStateOf(existingProduct?.category ?: if (!categories.isNullOrEmpty()) categories.first().name else "General") }
    var barcode by remember { mutableStateOf(existingProduct?.barcode ?: "") }
    var costPrice by remember { mutableStateOf(existingProduct?.costPrice?.takeIf { !it.isNaN() && !it.isInfinite() }?.toInt()?.toString() ?: "") }
    var sellingPrice by remember { mutableStateOf(existingProduct?.sellingPrice?.takeIf { !it.isNaN() && !it.isInfinite() }?.toInt()?.toString() ?: "") }
    var stockQuantity by remember { mutableStateOf(existingProduct?.stockQuantity?.toString() ?: "") }
    var minStockThreshold by remember { mutableStateOf(existingProduct?.minStockThreshold?.toString() ?: "5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingProduct == null) "Add New Product" else "Edit Product", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("Barcode / SKU") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = costPrice, onValueChange = { costPrice = it }, label = { Text("Cost Price (Rs.)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                    OutlinedTextField(value = sellingPrice, onValueChange = { sellingPrice = it }, label = { Text("Sale Price (Rs.)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stockQuantity, onValueChange = { stockQuantity = it }, label = { Text("Stock Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                    OutlinedTextField(value = minStockThreshold, onValueChange = { minStockThreshold = it }, label = { Text("Low Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = Product(
                        id = existingProduct?.id ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        category = category,
                        barcode = barcode.trim(),
                        costPrice = costPrice.toDoubleOrNull() ?: 0.0,
                        sellingPrice = sellingPrice.toDoubleOrNull() ?: 0.0,
                        stockQuantity = stockQuantity.toIntOrNull() ?: 0,
                        minStockThreshold = minStockThreshold.toIntOrNull() ?: 5
                    )
                    onSave(p)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Save Product", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddCategoryDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var categoryName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Category", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = categoryName,
                onValueChange = { categoryName = it },
                label = { Text("Category Name (e.g. Beverages)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                textStyle = DukanInputDefaults.inputTextStyle,
                colors = DukanInputDefaults.outlinedTextFieldColors()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(categoryName.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// -------------------------------------------------------------------------------------
// 4. KHATA / CUSTOMERS SCREEN
// -------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhataScreen(viewModel: ShopViewModel) {
    val customers by viewModel.customers.collectAsState()
    val totalUdhaar by viewModel.totalUdhaarOwed.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showAddCustomerModal by remember { mutableStateOf(false) }
    var selectedCustomerForLedger by remember { mutableStateOf<Customer?>(null) }

    val filteredCustomers = remember(customers, searchQuery) {
        customers.filter { it.name.contains(searchQuery, ignoreCase = true) || it.phone.contains(searchQuery) }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddCustomerModal = true },
                containerColor = PurplePrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Add Customer")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(BackgroundLight)
                .padding(16.dp)
        ) {
            // Udhaar Total Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DangerRed)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total Udhaar Outstanding", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Text(formatRupee(totalUdhaar), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search customer name or phone...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PurplePrimary) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                textStyle = DukanInputDefaults.inputTextStyle,
                colors = DukanInputDefaults.outlinedTextFieldColors(
                    focusedBorderColor = PurplePrimary,
                    focusedLabelColor = PurplePrimary
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Customers Ledger List
            if (filteredCustomers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.People, contentDescription = null, tint = TextMutedLight, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No customers found", color = TextMutedLight)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredCustomers) { cust ->
                        CustomerKhataRow(
                            customer = cust,
                            onClick = { selectedCustomerForLedger = cust }
                        )
                    }
                }
            }
        }
    }

    if (showAddCustomerModal) {
        AddCustomerDialog(
            onDismiss = { showAddCustomerModal = false },
            onSave = { c ->
                viewModel.saveCustomer(c)
                showAddCustomerModal = false
            }
        )
    }

    selectedCustomerForLedger?.let { cust ->
        CustomerLedgerDialog(
            customer = cust,
            viewModel = viewModel,
            onDismiss = { selectedCustomerForLedger = null }
        )
    }
}

@Composable
fun CustomerKhataRow(customer: Customer, onClick: () -> Unit) {
    val context = LocalContext.current
    val isOwed = customer.totalBalance > 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isOwed) DangerRedLight else SuccessGreenLight,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        customer.name.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = if (isOwed) DangerRed else SuccessGreen,
                        fontSize = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(customer.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimaryLight)
                Text(customer.phone, fontSize = 12.sp, color = TextMutedLight)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatRupee(customer.totalBalance),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isOwed) DangerRed else SuccessGreen
                )

                if (isOwed) {
                    IconButton(
                        onClick = {
                            val msg = "Assalam-o-Alaikum ${customer.name}, your total outstanding balance at our shop is ${formatRupee(customer.totalBalance)}. Kindly settle at your earliest convenience. Thank you!"
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=+92${customer.phone.removePrefix("0")}&text=${Uri.encode(msg)}"))
                            try {
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "WhatsApp not installed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "WhatsApp Reminder", tint = SuccessGreen, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerLedgerDialog(customer: Customer, viewModel: ShopViewModel, onDismiss: () -> Unit) {
    val entriesFlow = remember(customer.id) { viewModel.getKhataEntriesFlow(customer.id) }
    val entries by entriesFlow.collectAsState(initial = emptyList())

    var showAddEntryModal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(customer.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimaryLight)
                Text("Phone: ${customer.phone}", fontSize = 12.sp, color = TextMutedLight)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = if (customer.totalBalance > 0) DangerRedLight else SuccessGreenLight,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Current Balance:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(formatRupee(customer.totalBalance), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = if (customer.totalBalance > 0) DangerRed else SuccessGreen)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(entries) { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(if (entry.type == "debit") "Udhaar (Debit)" else "Payment Received (Credit)", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = if (entry.type == "debit") DangerRed else SuccessGreen)
                                Text(formatDate(entry.date), fontSize = 10.sp, color = TextMutedLight)
                            }
                            Text(formatRupee(entry.amount), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (entry.type == "debit") DangerRed else SuccessGreen)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { showAddEntryModal = true },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Add Entry")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    if (showAddEntryModal) {
        AddKhataEntryDialog(
            customer = customer,
            onDismiss = { showAddEntryModal = false },
            onSave = { type, amount, note ->
                viewModel.addKhataEntry(
                    KhataEntry(
                        customerId = customer.id,
                        customerName = customer.name,
                        amount = amount,
                        type = type,
                        note = note
                    )
                )
                showAddEntryModal = false
            }
        )
    }
}

@Composable
fun AddKhataEntryDialog(customer: Customer, onDismiss: () -> Unit, onSave: (String, Double, String) -> Unit) {
    var type by remember { mutableStateOf("debit") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Khata Transaction", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == "debit",
                        onClick = { type = "debit" },
                        label = { Text("Give Udhaar (+)") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DangerRed, selectedLabelColor = Color.White)
                    )
                    FilterChip(
                        selected = type == "credit",
                        onClick = { type = "credit" },
                        label = { Text("Receive Payment (-)") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SuccessGreen, selectedLabelColor = Color.White)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (Rs.)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note / Description") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(type, amount.toDoubleOrNull() ?: 0.0, note.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Save Entry") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddCustomerDialog(onDismiss: () -> Unit, onSave: (Customer) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Khata Customer", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number (03xx...)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address / Shop Location") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(Customer(name = name.trim(), phone = phone.trim(), address = address.trim()))
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Save Customer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// -------------------------------------------------------------------------------------
// 5. EXPENSES SCREEN
// -------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(viewModel: ShopViewModel) {
    val expenses by viewModel.expenses.collectAsState()
    val totalExpenseMonth = remember(expenses) { expenses.sumOf { it.amount } }

    var showAddExpenseModal by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddExpenseModal = true },
                containerColor = PurplePrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Expense")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(BackgroundLight)
                .padding(16.dp)
        ) {
            // Expenses Summary
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Total Shop Expenses", fontSize = 13.sp, color = TextMutedLight)
                        Text(formatRupee(totalExpenseMonth), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = DangerRed)
                    }
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(36.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Expense Logs", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimaryLight)
            Spacer(modifier = Modifier.height(10.dp))

            if (expenses.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No expense entries recorded yet", color = TextMutedLight)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(expenses) { exp ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(exp.category, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimaryLight)
                                    Text(exp.notes.ifEmpty { "Shop Expense" }, fontSize = 12.sp, color = TextMutedLight)
                                    Text(formatDate(exp.date), fontSize = 11.sp, color = TextMutedLight)
                                }
                                Text(formatRupee(exp.amount), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExpenseModal) {
        AddExpenseDialog(
            onDismiss = { showAddExpenseModal = false },
            onSave = { exp ->
                viewModel.saveExpense(exp)
                showAddExpenseModal = false
            }
        )
    }
}

@Composable
fun AddExpenseDialog(onDismiss: () -> Unit, onSave: (Expense) -> Unit) {
    var notes by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Rent") }
    var amount by remember { mutableStateOf("") }

    val categories = listOf("Rent", "Electricity", "Salary", "Stock Purchase", "Maintenance", "Misc")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Expense", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Description") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (Rs.)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(8.dp), textStyle = DukanInputDefaults.inputTextStyle, colors = DukanInputDefaults.outlinedTextFieldColors())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(Expense(notes = notes.trim(), category = category, amount = amount.toDoubleOrNull() ?: 0.0)) },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// -------------------------------------------------------------------------------------
// 6. SALES / REPORTS SCREEN
// -------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(viewModel: ShopViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    val expenses by viewModel.expenses.collectAsState()

    var timeFilter by remember { mutableStateOf("7 Days") }

    val totalRevenue = remember(transactions) { transactions.sumOf { it.total } }
    val totalExpense = remember(expenses) { expenses.sumOf { it.amount } }
    val netProfit = totalRevenue - totalExpense

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        // Segmented Time Filter
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceVariantLight)
                    .padding(4.dp)
            ) {
                listOf("Today", "7 Days", "30 Days").forEach { filter ->
                    Button(
                        onClick = { timeFilter = filter },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (timeFilter == filter) PurplePrimary else Color.Transparent,
                            contentColor = if (timeFilter == filter) Color.White else TextMutedLight
                        ),
                        elevation = null
                    ) {
                        Text(filter, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Executive Stat Cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Gross Revenue", fontSize = 11.sp, color = TextMutedLight)
                        Text(formatRupee(totalRevenue), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Net Shop Profit", fontSize = 11.sp, color = TextMutedLight)
                        Text(formatRupee(netProfit), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
                    }
                }
            }
        }

        // Custom Visual Sales Bar Chart using Compose Canvas
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Daily Sales Trend Chart", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimaryLight)
                    Spacer(modifier = Modifier.height(14.dp))

                    val sampleData = listOf(12000f, 18000f, 15000f, 24000f, 31000f, 22000f, 35000f)
                    val maxVal = (sampleData.maxOrNull() ?: 100000f).coerceAtLeast(1f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    ) {
                        val width = size.width
                        val height = size.height
                        val barWidth = width / (sampleData.size * 2)

                        sampleData.forEachIndexed { index, value ->
                            val barHeight = (value / maxVal) * (height - 30f)
                            val x = index * (width / sampleData.size) + barWidth / 2

                            drawRoundRect(
                                color = PurplePrimary,
                                topLeft = Offset(x, height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// 7. SUBSCRIPTION / PLANS SCREEN
// -------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(viewModel: ShopViewModel) {
    val userProfile by viewModel.userProfile.collectAsState()
    val isSubActive by viewModel.isSubscriptionActive.collectAsState()
    val daysLeft by viewModel.daysRemaining.collectAsState()
    val paymentRequests by viewModel.userPaymentRequests.collectAsState()

    var selectedPlan by remember { mutableStateOf("monthly") }
    var refIdInput by remember { mutableStateOf("") }
    var screenshotBase64 by remember { mutableStateOf("") }

    val context = LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it))
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                }
                val byteArrayOutputStream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 60, byteArrayOutputStream)
                val bytes = byteArrayOutputStream.toByteArray()
                screenshotBase64 = Base64.encodeToString(bytes, Base64.DEFAULT)
                Toast.makeText(context, "Payment screenshot attached successfully!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load screenshot", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        // Status Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (isSubActive) PurplePrimary else DangerRed)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Current Plan Status", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                    Text(
                        text = if (isSubActive) "$daysLeft Days Subscription Active" else "Subscription Expired",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Firebase Crashlytics Test Crash Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLight)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Developer & Diagnostic Tools", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimaryLight)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Force a test crash to verify Firebase Crashlytics reporting in console.", fontSize = 12.sp, color = TextMutedLight)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { throw RuntimeException("Test Crash") },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.BugReport, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Test Crash (Firebase Crashlytics)", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // Plan Options
        item {
            Text("Select DukanPOS Subscription Plan", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimaryLight)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    modifier = Modifier.weight(1f).clickable { selectedPlan = "monthly" },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                    border = if (selectedPlan == "monthly") androidx.compose.foundation.BorderStroke(2.dp, PurplePrimary) else null
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Monthly Plan", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Rs. 1,500 / mo", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
                        Text("Full POS & Khata Features", fontSize = 11.sp, color = TextMutedLight)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f).clickable { selectedPlan = "yearly" },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                    border = if (selectedPlan == "yearly") androidx.compose.foundation.BorderStroke(2.dp, PurplePrimary) else null
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Yearly Plan (Save 20%)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Rs. 15,000 / yr", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
                        Text("Includes VIP Support", fontSize = 11.sp, color = TextMutedLight)
                    }
                }
            }
        }

        // EasyPaisa / JazzCash Instructions
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLight)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Payment Details (JazzCash / EasyPaisa)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PurplePrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Send Rs. ${if (selectedPlan == "yearly") "15,000" else "1,500"} to:", fontSize = 12.sp, color = TextMutedLight)
                    Text("• JazzCash / EasyPaisa #: 0300-1234567", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("• Account Title: DukanPOS Official", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Submit Form
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLight)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Submit Payment Proof", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimaryLight)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = refIdInput,
                        onValueChange = { refIdInput = it },
                        label = { Text("Transaction Reference ID (e.g. 029381029)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        textStyle = DukanInputDefaults.inputTextStyle,
                        colors = DukanInputDefaults.outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = PurplePrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (screenshotBase64.isNotEmpty()) "Screenshot Attached ✓" else "Upload Payment Receipt Screenshot", color = PurplePrimary)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (refIdInput.isBlank()) {
                                Toast.makeText(context, "Please enter reference ID", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val amt = if (selectedPlan == "yearly") 15000.0 else 1500.0
                            viewModel.submitSubscriptionPayment(selectedPlan, amt, screenshotBase64, refIdInput.trim())
                            refIdInput = ""
                            screenshotBase64 = ""
                            Toast.makeText(context, "Payment request submitted! Super Admin will review shortly.", Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Submit Verification Request", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Previous Requests History
        item {
            Text("Previous Subscriptions & Verification Requests", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimaryLight)
        }

        if (paymentRequests.isEmpty()) {
            item { Text("No previous payment verification requests", color = TextMutedLight, fontSize = 12.sp) }
        } else {
            items(paymentRequests) { req ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLight)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Ref ID: ${req.referenceId}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Plan: ${req.plan.uppercase()} • Rs. ${req.amount.toInt()}", fontSize = 12.sp, color = TextMutedLight)
                            Text("Date: ${formatDate(req.requestedAt)}", fontSize = 11.sp, color = TextMutedLight)
                        }

                        Surface(
                            color = when (req.status) {
                                "approved" -> SuccessGreenLight
                                "rejected" -> DangerRedLight
                                else -> WarningAmberLight
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = req.status.uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (req.status) {
                                    "approved" -> SuccessGreen
                                    "rejected" -> DangerRed
                                    else -> WarningAmber
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
