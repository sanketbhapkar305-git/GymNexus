package com.gymnexus.app.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject

class Repository(private val db: GymDatabase, private val context: Context) {
    private val dao = db.dao()

    val profile: Flow<BusinessProfile?> = dao.profile()
    val locations: Flow<List<GymLocation>> = dao.locations()
    val plans: Flow<List<Plan>> = dao.allPlans()
    val payments: Flow<List<Payment>> = dao.allPayments()
    val subscriptions: Flow<List<Subscription>> = dao.allSubscriptions()

    val rows: Flow<List<MemberRow>> = combine(dao.allMembers(), dao.allSubscriptions(), dao.allPayments()) { m, s, p ->
        Calc.rows(m, s, p)
    }

    suspend fun saveProfile(p: BusinessProfile) = dao.saveProfile(p)
    suspend fun profileNow() = dao.profileNow()
    suspend fun locationsNow() = dao.locationsNow()

    suspend fun addLocation(name: String, address: String, phone: String): Long {
        val id = dao.insertLocation(GymLocation(name = name.trim(), address = address.trim(), phone = phone.trim()))
        // Seed sensible default plans for every new location.
        listOf(
            Triple("Monthly", 30, 1000.0),
            Triple("Quarterly", 90, 2700.0),
            Triple("Half-yearly", 180, 5000.0),
            Triple("Yearly", 365, 9000.0)
        ).forEach { (n, d, p) -> dao.insertPlan(Plan(locationId = id, name = n, durationDays = d, price = p)) }
        return id
    }

    suspend fun updateLocation(l: GymLocation) = dao.updateLocation(l)
    suspend fun savePlan(p: Plan) = if (p.id == 0L) dao.insertPlan(p).let { } else dao.updatePlan(p)
    fun member(id: Long) = dao.member(id)

    suspend fun saveMember(m: Member): Long =
        if (m.id == 0L) dao.insertMember(m) else { dao.updateMember(m); m.id }

    suspend fun deleteMember(id: Long) = db.withTransaction {
        dao.deletePaymentsFor(id); dao.deleteSubscriptionsFor(id); dao.deleteMember(id)
    }

    /** Moving location ends memberships – plans are location-specific. */
    suspend fun moveMember(memberId: Long, newLocationId: Long) = db.withTransaction {
        val m = dao.memberNow(memberId) ?: return@withTransaction
        dao.endSubscriptionsFor(memberId)
        dao.updateMember(m.copy(locationId = newLocationId))
    }

    private suspend fun nextReceiptNo(): String = "GNX-%05d".format(dao.paymentCount() + 1)

    /** Start or renew. Renewal starting before the old end continues from that end date. */
    suspend fun subscribe(
        member: Member, plan: Plan, startEpochDay: Long, discount: Double, paidNow: Double, mode: String
    ): Long = db.withTransaction {
        dao.endSubscriptionsFor(member.id)
        val subId = dao.insertSubscription(
            Subscription(
                memberId = member.id, locationId = member.locationId, planId = plan.id, planName = plan.name,
                startEpochDay = startEpochDay, endEpochDay = startEpochDay + plan.durationDays - 1,
                amount = plan.price, discount = discount
            )
        )
        if (paidNow > 0) {
            dao.insertPayment(
                Payment(
                    subscriptionId = subId, memberId = member.id, locationId = member.locationId,
                    amount = paidNow, epochDay = Dates.today(), mode = mode, receiptNo = nextReceiptNo()
                )
            )
        }
        subId
    }

    suspend fun addPayment(sub: Subscription, amount: Double, mode: String): Payment = db.withTransaction {
        val p = Payment(
            subscriptionId = sub.id, memberId = sub.memberId, locationId = sub.locationId,
            amount = amount, epochDay = Dates.today(), mode = mode, receiptNo = nextReceiptNo()
        )
        p.copy(id = dao.insertPayment(p))
    }

    suspend fun freeze(sub: Subscription) =
        dao.updateSubscription(sub.copy(status = SubStatus.FROZEN, frozenOnEpochDay = Dates.today()))

    /** Unfreeze extends the end date by the number of frozen days. */
    suspend fun unfreeze(sub: Subscription) {
        val frozenDays = (Dates.today() - (sub.frozenOnEpochDay ?: Dates.today())).coerceAtLeast(0)
        dao.updateSubscription(
            sub.copy(status = SubStatus.ACTIVE, frozenOnEpochDay = null, endEpochDay = sub.endEpochDay + frozenDays)
        )
    }

