package ec.udla.matriculacion.sri.service;

import com.fasterxml.jackson.databind.JsonNode;
import ec.udla.matriculacion.sri.client.SriClient;
import ec.udla.matriculacion.sri.dto.ContribuyenteResponse;
import ec.udla.matriculacion.sri.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import static ec.udla.matriculacion.sri.util.JsonUtils.first;
import static ec.udla.matriculacion.sri.util.JsonUtils.findIgnoreCase;
import static ec.udla.matriculacion.sri.util.JsonUtils.text;

@Service
public class ContribuyenteService {

    private final SriClient sri;

    public ContribuyenteService(SriClient sri) {
        this.sri = sri;
    }

    public ContribuyenteResponse consultar(String ruc) {
        validarFormatoRuc(ruc);

        // 1) ¿Es contribuyente?
        if (!sri.existeRuc(ruc)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "El RUC " + ruc + " no está registrado como contribuyente en el SRI");
        }

        // 2) Información del contribuyente
        JsonNode data = first(sri.obtenerContribuyente(ruc));
        if (data == null || data.isNull()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "El SRI no devolvió información para el RUC " + ruc);
        }

        String tipo = text(data, "tipoContribuyente");
        boolean natural = esPersonaNatural(ruc, tipo);
        if (!natural) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "El RUC " + ruc + " no corresponde a una persona natural (tipo: " + tipo + ")");
        }

        JsonNode fechas = findIgnoreCase(data, "informacionFechasContribuyente");

        return new ContribuyenteResponse(
                ruc,
                ruc.substring(0, 10),
                text(data, "razonSocial"),
                tipo,
                true,
                text(data, "estadoContribuyenteRuc", "estado"),
                text(data, "actividadEconomicaPrincipal"),
                text(data, "regimen"),
                text(data, "obligadoLlevarContabilidad"),
                text(fechas, "fechaInicioActividades"),
                data
        );
    }

    /**
     * Persona natural: el SRI lo indica en tipoContribuyente; además, en Ecuador el tercer
     * dígito del RUC de una persona natural está entre 0 y 5 (6 = público, 9 = sociedad).
     */
    static boolean esPersonaNatural(String ruc, String tipoContribuyente) {
        if (tipoContribuyente != null) {
            return tipoContribuyente.toUpperCase().contains("NATURAL");
        }
        return Character.getNumericValue(ruc.charAt(2)) < 6;
    }

    private void validarFormatoRuc(String ruc) {
        if (ruc == null || !ruc.matches("\\d{13}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El RUC debe tener 13 dígitos numéricos");
        }
        int provincia = Integer.parseInt(ruc.substring(0, 2));
        if ((provincia < 1 || provincia > 24) && provincia != 30) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Código de provincia inválido en el RUC");
        }
    }
}
