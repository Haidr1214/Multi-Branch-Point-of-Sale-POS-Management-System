package com.pos.business.service.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/** Generates readable unique ids such as {@code S20261128-153012-7F3A}. */
public final class IdGenerator {
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private IdGenerator() { }

    /** @return prefix + timestamp + 4 random hex digits */
    public static String next(String prefix) {
        return prefix + LocalDateTime.now().format(F) + "-"
                + String.format("%04X", ThreadLocalRandom.current().nextInt(0x10000));
    }
}
