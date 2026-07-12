package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Bank
import com.example.data.model.Customer
import com.example.data.model.VisitRecord
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.RecoveryViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecoveryAppShell(
    viewModel: RecoveryViewModel,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    // Show dynamic messages
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = "RecoveryHub Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "RecoveryHub CRM",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Universal Debt Recovery Agent System",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { onToggleDarkTheme(!isDarkTheme) }) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle Theme"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            BottomNavigationBar(
                currentScreen = currentScreen,
                onNavigate = { screen -> viewModel.navigateTo(screen) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "ScreenTransition"
            ) { screen ->
                when (screen) {
                    AppScreen.Dashboard -> DashboardScreen(viewModel)
                    AppScreen.Cases -> CasesScreen(viewModel)
                    AppScreen.Import -> ImportScreen(viewModel)
                    AppScreen.Reports -> ReportsScreen(viewModel)
                    AppScreen.Followups -> FollowupsScreen(viewModel)
                    AppScreen.Settings -> SettingsScreen(viewModel, isDarkTheme, onToggleDarkTheme)
                    AppScreen.CustomerDetail -> CustomerDetailScreen(viewModel)
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        NavigationBarItem(
            selected = currentScreen == AppScreen.Dashboard,
            onClick = { onNavigate(AppScreen.Dashboard) },
            label = { Text("Dashboard", fontSize = 11.sp) },
            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") }
        )
        NavigationBarItem(
            selected = currentScreen == AppScreen.Cases || currentScreen == AppScreen.CustomerDetail,
            onClick = { onNavigate(AppScreen.Cases) },
            label = { Text("Cases", fontSize = 11.sp) },
            icon = { Icon(Icons.Default.People, contentDescription = "Cases") }
        )
        NavigationBarItem(
            selected = currentScreen == AppScreen.Import,
            onClick = { onNavigate(AppScreen.Import) },
            label = { Text("Import", fontSize = 11.sp) },
            icon = { Icon(Icons.Default.CloudUpload, contentDescription = "Import") }
        )
        NavigationBarItem(
            selected = currentScreen == AppScreen.Reports,
            onClick = { onNavigate(AppScreen.Reports) },
            label = { Text("Reports", fontSize = 11.sp) },
            icon = { Icon(Icons.Default.BarChart, contentDescription = "Reports") }
        )
        NavigationBarItem(
            selected = currentScreen == AppScreen.Followups,
            onClick = { onNavigate(AppScreen.Followups) },
            label = { Text("Followups", fontSize = 11.sp) },
            icon = { Icon(Icons.Default.Notifications, contentDescription = "Followups") }
        )
    }
}

