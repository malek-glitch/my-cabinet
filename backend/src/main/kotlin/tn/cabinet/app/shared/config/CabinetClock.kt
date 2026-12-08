package tn.cabinet.app.shared.config

import org.springframework.stereotype.Component
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * "Now" and "today" on the cabinet's wall clock. Instants stay UTC everywhere; this is only for
 * comparing with wall-clock values such as appointment times (APP_TIME_ZONE, default Africa/Tunis).
 */
@Component
class CabinetClock(private val clock: Clock, props: AppProperties) {
    val zone: ZoneId = ZoneId.of(props.timeZone)

    fun now(): LocalDateTime = LocalDateTime.now(clock.withZone(zone))

    fun today(): LocalDate = LocalDate.now(clock.withZone(zone))
}
