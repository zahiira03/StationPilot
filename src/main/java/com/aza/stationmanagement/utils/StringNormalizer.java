package com.aza.stationmanagement.utils;

import java.util.Locale;

public final class StringNormalizer {

    private StringNormalizer() {
        // Empêche l'instanciation de la classe
    }

    public static String normalizeIdentifier(String value) {
        if (value == null) {
            return null;
        }

        return value
                .trim()
                .toUpperCase(Locale.ROOT);
    }

    public static String normalizeUsername(String value) {
        if (value == null) {
            return null;
        }

        return value
                .trim()
                .toLowerCase(Locale.ROOT);
    }
}