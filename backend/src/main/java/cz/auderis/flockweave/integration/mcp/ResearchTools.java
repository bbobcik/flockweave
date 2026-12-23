package cz.auderis.flockweave.integration.mcp;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;

interface ResearchTools {
    List<Definition> definitions();

    record Definition(String name, String description, Map<String, Object> properties,
            List<String> required, BiFunction<Access, Map<String, Object>, Object> handler) {}

    record Input(Map<String, Object> values) {
        String text(String key) {
            if (values.get(key) instanceof String value && !value.isBlank()) {
                return value;
            }
            throw new IllegalArgumentException(key);
        }

        UUID id(String key) {
            final String value = text(key);
            final UUID id = UUID.fromString(value);
            if (!id.toString().equalsIgnoreCase(value)) {
                throw new IllegalArgumentException(key);
            }
            return id;
        }

        @Nullable UUID optionalId(String key) {
            return values.containsKey(key) ? id(key) : null;
        }

        int number(String key, int fallback) {
            if (values.getOrDefault(key, fallback) instanceof Integer value) {
                return value;
            }
            throw new IllegalArgumentException(key);
        }

        boolean flag(String key) {
            if (values.getOrDefault(key, false) instanceof Boolean value) {
                return value;
            }
            throw new IllegalArgumentException(key);
        }
    }

    default Definition define(String name, String description, BiFunction<Access, Input, Object> handler,
            String... fields) {
        final Map<String, Object> properties = new LinkedHashMap<>();
        final List<String> required = new ArrayList<>();
        for (final String field : fields) {
            final String key = field.endsWith("?") ? field.substring(0, field.length() - 1) : field;
            if (field.equals(key)) {
                required.add(key);
            }
            properties.put(key, schema(key));
        }
        return new Definition(name, description, properties, required, (access, args) -> handler.apply(access, new Input(args)));
    }

    private static Map<String, Object> schema(String key) {
        if (key.endsWith("Id") || key.equals("directedTo")) {
            return Map.of("type", "string", "format", "uuid");
        }
        return switch (key) {
            case "priority" -> Map.of("type", "integer", "minimum", 0, "maximum", 100);
            case "checkpointMinutes" -> Map.of("type", "integer", "minimum", 1, "maximum", 10080);
            case "finished", "costly", "limited", "grant", "objection", "accepted" -> Map.of("type", "boolean");
            default -> Map.of("type", "string", "minLength", 1);
        };
    }
}
