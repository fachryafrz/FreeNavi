package dev.freenavi.data

import android.content.Context
import dev.freenavi.shared.IncidentType
import dev.freenavi.shared.LatLng
import dev.freenavi.shared.RoadIncident
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class IncidentRepository(context: Context) {
    private val file = File(context.filesDir, "road_incidents.json")
    private val json = Json { ignoreUnknownKeys = true }

    private val _incidents = MutableStateFlow(loadFromDisk())
    val incidents: StateFlow<List<RoadIncident>> = _incidents.asStateFlow()

    fun reportIncident(type: IncidentType, location: LatLng, note: String = "") {
        val item = RoadIncident(
            id = UUID.randomUUID().toString(),
            type = type,
            location = location,
            note = note,
            reportedAtEpochMs = System.currentTimeMillis(),
        )
        val updated = (_incidents.value + item).takeLast(100)
        _incidents.value = updated
        saveToDisk(updated)
    }

    fun clearExpired(maxAgeMs: Long = 6 * 60 * 60 * 1000L) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        val filtered = _incidents.value.filter { it.reportedAtEpochMs >= cutoff }
        _incidents.value = filtered
        saveToDisk(filtered)
    }

    private fun loadFromDisk(): List<RoadIncident> {
        if (!file.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<RoadIncident>>(file.readText())
        }.getOrDefault(emptyList())
    }

    private fun saveToDisk(items: List<RoadIncident>) {
        runCatching {
            file.writeText(json.encodeToString(items))
        }
    }
}
