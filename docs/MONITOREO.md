# Arquitectura de Monitoreo y Observabilidad

Descripción funcional de los componentes y métricas implementados para la telemetría de **Eventia**.

---

## 1. Flujo de Datos

```
[ Frontend / Usuarios ]
         │
         ▼
[ Spring Boot Actuator ]  ──(instrumentación)──►  [ Micrometer Prometheus ]
                                                             │
                                                    /actuator/prometheus
                                                             │ (scrape / pull cada 5s)
                                                             ▼
                                                    [ Prometheus Server ]
                                                             │
                                                    (consultas PromQL)
                                                             ▼
                                                     [ Grafana Dashboards ]
```

- **Spring Boot Actuator + Micrometer**: Instrumenta la aplicación y traduce métricas internas a series temporales.
- **Prometheus**: Recolecta periódicamente (*pull scraping*) las métricas y las almacena en una base de datos temporal.
- **Grafana**: Consulta Prometheus vía PromQL para renderizar paneles y alertas visuales en tiempo real.

---

## 2. Componentes Implementados

### Spring Boot Actuator
- `spring-boot-starter-actuator`: Módulo que expone endpoints HTTP para monitorear la salud operativa, configuración y telemetría del backend.
- `/actuator/health`: Endpoint que valida si la aplicación está lista para recibir tráfico (*readiness*) y verifica la conectividad con PostgreSQL y disco.
- `/actuator/info`: Expone metadatos generales de la aplicación como nombre, entorno y versión.

### Micrometer & Prometheus Registry
- `micrometer-registry-prometheus`: Adaptador dimensional que formatea las métricas internas de la JVM y Spring al formato estándar de texto que consume Prometheus.
- `/actuator/prometheus`: Endpoint público donde Prometheus realiza las solicitudes de extracción (*scrape*) de métricas cada 5 segundos.
- `percentiles-histogram`: Habilita el cálculo de percentiles (p50, p95, p99) sobre peticiones HTTP para detectar picos de latencia en peticiones lentas.

### Prometheus Server
- `eventia-prometheus` (Docker): Servidor y base de datos de series temporales que extrae métricas del backend vía HTTP y las guarda indexadas con etiquetas (*labels*).
- `prometheus.yml`: Archivo de configuración que especifica el intervalo de muestreo (`scrape_interval: 5s`) y la dirección de destino (`host.docker.internal:8080`).

### Grafana
- `eventia-grafana` (Docker): Motor de visualización y analítica que renderiza tableros interactivos a partir de consultas a Prometheus.
- `datasource.yml`: Configuración declarativa (*provisioning*) que registra a Prometheus como fuente de datos predeterminada sin requerir configuración manual.
- Dashboard oficial (`19004` / `4701`): Plantilla preconfigurada que agrupa métricas de memoria, hilos, CPU, base de datos y rendimiento de endpoints.

---

## 3. Matriz de Métricas Recolectadas

| Métrica | Descripción Funcional |
|---|---|
| `jvm.memory.used` / `jvm.memory.max` | Mide la memoria Heap y Non-Heap ocupada por objetos Java para prevenir saturación (*OutOfMemoryError*). |
| `jvm.gc.pause` | Registra el tiempo de detención del Garbage Collector al liberar memoria en la JVM. |
| `process.cpu.usage` / `system.cpu.usage` | Porcentaje de procesador consumido por el proceso Java en relación con la capacidad total de la máquina virtual. |
| `http.server.requests` | Frecuencia de peticiones, tiempos de respuesta (latencia) y códigos HTTP (200, 400, 401, 500) por ruta y método. |
| `hikaricp.connections.active` | Número de conexiones a PostgreSQL actualmente en uso por transacciones o consultas activas. |
| `hikaricp.connections.idle` / `pending` | Conexiones disponibles en el pool y solicitudes en cola esperando una conexión a la base de datos. |
| `hikaricp.connections.acquire` | Tiempo que tarda un hilo de la aplicación en obtener una conexión libre hacia PostgreSQL. |
| `logback.events` | Contador de eventos de registro generados por segundo clasificados por severidad (`INFO`, `WARN`, `ERROR`). |
| `disk.free` / `disk.total` | Espacio de almacenamiento disponible en la partición donde opera la aplicación. |

---

## 4. Seguridad de los Endpoints de Telemetría

- `/actuator/health` y `/actuator/prometheus` están permitidos en `SecurityConfig` para permitir la recolección automática por parte de Prometheus y balanceadores de carga sin requerir token JWT.
- Las consultas internas entre Prometheus y Grafana viajan a través de una red virtual aislada de Docker (`monitoring_monitoring`), sin exponer el puerto 9090 a internet público.
