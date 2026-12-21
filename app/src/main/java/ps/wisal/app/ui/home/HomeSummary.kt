package ps.wisal.app.ui.home

import java.time.Instant
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue

data class HomeStatusSummary(
    val loadedCount: Int = 0,
    val freshCount: Int = 0,
    val availableNowCount: Int = 0,
    val electricityAvailableCount: Int = 0,
    val internetAvailableCount: Int = 0,
    val reportedSeats: Int = 0,
    val hasSeatsInfo: Boolean = false,
    val latestFreshReport: Instant? = null,
    val latestReport: Instant? = null,
) {
    val staleCount: Int get() = loadedCount - freshCount
}

fun summarizeHomeStatus(
    places: List<Place>,
    now: Instant = Instant.now(),
): HomeStatusSummary {
    var freshCount = 0
    var availableNowCount = 0
    var electricityCount = 0
    var internetCount = 0
    var reportedSeats = 0
    var hasSeatsInfo = false
    var latestFreshReport: Instant? = null
    var latestReport: Instant? = null

    places.forEach { place ->
        val live = place.liveStatus
        val reportedAt = live.reportedAt
        if (reportedAt != null && (latestReport == null || reportedAt.isAfter(latestReport))) {
            latestReport = reportedAt
        }
        if (live.isEffectivelyStale(now)) return@forEach

        freshCount++
        if (reportedAt != null && (latestFreshReport == null || reportedAt.isAfter(latestFreshReport))) {
            latestFreshReport = reportedAt
        }

        val hasElectricity = live.electricity == StatusValue.AVAILABLE
        val hasInternet = live.internet == StatusValue.AVAILABLE
        if (hasElectricity) electricityCount++
        if (hasInternet) internetCount++
        if (hasElectricity || hasInternet) availableNowCount++

        live.availableSeats?.let { seats ->
            reportedSeats += seats.coerceAtLeast(0)
            hasSeatsInfo = true
        }
    }

    return HomeStatusSummary(
        loadedCount = places.size,
        freshCount = freshCount,
        availableNowCount = availableNowCount,
        electricityAvailableCount = electricityCount,
        internetAvailableCount = internetCount,
        reportedSeats = reportedSeats,
        hasSeatsInfo = hasSeatsInfo,
        latestFreshReport = latestFreshReport,
        latestReport = latestReport,
    )
}

fun homeServiceStatusLabel(
    service: Service,
    value: StatusValue,
    stale: Boolean,
): String {
    val name = when (service) {
        Service.ELECTRICITY -> "كهرباء"
        Service.INTERNET -> "إنترنت"
        Service.CHARGING -> "شحن"
        Service.WORKSPACE -> "مساحة عمل"
    }
    if (stale) return "$name · تقرير قديم"
    return when (service) {
        Service.ELECTRICITY -> when (value) {
            StatusValue.AVAILABLE -> "كهرباء متوفرة"
            StatusValue.UNAVAILABLE -> "بلا كهرباء"
            StatusValue.UNKNOWN -> "الكهرباء غير معروفة"
        }

        Service.INTERNET -> when (value) {
            StatusValue.AVAILABLE -> "إنترنت متوفر"
            StatusValue.UNAVAILABLE -> "بلا إنترنت"
            StatusValue.UNKNOWN -> "الإنترنت غير معروف"
        }

        Service.CHARGING, Service.WORKSPACE -> when (value) {
            StatusValue.AVAILABLE -> "$name متوفرة"
            StatusValue.UNAVAILABLE -> "بلا $name"
            StatusValue.UNKNOWN -> "$name غير معروفة"
        }
    }
}
