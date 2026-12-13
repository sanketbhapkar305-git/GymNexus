package com.gymnexus.app

import com.gymnexus.app.data.Calc
import com.gymnexus.app.data.Member
import com.gymnexus.app.data.MemberStatus
import com.gymnexus.app.data.Payment
import com.gymnexus.app.data.Subscription
import org.junit.Assert.assertEquals
import org.junit.Test

class CalcTest {
    private val today = 20000L
    private fun member(id: Long) = Member(id = id, locationId = 1, name = "M$id", phone = "1", joinEpochDay = today)
    private fun sub(mid: Long, end: Long, amt: Double = 1000.0) =
        Subscription(id = mid, memberId = mid, locationId = 1, planId = 1, planName = "Monthly", startEpochDay = end - 29, endEpochDay = end, amount = amt)

    @Test fun statuses() {
        val rows = Calc.rows(
            listOf(member(1), member(2), member(3), member(4)),
            listOf(sub(1, today + 20), sub(2, today + 3), sub(3, today - 1)),
            listOf(Payment(subscriptionId = 1, memberId = 1, locationId = 1, amount = 400.0, epochDay = today)),
            today
        ).associateBy { it.member.id }
        assertEquals(MemberStatus.ACTIVE, rows[1]!!.status)
        assertEquals(MemberStatus.EXPIRING, rows[2]!!.status)
        assertEquals(MemberStatus.OVERDUE, rows[3]!!.status)
        assertEquals(MemberStatus.NO_PLAN, rows[4]!!.status)
        assertEquals(600.0, rows[1]!!.balance, 0.001)
    }

    @Test fun money() {
        assertEquals("₹1,500", Calc.money("₹", 1500.0))
    }
}
