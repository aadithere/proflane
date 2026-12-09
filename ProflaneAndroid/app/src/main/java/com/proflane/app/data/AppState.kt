package com.proflane.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Holds the signed-in user, listings and the active scan.
 * Every call goes to the Proflane API; sample content is a fallback when it is offline.
 */
class AppState(private val scope: CoroutineScope) {

    var user by mutableStateOf<UserDto?>(null)
        private set
    var marketplace by mutableStateOf(SampleVehicles.marketplace)
        private set
    var saved by mutableStateOf(SampleVehicles.saved)
        private set
    var scan by mutableStateOf<ScanSnapshot?>(null)
        private set
    var openedReport by mutableStateOf<Vehicle?>(null)
        private set
    var bodyGuide by mutableStateOf<BodyGuide?>(null)
        private set
    var inspection by mutableStateOf<BodyInspection?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var offline by mutableStateOf(false)
        private set

    private fun <T> run(showBusy: Boolean = true, block: suspend () -> T, done: (T) -> Unit = {}) {
        scope.launch {
            if (showBusy) busy = true
            error = null
            try {
                val result = block()
                offline = false
                done(result)
            } catch (e: ApiException) {
                offline = false
                error = e.message
            } catch (e: IOException) {
                offline = true
                error = "Cannot reach the Proflane server. Start it on port 8787 and try again."
            } catch (e: Exception) {
                error = e.message ?: "Something went wrong."
            } finally {
                if (showBusy) busy = false
            }
        }
    }

    fun clearError() {
        error = null
    }

    fun bootstrap() {
        run(showBusy = false, block = {
            val market = Api.marketplace()
            val savedList = if (Session.signedIn) Api.saved() else emptyList()
            val me = if (Session.signedIn) runCatching { Api.me() }.getOrNull() else null
            Triple(market, savedList, me)
        }, done = { (market, savedList, me) ->
            if (market.isNotEmpty()) marketplace = market
            // A signed-in user sees only what the server has for them.
            if (Session.signedIn) saved = savedList
            user = me
        })
    }

    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        run(block = { Api.signIn(email.trim(), password) }, done = { user ->
            this.user = user
            onSuccess()
            refreshSaved()
            refreshMarketplace()
        })
    }

    fun signUp(name: String, email: String, password: String, onSuccess: () -> Unit) {
        run(block = { Api.signUp(name.trim(), email.trim(), password) }, done = { user ->
            this.user = user
            onSuccess()
            refreshSaved()
            refreshMarketplace()
        })
    }

    fun signInWithProvider(provider: String, onSuccess: () -> Unit) {
        run(block = { Api.signInWithProvider(provider) }, done = { user ->
            this.user = user
            onSuccess()
            refreshSaved()
        })
    }

    fun signOut(onDone: () -> Unit) {
        scope.launch {
            runCatching { Api.signOut() }
            user = null
            saved = emptyList()
            scan = null
            openedReport = null
            onDone()
        }
    }

    fun refreshMarketplace() {
        run(showBusy = false, block = { Api.marketplace() }, done = { list ->
            if (list.isNotEmpty()) marketplace = list
        })
    }

    fun refreshSaved() {
        if (!Session.signedIn) return
        run(showBusy = false, block = { Api.saved() }, done = { list -> saved = list })
    }

    /** Home screen VIN or plate box. */
    fun verify(query: String, onDone: (Vehicle) -> Unit) {
        if (query.isBlank()) {
            error = "Enter a plate or a 17-digit VIN."
            return
        }
        run(block = { Api.verify(query) }, done = { vehicle ->
            openedReport = vehicle
            onDone(vehicle)
        })
    }

    /** Open the full report for a saved or listed car. */
    fun openReport(vehicle: Vehicle, onDone: () -> Unit) {
        openedReport = vehicle
        onDone()
        if (vehicle.history.isEmpty()) {
            run(showBusy = false, block = { Api.report(vehicle.vin) }, done = { full ->
                openedReport = full
            })
        }
    }

    fun isSaved(vin: String): Boolean = saved.any { it.vin == vin }

    fun toggleSaved(vehicle: Vehicle) {
        run(showBusy = false, block = {
            if (isSaved(vehicle.vin)) Api.unsave(vehicle.vin) else Api.save(vehicle.vin)
        }, done = { list -> saved = list })
    }

    fun startScan() {
        scan = null
        run(block = { Api.startScan() }, done = { started -> scan = started })
    }

    fun scanStep(step: String, image: ByteArray) {
        val current = scan ?: return
        run(block = { Api.scanStep(current.id, step, image) }, done = { next -> scan = next })
    }

    fun updateScan(snapshot: ScanSnapshot) {
        scan = snapshot
    }

    /** Lighting and panel instructions for the AI body scan. */
    fun loadBodyGuide() {
        if (bodyGuide != null) return
        run(showBusy = false, block = { Api.inspectGuide() }, done = { bodyGuide = it })
    }

    fun inspectBody(vin: String, panel: String, image: ByteArray) {
        inspection = null
        run(block = { Api.inspectBody(vin, panel, image) }, done = { inspection = it })
    }

    fun resetInspection() {
        inspection = null
        error = null
    }
}
