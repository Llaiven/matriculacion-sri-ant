package ec.udla.matriculacion.ant.service;

import ec.udla.matriculacion.ant.cache.LicenciaCacheRepository;
import ec.udla.matriculacion.ant.client.AntClient;
import ec.udla.matriculacion.ant.client.AntHtmlParser;
import ec.udla.matriculacion.ant.dto.LicenciaInfo;
import ec.udla.matriculacion.ant.dto.LicenciaResponse;
import ec.udla.matriculacion.ant.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Patrón Cache-Aside con respaldo ante fallos (stale-if-error):
 *
 *  1. Se busca en Redis. Si el dato es reciente (< fresh-minutes) se devuelve directamente.
 *  2. Si no, se consulta la ANT. Cada respuesta ADECUADA se guarda en Redis (TTL largo).
 *  3. Si la ANT falla (timeout, 5xx, HTML de error) se devuelve el último dato bueno de Redis.
 *  4. Si no hay nada en caché, se responde 503.
 */
@Service
public class LicenciaService {

    private static final Logger log = LoggerFactory.getLogger(LicenciaService.class);

    private final AntClient antClient;
    private final AntHtmlParser parser;
    private final LicenciaCacheRepository cache;
    private final Duration fresh;

    public LicenciaService(AntClient antClient, AntHtmlParser parser, LicenciaCacheRepository cache,
                           @Value("${ant.cache.fresh-minutes}") long freshMinutes) {
        this.antClient = antClient;
        this.parser = parser;
        this.cache = cache;
        this.fresh = Duration.ofMinutes(freshMinutes);
    }

    public LicenciaResponse consultar(String cedula, String placa) {
        validarCedula(cedula);
        String placaNorm = placa == null ? "" : placa.replace("-", "").trim().toUpperCase();

        Optional<LicenciaInfo> enCache = cache.obtener(cedula, placaNorm);

        // 1) Cache hit reciente
        if (enCache.isPresent() && enCache.get().obtenidoEn().plus(fresh).isAfter(Instant.now())) {
            return new LicenciaResponse("CACHE", "Información obtenida de la caché (consulta reciente)", enCache.get());
        }

        // 2) Consulta en vivo a la ANT
        try {
            String html = antClient.consultarCitaciones(cedula, placaNorm);
            AntHtmlParser.Resultado r = parser.parse(html);
            if (!r.valido()) {
                throw new IllegalStateException("Respuesta de la ANT no reconocida");
            }
            LicenciaInfo info = new LicenciaInfo(cedula, placaNorm, r.puntos(), r.citaciones().size(),
                    r.citaciones(), Instant.now());
            cache.guardar(info);
            return new LicenciaResponse("ANT", "Información obtenida en línea de la ANT", info);
        } catch (Exception e) {
            log.warn("ANT no disponible para {}: {}", cedula, e.getMessage());
        }

        // 3) Respaldo: último dato bueno
        if (enCache.isPresent()) {
            return new LicenciaResponse("CACHE_RESPALDO",
                    "La ANT no está disponible. Se muestra la última información guardada ("
                            + enCache.get().obtenidoEn() + ")", enCache.get());
        }

        // 4) Sin datos
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "La ANT no está disponible y no existe información previa en caché. Intente más tarde.");
    }

    private void validarCedula(String cedula) {
        if (cedula == null || !cedula.matches("\\d{10}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La cédula debe tener 10 dígitos");
        }
    }
}
