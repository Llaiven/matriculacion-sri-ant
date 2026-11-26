package ec.udla.matriculacion.ant.dto;

import java.util.Map;

/** Una fila de la tabla de citaciones de la ANT (columnas tal como vienen en el portal). */
public record Citacion(Map<String, String> campos) {
}
