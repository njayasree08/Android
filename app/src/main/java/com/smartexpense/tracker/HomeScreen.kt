package com.smartexpense.tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

private val Green = Color(0xFF1B7F5C)
private val Red = Color(0xFFC0392B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppViewModel) {
    val user by vm.user.collectAsState()
    val txns by vm.txns.collectAsState()
    val budgets by vm.budgets.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var showBudget by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Hi, ${user?.name ?: ""}") },
                actions = { TextButton(onClick = { vm.logout() }) { Text("Logout") } })
        },
        bottomBar = {
            NavigationBar {
                listOf("Home" to Icons.Default.Home, "History" to Icons.AutoMirrored.Filled.List,
                    "Budgets" to Icons.Default.Star, "Analysis" to Icons.Default.Info).forEachIndexed { i, (l, ic) ->
                    NavigationBarItem(tab == i, { tab = i }, { Icon(ic, l) }, label = { Text(l) })
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { if (tab == 2) showBudget = true else showAdd = true }) {
                Icon(Icons.Default.Add, "Add")
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> Dashboard(txns, budgets)
                1 -> HistoryScreen(txns) { vm.deleteTxn(it) }
                2 -> BudgetScreen(txns, budgets) { vm.deleteBudget(it) }
                else -> AnalysisScreen(txns)
            }
        }
    }
    if (showAdd) AddTxnDialog({ showAdd = false }) { a, e, c, n, d -> vm.addTxn(a, e, c, n, d); showAdd = false }
    if (showBudget) BudgetDialog({ showBudget = false }) { c, l -> vm.setBudget(c, l); showBudget = false }
}

private fun List<Txn>.thisMonth() = filter { it.date >= monthStart() && it.date < monthStart(1) }
private fun List<Txn>.expense() = filter { it.isExpense }.sumOf { it.amount }
private fun List<Txn>.income() = filter { !it.isExpense }.sumOf { it.amount }

@Composable
private fun Dashboard(txns: List<Txn>, budgets: List<Budget>) {
    val month = txns.thisMonth()
    val balance = txns.income() - txns.expense()
    LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Green)) {
                Column(Modifier.padding(20.dp).fillMaxWidth()) {
                    Text("Total balance", color = Color.White.copy(alpha = .8f))
                    Text(money(balance), color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Income (month)", month.income(), Green, Modifier.weight(1f))
                StatCard("Spent (month)", month.expense(), Red, Modifier.weight(1f))
            }
        }
        val alerts = budgets.mapNotNull { b ->
            val s = month.filter { it.isExpense && it.category == b.category }.sumOf { it.amount }
            val p = s / b.amountLimit
            if (p >= .8) "${b.category}: ${(p * 100).toInt()}% of budget used" + if (p >= 1) " — exceeded!" else "" else null
        }
        if (alerts.isNotEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3CD))) {
                Column(Modifier.padding(16.dp)) {
                    Text("Budget alerts", fontWeight = FontWeight.Bold)
                    alerts.forEach { Text("• $it") }
                }
            }
        }
        item { Text("Recent transactions", style = MaterialTheme.typography.titleMedium) }
        if (txns.isEmpty()) item { Text("Nothing yet. Tap + to add your first transaction.") }
        items(txns.take(5), key = { it.id }) { TxnRow(it, null) }
    }
}

@Composable
private fun StatCard(label: String, v: Double, c: Color, m: Modifier) = Card(m) {
    Column(Modifier.padding(16.dp)) { Text(label, style = MaterialTheme.typography.labelMedium); Text(money(v), color = c, fontWeight = FontWeight.Bold) }
}

@Composable
private fun TxnRow(t: Txn, onDelete: ((Long) -> Unit)?) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(t.category, fontWeight = FontWeight.SemiBold)
            Text(listOf(fmtDate(t.date), t.note).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
        Text((if (t.isExpense) "-" else "+") + money(t.amount), color = if (t.isExpense) Red else Green, fontWeight = FontWeight.Bold)
        onDelete?.let { IconButton(onClick = { it(t.id) }) { Icon(Icons.Default.Delete, "Delete") } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryScreen(txns: List<Txn>, onDelete: (Long) -> Unit) {
    var q by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) } // 0 all 1 income 2 expense
    val list = txns.filter {
        (filter == 0 || (filter == 1 && !it.isExpense) || (filter == 2 && it.isExpense)) &&
            (q.isBlank() || it.note.contains(q, true) || it.category.contains(q, true) ||
                fmtDate(it.date).contains(q, true) || it.amount.toString().contains(q))
    }
    Column(Modifier.padding(16.dp)) {
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search note, category, date, amount") }, leadingIcon = { Icon(Icons.Default.Search, null) })
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Income", "Expense").forEachIndexed { i, l -> FilterChip(filter == i, { filter = i }, { Text(l) }) }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (list.isEmpty()) item { Text("No matching transactions") }
            items(list, key = { it.id }) { TxnRow(it, onDelete) }
        }
    }
}

