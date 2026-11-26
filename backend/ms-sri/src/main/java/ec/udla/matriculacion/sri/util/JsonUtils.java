package ec.udla.matriculacion.sri.util;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Iterator;
import java.util.Map;

/**
 * Lectura tolerante de campos: el SRI no documenta formalmente sus respuestas,
 * así que se prueban varios nombres posibles y la búsqueda no distingue mayúsculas.
 */
public final class JsonUtils {

    private JsonUtils() {
    }

    public static String text(JsonNode node, String... candidates) {
        if (node == null || !node.isObject()) {
            return null;
        }
        for (String c : candidates) {
            JsonNode v = findIgnoreCase(node, c);
            if (v != null && !v.isNull() && !v.isContainerNode()) {
                String s = v.asText().trim();
                if (!s.isEmpty()) {
                    return s;
                }
            }
        }
        return null;
    }

    public static JsonNode findIgnoreCase(JsonNode node, String field) {
        if (node == null || !node.isObject()) {
            return null;
        }
        if (node.has(field)) {
            return node.get(field);
        }
        Iterator<Map.Entry<String, JsonNode>> it = node.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            if (e.getKey().equalsIgnoreCase(field)) {
                return e.getValue();
            }
        }
        return null;
    }

    /** Si la respuesta es un arreglo devuelve su primer elemento. */
    public static JsonNode first(JsonNode node) {
        if (node != null && node.isArray()) {
            return node.isEmpty() ? null : node.get(0);
        }
        return node;
    }
}