    // ---------------- Backup (JSON) ----------------
    suspend fun exportJson(): String {
        val root = JSONObject()
        root.put("app", "GymNexus"); root.put("version", 1); root.put("exportedAt", System.currentTimeMillis())
        dao.profileNow()?.let { p ->
            root.put("profile", JSONObject().apply {
                put("name", p.name); put("ownerName", p.ownerName); put("phone", p.phone)
                put("email", p.email); put("currency", p.currency); put("reminderTemplate", p.reminderTemplate)
            })
        }
        root.put("locations", JSONArray(dao.locationsNow().map { l ->
            JSONObject().put("id", l.id).put("name", l.name).put("address", l.address).put("phone", l.phone).put("createdAt", l.createdAt)
        }))
        root.put("members", JSONArray(dao.membersNow().map { m ->
            JSONObject().put("id", m.id).put("locationId", m.locationId).put("name", m.name).put("phone", m.phone)
                .put("altPhone", m.altPhone).put("email", m.email).put("address", m.address).put("gender", m.gender)
                .put("dob", m.dobEpochDay ?: JSONObject.NULL).put("emergencyName", m.emergencyName)
                .put("emergencyPhone", m.emergencyPhone).put("healthNotes", m.healthNotes)
                .put("join", m.joinEpochDay).put("active", m.active)
        }))
        root.put("plans", JSONArray(dao.plansNow().map { p ->
            JSONObject().put("id", p.id).put("locationId", p.locationId).put("name", p.name)
                .put("durationDays", p.durationDays).put("price", p.price).put("archived", p.archived)
        }))
        root.put("subscriptions", JSONArray(dao.subscriptionsNow().map { s ->
            JSONObject().put("id", s.id).put("memberId", s.memberId).put("locationId", s.locationId).put("planId", s.planId)
                .put("planName", s.planName).put("start", s.startEpochDay).put("end", s.endEpochDay).put("amount", s.amount)
                .put("discount", s.discount).put("status", s.status).put("frozenOn", s.frozenOnEpochDay ?: JSONObject.NULL)
        }))
        root.put("payments", JSONArray(dao.paymentsNow().map { p ->
            JSONObject().put("id", p.id).put("subscriptionId", p.subscriptionId).put("memberId", p.memberId)
                .put("locationId", p.locationId).put("amount", p.amount).put("day", p.epochDay).put("mode", p.mode)
                .put("receiptNo", p.receiptNo).put("note", p.note)
        }))
        return root.toString(2)
    }

    suspend fun importJson(text: String) {
        val r = JSONObject(text)
        require(r.optString("app") == "GymNexus") { "Not a GymNexus backup file" }
        fun JSONObject.optLongOrNull(k: String): Long? = if (isNull(k) || !has(k)) null else getLong(k)
        fun arr(k: String) = r.optJSONArray(k) ?: JSONArray()
        fun <T> JSONArray.map(f: (JSONObject) -> T) = (0 until length()).map { f(getJSONObject(it)) }

        db.withTransaction {
            val oldLogo = dao.profileNow()?.logoPath
            dao.clearPayments(); dao.clearSubscriptions(); dao.clearPlans(); dao.clearMembers(); dao.clearLocations(); dao.clearProfile()
            r.optJSONObject("profile")?.let { p ->
                dao.saveProfile(
                    BusinessProfile(
                        name = p.getString("name"), ownerName = p.optString("ownerName"), phone = p.optString("phone"),
                        email = p.optString("email"), currency = p.optString("currency", "₹"), logoPath = oldLogo,
                        reminderTemplate = p.optString("reminderTemplate", BusinessProfile.DEFAULT_TEMPLATE)
                    )
                )
            }
            dao.putLocations(arr("locations").map { GymLocation(it.getLong("id"), it.getString("name"), it.optString("address"), it.optString("phone"), it.optLong("createdAt")) })
            dao.putMembers(arr("members").map {
                Member(
                    it.getLong("id"), it.getLong("locationId"), it.getString("name"), it.optString("phone"), it.optString("altPhone"),
                    it.optString("email"), it.optString("address"), it.optString("gender"), it.optLongOrNull("dob"),
                    it.optString("emergencyName"), it.optString("emergencyPhone"), it.optString("healthNotes"),
                    it.getLong("join"), it.optBoolean("active", true)
                )
            })
            dao.putPlans(arr("plans").map { Plan(it.getLong("id"), it.getLong("locationId"), it.getString("name"), it.getInt("durationDays"), it.getDouble("price"), it.optBoolean("archived")) })
            dao.putSubscriptions(arr("subscriptions").map {
                Subscription(
                    it.getLong("id"), it.getLong("memberId"), it.getLong("locationId"), it.getLong("planId"), it.getString("planName"),
                    it.getLong("start"), it.getLong("end"), it.getDouble("amount"), it.optDouble("discount", 0.0),
                    it.optString("status", SubStatus.ACTIVE), it.optLongOrNull("frozenOn")
                )
            })
            dao.putPayments(arr("payments").map {
                Payment(
                    it.getLong("id"), it.getLong("subscriptionId"), it.getLong("memberId"), it.getLong("locationId"),
                    it.getDouble("amount"), it.getLong("day"), it.optString("mode", "Cash"), it.optString("receiptNo"), it.optString("note")
                )
            })
        }
    }
}
