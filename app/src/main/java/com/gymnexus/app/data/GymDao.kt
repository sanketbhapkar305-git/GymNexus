package com.gymnexus.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GymDao {
    // ---------- Business profile ----------
    @Query("SELECT * FROM business_profile WHERE id = 1")
    fun profile(): Flow<BusinessProfile?>

    @Query("SELECT * FROM business_profile WHERE id = 1")
    suspend fun profileNow(): BusinessProfile?

    @Upsert
    suspend fun saveProfile(p: BusinessProfile)

    // ---------- Locations ----------
    @Query("SELECT * FROM locations ORDER BY name")
    fun locations(): Flow<List<GymLocation>>

    @Query("SELECT * FROM locations ORDER BY name")
    suspend fun locationsNow(): List<GymLocation>

    @Insert
    suspend fun insertLocation(l: GymLocation): Long

    @Update
    suspend fun updateLocation(l: GymLocation)

    // ---------- Members ----------
    @Query("SELECT * FROM members ORDER BY name COLLATE NOCASE")
    fun allMembers(): Flow<List<Member>>

    @Query("SELECT * FROM members WHERE id = :id")
    fun member(id: Long): Flow<Member?>

    @Query("SELECT * FROM members WHERE id = :id")
    suspend fun memberNow(id: Long): Member?

    @Insert
    suspend fun insertMember(m: Member): Long

    @Update
    suspend fun updateMember(m: Member)

    @Query("DELETE FROM members WHERE id = :id")
    suspend fun deleteMember(id: Long)

    // ---------- Plans ----------
    @Query("SELECT * FROM plans ORDER BY durationDays")
    fun allPlans(): Flow<List<Plan>>

    @Insert
    suspend fun insertPlan(p: Plan): Long

    @Update
    suspend fun updatePlan(p: Plan)

    // ---------- Subscriptions ----------
    @Query("SELECT * FROM subscriptions")
    fun allSubscriptions(): Flow<List<Subscription>>

    @Query("SELECT * FROM subscriptions")
    suspend fun subscriptionsNow(): List<Subscription>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun subscriptionNow(id: Long): Subscription?

    @Insert
    suspend fun insertSubscription(s: Subscription): Long

    @Update
    suspend fun updateSubscription(s: Subscription)

    @Query("UPDATE subscriptions SET status = 'ENDED' WHERE memberId = :memberId AND status != 'ENDED'")
    suspend fun endSubscriptionsFor(memberId: Long)

    @Query("DELETE FROM subscriptions WHERE memberId = :memberId")
    suspend fun deleteSubscriptionsFor(memberId: Long)

    // ---------- Payments ----------
    @Query("SELECT * FROM payments ORDER BY epochDay DESC, id DESC")
    fun allPayments(): Flow<List<Payment>>

    @Query("SELECT * FROM payments")
    suspend fun paymentsNow(): List<Payment>

    @Query("SELECT COUNT(*) FROM payments")
    suspend fun paymentCount(): Int

    @Insert
    suspend fun insertPayment(p: Payment): Long

    @Query("DELETE FROM payments WHERE memberId = :memberId")
    suspend fun deletePaymentsFor(memberId: Long)

    // ---------- Backup / restore ----------
    @Query("SELECT * FROM members")
    suspend fun membersNow(): List<Member>

    @Query("SELECT * FROM plans")
    suspend fun plansNow(): List<Plan>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putLocations(l: List<GymLocation>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMembers(l: List<Member>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPlans(l: List<Plan>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSubscriptions(l: List<Subscription>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPayments(l: List<Payment>)

    @Query("DELETE FROM payments") suspend fun clearPayments()
    @Query("DELETE FROM subscriptions") suspend fun clearSubscriptions()
    @Query("DELETE FROM plans") suspend fun clearPlans()
    @Query("DELETE FROM members") suspend fun clearMembers()
    @Query("DELETE FROM locations") suspend fun clearLocations()
    @Query("DELETE FROM business_profile") suspend fun clearProfile()
}
