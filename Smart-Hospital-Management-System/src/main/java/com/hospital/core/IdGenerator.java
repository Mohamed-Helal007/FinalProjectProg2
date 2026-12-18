package com.hospital.core;

import java.time.Year;
import java.util.Collection;

public final class IdGenerator {

    private IdGenerator() {
    }

    public static String nextSequentialId(String prefix, int startNumber, int padWidth, Collection<String> existingIds) {
        if (prefix == null || prefix.isBlank()) {
            throw new IllegalArgumentException("ID prefix must not be blank.");
        }
        int maxNum = startNumber - 1;
        if (existingIds != null) {
            for (String existing : existingIds) {
                if (existing != null && existing.startsWith(prefix)) {
                    String suffix = existing.substring(prefix.length());
                    try {
                        int parsed = Integer.parseInt(suffix);
                        if (parsed > maxNum) {
                            maxNum = parsed;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        int next = maxNum + 1;
        return prefix + String.format("%0" + Math.max(1, padWidth) + "d", next);
    }

    public static String nextYearlyId(String moduleCode, Collection<String> existingIds) {
        String prefix = moduleCode + "-" + Year.now().getValue() + "-";
        return nextSequentialId(prefix, 1, 4, existingIds);
    }
}