@Composable
private fun BudgetScreen(txns: List<Txn>, budgets: List<Budget>, onDelete: (Long) -> Unit) {
    val month = txns.thisMonth()
    LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Budgets for this month", style = MaterialTheme.typography.titleMedium) }
        if (budgets.isEmpty()) item { Text("No budgets yet. Tap + to set one.") }
        items(budgets, key = { it.id }) { b ->
            val spent = month.filter { it.isExpense && it.category == b.category }.sumOf { it.amount }
            val p = (spent / b.amountLimit).toFloat()
            val color = when { p >= 1f -> Red; p >= .8f -> Color(0xFFE08E0B); else -> Green }
            Card {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(b.category, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onDelete(b.id) }) { Icon(Icons.Default.Delete, "Delete") }
                    }
                    LinearProgressIndicator(progress = { p.coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(8.dp), color = color)
                    Text("${money(spent)} of ${money(b.amountLimit)} (${(p * 100).toInt()}%)", Modifier.padding(top = 6.dp), color = color)
                    if (p >= 1f) Text("Over budget by ${money(spent - b.amountLimit)}", color = Red)
                }
            }
        }
    }
}

@Composable
private fun AnalysisScreen(txns: List<Txn>) {
    val month = txns.thisMonth().filter { it.isExpense }
    val total = month.sumOf { it.amount }
    val byCat = month.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.amount } }.toList().sortedByDescending { it.second }
    val months = (5 downTo 0).map { off ->
        val s = monthStart(-off); val e = monthStart(-off + 1)
        val l = txns.filter { it.date in s until e }
        Triple(monthLabel(monthKey(s)), l.income(), l.expense())
    }
    val max = months.maxOf { maxOf(it.second, it.third) }.coerceAtLeast(1.0)
    LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Spending by category (this month)", style = MaterialTheme.typography.titleMedium) }
        if (byCat.isEmpty()) item { Text("No expenses this month") }
        items(byCat) { (c, v) ->
            Column {
                Row { Text(c, Modifier.weight(1f)); Text("${money(v)} · ${(v / total * 100).toInt()}%") }
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0x22000000))) {
                    Box(Modifier.fillMaxWidth((v / total).toFloat()).fillMaxHeight().background(MaterialTheme.colorScheme.secondary))
                }
            }
        }
        item { Text("Last 6 months", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium) }
        item {
            Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                months.forEach { (l, inc, exp) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Box(Modifier.width(14.dp).height((130 * (inc / max)).dp).background(Green))
                            Spacer(Modifier.width(3.dp))
                            Box(Modifier.width(14.dp).height((130 * (exp / max)).dp).background(Red))
                        }
                        Text(l, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        item { Text("Green = income, Red = expense", style = MaterialTheme.typography.labelSmall) }
        item {
            val s = months.last()
            Text("Net this month: ${money(s.second - s.third)}", fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTxnDialog(onDismiss: () -> Unit, onSave: (Double, Boolean, String, String, Long) -> Unit) {
    var expense by remember { mutableStateOf(true) }
    var amount by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(EXPENSE_CATS[0]) }
    var note by remember { mutableStateOf("") }
    val dateState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    var pickDate by remember { mutableStateOf(false) }
    val amt = amount.toDoubleOrNull()

    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Add transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(expense, { expense = true; cat = EXPENSE_CATS[0] }, { Text("Expense") })
                    FilterChip(!expense, { expense = false; cat = INCOME_CATS[0] }, { Text("Income") })
                }
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Dropdown(cat, if (expense) EXPENSE_CATS else INCOME_CATS) { cat = it }
                OutlinedTextField(note, { note = it }, label = { Text("Note") }, singleLine = true)
                OutlinedButton(onClick = { pickDate = true }) { Text("Date: " + fmtDate(dateState.selectedDateMillis ?: 0L)) }
            }
        },
        confirmButton = {
            TextButton(enabled = amt != null && amt > 0, onClick = {
                onSave(amt!!, expense, cat, note, dateState.selectedDateMillis ?: System.currentTimeMillis())
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })

    if (pickDate) DatePickerDialog(onDismissRequest = { pickDate = false },
        confirmButton = { TextButton(onClick = { pickDate = false }) { Text("OK") } }) { DatePicker(dateState) }
}

@Composable
private fun BudgetDialog(onDismiss: () -> Unit, onSave: (String, Double) -> Unit) {
    var cat by remember { mutableStateOf(EXPENSE_CATS[0]) }
    var limit by remember { mutableStateOf("") }
    val v = limit.toDoubleOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Set monthly budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Dropdown(cat, EXPENSE_CATS) { cat = it }
                OutlinedTextField(limit, { limit = it }, label = { Text("Limit (₹)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        },
        confirmButton = { TextButton(enabled = v != null && v > 0, onClick = { onSave(cat, v!!) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Dropdown(selected: String, options: List<String>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(open, { open = it }) {
        OutlinedTextField(selected, {}, readOnly = true, label = { Text("Category") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) }, modifier = Modifier.menuAnchor())
        ExposedDropdownMenu(open, { open = false }) {
            options.forEach { DropdownMenuItem({ Text(it) }, onClick = { onPick(it); open = false }) }
        }
    }
}
