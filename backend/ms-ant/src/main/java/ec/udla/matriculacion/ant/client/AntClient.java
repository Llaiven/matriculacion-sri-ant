package ec.udla.matriculacion.ant.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/** Descarga la página de citaciones/puntos del portal web de la ANT. */
@Component
public class AntClient {

    private final RestClient restClient;
    private final String url;

    public AntClient(RestClient antRestClient, @Value("${ant.url}") String url) {
        this.restClient = antRestClient;
        this.url = url;
    }

    /** Lanza RestClientException si la ANT no responde o responde con error. */
    public String consultarCitaciones(String cedula, String placa) {
        String uri = UriComponentsBuilder.fromHttpUrl(url)
                .queryParam("ps_tipo_identificacion", "CED")
                .queryParam("ps_identificacion", cedula)
                .queryParam("ps_placa", placa == null ? "" : placa)
                .toUriString();
        return restClient.get().uri(uri).retrieve().body(String.class);
    }
}
