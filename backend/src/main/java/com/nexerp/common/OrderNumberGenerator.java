package com.nexerp.common;

import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.function.Function;

/**
 * Generates human-readable order/invoice numbers (e.g. "SO-2026-000123") in
 * application code instead of via a DB sequence. The test database is built
 * from Hibernate's create-drop DDL, not the Flyway migrations, so a raw
 * CREATE SEQUENCE would never exist there - keeping numbering here means it
 * behaves identically on Postgres and in tests.
 *
 * The sequence number is derived from a count of existing rows sharing the
 * same year prefix, so two orders created in the same instant could in
 * theory race for the same number; the target column's UNIQUE constraint
 * turns that into a request failure rather than silent duplication, which
 * is an acceptable trade-off at this project's current scale.
 */
@Component
public class OrderNumberGenerator {

    public String generate(String prefix, Function<String, Long> countByPrefix) {
        String yearPrefix = prefix + "-" + Year.now().getValue() + "-";
        long sequence = countByPrefix.apply(yearPrefix) + 1;
        return yearPrefix + "%06d".formatted(sequence);
    }
}
