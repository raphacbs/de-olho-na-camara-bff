package br.com.deolhonacamara.api.service;

import java.util.Locale;
import java.util.Set;

public final class CivilNames {

    private static final Set<String> SMALL = Set.of("de", "da", "do", "das", "dos", "e");

    private CivilNames() {
    }

    public static String present(String raw) {
        if (raw == null || raw.isBlank()) {
            return raw;
        }
        String[] parts = raw.toLowerCase(Locale.ROOT).trim().split("\\s+");
        StringBuilder name = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                name.append(' ');
            }
            String part = parts[i];
            if (part.isEmpty()) {
                continue;
            }
            if (i > 0 && SMALL.contains(part)) {
                name.append(part);
            } else {
                name.append(Character.toUpperCase(part.charAt(0)));
                if (part.length() > 1) {
                    name.append(part.substring(1));
                }
            }
        }
        return name.toString();
    }
}
