package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AuraFinance
import com.example.model.AuraItem
import com.example.model.AuraRoadmapItem
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun AuraBusinessScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedSectionFilter by remember { mutableStateOf("ALL") }
    var editingItem by remember { mutableStateOf<AuraItem?>(null) }
    var showAddItem by remember { mutableStateOf(false) }
    var showAddFinance by remember { mutableStateOf(false) }
    var editingRoadmap by remember { mutableStateOf<AuraRoadmapItem?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<AuraItem?>(null) }
    var pendingDeleteFinance by remember { mutableStateOf<AuraFinance?>(null) }

    val totalRevenue = data.auraFinances.filter { it.kind == "REVENUE" }.sumOf { it.amount }
    val totalExpense = data.auraFinances.filter { it.kind == "EXPENSE" }.sumOf { it.amount }
    val netProfit = totalRevenue - totalExpense
    val goalTarget = 10000.0
    val goalPct = (totalRevenue / goalTarget).toFloat().coerceIn(0f, 1f)

    val sectionLabels = listOf(
        "ALL" to "All",
        "BUSINESS_IDEA" to "Business Ideas",
        "MARKET_RESEARCH" to "Market Research",
        "CUSTOMER_PROBLEM" to "Customer Problems",
        "PRODUCT" to "Products & Offers",
        "MARKETING_EXPERIMENT" to "Marketing",
        "AUTOMATION_WORKFLOW" to "Workflows",
        "CUSTOMER_FEEDBACK" to "Feedback",
        "MILESTONE" to "Milestones"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.padding(horizontal = SoftSpacing.lg, vertical = 8.dp)) {
            SoftSegmentedTabs(
                tabs = listOf("Lab & Ideas", "Roadmap", "AURA Finance"),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "aura_tab"
            )
        }

        when (selectedTab) {
            0 -> {
                val filtered = data.auraItems.filter {
                    selectedSectionFilter == "ALL" || it.section == selectedSectionFilter
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SoftSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SoftSectionHeader(
                            title = "AURA Business Lab",
                            subtitle = "Zero-investment experiments • Human-in-the-loop approval required",
                            scriptAccent = "aura studio",
                            action = {
                                Button(onClick = { showAddItem = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }
                        )
                    }

                    item {
                        BlushCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Monthly Goal: 10,000 EGP", style = MaterialTheme.typography.titleSmall)
                                Text("${totalRevenue.toInt()} EGP recorded", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(6.dp))
                            SoftProgressBar(progress = goalPct)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Honest validation: Idea -> Assumption -> Experiment -> Validated.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sectionLabels.forEach { (id, label) ->
                                BlushChip(label = label, selected = selectedSectionFilter == id, onClick = { selectedSectionFilter = id })
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            SoftEmptyState(
                                icon = Icons.Rounded.Storefront,
                                title = "Start an AURA experiment",
                                message = "Log business ideas, market research (Egyptian & International), customer problems, or digital products.",
                                actionLabel = "Add Item",
                                onAction = { showAddItem = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { item ->
                            JournalCard(onClick = { editingItem = item }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SoftBadgePill(
                                            label = item.validationStage,
                                            tone = if (item.validationStage == "VALIDATED") SoftBadgeTone.SAGE else SoftBadgeTone.LAVENDER
                                        )
                                        SoftBadgePill(label = item.targetMarket, tone = SoftBadgeTone.PEACH)
                                    }
                                    IconButton(onClick = { editingItem = item }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit AURA item")
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                if (item.details.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (item.approvedByHuman) "Approved by You" else "Pending Human Approval",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.approvedByHuman) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TextButton(onClick = {
                                        viewModel.saveAuraItem(item.id, item.copy(approvedByHuman = !item.approvedByHuman))
                                    }) {
                                        Text(if (item.approvedByHuman) "Revoke Approval" else "Approve Action")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SoftSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SoftSectionHeader(
                            title = "AURA Development Roadmap",
                            subtitle = "Dec 2026 – 2028+ • Fully editable"
                        )
                    }
                    items(data.auraRoadmap, key = { it.id }) { r ->
                        JournalCard(onClick = { editingRoadmap = r }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SoftCheckCircle(
                                    checked = r.completed,
                                    onToggle = { viewModel.saveAuraRoadmapItem(r.id, r.copy(completed = !r.completed)) }
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.timeframe, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(r.title, style = MaterialTheme.typography.titleSmall)
                                    if (r.details.isNotBlank()) {
                                        Text(r.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SoftSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SoftSectionHeader(
                            title = "AURA Business Finances",
                            subtitle = "Strictly separate from Personal Money Tracker",
                            action = {
                                Button(onClick = { showAddFinance = true }) { Text("+ Record") }
                            }
                        )
                    }
                    item {
                        BlushCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Revenue", style = MaterialTheme.typography.labelSmall)
                                    Text("${totalRevenue.toInt()} EGP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Expenses", style = MaterialTheme.typography.labelSmall)
                                    Text("${totalExpense.toInt()} EGP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Net", style = MaterialTheme.typography.labelSmall)
                                    Text("${netProfit.toInt()} EGP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (data.auraFinances.isEmpty()) {
                        item {
                            JournalCard {
                                Text("No real revenue or business expenses recorded yet. Starting budget is 0 EGP.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(data.auraFinances, key = { it.id }) { fin ->
                            JournalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            SoftBadgePill(
                                                label = fin.kind,
                                                tone = if (fin.kind == "REVENUE") SoftBadgeTone.SAGE else SoftBadgeTone.PEACH
                                            )
                                            Text(fin.description, style = MaterialTheme.typography.titleSmall)
                                        }
                                        Text(fin.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${fin.amount.toInt()} ${fin.currency}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        IconButton(onClick = { pendingDeleteFinance = fin }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete record")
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

    if (showAddItem || editingItem != null) {
        val target = editingItem
        var section by remember(target) { mutableStateOf(target?.section ?: "BUSINESS_IDEA") }
        var stage by remember(target) { mutableStateOf(target?.validationStage ?: "IDEA") }
        var title by remember(target) { mutableStateOf(target?.title ?: "") }
        var attempted by remember(target) { mutableStateOf(false) }
        var details by remember(target) { mutableStateOf(target?.details ?: "") }
        var market by remember(target) { mutableStateOf(target?.targetMarket ?: "Egyptian & International") }

        AlertDialog(
            onDismissRequest = { showAddItem = false; editingItem = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (target == null) "New AURA Record" else "Edit AURA Record", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Section", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sectionLabels.drop(1).forEach { (id, label) ->
                            BlushChip(label = label, selected = section == id, onClick = { section = id })
                        }
                    }
                    Text("Validation Status", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("IDEA", "ASSUMPTION", "EXPERIMENT", "VALIDATED").forEach { st ->
                            BlushChip(label = st, selected = stage == st, onClick = { stage = st })
                        }
                    }
                    SoftTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Title",
                        errorText = if (attempted && title.isBlank()) "Title is required" else null
                    )
                    SoftTextField(value = market, onValueChange = { market = it }, label = "Target Market (Egypt / International)")
                    SoftTextField(value = details, onValueChange = { details = it }, label = "Hypothesis, evidence, or workflow steps", singleLine = false, minLines = 3)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (target != null) {
                        TextButton(
                            onClick = { pendingDeleteItem = target },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Delete") }
                    }
                    Button(
                        onClick = {
                            attempted = true
                            if (title.isNotBlank()) {
                                viewModel.saveAuraItem(
                                    target?.id,
                                    AuraItem(
                                        section = section,
                                        validationStage = stage,
                                        title = title,
                                        details = details,
                                        targetMarket = market,
                                        requiresApproval = true,
                                        approvedByHuman = target?.approvedByHuman ?: false
                                    )
                                )
                                showAddItem = false
                                editingItem = null
                            }
                        }
                    ) { Text("Save") }
                }
            },
            dismissButton = { TextButton(onClick = { showAddItem = false; editingItem = null }) { Text("Cancel") } }
        )
    }

    if (showAddFinance) {
        var kind by remember { mutableStateOf("REVENUE") }
        var amountStr by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var attempted by remember { mutableStateOf(false) }
        val amt = amountStr.toDoubleOrNull()

        AlertDialog(
            onDismissRequest = { showAddFinance = false },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Log AURA Business Entry", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BlushChip(label = "REVENUE", selected = kind == "REVENUE", onClick = { kind = "REVENUE" })
                        BlushChip(label = "EXPENSE", selected = kind == "EXPENSE", onClick = { kind = "EXPENSE" })
                    }
                    SoftTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = "Amount (EGP)",
                        errorText = if (attempted && (amt == null || amt < 0.0)) "Enter an amount >= 0" else null
                    )
                    SoftTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = "Product / Expense description",
                        errorText = if (attempted && desc.isBlank()) "Description is required" else null
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        attempted = true
                        if (amt != null && amt >= 0.0 && desc.isNotBlank()) {
                            viewModel.addAuraFinance(kind, amt, desc, LocalDate.now().toString())
                            showAddFinance = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddFinance = false }) { Text("Cancel") } }
        )
    }

    if (editingRoadmap != null) {
        val r = editingRoadmap!!
        var title by remember(r) { mutableStateOf(r.title) }
        var timeframe by remember(r) { mutableStateOf(r.timeframe) }
        var details by remember(r) { mutableStateOf(r.details) }
        AlertDialog(
            onDismissRequest = { editingRoadmap = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Edit AURA Milestone", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftTextField(value = timeframe, onValueChange = { timeframe = it }, label = "Timeframe")
                    SoftTextField(value = title, onValueChange = { title = it }, label = "Title")
                    SoftTextField(value = details, onValueChange = { details = it }, label = "Details", singleLine = false)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveAuraRoadmapItem(r.id, r.copy(timeframe = timeframe, title = title, details = details))
                    editingRoadmap = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingRoadmap = null }) { Text("Cancel") } }
        )
    }

    if (pendingDeleteItem != null) {
        val target = pendingDeleteItem!!
        SoftConfirmDialog(
            title = "Delete AURA Record?",
            message = "Remove \"${target.title}\" from AURA Business Lab?",
            onConfirm = {
                viewModel.deleteAuraItem(target.id)
                pendingDeleteItem = null
                editingItem = null
            },
            onDismiss = { pendingDeleteItem = null }
        )
    }

    if (pendingDeleteFinance != null) {
        val fin = pendingDeleteFinance!!
        SoftConfirmDialog(
            title = "Delete AURA Finance Entry?",
            message = "Remove \"${fin.description}\" (${fin.amount.toInt()} ${fin.currency})?",
            onConfirm = {
                viewModel.deleteAuraFinance(fin.id)
                pendingDeleteFinance = null
            },
            onDismiss = { pendingDeleteFinance = null }
        )
    }
}
