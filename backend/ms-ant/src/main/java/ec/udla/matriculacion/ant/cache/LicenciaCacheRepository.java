package ec.udla.matriculacion.ant.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import ec.udla.matriculacion.ant.dto.LicenciaInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;

/**
 * Acceso a la caché Cloud (Redis). Si Redis falla, se registra y se sigue:
 * la caché nunca debe tumbar el servicio.
 */
@Repository
public class LicenciaCacheRepository {

    private static final Logger log = LoggerFactory.getLogger(LicenciaCacheRepository.class);
    private static final String PREFIX = "ant:licencia:";

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final Duration ttl;

    public LicenciaCacheRepository(StringRedisTemplate redis, ObjectMapper mapper,
                                   @Value("${ant.cache.ttl-hours}") long ttlHours) {
        this.redis = redis;
        this.mapper = mapper;
        this.ttl = Duration.ofHours(ttlHours);
    }

    public Optional<LicenciaInfo> obtener(String cedula, String placa) {
        try {
            String json = redis.opsForValue().get(key(cedula, placa));
            return json == null ? Optional.empty() : Optional.of(mapper.readValue(json, LicenciaInfo.class));
        } catch (Exception e) {
            log.warn("No se pudo leer de Redis: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void guardar(LicenciaInfo info) {
        try {
            redis.opsForValue().set(key(info.cedula(), info.placa()), mapper.writeValueAsString(info), ttl);
        } catch (Exception e) {
            log.warn("No se pudo escribir en Redis: {}", e.getMessage());
        }
    }

    private String key(String cedula, String placa) {
        return PREFIX + cedula + ":" + (placa == null || placa.isBlank() ? "-" : placa.toUpperCase());
    }
}
