package ec.udla.matriculacion.sri.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record ContribuyenteResponse(
        String ruc,
        String cedula,
        String razonSocial,
        String tipoContribuyente,
        boolean personaNatural,
        String estado,
        String actividadEconomica,
        String regimen,
        String obligadoLlevarContabilidad,
        String fechaInicioActividades,
        JsonNode detalle
) {
}
