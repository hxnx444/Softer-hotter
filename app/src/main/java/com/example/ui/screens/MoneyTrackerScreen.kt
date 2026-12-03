package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MoneyTransaction
import com.example.model.SavingsGoal
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun MoneyTrackerScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    val today = remember { LocalDate.now() }
    val currentMonthKey = today.toString().take(7)

    val monthTxs = data.moneyTransactions.filter { it.monthKey == currentMonthKey }
    val income = monthTxs.filter { it.kind == "INCOME" }.sumOf { it.amount }
    val expenses = monthTxs.filter { it.kind == "EXPENSE" }.sumOf { it.amount }
    val saved = monthTxs.filter { it.kind == "SAVING" }.sumOf { it.amount }

    var showAddTx by remember { mutableStateOf(false) }
    var showAddGoal by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var pendingDeleteTx by remember { mutableStateOf<MoneyTransaction?>(null) }
    var pendingDeleteGoal by remember { mutableStateOf<SavingsGoal?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddTx = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Entry") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_money_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .diaryPixelBackground()
                .padding(innerPadding),
            contentPadding = PaddingValues(SoftSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SoftSectionHeader(
                    title = "Personal Money Tracker",
                    subtitle = "Personal finances only (kept strictly separate from AURA Business Lab)",
                    scriptAccent = "personal budget",
                    pixelTag = "BUDGET"
                )
            }

            item {
                BlushCard {
                    Text("Monthly Summary ($currentMonthKey)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Income", style = MaterialTheme.typography.labelSmall)
                            Text("${income.toInt()} EGP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Expenses", style = MaterialTheme.typography.labelSmall)
                            Text("${expenses.toInt()} EGP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Savings", style = MaterialTheme.typography.labelSmall)
                            Text("${saved.toInt()} EGP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SAVINGS GOALS & BUDGETS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = { showAddGoal = true }) { Text("+ Goal") }
                }
            }
            if (data.savingsGoals.isEmpty()) {
                item {
                    JournalCard {
                        Text(
                            text = "No personal savings goals added yet. Tap '+ Goal' to track savings targets and monthly spending limits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(data.savingsGoals, key = { it.id }) { goal ->
                    val pct = if (goal.targetAmount > 0) (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
                    JournalCard(onClick = { editingGoal = goal }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(goal.title, style = MaterialTheme.typography.titleSmall)
                            Text("${goal.currentAmount.toInt()} / ${goal.targetAmount.toInt()} ${goal.currency}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        SoftProgressBar(progress = pct)
                        if (goal.monthlyBudgetLimit > 0) {
                            Spacer(Modifier.height(4.dp))
                            Text("Monthly budget limit: ${goal.monthlyBudgetLimit.toInt()} ${goal.currency}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text("TRANSACTIONS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (data.moneyTransactions.isEmpty()) {
                item {
                    SoftEmptyState(
                        icon = Icons.Rounded.Savings,
                        title = "No transactions recorded yet",
                        message = "Log personal income, expenses, or savings in EGP anytime.",
                        actionLabel = "Add First Entry",
                        onAction = { showAddTx = true }
                    )
                }
            } else {
                items(data.moneyTransactions, key = { it.id }) { tx ->
                    JournalCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    SoftBadgePill(
                                        label = tx.kind,
                                        tone = when (tx.kind) {
                                            "INCOME" -> SoftBadgeTone.SAGE
                                            "SAVING" -> SoftBadgeTone.LAVENDER
                                            else -> SoftBadgeTone.PEACH
                                        }
                                    )
                                    Text(tx.category, style = MaterialTheme.typography.titleSmall)
                                }
                                Text("${tx.date}${if (tx.note.isNotBlank()) " • ${tx.note}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${tx.amount.toInt()} ${tx.currency}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                IconButton(onClick = { pendingDeleteTx = tx }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete transaction")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAddTx) {
        var kind by remember { mutableStateOf("EXPENSE") }
        var amountStr by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Self-Care") }
        var note by remember { mutableStateOf("") }
        var attempted by remember { mutableStateOf(false) }
        val amt = amountStr.toDoubleOrNull()

        AlertDialog(
            onDismissRequest = { showAddTx = false },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add Personal Entry", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("INCOME", "EXPENSE", "SAVING").forEach { k ->
                            BlushChip(label = k, selected = kind == k, onClick = { kind = k })
                        }
                    }
                    SoftTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = "Amount (EGP)",
                        errorText = if (attempted && (amt == null || amt <= 0.0)) "Enter an amount > 0" else null
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Self-Care", "Groceries", "Books & Study", "Transport", "Gifts", "Income", "Savings").forEach { c ->
                            BlushChip(label = c, selected = category == c, onClick = { category = c })
                        }
                    }
                    SoftTextField(value = note, onValueChange = { note = it }, label = "Note (optional)")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        attempted = true
                        if (amt != null && amt > 0.0) {
                            viewModel.addMoneyTransaction(kind, amt, category, note, today.toString())
                            showAddTx = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddTx = false }) { Text("Cancel") } }
        )
    }

    if (showAddGoal || editingGoal != null) {
        val target = editingGoal
        var title by remember(target) { mutableStateOf(target?.title ?: "") }
        var attempted by remember(target) { mutableStateOf(false) }
        var targetStr by remember(target) { mutableStateOf(target?.targetAmount?.toInt()?.toString() ?: "") }
        var currentStr by remember(target) { mutableStateOf(target?.currentAmount?.toInt()?.toString() ?: "0") }
        var budgetStr by remember(target) { mutableStateOf(target?.monthlyBudgetLimit?.toInt()?.toString() ?: "0") }
        var deadline by remember(target) { mutableStateOf(target?.deadline ?: "") }

        AlertDialog(
            onDismissRequest = { showAddGoal = false; editingGoal = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (target == null) "New Savings Goal" else "Edit Savings Goal", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Goal title",
                        errorText = if (attempted && title.isBlank()) "Goal title is required" else null
                    )
                    SoftTextField(value = targetStr, onValueChange = { targetStr = it }, label = "Target amount (EGP)")
                    SoftTextField(value = currentStr, onValueChange = { currentStr = it }, label = "Current saved (EGP)")
                    SoftTextField(value = budgetStr, onValueChange = { budgetStr = it }, label = "Monthly spending budget (EGP)")
                    SoftTextField(value = deadline, onValueChange = { deadline = it }, label = "Target date (optional)")
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (target != null) {
                        TextButton(
                            onClick = { pendingDeleteGoal = target },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Delete") }
                    }
                    Button(
                        onClick = {
                            attempted = true
                            if (title.isNotBlank()) {
                                viewModel.saveSavingsGoal(
                                    target?.id, title,
                                    targetStr.toDoubleOrNull() ?: 0.0,
                                    currentStr.toDoubleOrNull() ?: 0.0,
                                    budgetStr.toDoubleOrNull() ?: 0.0,
                                    deadline
                                )
                                showAddGoal = false
                                editingGoal = null
                            }
                        }
                    ) { Text("Save") }
                }
            },
            dismissButton = { TextButton(onClick = { showAddGoal = false; editingGoal = null }) { Text("Cancel") } }
        )
    }

    if (pendingDeleteTx != null) {
        val tx = pendingDeleteTx!!
        SoftConfirmDialog(
            title = "Delete Transaction?",
            message = "Remove this ${tx.kind.lowercase()} entry of ${tx.amount.toInt()} ${tx.currency}?",
            onConfirm = {
                viewModel.deleteMoneyTransaction(tx.id)
                pendingDeleteTx = null
            },
            onDismiss = { pendingDeleteTx = null }
        )
    }

    if (pendingDeleteGoal != null) {
        val g = pendingDeleteGoal!!
        SoftConfirmDialog(
            title = "Delete Savings Goal?",
            message = "Remove \"${g.title}\" from your goals?",
            onConfirm = {
                viewModel.deleteSavingsGoal(g.id)
                pendingDeleteGoal = null
                editingGoal = null
            },
            onDismiss = { pendingDeleteGoal = null }
        )
    }
}