// ==========================================
// 1. DASHBOARD SCREEN
// ==========================================
@Composable
fun DashboardScreen(viewModel: RecoveryViewModel) {
    val customers by viewModel.filteredCustomers.collectAsStateWithLifecycle()
    val banks by viewModel.banks.collectAsStateWithLifecycle()

    val totalCases = customers.size
    val totalOutstanding = customers.sumOf { it.outstanding }
    val paidCount = customers.count { it.status == "Paid" }
    val ptpCount = customers.count { it.status == "PTP" }
    val pendingCount = customers.count { it.status == "Pending" }
    val notContactableCount = customers.count { it.status == "Not Contactable" || it.status == "Wrong Number" }

    // Analytics today
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayStr = sdf.format(Date())

    val todayCollection = customers.sumOf { customer ->
        val history = viewModel.getHistoryList(customer.historyJson)
        history.filter { it.date.startsWith(todayStr) }.sumOf { it.collection }
    }

    val todayVisits = customers.sumOf { customer ->
        val history = viewModel.getHistoryList(customer.historyJson)
        history.count { it.date.startsWith(todayStr) }
    }

    // Achievements calculations
    val posTarget by viewModel.posTarget.collectAsStateWithLifecycle()
    val caseTarget by viewModel.caseTarget.collectAsStateWithLifecycle()

    val resolvedPOS = customers.filter { it.status == "Paid" }.sumOf { it.outstanding }
    val posAchievementPercent = if (totalOutstanding > 0) (resolvedPOS / totalOutstanding * 100) else 0.0
    val caseAchievementPercent = if (totalCases > 0) ((paidCount + ptpCount).toDouble() / totalCases * 100) else 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Welcome Back, Agent",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Here's your live collection statistics for this month.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // Stats Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        title = "Total Cases",
                        value = totalCases.toString(),
                        subtitle = "Imported",
                        icon = Icons.Default.People,
                        color = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.filterStatus.value = ""
                            viewModel.navigateTo(AppScreen.Cases)
                        }
                    )
                    StatCard(
                        title = "Outstanding POS",
                        value = "₹${totalOutstanding.toInt()}",
                        subtitle = "Debt target",
                        icon = Icons.Default.TrendingUp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppScreen.Cases) }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        title = "🟢 Paid Cases",
                        value = paidCount.toString(),
                        subtitle = "Resolved",
                        icon = Icons.Default.CheckCircle,
                        color = ColorPaid,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.filterStatus.value = "Paid"
                            viewModel.navigateTo(AppScreen.Cases)
                        }
                    )
                    StatCard(
                        title = "🔵 PTP Cases",
                        value = ptpCount.toString(),
                        subtitle = "Promise to Pay",
                        icon = Icons.Default.Notifications,
                        color = ColorPtp,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.filterStatus.value = "PTP"
                            viewModel.navigateTo(AppScreen.Cases)
                        }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        title = "🟡 Pending",
                        value = pendingCount.toString(),
                        subtitle = "To visit",
                        icon = Icons.Default.Warning,
                        color = ColorPending,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.filterStatus.value = "Pending"
                            viewModel.navigateTo(AppScreen.Cases)
                        }
                    )
                    StatCard(
                        title = "💵 Today Collection",
                        value = "₹${todayCollection.toInt()}",
                        subtitle = "$todayVisits visits logged today",
                        icon = Icons.Default.AttachMoney,
                        color = ColorPaid,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppScreen.Reports) }
                    )
                }
            }
        }

        // Performance targets Section
        item {
            var showTargetDialog by remember { mutableStateOf(false) }

            if (showTargetDialog) {
                var tempPosTarget by remember { mutableStateOf(posTarget.toInt().toString()) }
                var tempCaseTarget by remember { mutableStateOf(caseTarget.toInt().toString()) }
                var errorMessage by remember { mutableStateOf("") }

                AlertDialog(
                    onDismissRequest = { showTargetDialog = false },
                    title = {
                        Text("🎯 Set Performance Targets")
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "Enter target percentages manually (0 to 100):",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            
                            OutlinedTextField(
                                value = tempPosTarget,
                                onValueChange = { 
                                    tempPosTarget = it
                                    errorMessage = ""
                                },
                                label = { Text("POS Recovery Target (%)") },
                                placeholder = { Text("e.g. 82") },
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = tempCaseTarget,
                                onValueChange = { 
                                    tempCaseTarget = it
                                    errorMessage = ""
                                },
                                label = { Text("Case Resolution Target (%)") },
                                placeholder = { Text("e.g. 82") },
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            if (errorMessage.isNotEmpty()) {
                                Text(
                                    text = errorMessage,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val posVal = tempPosTarget.trim().toDoubleOrNull()
                                val caseVal = tempCaseTarget.trim().toDoubleOrNull()
                                if (posVal != null && posVal in 0.0..100.0 && caseVal != null && caseVal in 0.0..100.0) {
                                    viewModel.posTarget.value = posVal
                                    viewModel.caseTarget.value = caseVal
                                    showTargetDialog = false
                                } else {
                                    errorMessage = "Please enter valid numbers between 0 and 100"
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save Targets")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showTargetDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showTargetDialog = true }
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🏆 Performance Target & Achievement",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "✍️ Edit Targets",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "POS Recovery Progress (Target: ${posTarget.toInt()}%)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (posAchievementPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = if (posAchievementPercent >= posTarget) ColorPaid else ColorPending,
                        trackColor = MaterialTheme.colorScheme.background
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${String.format("%.1f", posAchievementPercent)}% Achieved",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (posAchievementPercent >= posTarget) ColorPaid else ColorPending,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Case Resolution Progress (Target: ${caseTarget.toInt()}%)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (caseAchievementPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = if (caseAchievementPercent >= caseTarget) ColorPaid else ColorPtp,
                        trackColor = MaterialTheme.colorScheme.background
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${String.format("%.1f", caseAchievementPercent)}% Resolved/PTP",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (caseAchievementPercent >= caseTarget) ColorPaid else ColorPtp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Bank wise breakdowns
        item {
            Text(
                text = "🏦 Bank-wise Performance (Click to view)",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        val bankGroups = customers.groupBy { it.bank }
        if (bankGroups.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No Bank data loaded. Go to Import to upload your excel CSV sheet.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(bankGroups.keys.toList()) { bankName ->
                val bankCustomers = bankGroups[bankName] ?: emptyList()
                val bankTotalOutstanding = bankCustomers.sumOf { it.outstanding }
                val bankResolvedPOS = bankCustomers.filter { it.status == "Paid" }.sumOf { it.outstanding }
                val bankPosProgress = if (bankTotalOutstanding > 0) (bankResolvedPOS / bankTotalOutstanding * 100) else 0.0

                val bankPaid = bankCustomers.count { it.status == "Paid" }
                val bankPtp = bankCustomers.count { it.status == "PTP" }
                val bankTotalCount = bankCustomers.size
                val bankCaseProgress = if (bankTotalCount > 0) ((bankPaid + bankPtp).toDouble() / bankTotalCount * 100) else 0.0

                val bankColor = when (bankName.uppercase()) {
                    "HDFC" -> Color(0xFF1D4ED8)
                    "SBI" -> Color(0xFFEA580C)
                    "ICICI" -> Color(0xFFB45309)
                    else -> MaterialTheme.colorScheme.primary
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.filterBank.value = bankName
                            viewModel.navigateTo(AppScreen.Cases)
                        },
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bankColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = bankName.take(1).uppercase(),
                                color = bankColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = bankName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                                    Text("$bankTotalCount cases", color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Outstanding POS: ₹${bankTotalOutstanding.toInt()}", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                            Text("Total Cases: $bankTotalCount (Resolved: $bankPaid)", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                            
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // POS Recovery Progress Bar
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "📈 POS Wise",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${bankPosProgress.toInt()}%",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ColorPaid
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (bankPosProgress / 100.0).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape),
                                        color = ColorPaid,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }

                                // Case Resolution Progress Bar
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "🎯 Case Wise",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${bankCaseProgress.toInt()}%",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ColorPtp
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (bankCaseProgress / 100.0).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape),
                                        color = ColorPtp,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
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

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, if (containerColor == MaterialTheme.colorScheme.surface) MaterialTheme.colorScheme.outlineVariant else Color.Transparent),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (containerColor == MaterialTheme.colorScheme.surface) MaterialTheme.colorScheme.secondary else contentColor.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    letterSpacing = 0.5.sp
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (containerColor == MaterialTheme.colorScheme.surface) color.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (containerColor == MaterialTheme.colorScheme.surface) color else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = if (containerColor == MaterialTheme.colorScheme.surface) MaterialTheme.colorScheme.secondary else contentColor.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==========================================
// 2. CASES SCREEN (CUSTOMER LIST)
// ==========================================
@Composable
fun CasesScreen(viewModel: RecoveryViewModel) {
    val customers by viewModel.filteredCustomers.collectAsStateWithLifecycle()
    val rawCustomers by viewModel.filteredCustomers.collectAsStateWithLifecycle() // just dummy for count

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    var searchInput by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }

    // VM Filter states
    val activeBank by viewModel.filterBank.collectAsStateWithLifecycle()
    val activePincode by viewModel.filterPincode.collectAsStateWithLifecycle()
    val activeBucket by viewModel.filterBucket.collectAsStateWithLifecycle()
    val activeStatus by viewModel.filterStatus.collectAsStateWithLifecycle()

    val banks by viewModel.banks.collectAsStateWithLifecycle()
    val pincodes by viewModel.allPincodes.collectAsStateWithLifecycle()
    val buckets by viewModel.allBuckets.collectAsStateWithLifecycle()

    LaunchedEffect(searchInput) {
        viewModel.searchQuery.value = searchInput
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search & Filter header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchInput,
                onValueChange = { searchInput = it },
                placeholder = { Text("Search customer, mobile, loan...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { showFilters = !showFilters },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (showFilters) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.Default.FilterList, contentDescription = "Toggle Filters")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Horizontal Bank-wise Quick Select Tabs/Chips to separate lists
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                val isSelected = activeBank.isBlank()
                Surface(
                    onClick = { viewModel.filterBank.value = "" },
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.height(38.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AllInclusive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "All Banks",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            items(banks) { bank ->
                val isSelected = activeBank == bank.name
                val bankColor = when (bank.name.uppercase()) {
                    "HDFC" -> Color(0xFF1D4ED8)
                    "SBI" -> Color(0xFFEA580C)
                    "ICICI" -> Color(0xFFB45309)
                    else -> MaterialTheme.colorScheme.primary
                }

                Surface(
                    onClick = { viewModel.filterBank.value = bank.name },
                    color = if (isSelected) bankColor else MaterialTheme.colorScheme.surface,
                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.height(38.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = bank.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Expanded filter panel
        if (showFilters) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Filter Options", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Bank Filter dropdown
                        Box(modifier = Modifier.weight(1f)) {
                            var bankExpanded by remember { mutableStateOf(false) }
                            Button(
                                onClick = { bankExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                            ) {
                                Text(if (activeBank.isBlank()) "🏦 All Banks" else "🏦 $activeBank", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                            }
                            DropdownMenu(expanded = bankExpanded, onDismissRequest = { bankExpanded = false }) {
                                DropdownMenuItem(text = { Text("All Banks") }, onClick = { viewModel.filterBank.value = ""; bankExpanded = false })
                                banks.forEach { bank ->
                                    DropdownMenuItem(text = { Text(bank.name) }, onClick = { viewModel.filterBank.value = bank.name; bankExpanded = false })
                                }
                            }
                        }

                        // Pincode filter dropdown
                        Box(modifier = Modifier.weight(1f)) {
                            var pinExpanded by remember { mutableStateOf(false) }
                            Button(
                                onClick = { pinExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                            ) {
                                Text(if (activePincode.isBlank()) "📍 All Pins" else "📍 $activePincode", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                            }
                            DropdownMenu(expanded = pinExpanded, onDismissRequest = { pinExpanded = false }) {
                                DropdownMenuItem(text = { Text("All Pincodes") }, onClick = { viewModel.filterPincode.value = ""; pinExpanded = false })
                                pincodes.forEach { pin ->
                                    DropdownMenuItem(text = { Text(pin) }, onClick = { viewModel.filterPincode.value = pin; pinExpanded = false })
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Bucket Filter
                        Box(modifier = Modifier.weight(1f)) {
                            var bucketExpanded by remember { mutableStateOf(false) }
                            Button(
                                onClick = { bucketExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                            ) {
                                Text(if (activeBucket.isBlank()) "📂 All Buckets" else "📂 $activeBucket", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                            }
                            DropdownMenu(expanded = bucketExpanded, onDismissRequest = { bucketExpanded = false }) {
                                DropdownMenuItem(text = { Text("All Buckets") }, onClick = { viewModel.filterBucket.value = ""; bucketExpanded = false })
                                buckets.forEach { buck ->
                                    DropdownMenuItem(text = { Text(buck) }, onClick = { viewModel.filterBucket.value = buck; bucketExpanded = false })
                                }
                            }
                        }

                        // Status Filter
                        Box(modifier = Modifier.weight(1f)) {
                            var statusExpanded by remember { mutableStateOf(false) }
                            Button(
                                onClick = { statusExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                            ) {
                                Text(if (activeStatus.isBlank()) "📌 All Status" else "📌 $activeStatus", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                            }
                            DropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
                                DropdownMenuItem(text = { Text("All Status") }, onClick = { viewModel.filterStatus.value = ""; statusExpanded = false })
                                listOf("Pending", "PTP", "Paid", "Not Contactable", "Wrong Number", "Refuse to Pay", "Remaining").forEach { stat ->
                                    DropdownMenuItem(text = { Text(stat) }, onClick = { viewModel.filterStatus.value = stat; statusExpanded = false })
                                }
                            }
                        }
                    }

                    // Clear Filters
                    Button(
                        onClick = {
                            viewModel.filterBank.value = ""
                            viewModel.filterPincode.value = ""
                            viewModel.filterBucket.value = ""
                            viewModel.filterStatus.value = ""
                            searchInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear All Filters", fontSize = 12.sp)
                    }
                }
            }
        }

        val totalFilteredCases = customers.size
        val totalFilteredOutstanding = customers.sumOf { it.outstanding }
        val filteredPaidCount = customers.count { it.status == "Paid" }
        val filteredPtpCount = customers.count { it.status == "PTP" }
        val posTarget by viewModel.posTarget.collectAsStateWithLifecycle()
        val caseTarget by viewModel.caseTarget.collectAsStateWithLifecycle()
        val filteredResolvedPOS = customers.filter { it.status == "Paid" }.sumOf { it.outstanding }
        val filteredPosAchievementPercent = if (totalFilteredOutstanding > 0) (filteredResolvedPOS / totalFilteredOutstanding * 100) else 0.0
        val filteredCaseAchievementPercent = if (totalFilteredCases > 0) ((filteredPaidCount + filteredPtpCount).toDouble() / totalFilteredCases * 100) else 0.0

        if (customers.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚡ Filtered List Achievement",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Badge(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                text = "Outstanding: ₹${totalFilteredOutstanding.toInt()}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // POS achievement
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "POS Recovery",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${filteredPosAchievementPercent.toInt()}% / ${posTarget.toInt()}%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (filteredPosAchievementPercent >= posTarget) ColorPaid else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (filteredPosAchievementPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = if (filteredPosAchievementPercent >= posTarget) ColorPaid else ColorPending,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                            )
                        }

                        // Case resolution achievement
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Resolution",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${filteredCaseAchievementPercent.toInt()}% / ${caseTarget.toInt()}%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (filteredCaseAchievementPercent >= caseTarget) ColorPaid else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (filteredCaseAchievementPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = if (filteredCaseAchievementPercent >= caseTarget) ColorPaid else ColorPtp,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Cases Header info
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Showing ${customers.size} Cases",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (customers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No customers found. Try importing a file or checking your filters.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(customers) { customer ->
                    CustomerItemCard(
                        customer = customer,
                        onDetails = { viewModel.navigateTo(AppScreen.CustomerDetail, customer) },
                        onCall = { callCustomerPhone(context, customer.mobile) },
                        onWhatsApp = { openWhatsAppChat(context, customer.mobile) },
                        onMap = { openMapSearch(context, customer.address) },
                        onCopy = {
                            val details = """
                                👤 Name: ${customer.customerName}
                                🏦 Bank: ${customer.bank}
                                🆔 Loan No: ${customer.loanNo}
                                💰 POS: ₹${customer.outstanding}
                                🎯 STAB: ₹${customer.stab}
                                📞 Mobile: ${customer.mobile}
                                📍 Pincode: ${customer.pincode}
                            """.trimIndent()
                            clipboardManager.setText(AnnotatedString(details))
                            Toast.makeText(context, "Details copied!", Toast.LENGTH_SHORT).show()
                        },
                        onDelete = { viewModel.deleteCustomer(customer) }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerItemCard(
    customer: Customer,
    onDetails: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onMap: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Customer?") },
            text = { Text("Are you sure you want to delete '${customer.customerName}' (Loan No: ${customer.loanNo})? This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    showDeleteConfirm = false
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onDetails() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Name & Status Badge
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.customerName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "🏦 ${customer.bank}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                // Status Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when (customer.status) {
                                "Paid" -> ColorPaid.copy(alpha = 0.15f)
                                "PTP" -> ColorPtp.copy(alpha = 0.15f)
                                "Pending" -> ColorPending.copy(alpha = 0.15f)
                                "Wrong Number" -> ColorWrongNumber.copy(alpha = 0.15f)
                                "Not Contactable" -> ColorNotContactable.copy(alpha = 0.15f)
                                "Refuse to Pay" -> ColorRefuseToPay.copy(alpha = 0.15f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = customer.status,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = when (customer.status) {
                            "Paid" -> ColorPaid
                            "PTP" -> ColorPtp
                            "Pending" -> ColorPending
                            "Wrong Number" -> ColorWrongNumber
                            "Not Contactable" -> ColorNotContactable
                            "Refuse to Pay" -> ColorRefuseToPay
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Details
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("🆔 Loan No: ${customer.loanNo}", fontSize = 13.sp)
                    Text("💰 POS: ₹${customer.outstanding.toInt()}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("🎯 STAB: ₹${customer.stab.toInt()}", fontSize = 13.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("📂 Bucket: ${customer.bucket.ifBlank { "N/A" }}", fontSize = 13.sp)
                    Text("📍 Pincode: ${customer.pincode.ifBlank { "N/A" }}", fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Field Quick Actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onCall,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = ColorPaid.copy(alpha = 0.1f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.Call, contentDescription = "Call", tint = ColorPaid, modifier = Modifier.size(18.dp))
                }

                IconButton(
                    onClick = onWhatsApp,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = ColorPtp.copy(alpha = 0.1f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.Message, contentDescription = "WhatsApp", tint = ColorPtp, modifier = Modifier.size(18.dp))
                }

                IconButton(
                    onClick = onMap,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = ColorRefuseToPay.copy(alpha = 0.1f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.Map, contentDescription = "Maps", tint = ColorRefuseToPay, modifier = Modifier.size(18.dp))
                }

                IconButton(
                    onClick = onCopy,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = { showDeleteConfirm = true },
                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

// ==========================================
// 3. IMPORT EXCEL / CSV SCREEN
// ==========================================
@Composable
fun ImportScreen(viewModel: RecoveryViewModel) {
    val context = LocalContext.current
    val banks by viewModel.banks.collectAsStateWithLifecycle()
    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()

    var selectedBankName by remember { mutableStateOf("") }
    var newBankInput by remember { mutableStateOf("") }

    // Set default bank if available
    LaunchedEffect(banks) {
        if (selectedBankName.isEmpty() && banks.isNotEmpty()) {
            selectedBankName = banks.first().name
        }
    }

    // CSV File launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            if (selectedBankName.isNotBlank()) {
                viewModel.importCsvFile(context, it, selectedBankName)
            } else {
                Toast.makeText(context, "Please select or add a bank first!", Toast.LENGTH_LONG).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "📥 Import Monthly Bank Sheets",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Add banks, import monthly excel spreadsheets (converted to standard CSV format), or load mock cases instantly.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // Bank management section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Select Bank", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    var bankDropdownExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { bankDropdownExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                        ) {
                            Text(selectedBankName.ifBlank { "Choose Bank" })
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }

                        DropdownMenu(
                            expanded = bankDropdownExpanded,
                            onDismissRequest = { bankDropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            banks.forEach { bank ->
                                DropdownMenuItem(
                                    text = { Text(bank.name) },
                                    onClick = {
                                        selectedBankName = bank.name
                                        bankDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Delete bank and its data
                    if (selectedBankName.isNotBlank()) {
                        var showBankDeleteConfirm by remember { mutableStateOf(false) }

                        if (showBankDeleteConfirm) {
                            AlertDialog(
                                onDismissRequest = { showBankDeleteConfirm = false },
                                title = { Text("Delete Bank & All Its Cases?") },
                                text = { Text("Warning: Deleting bank '$selectedBankName' will permanently erase all customers and visit logs under this bank. This cannot be undone!") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        viewModel.deleteBankAndCustomers(selectedBankName)
                                        selectedBankName = ""
                                        showBankDeleteConfirm = false
                                    }) {
                                        Text("Delete Permanently", color = MaterialTheme.colorScheme.error)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showBankDeleteConfirm = false }) {
                                        Text("Cancel")
                                    }
                                }
                            )
                        }

                        Button(
                            onClick = { showBankDeleteConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete '$selectedBankName' & Customer Data")
                        }
                    }
                }
            }
        }

        // Add dynamic Bank
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("➕ Add New Bank Partner", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newBankInput,
                            onValueChange = { newBankInput = it },
                            placeholder = { Text("E.g. HDFC Bank, SBI") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newBankInput.trim().isNotBlank()) {
                                    viewModel.addNewBank(newBankInput)
                                    selectedBankName = newBankInput.trim()
                                    newBankInput = ""
                                }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        }

        // CSV Upload / Mock Data Loading
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("📦 Import Options", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    Button(
                        onClick = { filePickerLauncher.launch("text/comma-separated-values") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Select CSV File for '$selectedBankName'")
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = "💡 How to import from Excel on Mobile:\n" +
                                "1. Open your Bank Excel sheet in Microsoft Excel or Google Sheets on your phone.\n" +
                                "2. Export/Save As '.csv' (Comma Separated Values) format.\n" +
                                "3. Click the button above to import the '.csv' file. Make sure columns like 'Customer Name', 'Mobile', and 'Loan No' are present.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        lineHeight = 16.sp
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text("No file? Test the CRM instantly in Hindi/English!", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Button(
                        onClick = { viewModel.loadSampleCases() },
                        colors = ButtonDefaults.buttonColors(containerColor = ColorPaid, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load 5 Rich Demo Recovery Cases")
                    }
                }
            }
        }

        // Monthly sheets list with individual delete actions
        if (banks.isNotEmpty()) {
            item {
                Text(
                    text = "📂 Loaded Monthly Sheets & Partner Banks",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Manage and delete data of each monthly Excel sheet separately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            items(banks) { bank ->
                val bankCustomers = allCustomers.filter { it.bank == bank.name }
                val count = bankCustomers.size
                val totalOutstanding = bankCustomers.sumOf { it.outstanding }

                var showDeleteConfirmByBank by remember { mutableStateOf(false) }

                if (showDeleteConfirmByBank) {
                    AlertDialog(
                        onDismissRequest = { showDeleteConfirmByBank = false },
                        title = { Text("Delete ${bank.name} Sheet Data?") },
                        text = { Text("Are you sure you want to delete all $count records and visit history for '${bank.name}'? This action is permanent and cannot be undone.") },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.deleteBankAndCustomers(bank.name)
                                showDeleteConfirmByBank = false
                            }) {
                                Text("Delete Permanently", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteConfirmByBank = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🏦 ${bank.name}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Cases loaded: $count | Outstanding: ₹${totalOutstanding.toInt()}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        IconButton(
                            onClick = { showDeleteConfirmByBank = true },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete sheet data",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 4. REPORTS SCREEN
// ==========================================
@Composable
fun ReportsScreen(viewModel: RecoveryViewModel) {
    val customers by viewModel.filteredCustomers.collectAsStateWithLifecycle()

    val totalCases = customers.size
    val totalOutstanding = customers.sumOf { it.outstanding }
    val paidCases = customers.count { it.status == "Paid" }
    val ptpCases = customers.count { it.status == "PTP" }
    val pendingCases = customers.count { it.status == "Pending" }
    val notContactableCases = customers.count { it.status == "Not Contactable" }
    val wrongNumberCases = customers.count { it.status == "Wrong Number" }
    val refuseToPayCases = customers.count { it.status == "Refuse to Pay" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "📊 Comprehensive Reports",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Analyze status summary breakdown and performance metrics across bank files.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // Summary Statistics Box
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Field Portfolio Summary", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    ReportRow("👥 Total Portfolio Cases", totalCases.toString())
                    ReportRow("💰 Total Outstanding POS", "₹${totalOutstanding.toInt()}")
                    ReportRow("🟢 Fully Paid Cases", paidCases.toString(), ColorPaid)
                    ReportRow("🔵 Promises to Pay (PTP)", ptpCases.toString(), ColorPtp)
                    ReportRow("🟡 Pending Visits", pendingCases.toString(), ColorPending)
                    ReportRow("⚫ Not Contactable", notContactableCases.toString(), ColorNotContactable)
                    ReportRow("🔴 Wrong Numbers", wrongNumberCases.toString(), ColorWrongNumber)
                    ReportRow("🚫 Refusal to Pay", refuseToPayCases.toString(), ColorRefuseToPay)
                }
            }
        }

        // Bank-wise Breakdown Table
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("🏦 Partner Bank Breakdown", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    val bankGroups = customers.groupBy { it.bank }
                    if (bankGroups.isEmpty()) {
                        Text("No partner data loaded.", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                    } else {
                        bankGroups.forEach { (bankName, list) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(bankName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Cases: ${list.size}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                                    Text("POS: ₹${list.sumOf { it.outstanding }.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportRow(label: String, value: String, color: Color = Color.Unspecified) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp)
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (color != Color.Unspecified) color else MaterialTheme.colorScheme.onSurface
        )
    }
}

// ==========================================
// 5. FOLLOWUPS SCREEN
// ==========================================
@Composable
fun FollowupsScreen(viewModel: RecoveryViewModel) {
    val context = LocalContext.current
    val customers by viewModel.filteredCustomers.collectAsStateWithLifecycle()

    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayStr = sdf.format(Date())

    // Filter customers having a valid followup or ptp date
    val activeFollowups = customers.filter {
        (it.followUpDate.isNotBlank() || it.ptpDate.isNotBlank()) && it.status != "Paid"
    }

    // Classify
    val todayList = activeFollowups.filter { it.followUpDate == todayStr || it.ptpDate == todayStr }
    val overdueList = activeFollowups.filter {
        (it.followUpDate.isNotBlank() && it.followUpDate < todayStr) ||
                (it.ptpDate.isNotBlank() && it.ptpDate < todayStr)
    }
    val upcomingList = activeFollowups.filter {
        (it.followUpDate.isNotBlank() && it.followUpDate > todayStr) ||
                (it.ptpDate.isNotBlank() && it.ptpDate > todayStr)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "🔔 Follow-up Center",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Track your today, overdue, and upcoming field visit promises.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // Counts Box
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                FollowStatCard("📅 Today", todayList.size.toString(), ColorPending, Modifier.weight(1f))
                FollowStatCard("⚠️ Overdue", overdueList.size.toString(), ColorWrongNumber, Modifier.weight(1f))
                FollowStatCard("⏳ Upcoming", upcomingList.size.toString(), ColorPtp, Modifier.weight(1f))
            }
        }

        // Active List
        if (activeFollowups.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No active followups or PTP dates saved. Log a customer feedback to set reminders.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.secondary)
                }
            }
        } else {
            item {
                Text("Reminders List", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            items(activeFollowups) { c ->
                val dateStr = c.ptpDate.ifBlank { c.followUpDate }
                val isOverdue = dateStr < todayStr
                val isToday = dateStr == todayStr

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(c.customerName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Badge(
                                containerColor = when {
                                    isOverdue -> ColorWrongNumber.copy(alpha = 0.15f)
                                    isToday -> ColorPending.copy(alpha = 0.15f)
                                    else -> ColorPtp.copy(alpha = 0.15f)
                                }
                            ) {
                                Text(
                                    text = when {
                                        isOverdue -> "Overdue"
                                        isToday -> "Today"
                                        else -> "Upcoming"
                                    },
                                    color = when {
                                        isOverdue -> ColorWrongNumber
                                        isToday -> ColorPending
                                        else -> ColorPtp
                                    },
                                    modifier = Modifier.padding(4.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text("🏦 Bank: ${c.bank}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                        Text("📅 Date: $dateStr", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        if (c.ptpAmount > 0) {
                            Text("💰 PTP Amount: ₹${c.ptpAmount.toInt()}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ColorPaid)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { callCustomerPhone(context, c.mobile) },
                                colors = ButtonDefaults.buttonColors(containerColor = ColorPaid),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Call", fontSize = 12.sp)
                            }

                            Button(
                                onClick = { openWhatsAppChat(context, c.mobile) },
                                colors = ButtonDefaults.buttonColors(containerColor = ColorPtp),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("WhatsApp", fontSize = 12.sp)
                            }

                            Button(
                                onClick = { viewModel.navigateTo(AppScreen.CustomerDetail, c) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Log Visit", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FollowStatCard(label: String, count: String, color: Color, modifier: Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(count, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

// ==========================================
// 6. SETTINGS SCREEN
// ==========================================
@Composable
fun SettingsScreen(
    viewModel: RecoveryViewModel,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val posTarget by viewModel.posTarget.collectAsStateWithLifecycle()
    val caseTarget by viewModel.caseTarget.collectAsStateWithLifecycle()

    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("⚠️ Factory Reset CRM Database?") },
            text = { Text("Warning: This will delete ALL imported banks, customer records, and visit histories from this device permanently. Ensure you have backup of your sheets!") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetDatabase()
                    showResetConfirm = false
                }) {
                    Text("Delete Everything", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "⚙️ CRM Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Configure your goals, themes, and local database storage.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // Night mode card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("🌙 Night Mode", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Toggle app dark slate theme", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { onToggleDarkTheme(it) }
                    )
                }
            }
        }

        // Goal configurations
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("🎯 Monthly Performance Targets", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    var posInputText by remember(posTarget) { mutableStateOf(posTarget.toInt().toString()) }
                    var caseInputText by remember(caseTarget) { mutableStateOf(caseTarget.toInt().toString()) }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Outstanding POS Recovery Goal: ${posTarget.toInt()}%", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Slider(
                                value = posTarget.toFloat(),
                                onValueChange = { 
                                    viewModel.posTarget.value = it.toDouble()
                                },
                                valueRange = 0f..100f,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = posInputText,
                                onValueChange = { newValue ->
                                    posInputText = newValue
                                    val doubleVal = newValue.toDoubleOrNull()
                                    if (doubleVal != null && doubleVal in 0.0..100.0) {
                                        viewModel.posTarget.value = doubleVal
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                                modifier = Modifier.width(72.dp),
                                shape = RoundedCornerShape(12.dp),
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Case Resolution Goal: ${caseTarget.toInt()}%", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Slider(
                                value = caseTarget.toFloat(),
                                onValueChange = { 
                                    viewModel.caseTarget.value = it.toDouble()
                                },
                                valueRange = 0f..100f,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = caseInputText,
                                onValueChange = { newValue ->
                                    caseInputText = newValue
                                    val doubleVal = newValue.toDoubleOrNull()
                                    if (doubleVal != null && doubleVal in 0.0..100.0) {
                                        viewModel.caseTarget.value = doubleVal
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                                modifier = Modifier.width(72.dp),
                                shape = RoundedCornerShape(12.dp),
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )
                        }
                    }
                }
            }
        }

        // Storage / Reset card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🗑️ Danger Zone", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.error)
                    Text("Erase local offline storage to start a new collection month.", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Factory Reset CRM Storage")
                    }
                }
            }
        }

        // About
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("RecoveryHub Universal CRM", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Version 2.8 • Native Kotlin Client", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("✅ Clean Architecture • ✅ Room Persistence", fontSize = 10.sp, color = ColorPaid, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ==========================================
// 7. CUSTOMER DETAIL SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(viewModel: RecoveryViewModel) {
    val customer by viewModel.selectedCustomer.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    if (customer == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No customer selected.")
        }
        return
    }

    val c = customer!!
    val history = viewModel.getHistoryList(c.historyJson)

    // Form inputs
    var selectedStatus by remember(c.loanNo) { mutableStateOf(c.status) }
    var collectionInput by remember(c.loanNo) { mutableStateOf("") }
    var ptpInput by remember(c.loanNo) { mutableStateOf("") }
    var ptpDateInput by remember(c.loanNo) { mutableStateOf("") }
    var followupDateInput by remember(c.loanNo) { mutableStateOf("") }
    var remarkInput by remember(c.loanNo) { mutableStateOf("") }
    var paymentDateInput by remember(c.loanNo) { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.navigateTo(AppScreen.Cases) }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Text("Back to Cases", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Profile Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(c.customerName, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                            Text("🏦 Bank: ${c.bank}", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when (selectedStatus) {
                                        "Paid" -> ColorPaid.copy(alpha = 0.15f)
                                        "PTP" -> ColorPtp.copy(alpha = 0.15f)
                                        "Pending" -> ColorPending.copy(alpha = 0.15f)
                                        "Wrong Number" -> ColorWrongNumber.copy(alpha = 0.15f)
                                        "Not Contactable" -> ColorNotContactable.copy(alpha = 0.15f)
                                        "Refuse to Pay" -> ColorRefuseToPay.copy(alpha = 0.15f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = selectedStatus,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = when (selectedStatus) {
                                    "Paid" -> ColorPaid
                                    "PTP" -> ColorPtp
                                    "Pending" -> ColorPending
                                    "Wrong Number" -> ColorWrongNumber
                                    "Not Contactable" -> ColorNotContactable
                                    "Refuse to Pay" -> ColorRefuseToPay
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("🆔 Loan No: ${c.loanNo}", fontSize = 14.sp)
                    Text("🏷️ Product: ${c.product.ifBlank { "N/A" }}", fontSize = 14.sp)
                    if (c.assetName.isNotBlank() || c.asset.isNotBlank()) {
                        Text("🚜 Asset: ${c.assetName.ifBlank { c.asset }}", fontSize = 14.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Financial summary grids
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FinancialBox("Outstanding POS", "₹${c.outstanding.toInt()}", ColorWrongNumber, Modifier.weight(1f))
                        FinancialBox("STAB Amount", "₹${c.stab.toInt()}", ColorPaid, Modifier.weight(1f))
                        FinancialBox("EMI amount", "₹${c.emi.toInt()}", ColorPtp, Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("📅 Due Date: ${c.dueDate.ifBlank { "N/A" }}", fontSize = 13.sp)
                    Text("📂 Current Bucket: ${c.bucket.ifBlank { "N/A" }}", fontSize = 13.sp)
                    Text("📍 Pincode: ${c.pincode.ifBlank { "N/A" }}", fontSize = 13.sp)
                    Text("🏡 Address: ${c.address.ifBlank { "N/A" }}", fontSize = 13.sp)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Field Operations Quick buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { callCustomerPhone(context, c.mobile) },
                            colors = ButtonDefaults.buttonColors(containerColor = ColorPaid),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call", fontSize = 13.sp)
                        }

                        Button(
                            onClick = { openWhatsAppChat(context, c.mobile) },
                            colors = ButtonDefaults.buttonColors(containerColor = ColorPtp),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp", fontSize = 13.sp)
                        }

                        Button(
                            onClick = { openMapSearch(context, c.address) },
                            colors = ButtonDefaults.buttonColors(containerColor = ColorRefuseToPay),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Map", fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Recovery / Feedback log form
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("📝 Log Field Feedback / Status", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                    // Dropdown status selection
                    var statusDropdownExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { statusDropdownExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                        ) {
                            Text("Status: $selectedStatus")
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }

                        DropdownMenu(expanded = statusDropdownExpanded, onDismissRequest = { statusDropdownExpanded = false }) {
                            listOf("Pending", "PTP", "Paid", "Not Contactable", "Wrong Number", "Refuse to Pay").forEach { stat ->
                                DropdownMenuItem(text = { Text(stat) }, onClick = { selectedStatus = stat; statusDropdownExpanded = false })
                            }
                        }
                    }

                    // Condition Inputs
                    when (selectedStatus) {
                        "Paid" -> {
                            OutlinedTextField(
                                value = collectionInput,
                                onValueChange = { collectionInput = it },
                                label = { Text("💰 Collection Amount Collected") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = paymentDateInput,
                                onValueChange = { paymentDateInput = it },
                                label = { Text("📅 Payment Date (YYYY-MM-DD)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                        "PTP" -> {
                            OutlinedTextField(
                                value = ptpInput,
                                onValueChange = { ptpInput = it },
                                label = { Text("💰 Promised Amount") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = ptpDateInput,
                                onValueChange = { ptpDateInput = it },
                                label = { Text("📅 Promise Date (YYYY-MM-DD)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                        "Pending", "Not Contactable" -> {
                            OutlinedTextField(
                                value = followupDateInput,
                                onValueChange = { followupDateInput = it },
                                label = { Text("📅 Next Follow-up Date (YYYY-MM-DD)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = remarkInput,
                        onValueChange = { remarkInput = it },
                        label = { Text("📝 Remission / Remark Notes") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = RoundedCornerShape(10.dp)
                    )

                    Button(
                        onClick = {
                            viewModel.saveRecoveryUpdate(
                                customer = c,
                                status = selectedStatus,
                                collectionAmount = collectionInput.toDoubleOrNull() ?: 0.0,
                                ptpAmount = ptpInput.toDoubleOrNull() ?: 0.0,
                                ptpDate = ptpDateInput,
                                followupDate = followupDateInput,
                                remark = remarkInput,
                                paymentDate = paymentDateInput
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ColorPaid),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Save Details & Sync History", color = Color.White)
                    }
                }
            }
        }

        // Visit history logs
        item {
            Text("📜 Field History Log (${history.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        if (history.isEmpty()) {
            item {
                Text("No visit history logged for this customer yet.", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
            }
        } else {
            items(history) { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(log.date, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                Text(log.status, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (log.collection > 0) {
                            Text("💰 Collected Amount: ₹${log.collection.toInt()}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ColorPaid)
                        }
                        if (log.ptpAmount > 0) {
                            Text("💰 PTP Promised: ₹${log.ptpAmount.toInt()} on ${log.ptpDate}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ColorPtp)
                        }
                        if (log.followupDate.isNotBlank()) {
                            Text("📅 Follow-up reminder: ${log.followupDate}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (log.remark.isNotBlank()) {
                            Text("📝 Remark: ${log.remark}", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FinancialBox(label: String, value: String, color: Color, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(8.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center)
        }
    }
}

// Intent action helpers
fun callCustomerPhone(context: Context, number: String) {
    if (number.isNotBlank()) {
        val u = number.replace(Regex("\\D"), "")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$u"))
        context.startActivity(intent)
    } else {
        Toast.makeText(context, "No phone number listed!", Toast.LENGTH_SHORT).show()
    }
}

fun openWhatsAppChat(context: Context, number: String) {
    if (number.isNotBlank()) {
        val u = number.replace(Regex("\\D"), "")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/91$u"))
        context.startActivity(intent)
    } else {
        Toast.makeText(context, "No phone number listed!", Toast.LENGTH_SHORT).show()
    }
}

fun openMapSearch(context: Context, address: String) {
    if (address.isNotBlank()) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(address)}"))
        context.startActivity(intent)
    } else {
        Toast.makeText(context, "No address listed for this customer!", Toast.LENGTH_SHORT).show()
    }
}
