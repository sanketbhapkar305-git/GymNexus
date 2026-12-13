package com.gymnexus.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gymnexus.app.GymNexusApp
import com.gymnexus.app.data.BusinessProfile
import com.gymnexus.app.data.GymLocation
import com.gymnexus.app.data.Member
import com.gymnexus.app.data.MemberRow
import com.gymnexus.app.data.Payment
import com.gymnexus.app.data.Plan
import com.gymnexus.app.data.Subscription
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** null = "All locations" (only meaningful on dashboard/reports). */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = (app as GymNexusApp).repo
    private val prefs = app.getSharedPreferences("gymnexus", Context.MODE_PRIVATE)

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(init: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.Eagerly, init)

    /** Loading sentinel: profile flow emits null until first DB read; use [ready]. */
    private val profileState: StateFlow<Pair<Boolean, BusinessProfile?>> =
        repo.profile.map { true to it }.state(false to null)
    val ready: StateFlow<Boolean> = profileState.map { it.first }.state(false)
    val profile: StateFlow<BusinessProfile?> = profileState.map { it.second }.state(null)
    val locations: StateFlow<List<GymLocation>> = repo.locations.state(emptyList())
    val plans: StateFlow<List<Plan>> = repo.plans.state(emptyList())
    val subscriptions: StateFlow<List<Subscription>> = repo.subscriptions.state(emptyList())
    val payments: StateFlow<List<Payment>> = repo.payments.state(emptyList())
    val rows: StateFlow<List<MemberRow>> = repo.rows.state(emptyList())

    private val _selected = MutableStateFlow(prefs.getLong("location", -1L).takeIf { it > 0 })
    val selectedLocation: StateFlow<Long?> = _selected

    /** Location used by location-scoped screens: selected, or first location when "All". */
    val scopedLocation: StateFlow<Long?> = combine(_selected, locations) { s, l ->
        s?.takeIf { id -> l.any { it.id == id } } ?: l.firstOrNull()?.id
    }.state(null)

    val scopedRows: StateFlow<List<MemberRow>> = combine(rows, scopedLocation) { r, loc ->
        r.filter { it.member.locationId == loc }
    }.state(emptyList())

    /** Rows for dashboard: respects "All locations". */
    val dashboardRows: StateFlow<List<MemberRow>> = combine(rows, _selected) { r, loc ->
        if (loc == null) r else r.filter { it.member.locationId == loc }
    }.state(emptyList())

    val locationMap: StateFlow<Map<Long, GymLocation>> = locations.map { l -> l.associateBy { it.id } }.state(emptyMap())

    fun selectLocation(id: Long?) {
        _selected.value = id
        prefs.edit().putLong("location", id ?: -1L).apply()
    }

    fun launch(block: suspend () -> Unit) = viewModelScope.launch { block() }

    fun completeOnboarding(profile: BusinessProfile, locName: String, locAddress: String, locPhone: String) = launch {
        repo.saveProfile(profile)
        val id = repo.addLocation(locName, locAddress, locPhone)
        selectLocation(id)
    }

    fun saveMember(m: Member, onSaved: (Long) -> Unit) = launch { onSaved(repo.saveMember(m)) }
}
