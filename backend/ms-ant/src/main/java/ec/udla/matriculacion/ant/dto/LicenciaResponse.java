package ec.udla.matriculacion.ant.dto;

/**
 * Respuesta al front.
 *
 * @param fuente  ANT  = consulta en vivo exitosa (y se actualizó la caché)
 *                CACHE = respuesta reciente desde Redis (no se llamó a la ANT)
 *                CACHE_RESPALDO = la ANT falló y se devolvió el último dato bueno guardado
 * @param mensaje aviso legible para el usuario
 */
public record LicenciaResponse(
        String fuente,
        String mensaje,
        LicenciaInfo datos
) {
}
