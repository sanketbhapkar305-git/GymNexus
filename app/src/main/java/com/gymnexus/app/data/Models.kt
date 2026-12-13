package com.gymnexus.app.data

import java.time.LocalDate

/** Membership health of a member, used for colour-coding everywhere. */
enum class MemberStatus { ACTIVE, EXPIRING, OVERDUE, FROZEN, NO_PLAN }

/** A member joined with their current subscription and payment totals. */
data class MemberRow(
    val member: Member,
    val subscription: Subscription?,
    val paid: Double,
    val status: MemberStatus,
    val daysLeft: Long?
) {
    val balance: Double get() = ((subscription?.payable ?: 0.0) - paid).coerceAtLeast(0.0)
    val partlyPaid: Boolean get() = subscription != null && balance > 0.009
}

object Dates {
    fun today(): Long = LocalDate.now().toEpochDay()
    fun format(epochDay: Long?): String =
        if (epochDay == null) "—"
        else LocalDate.ofEpochDay(epochDay).let { "%02d %s %d".format(it.dayOfMonth, it.month.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() }, it.year) }
}

object Calc {
    const val EXPIRING_WINDOW = 7L

    /** Current = the not-ended subscription with the latest end date. */
    fun currentSub(subs: List<Subscription>): Subscription? =
        subs.filter { it.status != SubStatus.ENDED }.maxByOrNull { it.endEpochDay }

    fun rows(
        members: List<Member>,
        subs: List<Subscription>,
        payments: List<Payment>,
        today: Long = Dates.today()
    ): List<MemberRow> {
        val subsByMember = subs.groupBy { it.memberId }
        val paidBySub = payments.groupBy { it.subscriptionId }.mapValues { e -> e.value.sumOf { it.amount } }
        return members.map { m ->
            val sub = currentSub(subsByMember[m.id].orEmpty())
            val paid = sub?.let { paidBySub[it.id] } ?: 0.0
            val daysLeft = sub?.let { it.endEpochDay - today }
            val status = when {
                sub == null -> MemberStatus.NO_PLAN
                sub.status == SubStatus.FROZEN -> MemberStatus.FROZEN
                (daysLeft ?: 0) < 0 -> MemberStatus.OVERDUE
                (daysLeft ?: 0) <= EXPIRING_WINDOW -> MemberStatus.EXPIRING
                else -> MemberStatus.ACTIVE
            }
            MemberRow(m, sub, paid, status, daysLeft)
        }
    }

    fun fillTemplate(
        template: String, row: MemberRow, gym: String, location: String, currency: String
    ): String {
        val d = row.daysLeft ?: 0
        val status = if (d < 0) "expired" else "expires"
        return template
            .replace("{name}", row.member.name)
            .replace("{plan}", row.subscription?.planName ?: "")
            .replace("{gym}", gym)
            .replace("{location}", location)
            .replace("{status}", status)
            .replace("{date}", Dates.format(row.subscription?.endEpochDay))
            .replace("{due}", money(currency, row.balance.takeIf { it > 0 } ?: (row.subscription?.payable ?: 0.0)))
    }

    fun money(currency: String, v: Double): String =
        if (v % 1.0 == 0.0) "$currency${"%,d".format(v.toLong())}" else "$currency${"%,.2f".format(v)}"
}
