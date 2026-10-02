package it.sivieri.taskplanner.task;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.Instant;

/**
 * Salva gli istanti come millisecondi dall'epoch. SQLite non ha un tipo data/ora: con un converter
 * esplicito il formato sul file non dipende dalla configurazione del driver JDBC.
 */
@Converter
public class InstantMillisConverter implements AttributeConverter<Instant, Long> {

    @Override
    public Long convertToDatabaseColumn(Instant instant) {
        return instant == null ? null : instant.toEpochMilli();
    }

    @Override
    public Instant convertToEntityAttribute(Long millis) {
        return millis == null ? null : Instant.ofEpochMilli(millis);
    }
}
