package com.cmms.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/** Generates unique, monotonically increasing work order numbers for this JVM instance. */
@Component
public class WoNumberGenerator {

    private final AtomicLong seq = new AtomicLong(System.currentTimeMillis());

    public String next() {
        return "WO-" + seq.incrementAndGet();
    }
}
