package ec.udla.matriculacion.sri.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.udla.matriculacion.sri.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;

/**
 * Cliente HTTP hacia las APIs REST públicas del SRI.
 */
@Component
public class SriClient {

    private static final Logger log = LoggerFactory.getLogger(SriClient.class);

    private final RestClient restClient;
    private final ObjectMapper mapper;
    private final String catastroUrl;
    private final String matriculacionUrl;

    public SriClient(RestClient sriRestClient, ObjectMapper mapper,
                     @Value("${sri.catastro-base-url}") String catastroUrl,
                     @Value("${sri.matriculacion-base-url}") String matriculacionUrl) {
        this.restClient = sriRestClient;
        this.mapper = mapper;
        this.catastroUrl = catastroUrl;
        this.matriculacionUrl = matriculacionUrl;
    }

    // ---------- Catastro (contribuyentes) ----------

    public boolean existeRuc(String ruc) {
        return parseBoolean(get(catastroUrl + "/ConsolidadoContribuyente/existePorNumeroRuc?numeroRuc={v}", ruc));
    }

    public JsonNode obtenerContribuyente(String ruc) {
        return parseJson(get(catastroUrl + "/ConsolidadoContribuyente/obtenerPorNumerosRuc?&ruc={v}", ruc));
    }

    // ---------- Matriculación vehicular ----------

    public boolean existePlaca(String placa) {
        try {
            String body = restClient.get()
                    .uri(matriculacionUrl + "/BaseVehiculo/existePorNumeroPlaca?numeroPlaca={v}", placa)
                    .retrieve().body(String.class);
            return parseBoolean(body == null ? "" : body);
        } catch (HttpClientErrorException e) {
            // El SRI responde 4xx cuando la placa no existe
            return false;
        } catch (RestClientException e) {
            log.error("Error invocando SRI (existePlaca): {}", e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "El servicio del SRI no respondió correctamente");
        }
    }

    public JsonNode obtenerVehiculo(String placa) {
        return parseJson(get(matriculacionUrl
                + "/BaseVehiculo/obtenerPorNumeroPlacaOPorNumeroCampvOPorNumeroCpn?numeroPlacaCampvCpn={v}", placa));
    }

    public JsonNode obtenerRubros(String codigoVehiculo) {
        return parseJson(get(matriculacionUrl + "/ConsultaRubros/obtenerPorCodigoVehiculo?codigoVehiculo={v}",
                codigoVehiculo));
    }

    // ---------- helpers ----------

    private String get(String uriTemplate, String value) {
        try {
            String body = restClient.get().uri(uriTemplate, value).retrieve().body(String.class);
            return body == null ? "" : body.trim();
        } catch (RestClientException e) {
            log.error("Error invocando SRI ({}): {}", uriTemplate, e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "El servicio del SRI no respondió correctamente");
        }
    }

    private boolean parseBoolean(String body) {
        String b = body.replace("\"", "").trim().toLowerCase();
        if (b.isEmpty() || b.equals("false") || b.contains("no existe") || b.contains("no se encontr")) {
            return false;
        }
        return b.equals("true") || b.contains("existe");
    }

    private JsonNode parseJson(String body) {
        if (body.isBlank()) {
            return mapper.nullNode();
        }
        try {
            return mapper.readTree(body);
        } catch (Exception e) {
            log.error("Respuesta del SRI no es JSON válido: {}", body.substring(0, Math.min(200, body.length())));
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Respuesta inválida del SRI");
        }
    }
}
