# Consulta de Matriculación Vehicular (SRI + ANT)

Sistema web: Angular (frontend) + 2 microservicios Java/Spring Boot + Redis Cloud (caché).

```
frontend/            Angular 18  → http://localhost:4200
backend/ms-sri/      Spring Boot → http://localhost:8081  (contribuyente, vehículo, rubros)
backend/ms-ant/      Spring Boot → http://localhost:8082  (puntos de licencia + caché Redis)
```

## Endpoints

| Microservicio | Endpoint | Hace |
|---|---|---|
| ms-sri | `GET /api/contribuyentes/{ruc}` | `existePorNumeroRuc` → `obtenerPorNumerosRuc` → valida persona natural |
| ms-sri | `GET /api/vehiculos/{placa}` | `existePorNumeroPlaca` → `obtenerPorNumeroPlaca...` → `ConsultaRubros` + total |
| ms-ant | `GET /api/licencias/{cedula}?placa=` | Portal ANT con patrón Cache-Aside + respaldo |

## Patrón de caché (ms-ant)

**Cache-Aside con respaldo ante fallos (stale-if-error)** sobre Redis Cloud:

1. Si en Redis hay un dato con menos de `ANT_CACHE_FRESH_MINUTES` (15 min), se devuelve sin llamar a la ANT → `fuente: CACHE`.
2. Si no, se consulta la ANT con timeouts cortos (4 s conexión / 8 s lectura). Cada respuesta **adecuada** se guarda en Redis con TTL de `ANT_CACHE_TTL_HOURS` (72 h) → `fuente: ANT`.
3. Si la ANT falla (timeout, 5xx, HTML de error), se devuelve el último dato bueno → `fuente: CACHE_RESPALDO`.
4. Si no hay nada guardado → HTTP 503.

Si Redis también falla, el servicio sigue funcionando (solo sin caché).

## Caché Cloud (Redis)

Opción rápida y gratis: **Upstash** (https://upstash.com) → crear base Redis → copiar la URL `rediss://default:<password>@<host>.upstash.io:6379`.
También sirve Redis Cloud (redis.io) o Azure Cache for Redis.

Para desarrollo local sin nube: `docker compose up -d` (levanta Redis en localhost:6379).

## Ejecutar

Requisitos: Java 17+, Maven 3.9+, Node 18+.

```bash
# 1) ms-sri
cd backend/ms-sri
mvn spring-boot:run

# 2) ms-ant (en otra terminal)
cd backend/ms-ant
export REDIS_URL="rediss://default:<password>@<host>.upstash.io:6379"   # Windows PowerShell: $env:REDIS_URL="..."
mvn spring-boot:run

# 3) frontend (en otra terminal)
cd frontend
npm install
npm start          # http://localhost:4200
```

Variables opcionales: `PORT`, `CORS_ORIGINS`, `ANT_CACHE_FRESH_MINUTES`, `ANT_CACHE_TTL_HOURS`.

## Notas

- La cédula se toma de los 10 primeros dígitos del RUC.
- Persona natural: `tipoContribuyente` contiene "NATURAL" (respaldo: tercer dígito del RUC < 6).
- El portal de la ANT devuelve HTML, no JSON: `AntHtmlParser` es el único lugar que hay que ajustar si su maquetación cambia.
- Si Java da error de certificado (PKIX) al llamar al SRI o a la ANT, importa el certificado del sitio en el truststore del JDK con `keytool -importcert`.

## C4 (para IcePanel)

- **Persona:** Ciudadano / Usuario.
- **Sistema:** Sistema de Consulta de Matriculación.
  - Contenedores: *Web App* (Angular), *ms-sri* (Java/Spring Boot), *ms-ant* (Java/Spring Boot), *Caché* (Redis Cloud).
- **Sistemas externos:** API REST SRI Catastro, API REST SRI Matriculación Vehicular, Portal web ANT.
- Relaciones: Usuario → Web App (HTTPS) · Web App → ms-sri / ms-ant (REST/JSON) · ms-sri → APIs SRI (REST) · ms-ant → Portal ANT (HTTP/HTML) · ms-ant ↔ Redis (lectura/escritura caché).
