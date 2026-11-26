package ec.udla.matriculacion.sri.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.udla.matriculacion.sri.client.SriClient;
import ec.udla.matriculacion.sri.dto.VehiculoResponse;
import ec.udla.matriculacion.sri.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Iterator;
import java.util.Map;

import static ec.udla.matriculacion.sri.util.JsonUtils.first;
import static ec.udla.matriculacion.sri.util.JsonUtils.text;

@Service
public class VehiculoService {

    private final SriClient sri;
    private final ObjectMapper mapper;

    public VehiculoService(SriClient sri, ObjectMapper mapper) {
        this.sri = sri;
        this.mapper = mapper;
    }

    public VehiculoResponse consultar(String placaEntrada) {
        String placa = normalizarPlaca(placaEntrada);

        // 1) ¿Existe la placa?
        if (!sri.existePlaca(placa)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "La placa " + placa + " no existe en la base vehicular del SRI");
        }

        // 2) Información del vehículo
        JsonNode v = first(sri.obtenerVehiculo(placa));
        if (v == null || v.isNull()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "El SRI no devolvió información para la placa " + placa);
        }

        // 3) Valores a pagar (rubros) con el código del vehículo
        String codigo = text(v, "codigoVehiculo", "codigo", "idVehiculo");
        JsonNode rubros = codigo != null ? sri.obtenerRubros(codigo) : mapper.createArrayNode();
        if (rubros == null || rubros.isNull()) {
            rubros = mapper.createArrayNode();
        }

        return new VehiculoResponse(
                text(v, "numeroPlaca", "placa") != null ? text(v, "numeroPlaca", "placa") : placa,
                codigo,
                text(v, "descripcionMarca", "marca"),
                text(v, "descripcionModelo", "modelo"),
                text(v, "anioAuto", "anioModelo", "anio"),
                text(v, "nombreClase", "descripcionClase", "clase"),
                text(v, "descripcionServicio", "servicio"),
                text(v, "descripcionColor1", "color"),
                text(v, "cilindraje"),
                v,
                rubros,
                calcularTotal(rubros)
        );
    }

    /** Suma los campos numéricos cuyo nombre empieza con "valor" en cada rubro. */
    static BigDecimal calcularTotal(JsonNode rubros) {
        BigDecimal total = BigDecimal.ZERO;
        if (rubros == null || !rubros.isArray()) {
            return total;
        }
        for (JsonNode r : rubros) {
            BigDecimal valor = valorRubro(r);
            if (valor != null) {
                total = total.add(valor);
            }
        }
        return total;
    }

    private static BigDecimal valorRubro(JsonNode r) {
        for (String preferido : new String[]{"valor", "valorRubro", "valorTotal"}) {
            if (r.has(preferido) && r.get(preferido).isNumber()) {
                return r.get(preferido).decimalValue();
            }
        }
        Iterator<Map.Entry<String, JsonNode>> it = r.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            if (e.getKey().toLowerCase().startsWith("valor") && e.getValue().isNumber()) {
                return e.getValue().decimalValue();
            }
        }
        return null;
    }

    private String normalizarPlaca(String placa) {
        String p = placa == null ? "" : placa.replace("-", "").replace(" ", "").toUpperCase();
        if (!p.matches("[A-Z]{2,3}\\d{3,4}[A-Z]?")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Formato de placa inválido (ej.: PBX1234)");
        }
        return p;
    }
}
