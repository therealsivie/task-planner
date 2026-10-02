package it.sivieri.taskplanner.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Clock che i test possono spostare. Di default è venerdì 2 ottobre 2026, ore 10 a Roma. */
public class TestClock extends Clock {

    public static final LocalDate DEFAULT_TODAY = LocalDate.of(2026, 10, 2);
    private static final ZoneId ZONE = ZoneId.of("Europe/Rome");

    private Instant instant;

    public TestClock() {
        reset();
    }

    public final void reset() {
        setToday(DEFAULT_TODAY);
    }

    public void setToday(LocalDate date) {
        instant = date.atTime(10, 0).atZone(ZONE).toInstant();
    }

    public void advance(Duration duration) {
        instant = instant.plus(duration);
    }

    @Override
    public ZoneId getZone() {
        return ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant, zone);
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
