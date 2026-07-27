package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AppSettings
import com.example.data.models.PaymentRequest
import com.example.data.models.User
import com.example.ui.theme.*
import com.example.ui.viewmodels.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    onLogoutClicked: () -> Unit
) {
    val totalShops by adminViewModel.totalShopsCount.collectAsState()
    val activeSubs by adminViewModel.activeSubscriptionsCount.collectAsState()
    val totalRevenue by adminViewModel.totalMonthlyRevenue.collectAsState()
    val trialCount by adminViewModel.trialUsersCount.collectAsState()
    val expiredCount by adminViewModel.expiredUsersCount.collectAsState()

    val pendingRequests by adminViewModel.pendingPaymentRequests.collectAsState()
    val shopOwners by adminViewModel.shopOwners.collectAsState()
    val appSettings by adminViewModel.appSettings.collectAsState()
    val statusMsg by adminViewModel.statusMessage.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    val context = LocalContext.current

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            adminViewModel.clearStatusMessage()
        }
    }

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
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("DukanPOS Super Admin", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimaryLight)
                            Text("Platform Management Console", fontSize = 11.sp, color = TextMutedLight)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onLogoutClicked) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = DangerRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceLight)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLight)
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Gradient Revenue Card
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
                        .padding(18.dp)
                ) {
                    Column {
                        Text("Platform Monthly Revenue", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Text(formatRupee(totalRevenue), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.25f))
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Registered Shops", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                                Text("$totalShops", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Column {
                                Text("Active Subscriptions", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                                Text("$activeSubs", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Column {
                                Text("Active Trials", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                                Text("$trialCount", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Column {
                                Text("Expired", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                                Text("$expiredCount", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Navigation Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = SurfaceLight,
                contentColor = PurplePrimary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Pending (${pendingRequests.size})", fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("All Shops ($totalShops)", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("App Config", fontWeight = FontWeight.SemiBold) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> PendingRequestsTab(pendingRequests, adminViewModel)
                1 -> AllShopsTab(shopOwners, adminViewModel)
                2 -> AdminSettingsTab(appSettings, adminViewModel)
            }
        }
    }
}

@Composable
fun PendingRequestsTab(requests: List<PaymentRequest>, adminViewModel: AdminViewModel) {
    if (requests.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("No pending payment verification requests", color = TextMutedLight, fontWeight = FontWeight.Medium)
            }
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(requests) { req ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(req.shopName, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimaryLight)
                                Text("Owner: ${req.shopOwnerName} • ${req.email}", fontSize = 12.sp, color = TextMutedLight)
                            }
                            Surface(color = WarningAmberLight, shape = RoundedCornerShape(8.dp)) {
                                Text("Rs. ${req.amount.toInt()} (${req.plan.uppercase()})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarningAmber, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text("Transaction Ref ID: ${req.referenceId}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
                        Text("Requested: ${formatDate(req.requestedAt)}", fontSize = 11.sp, color = TextMutedLight)

                        if (req.screenshotBase64.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val bitmap = remember(req.screenshotBase64) {
                                try {
                                    val bytes = Base64.decode(req.screenshotBase64, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                } catch (e: Exception) {
                                    null
                                }
                            }

                            bitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Payment Screenshot",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { adminViewModel.approvePayment(req) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Approve")
                            }

                            Button(
                                onClick = { adminViewModel.rejectPayment(req.requestId) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AllShopsTab(shops: List<User>, adminViewModel: AdminViewModel) {
    var searchQuery by remember { mutableStateOf("") }

    val filtered = shops.filter {
        it.shopName.contains(searchQuery, ignoreCase = true) ||
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.email.contains(searchQuery, ignoreCase = true)
    }

    Column {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search shop name, owner or email...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PurplePrimary) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            textStyle = DukanInputDefaults.inputTextStyle,
            colors = DukanInputDefaults.outlinedTextFieldColors(
                focusedBorderColor = PurplePrimary,
                focusedLabelColor = PurplePrimary
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered) { shop ->
                val isExpired = shop.subscriptionEndDate <= System.currentTimeMillis()

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(shop.shopName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimaryLight)
                            Text("Owner: ${shop.name} • ${shop.email}", fontSize = 12.sp, color = TextMutedLight)
                            Text("Role: ${shop.role} • Registered: ${formatDate(shop.createdAt)}", fontSize = 11.sp, color = TextMutedLight)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                color = if (!isExpired) SuccessGreenLight else DangerRedLight,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (!isExpired) "ACTIVE" else "EXPIRED",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isExpired) SuccessGreen else DangerRed,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Row {
                                IconButton(onClick = { adminViewModel.extendSubscription(shop.uid, 30) }) {
                                    Icon(Icons.Default.AddCircle, contentDescription = "+30 Days", tint = SuccessGreen)
                                }
                                IconButton(onClick = { adminViewModel.cancelSubscription(shop.uid) }) {
                                    Icon(Icons.Default.Block, contentDescription = "Cancel", tint = DangerRed)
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
fun AdminSettingsTab(settings: AppSettings, adminViewModel: AdminViewModel) {
    var jNumber by remember(settings) { mutableStateOf(settings.jazzCashNumber) }
    var jTitle by remember(settings) { mutableStateOf(settings.jazzCashAccountTitle) }
    var eNumber by remember(settings) { mutableStateOf(settings.easypaisaNumber) }
    var eTitle by remember(settings) { mutableStateOf(settings.easypaisaAccountTitle) }
    var mPrice by remember(settings) { mutableStateOf(if (settings.monthlyPrice.isNaN() || settings.monthlyPrice.isInfinite()) "500" else settings.monthlyPrice.toInt().toString()) }
    var yPrice by remember(settings) { mutableStateOf(if (settings.yearlyPrice.isNaN() || settings.yearlyPrice.isInfinite()) "5000" else settings.yearlyPrice.toInt().toString()) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Payment Accounts & Pricing Configuration", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimaryLight)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLight)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("JazzCash Account Details", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PurplePrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = jNumber,
                        onValueChange = { jNumber = it },
                        label = { Text("JazzCash Mobile #") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        textStyle = DukanInputDefaults.inputTextStyle,
                        colors = DukanInputDefaults.outlinedTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = jTitle,
                        onValueChange = { jTitle = it },
                        label = { Text("JazzCash Account Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        textStyle = DukanInputDefaults.inputTextStyle,
                        colors = DukanInputDefaults.outlinedTextFieldColors()
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLight)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Easypaisa Account Details", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PurplePrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = eNumber,
                        onValueChange = { eNumber = it },
                        label = { Text("Easypaisa Mobile #") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        textStyle = DukanInputDefaults.inputTextStyle,
                        colors = DukanInputDefaults.outlinedTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = eTitle,
                        onValueChange = { eTitle = it },
                        label = { Text("Easypaisa Account Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        textStyle = DukanInputDefaults.inputTextStyle,
                        colors = DukanInputDefaults.outlinedTextFieldColors()
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLight)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Subscription Pricing (PKR)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PurplePrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mPrice,
                        onValueChange = { mPrice = it },
                        label = { Text("Monthly Price (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        textStyle = DukanInputDefaults.inputTextStyle,
                        colors = DukanInputDefaults.outlinedTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = yPrice,
                        onValueChange = { yPrice = it },
                        label = { Text("Yearly Price (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        textStyle = DukanInputDefaults.inputTextStyle,
                        colors = DukanInputDefaults.outlinedTextFieldColors()
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    val updated = settings.copy(
                        jazzCashNumber = jNumber.trim(),
                        jazzCashAccountTitle = jTitle.trim(),
                        easypaisaNumber = eNumber.trim(),
                        easypaisaAccountTitle = eTitle.trim(),
                        monthlyPrice = mPrice.toDoubleOrNull() ?: 500.0,
                        yearlyPrice = yPrice.toDoubleOrNull() ?: 5000.0
                    )
                    adminViewModel.updateSettings(updated)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Configuration", fontWeight = FontWeight.Bold)
            }
        }
    }
}
