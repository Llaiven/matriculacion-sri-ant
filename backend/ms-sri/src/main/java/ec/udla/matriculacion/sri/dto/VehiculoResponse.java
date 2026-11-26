package ec.udla.matriculacion.sri.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;

public record VehiculoResponse(
        String placa,
        String codigoVehiculo,
        String marca,
        String modelo,
        String anio,
        String clase,
        String servicio,
        String color,
        String cilindraje,
        JsonNode detalle,
        JsonNode rubros,
        BigDecimal totalAPagar
) {
}
