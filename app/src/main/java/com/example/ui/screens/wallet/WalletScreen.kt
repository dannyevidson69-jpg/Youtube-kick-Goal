package com.example.ui.screens.wallet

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CreatorStatsEntity
import com.example.data.model.WalletTransactionEntity
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    stats: CreatorStatsEntity?,
    transactions: List<WalletTransactionEntity>,
    onBuyCoins: (Int, Double) -> Unit,
    onRequestPayout: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentStats = stats ?: CreatorStatsEntity()
    var showTopupSheet by remember { mutableStateOf(false) }
    var showPayoutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Balances Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GoalCardElevated),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0D324D), Color(0xFF1B4D3E))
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
                            Text(
                                text = "GOAL LEDGER & WALLET",
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                                color = GoalEmeraldPrimary
                            )
                            Surface(
                                color = GoalEmeraldPrimary.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "VERIFIED ACCOUNT",
                                    color = GoalEmeraldPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Creator Cash Balance",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )

                        Text(
                            text = "$${String.format("%.2f", currentStats.balanceUsd)} USD",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.MonetizationOn, contentDescription = null, tint = GoalGoldAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${currentStats.balanceCoins} GOAL Coins Available",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoalGoldAccent
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showPayoutDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoalEmeraldPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("request_payout_button")
                            ) {
                                Icon(imageVector = Icons.Default.AccountBalance, contentDescription = null, tint = GoalObsidian, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Payout", color = GoalObsidian, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = { showTopupSheet = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoalCardSurface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("buy_coins_button")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = GoalGoldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buy Coins", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // Ledger Transactions Section
        item {
            Text(
                text = "TRANSACTION LEDGER HISTORY",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextMuted
            )
        }

        items(transactions) { tx ->
            val isPositive = tx.amountUsd > 0 || tx.coins > 0
            val color = if (isPositive) GoalEmeraldPrimary else TextSecondary

            Card(
                colors = CardDefaults.cardColors(containerColor = GoalCardSurface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = (if (isPositive) GoalEmeraldPrimary else GoalCyanAccent).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isPositive) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = if (isPositive) GoalEmeraldPrimary else GoalCyanAccent,
                                modifier = Modifier.padding(8.dp).size(18.dp)
                            )
                        }

                        Column {
                            Text(
                                text = tx.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Status: ${tx.status}",
                                fontSize = 11.sp,
                                color = if (tx.status == "Completed") GoalEmeraldPrimary else GoalGoldAccent
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        if (tx.amountUsd != 0.0) {
                            val sign = if (tx.amountUsd > 0) "+" else ""
                            Text(
                                text = "$sign$${String.format("%.2f", tx.amountUsd)}",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = color
                            )
                        }
                        if (tx.coins != 0) {
                            val coinSign = if (tx.coins > 0) "+" else ""
                            Text(
                                text = "$coinSign${tx.coins} Coins",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = GoalGoldAccent
                            )
                        }
                    }
                }
            }
        }
    }

    // Topup Sheet
    if (showTopupSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTopupSheet = false },
            containerColor = GoalDarkSurface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Top Up GOAL Coins",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Coins can be gifted to creators during live streams or used for badges.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                val coinPacks = listOf(
                    Pair(250, 2.99),
                    Pair(500, 4.99),
                    Pair(1200, 9.99),
                    Pair(3000, 24.99)
                )

                coinPacks.forEach { (coins, price) ->
                    Surface(
                        color = GoalCardSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.MonetizationOn, contentDescription = null, tint = GoalGoldAccent)
                                Text("$coins Coins", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
                            }
                            Button(
                                onClick = {
                                    onBuyCoins(coins, price)
                                    showTopupSheet = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoalEmeraldPrimary),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("$$price", color = GoalObsidian, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Payout Confirmation Dialog
    if (showPayoutDialog) {
        AlertDialog(
            onDismissRequest = { showPayoutDialog = false },
            containerColor = GoalCardSurface,
            title = {
                Text("Confirm Creator Payout", fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Text(
                    "Transfer $150.00 USD to verified bank account (ending in ••••3921)?\nEstimated arrival: 1-2 business days.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestPayout(150.0)
                        showPayoutDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoalEmeraldPrimary)
                ) {
                    Text("Confirm Payout", color = GoalObsidian, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayoutDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
