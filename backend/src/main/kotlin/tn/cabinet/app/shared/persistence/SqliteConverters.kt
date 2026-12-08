package tn.cabinet.app.shared.persistence

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/*
 * SQLite has no date types. Rather than depend on the JDBC driver's defaults, every temporal
 * attribute is converted explicitly (see the conventions at the top of V1__identity.sql):
 *  - Instant   -> integer, epoch milliseconds (UTC, sorts and compares numerically)
 *  - LocalDate -> text, ISO 'YYYY-MM-DD' (sorts as text, readable in the sqlite3 shell)
 *  - LocalDateTime -> text, 'YYYY-MM-DDTHH:MM' (appointments: wall-clock times in the cabinet,
 *    so the agenda never shifts with the server's time zone)
 * autoApply covers every entity attribute of these types, JPQL parameters included.
 * UUIDs are stored as text through `hibernate.type.preferred_uuid_jdbc_type: CHAR`.
 */

@Converter(autoApply = true)
class InstantConverter : AttributeConverter<Instant, Long> {
    override fun convertToDatabaseColumn(attribute: Instant?): Long? = attribute?.toEpochMilli()

    override fun convertToEntityAttribute(dbData: Long?): Instant? = dbData?.let(Instant::ofEpochMilli)
}

@Converter(autoApply = true)
class LocalDateConverter : AttributeConverter<LocalDate, String> {
    override fun convertToDatabaseColumn(attribute: LocalDate?): String? = attribute?.toString()

    override fun convertToEntityAttribute(dbData: String?): LocalDate? = dbData?.let(LocalDate::parse)
}

@Converter(autoApply = true)
class LocalDateTimeConverter : AttributeConverter<LocalDateTime, String> {
    override fun convertToDatabaseColumn(attribute: LocalDateTime?): String? =
        attribute?.truncatedTo(ChronoUnit.MINUTES)?.format(MINUTES)

    override fun convertToEntityAttribute(dbData: String?): LocalDateTime? = dbData?.let(LocalDateTime::parse)

    private companion object {
        val MINUTES: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
    }
}
