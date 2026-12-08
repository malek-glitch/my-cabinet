package tn.cabinet.app.shared.persistence

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import java.time.Instant
import java.time.LocalDate

/*
 * SQLite has no date types. Rather than depend on the JDBC driver's defaults, every temporal
 * attribute is converted explicitly (see the conventions at the top of V1__identity.sql):
 *  - Instant   -> integer, epoch milliseconds (UTC, sorts and compares numerically)
 *  - LocalDate -> text, ISO 'YYYY-MM-DD' (sorts as text, readable in the sqlite3 shell)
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
