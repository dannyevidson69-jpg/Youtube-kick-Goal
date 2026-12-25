package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StreamDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val hostName: String = "",
    val hostAvatar: String = "",
    val title: String = "",
    val category: String = "Football",
    val streamUrl: String = "",
    val thumbnailUrl: String = "",
    val viewerCount: Long = 0L,
    val likesCount: Long = 0L,
    val liveActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderAvatar: String = "",
    val text: String = "",
    val giftBadge: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LikeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetId: String = "",
    val targetType: String = "stream",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ViolationReportDoc(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "stream",
    val targetId: String = "",
    val targetTitle: String = "",
    val category: String = "harassment",
    val description: String = "",
    val suggestedRung: Long = 1L,
    val status: String = "submitted",
    val moderatorNote: String = "",
    val assignedRung: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EnforcementRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val rung: Long = 1L,
    val eventSummary: String = "",
    val consequence: String = "",
    val repairSteps: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class ReportTargetType(val key: String, val label: String) {
    STREAM("stream", "Live Stream"),
    VIDEO("video", "Video"),
    SHORT("short", "Short"),
    CHAT_MESSAGE("chat_message", "Chat Message"),
    USER("user", "User");

    companion object {
        fun fromKey(raw: String): ReportTargetType =
            entries.firstOrNull { it.key == raw } ?: STREAM
    }
}

enum class ReportCategory(
    val key: String,
    val label: String,
    val section: String,
    val defaultRung: Int,
) {
    HARASSMENT("harassment", "Harassment", "Restricted Behaviors", 2),
    CHARACTER_ATTACKS("character_attacks", "Character Attacks", "Restricted Behaviors", 1),
    DISCRIMINATION("discrimination", "Stereotyping / Discrimination", "Restricted Behaviors", 2),
    SEXUALIZATION("sexualization", "Sexualization", "Restricted Behaviors", 3),
    CONFIDENTIALITY("confidentiality", "Violating Confidentiality", "Restricted Behaviors", 3),
    ENDANGERMENT("endangerment", "Endangerment", "Restricted Behaviors", 4),
    IMPERSONATION("impersonation", "Misleading Identity", "Other Restrictions", 2),
    UNCREDITED_SOURCE("uncredited_source", "Uncredited Source", "Other Restrictions", 1),
    PROMOTIONAL_SPAM("promotional_spam", "Promotional Materials", "Other Restrictions", 1),
    IRRESPONSIBLE_COMMUNICATION("irresponsible_communication", "Irresponsible Content", "Other Restrictions", 2),
    OTHER("other", "Other Violation", "Community Safety", 1);

    companion object {
        fun fromKey(raw: String): ReportCategory =
            entries.firstOrNull { it.key == raw } ?: OTHER
    }
}

enum class ReportStatus(val key: String, val label: String) {
    SUBMITTED("submitted", "Submitted"),
    UNDER_REVIEW("under_review", "Under Review"),
    RESOLVED("resolved", "Resolved"),
    DISMISSED("dismissed", "Dismissed");

    companion object {
        fun fromKey(raw: String): ReportStatus =
            entries.firstOrNull { it.key == raw } ?: SUBMITTED
    }
}

data class LadderRungSpec(
    val rung: Int,
    val title: String,
    val eventText: String,
    val consequenceText: String,
    val repairText: String,
)

object ContributorCovenantContent {
    const val PLEDGE =
        "We pledge to make our community welcoming, safe, and equitable for all. We are committed to fostering an environment that respects and promotes the dignity, rights, and contributions of all individuals, regardless of race, ethnicity, caste, color, age, physical characteristics, neurodiversity, disability, sex or gender, gender identity or expression, sexual orientation, language, philosophy or religion, national or social origin, socio-economic position, level of education, or other status."

    val ENCOURAGED_BEHAVIORS = listOf(
        "Respecting the purpose of our community, our activities, and our ways of gathering.",
        "Engaging kindly and honestly with others.",
        "Respecting different viewpoints and experiences.",
        "Taking responsibility for our actions and contributions.",
        "Gracefully giving and accepting constructive feedback.",
        "Committing to repairing harm when it occurs.",
        "Behaving in other ways that promote and sustain the well-being of our community.",
    )

    val RESTRICTED_BEHAVIORS = listOf(
        "Harassment — Violating explicitly expressed boundaries or engaging in unnecessary personal attention after any clear request to stop.",
        "Character attacks — Making insulting, demeaning, or pejorative comments directed at a community member or group of people.",
        "Stereotyping or discrimination — Characterizing anyone's personality or behavior on the basis of immutable identities or traits.",
        "Sexualization — Behaving in a way that would generally be considered inappropriately intimate in the context or purpose of the community.",
        "Violating confidentiality — Sharing or acting on someone's personal or private information without their permission.",
        "Endangerment — Causing, encouraging, or threatening violence or other harm toward any person or group.",
        "Other behaviors that threaten the well-being of our community.",
    )

    val OTHER_RESTRICTIONS = listOf(
        "Misleading identity — Impersonating someone else for any reason, or pretending to be someone else to evade enforcement actions.",
        "Failing to credit sources — Not properly crediting the sources of content you contribute.",
        "Promotional materials — Sharing marketing or other commercial content outside the norms of the community.",
        "Irresponsible communication — Failing to responsibly present content which includes, links, or describes restricted behaviors.",
    )

    const val REPORTING_POLICY =
        "Tensions can occur between community members even when trying their best. When an incident occurs, report it promptly using GOAL's interactive report form. Community Moderators investigate all reports seriously, reviewing messages, logs, and recordings while prioritizing safety and confidentiality."

    val ENFORCEMENT_LADDER = listOf(
        LadderRungSpec(
            rung = 1,
            title = "Warning",
            eventText = "A violation involving a single incident or series of incidents.",
            consequenceText = "A private, written warning from the Community Moderators.",
            repairText = "Private written apology, acknowledgement of responsibility, and seeking clarification on expectations.",
        ),
        LadderRungSpec(
            rung = 2,
            title = "Temporarily Limited Activities",
            eventText = "A repeated incidence of a violation that previously resulted in a warning, or the first incidence of a more serious violation.",
            consequenceText = "A private, written warning with a time-limited cooldown period across affected channels or interactions.",
            repairText = "Making an apology, reflecting on actions and impact during cooldown, and thoughtfully re-entering community spaces.",
        ),
        LadderRungSpec(
            rung = 3,
            title = "Temporary Suspension",
            eventText = "A pattern of repeated violation which moderators tried to address with warnings, or a single serious violation.",
            consequenceText = "A private written warning with clear conditions for return from temporary suspension.",
            repairText = "Respecting the spirit of the suspension, meeting return conditions, and thoughtfully reintegrating when lifted.",
        ),
        LadderRungSpec(
            rung = 4,
            title = "Permanent Ban",
            eventText = "Repeated violations unresolved by lower rungs, or a violation so serious that safety cannot be maintained.",
            consequenceText = "Access to all community spaces, tools, and communication channels is permanently removed.",
            repairText = "There is no possible repair in cases of this severity.",
        ),
    )

    const val SCOPE =
        "This Code of Conduct applies within all GOAL community spaces and whenever an individual officially represents the community in public or other spaces."

    const val ATTRIBUTION =
        "Adapted from Contributor Covenant, version 3.0 (https://www.contributor-covenant.org/version/3/0/), stewarded by the Organization for Ethical Source under CC BY-SA 4.0. Enforcement ladder inspired by Mozilla's code of conduct team."
}
