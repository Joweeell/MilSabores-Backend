package cl.milsabores.api.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

public final class LocationValidator {

    private static final Map<String, List<String>> REGIONS = load();

    private LocationValidator() {}

    private static Map<String, List<String>> load() {
        try (var input = LocationValidator.class
                .getResourceAsStream("/chile-regions.json")) {

            return new ObjectMapper().readValue(
                input,
                new TypeReference<Map<String, List<String>>>() {}
            );

        } catch (Exception e) {
            throw new IllegalStateException(
                "No se pudo cargar el catalogo geografico.", e
            );
        }
    }

    public static boolean isValid(String region, String comuna) {
        if (region == null || comuna == null) return false;

        return REGIONS.entrySet().stream()
            .filter(entry -> entry.getKey()
                .equalsIgnoreCase(region.trim()))
            .anyMatch(entry -> entry.getValue().stream()
                .anyMatch(value -> value
                    .equalsIgnoreCase(comuna.trim())));
    }
}