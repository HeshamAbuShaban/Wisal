package ps.wisal.app.ui.theme

import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue

/**
 * Semantic color families borrowed from the team's Figma status language:
 * green = open/available, blue = internet, amber = electricity/seats/stale,
 * red = unavailable, neutral = unknown.
 */
enum class StatusTone {
    GREEN,
    BLUE,
    AMBER,
    RED,
    NEUTRAL,
}

fun statusToneFor(
    service: Service?,
    value: StatusValue,
    stale: Boolean = false,
): StatusTone = when {
    stale -> StatusTone.AMBER
    value == StatusValue.UNAVAILABLE -> StatusTone.RED
    value == StatusValue.UNKNOWN -> StatusTone.NEUTRAL
    service == Service.ELECTRICITY -> StatusTone.AMBER
    service == Service.INTERNET -> StatusTone.BLUE
    else -> StatusTone.GREEN
}

fun seatsTone(
    seats: Int?,
    stale: Boolean = false,
): StatusTone = when {
    stale -> StatusTone.AMBER
    seats == null -> StatusTone.NEUTRAL
    seats <= 0 -> StatusTone.RED
    else -> StatusTone.AMBER
}

fun serviceStatusValueLabel(
    service: Service,
    value: StatusValue,
): String = when (service) {
    Service.ELECTRICITY -> when (value) {
        StatusValue.AVAILABLE -> "متوفرة"
        StatusValue.UNAVAILABLE -> "غير متوفرة"
        StatusValue.UNKNOWN -> "غير معروفة"
    }

    Service.INTERNET -> when (value) {
        StatusValue.AVAILABLE -> "متوفر"
        StatusValue.UNAVAILABLE -> "غير متوفر"
        StatusValue.UNKNOWN -> "غير معروف"
    }

    Service.CHARGING -> when (value) {
        StatusValue.AVAILABLE -> "متوفر"
        StatusValue.UNAVAILABLE -> "غير متوفر"
        StatusValue.UNKNOWN -> "غير معروف"
    }

    Service.WORKSPACE -> when (value) {
        StatusValue.AVAILABLE -> "متوفرة"
        StatusValue.UNAVAILABLE -> "غير متوفرة"
        StatusValue.UNKNOWN -> "غير معروفة"
    }
}
