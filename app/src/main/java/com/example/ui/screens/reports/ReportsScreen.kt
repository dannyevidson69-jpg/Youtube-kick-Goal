package com.example.ui.screens.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.ReportCategory
import com.example.data.cloud.ReportStatus
import com.example.data.cloud.ReportTargetType
import com.example.data.cloud.UiState
import com.example.data.cloud.ViolationReportDoc
import com.example.ui.cloud.ReportSubmitState
import com.example.ui.screens.conduct.ladderRungColor
import com.example.ui.screens.conduct.ladderRungLabel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ReportsScreen(
    initialTargetType: ReportTargetType = ReportTargetType.STREAM,
    initialTargetId: String = "",
    initialTargetTitle: String = "",
    reportsState: UiState<List<ViolationReportDoc>>,
    submitState: ReportSubmitState,
    onSubmitReport: (
        targetType: ReportTargetType,
        targetId: String,
        targetTitle: String,
        category: ReportCategory,
        description: String,
        suggestedRung: Int,
    ) -> Unit,
    onResetSubmitState: () -> Unit,
    onOpenConduct: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: File Report, 1: My Reports
    var targetType by remember(initialTargetType) { mutableStateOf(initialTargetType) }
    var targetId by remember(initialTargetId) { mutableStateOf(initialTargetId) }
    var targetTitle by remember(initialTargetTitle) { mutableStateOf(initialTargetTitle) }
    var selectedCategory by remember { mutableStateOf(ReportCategory.HARASSMENT) }
    var suggestedRung by remember { mutableIntStateOf(ReportCategory.HARASSMENT.defaultRung) }
    var description by remember { mutableStateOf("") }

    LaunchedEffect(submitState) {
        if (submitState is ReportSubmitState.Success) {
            description = ""
            if (initialTargetId.isBlank()) {
                targetId = ""
                targetTitle = ""
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian),
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = GoalObsidian,
            contentColor = GoalEmeraldPrimary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = GoalEmeraldPrimary,
                )
            },
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("File Report", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("reports_tab_file"),
            )
            val count = (reportsState as? UiState.Success)?.data?.size ?: 0
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("My Reports ($count)", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("reports_tab_history"),
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header card linking to Code of Conduct
                item {
                    Surface(
                        color = GoalCardSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GoalBorder, RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Code of Conduct",
                                tint = GoalCyanAccent,
                                modifier = Modifier.size(26.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Confidential Safety Report",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = "Reports are private to you and moderators under Contributor Covenant 3.0.",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                            TextButton(
                                onClick = onOpenConduct,
                                modifier = Modifier.testTag("reports_view_conduct_btn"),
                            ) {
                                Text("Rules", color = GoalEmeraldPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Target Type Selector
                item {
                    SectionLabel("WHAT ARE YOU REPORTING?")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReportTargetType.entries.forEach { option ->
                            val selected = targetType == option
                            FilterChip(
                                selected = selected,
                                onClick = { targetType = option },
                                label = { Text(option.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoalEmeraldPrimary,
                                    selectedLabelColor = GoalObsidian,
                                    containerColor = GoalCardSurface,
                                    labelColor = TextSecondary,
                                ),
                                modifier = Modifier.testTag("report_target_${option.key}"),
                            )
                        }
                    }
                }

                // Target Title & ID Inputs
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = targetTitle,
                            onValueChange = { if (it.length <= 140) targetTitle = it },
                            label = { Text("Content title or @username") },
                            placeholder = { Text("e.g. Match Watchalong or @user_handle") },
                            singleLine = true,
                            colors = reportFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_target_title_input"),
                        )
                        OutlinedTextField(
                            value = targetId,
                            onValueChange = { if (it.length <= 128) targetId = it },
                            label = { Text("Target ID (optional)") },
                            placeholder = { Text("Auto-filled when reporting from a video or stream") },
                            singleLine = true,
                            colors = reportFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_target_id_input"),
                        )
                    }
                }

                // Violation Category Chips (Contributor Covenant 3.0)
                item {
                    SectionLabel("VIOLATION CATEGORY (CONTRIBUTOR COVENANT 3.0)")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReportCategory.entries.forEach { cat ->
                            val selected = selectedCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedCategory = cat
                                    suggestedRung = cat.defaultRung
                                },
                                label = { Text(cat.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoalCoralRed,
                                    selectedLabelColor = Color.White,
                                    containerColor = GoalCardSurface,
                                    labelColor = TextSecondary,
                                ),
                                modifier = Modifier.testTag("report_cat_${cat.key}"),
                            )
                        }
                    }
                }

                // Suggested Enforcement Rung Selector
                item {
                    SectionLabel("SUGGESTED 4-RUNG LADDER LEVEL")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (1..4).forEach { rung ->
                            val selected = suggestedRung == rung
                            val color = ladderRungColor(rung)
                            FilterChip(
                                selected = selected,
                                onClick = { suggestedRung = rung },
                                label = {
                                    Text(
                                        text = "R$rung",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = color,
                                    selectedLabelColor = GoalObsidian,
                                    containerColor = GoalCardSurface,
                                    labelColor = color,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_rung_$rung"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = ladderRungLabel(suggestedRung),
                        color = ladderRungColor(suggestedRung),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Description Input
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 1500) description = it },
                        label = { Text("Describe what happened (min 10 characters)") },
                        placeholder = { Text("Include timestamps, chat lines, or context for moderators...") },
                        minLines = 4,
                        maxLines = 7,
                        supportingText = {
                            Text(
                                text = "${description.trim().length} / 1500",
                                color = if (description.trim().length in 1..9) GoalCoralRed else TextMuted,
                            )
                        },
                        colors = reportFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_description_input"),
                    )
                }

                // Status Feedback Banner
                if (submitState is ReportSubmitState.Error) {
                    item {
                        Surface(
                            color = GoalCoralRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GoalCoralRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        ) {
                            Text(
                                text = submitState.message,
                                color = GoalCoralRed,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }

                if (submitState is ReportSubmitState.Success) {
                    item {
                        Surface(
                            color = GoalEmeraldPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GoalEmeraldPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .testTag("report_success_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Report submitted securely",
                                        color = GoalEmeraldPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                    Text(
                                        text = "Reference: ${submitState.reportId.take(10)}",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onResetSubmitState()
                                        selectedTab = 1
                                    },
                                ) {
                                    Text("View", color = GoalEmeraldPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Submit CTA
                item {
                    val isSubmitting = submitState is ReportSubmitState.Submitting
                    Button(
                        onClick = {
                            onSubmitReport(
                                targetType,
                                targetId,
                                targetTitle,
                                selectedCategory,
                                description,
                                suggestedRung,
                            )
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoalCoralRed,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_report_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Submit Violation Report", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        } else {
            MyReportsTabContent(reportsState = reportsState)
        }
    }
}

@Composable
private fun MyReportsTabContent(reportsState: UiState<List<ViolationReportDoc>>) {
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    when (reportsState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = GoalEmeraldPrimary)
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Unable to load reports: ${reportsState.message}",
                    color = GoalCoralRed,
                    fontSize = 13.sp,
                )
            }
        }
        is UiState.Success -> {
            val reports = reportsState.data
            if (reports.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = "No reports",
                            tint = GoalEmeraldPrimary,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = "No reports submitted yet",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Text(
                            text = "Reports you file appear here with real-time moderation status.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(reports, key = { it.id }) { report ->
                        val status = ReportStatus.fromKey(report.status)
                        val category = ReportCategory.fromKey(report.category)
                        val targetType = ReportTargetType.fromKey(report.targetType)
                        val statusColor = when (status) {
                            ReportStatus.SUBMITTED -> GoalGoldAccent
                            ReportStatus.UNDER_REVIEW -> GoalCyanAccent
                            ReportStatus.RESOLVED -> GoalEmeraldPrimary
                            ReportStatus.DISMISSED -> TextMuted
                        }

                        Surface(
                            color = GoalCardSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GoalBorder, RoundedCornerShape(14.dp))
                                .testTag("report_item_${report.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = category.label,
                                        color = GoalCoralRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Surface(
                                        color = statusColor.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            text = status.label.uppercase(),
                                            color = statusColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "${targetType.label}: ${report.targetTitle}",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = report.description,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Suggested: Rung ${report.suggestedRung}",
                                        color = ladderRungColor(report.suggestedRung.toInt()),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = report.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                    )
                                }
                                if (report.moderatorNote.isNotBlank()) {
                                    HorizontalDivider(color = GoalBorder, modifier = Modifier.padding(vertical = 2.dp))
                                    Text(
                                        text = "Moderator note: ${report.moderatorNote}",
                                        color = GoalCyanAccent,
                                        fontSize = 12.sp,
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
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
    )
}

@Composable
private fun reportFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GoalEmeraldPrimary,
    unfocusedBorderColor = GoalBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = GoalEmeraldPrimary,
    unfocusedLabelColor = TextSecondary,
    focusedContainerColor = GoalCardSurface,
    unfocusedContainerColor = GoalCardSurface,
)
