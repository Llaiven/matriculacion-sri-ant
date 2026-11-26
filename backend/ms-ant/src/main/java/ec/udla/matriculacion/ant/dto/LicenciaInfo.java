package ec.udla.matriculacion.ant.dto;

import java.time.Instant;
import java.util.List;

/** Datos de la licencia tal como se guardan en caché. */
public record LicenciaInfo(
        String cedula,
        String placa,
        Integer puntos,
        int totalCitaciones,
        List<Citacion> citaciones,
        Instant obtenidoEn
) {
}
