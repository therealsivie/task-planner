package it.sivieri.taskplanner.task;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.LocalDate;

/**
 * Salva le date come testo ISO ({@code 2026-10-02}). Si legge aprendo il db a mano e l'ordine
 * alfabetico coincide con quello cronologico, quindi i confronti delle query (between, before) funzionano.
 */
@Converter
public class LocalDateTextConverter implements AttributeConverter<LocalDate, String> {

    @Override
    public String convertToDatabaseColumn(LocalDate date) {
        return date == null ? null : date.toString();
    }

    @Override
    public LocalDate convertToEntityAttribute(String text) {
        return text == null ? null : LocalDate.parse(text);
    }
}
