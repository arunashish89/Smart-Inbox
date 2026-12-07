package com.smartinbox.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartinbox.app.data.model.Message
import com.smartinbox.app.data.model.MessageCategory
import com.smartinbox.app.domain.MessageClassifier
import java.text.SimpleDateFormat
import java.util.*

data class TxnSummary(
    val totalCredit: Double,
    val totalDebit: Double,
    val count: Int,
    val recent: List<ParsedTxn>
)

data class ParsedTxn(
    val message: Message,
    val amount: Double?,
    val isCredit: Boolean?,
    val party: String?,
    val balance: Double?,
    val hints: List<String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    messages: List<Message>,
    onBack: () -> Unit
) {
    val txnMessages = remember(messages) {
        messages.filter { it.category == MessageCategory.TRANSACTION }
            .sortedByDescending { it.date }
    }

    val summary = remember(txnMessages) {
        var credit = 0.0
        var debit = 0.0
        val parsed = txnMessages.map { msg ->
            val info = MessageClassifier.extractTransactionInfo(msg.body)
            if (info.amount != null) {
                if (info.isCredit == true) credit += info.amount
                else if (info.isCredit == false) debit += info.amount
            }
            ParsedTxn(msg, info.amount, info.isCredit, info.merchantOrParty, info.balance, info.rawHints)
        }
        TxnSummary(credit, debit, parsed.size, parsed)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Finance", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (txnMessages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "No transaction messages yet",
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        "Bank & UPI messages will appear here",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary cards
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SummaryCard(
                            title = "Money In",
                            amount = summary.totalCredit,
                            color = Color(0xFF2E7D32),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryCard(
                            title = "Money Out",
                            amount = summary.totalDebit,
                            color = Color(0xFFC62828),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Text(
                        "Recent Transactions (${summary.count})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

                items(summary.recent) { txn ->
                    TransactionItem(txn)
                }
            }
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    amount: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = color
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "₹${"%,.0f".format(amount)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
fun TransactionItem(txn: ParsedTxn) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val amountColor = when (txn.isCredit) {
        true -> Color(0xFF2E7D32)
        false -> Color(0xFFC62828)
        null -> MaterialTheme.colorScheme.onSurface
    }
    val amountPrefix = when (txn.isCredit) {
        true -> "+"
        false -> "-"
        null -> ""
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = txn.party ?: txn.message.address,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = dateFormat.format(Date(txn.message.date)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                if (txn.amount != null) {
                    Text(
                        text = "$amountPrefix₹${"%,.2f".format(txn.amount)}",
                        fontWeight = FontWeight.Bold,
                        color = amountColor,
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = txn.message.body,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (txn.hints.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    txn.hints.take(3).forEach { hint ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = hint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}
