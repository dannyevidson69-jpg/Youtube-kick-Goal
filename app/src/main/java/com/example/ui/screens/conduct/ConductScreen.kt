package com.example.ui.screens.conduct

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import com.example.data.cloud.ContributorCovenantContent
import com.example.data.cloud.EnforcementRecordDoc
import com.example.data.cloud.LadderRungSpec
import com.example.data.cloud.UiState
import com.example.ui.theme.*

fun ladderRungColor(rung: Int): Color = when (rung) {
    0 -> GoalEmeraldPrimary
    1 -> GoalGoldAccent
    2 -> Color(0xFFFF9100)
    3 -> Color(0xFFFF5252)
    else -> GoalLiveBadge
}

fun ladderRungLabel(rung: Int): String = when (rung) {
    0 -> "Good Standing"
    1 -> "Rung 1 — Warning"
    2 -> "Rung 2 — Limited Activities"
    3 -> "Rung 3 — Temporary Suspension"
    else -> "Rung 4 — Permanent Ban"
}

@Composable
fun ConductScreen(
    enforcementState: UiState<List<EnforcementRecordDoc>>,
    activeRung: Int,
    onOpenReportForm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedRung by remember { mutableIntStateOf(if (activeRung in 1..4) activeRung else 1) }
    var expandedSection by remember { mutableStateOf("pledge") }

    val standingColor = ladderRungColor(activeRung)
    val standingTitle = ladderRungLabel(activeRung)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Live Current Standing Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                standingColor.copy(alpha = 0.22f),
                                GoalCardSurface,
                            )
                        )
                    )
                    .border(1.dp, standingColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(standingColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (activeRung == 0) Icons.Default.VerifiedUser else Icons.Default.Warning,
                                contentDescription = standingTitle,
                                tint = standingColor,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YOUR ACCOUNT STANDING",
                                color = TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = standingTitle,
                                color = standingColor,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }

                    Text(
                        text = when {
                            enforcementState is UiState.Loading -> "Checking your cloud standing records..."
                            enforcementState is UiState.Error -> "Could not refresh standing: ${enforcementState.message}"
                            activeRung == 0 -> "No active enforcement actions on your account. Thank you for helping keep GOAL welcoming and safe."
                            else -> "Active moderation step recorded on your account. Review the event, consequence, and repair guidance below."
                        },
                        color = TextSecondary,
                        fontSize = 13.sp,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onOpenReportForm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoalEmeraldPrimary,
                                contentColor = GoalObsidian,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("conduct_file_report_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Report an Issue", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // 2. Active Personal Enforcement Records (if any exist in Firestore)
        if (enforcementState is UiState.Success && enforcementState.data.isNotEmpty()) {
            item {
                Text(
                    text = "MY ENFORCEMENT HISTORY",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
            }
            items(enforcementState.data, key = { it.id }) { record ->
                val color = ladderRungColor(record.rung.toInt())
                Surface(
                    color = GoalCardSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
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
                                text = ladderRungLabel(record.rung.toInt()),
                                color = color,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            Surface(
                                color = if (record.active) color.copy(alpha = 0.2f) else GoalCardElevated,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = if (record.active) "ACTIVE" else "RESOLVED",
                                    color = if (record.active) color else TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text("Event: ${record.eventSummary}", color = TextPrimary, fontSize = 12.sp)
                        Text("Consequence: ${record.consequence}", color = TextSecondary, fontSize = 12.sp)
                        if (record.repairSteps.isNotBlank()) {
                            Text("Repair: ${record.repairSteps}", color = GoalCyanAccent, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 3. 4-Rung Enforcement Ladder Tracker
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "4-RUNG ENFORCEMENT LADDER",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Moderators may skip lower rungs for severe safety violations. Tap any rung to inspect Event, Consequence, and Repair expectations.",
                color = TextSecondary,
                fontSize = 12.sp,
            )
        }

        items(ContributorCovenantContent.ENFORCEMENT_LADDER, key = { it.rung }) { spec ->
            LadderRungCard(
                spec = spec,
                isActiveStanding = activeRung == spec.rung,
                isExpanded = expandedRung == spec.rung,
                onToggle = {
                    expandedRung = if (expandedRung == spec.rung) 0 else spec.rung
                },
            )
        }

        // 4. Full Contributor Covenant 3.0 Sections
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "CONTRIBUTOR COVENANT 3.0 CODE OF CONDUCT",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }

        item {
            ConductAccordionCard(
                id = "pledge",
                title = "Our Pledge",
                icon = Icons.Default.Favorite,
                accentColor = GoalEmeraldPrimary,
                isExpanded = expandedSection == "pledge",
                onToggle = { expandedSection = if (expandedSection == "pledge") "" else "pledge" },
            ) {
                Text(
                    text = ContributorCovenantContent.PLEDGE,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        }

        item {
            ConductAccordionCard(
                id = "encouraged",
                title = "Encouraged Behaviors (${ContributorCovenantContent.ENCOURAGED_BEHAVIORS.size})",
                icon = Icons.Default.ThumbUp,
                accentColor = GoalCyanAccent,
                isExpanded = expandedSection == "encouraged",
                onToggle = { expandedSection = if (expandedSection == "encouraged") "" else "encouraged" },
            ) {
                NumberedPolicyList(ContributorCovenantContent.ENCOURAGED_BEHAVIORS, GoalCyanAccent)
            }
        }

        item {
            ConductAccordionCard(
                id = "restricted",
                title = "Restricted Behaviors (${ContributorCovenantContent.RESTRICTED_BEHAVIORS.size})",
                icon = Icons.Default.Block,
                accentColor = GoalCoralRed,
                isExpanded = expandedSection == "restricted",
                onToggle = { expandedSection = if (expandedSection == "restricted") "" else "restricted" },
            ) {
                NumberedPolicyList(ContributorCovenantContent.RESTRICTED_BEHAVIORS, GoalCoralRed)
            }
        }

        item {
            ConductAccordionCard(
                id = "other_restrictions",
                title = "Other Restrictions (${ContributorCovenantContent.OTHER_RESTRICTIONS.size})",
                icon = Icons.Default.Gavel,
                accentColor = GoalGoldAccent,
                isExpanded = expandedSection == "other_restrictions",
                onToggle = {
                    expandedSection = if (expandedSection == "other_restrictions") "" else "other_restrictions"
                },
            ) {
                NumberedPolicyList(ContributorCovenantContent.OTHER_RESTRICTIONS, GoalGoldAccent)
            }
        }

        item {
            ConductAccordionCard(
                id = "reporting",
                title = "Reporting an Issue",
                icon = Icons.Default.Flag,
                accentColor = GoalEmeraldPrimary,
                isExpanded = expandedSection == "reporting",
                onToggle = { expandedSection = if (expandedSection == "reporting") "" else "reporting" },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = ContributorCovenantContent.REPORTING_POLICY,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                    OutlinedButton(
                        onClick = onOpenReportForm,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Open Interactive Report Form", color = GoalEmeraldPrimary)
                    }
                }
            }
        }

        item {
            ConductAccordionCard(
                id = "scope",
                title = "Scope & Attribution",
                icon = Icons.Default.Info,
                accentColor = TextSecondary,
                isExpanded = expandedSection == "scope",
                onToggle = { expandedSection = if (expandedSection == "scope") "" else "scope" },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = ContributorCovenantContent.SCOPE,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    HorizontalDivider(color = GoalBorder)
                    Text(
                        text = ContributorCovenantContent.ATTRIBUTION,
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun LadderRungCard(
    spec: LadderRungSpec,
    isActiveStanding: Boolean,
    isExpanded: Boolean,
    onToggle: () -> Unit,
) {
    val color = ladderRungColor(spec.rung)
    Surface(
        color = GoalCardSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isActiveStanding) 2.dp else 1.dp,
                color = if (isActiveStanding) color else GoalBorder,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable { onToggle() }
            .testTag("ladder_rung_${spec.rung}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${spec.rung}",
                        color = color,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = spec.title,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (isActiveStanding) {
                            Surface(
                                color = color.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "CURRENT",
                                    color = color,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Rung ${spec.rung} of 4",
                        color = color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse rung ${spec.rung}" else "Expand rung ${spec.rung}",
                    tint = TextSecondary,
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = GoalBorder)
                    RungDetailRow("Event", spec.eventText, TextPrimary)
                    RungDetailRow("Consequence", spec.consequenceText, color)
                    RungDetailRow("Repair", spec.repairText, GoalCyanAccent)
                }
            }
        }
    }
}

@Composable
private fun RungDetailRow(label: String, body: String, labelColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(),
            color = labelColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
        Text(
            text = body,
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun ConductAccordionCard(
    id: String,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        color = GoalCardSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GoalBorder, RoundedCornerShape(14.dp))
            .clickable { onToggle() }
            .testTag("conduct_section_$id"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
                    tint = TextMuted,
                )
            }
            AnimatedVisibility(visible = isExpanded) {
                Box(modifier = Modifier.padding(top = 8.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun NumberedPolicyList(items: List<String>, badgeColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { index, text ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${index + 1}",
                        color = badgeColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = text,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
