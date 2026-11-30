# Stack de Monitoreo: Prometheus + Grafana (Eventia)

Guía rápida y condensada para levantar y operar el entorno de observabilidad (Prometheus y Grafana) conectado al backend de Eventia.

---

## 1. Requisitos Previos

Antes de levantar los contenedores, verificar estos dos puntos críticos en la máquina anfitrión / VM:

### A. Regla de Red en Azure (NSG)
* **Puerto 3000 (TCP)**: Debe estar habilitado en las **Reglas de puerto de entrada** (*Inbound security rules*) del grupo de seguridad de red en Azure para poder acceder a la interfaz web de Grafana desde el navegador.
* *(Opcional)* **Puerto 9090 (TCP)**: Solo abrir si se requiere inspeccionar Prometheus directamente por web.

### B. Memoria Swap (Crítico para VMs de 1 GB RAM como B2ats)
En instancias con recursos limitados (1 GB de RAM), correr PostgreSQL, Spring Boot, Prometheus y Grafana simultáneamente satura la memoria física y congela el servidor. **Es indispensable habilitar 2 GB de Swap:**

```bash
# Crear y activar swap de 2GB (solo si no se ha configurado previamente)
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab

# Verificar memoria y swap activos
free -h
```

---

## 2. Puesta en Marcha

Asumiendo que el backend de Eventia ya se encuentra corriendo en el puerto `8080` (con `/actuator/prometheus` accesible):

```bash
# 1. Ingresar al directorio de monitoreo
cd monitoring

# 2. Iniciar Prometheus y Grafana en segundo plano
docker-compose up -d

# 3. Comprobar que ambos contenedores estén 'Up'
docker ps
```

Deberás ver los contenedores `eventia-prometheus` (puerto 9090) y `eventia-grafana` (puerto 3000).

---

## 3. Acceso y Configuración del Dashboard

1. **Abrir Grafana en el navegador:**
   ```
   http://<IP_DE_TU_SERVIDOR>:3000
   ```
   * **Usuario:** `admin`
   * **Contraseña:** `admin` *(solicitará cambiarla en el primer ingreso)*.

2. **Fuente de datos (Data Source):**
   * Ya está aprovisionada automáticamente vía `grafana/provisioning/datasources/datasource.yml`. No requiere configuración manual.

3. **Importar Dashboard de Spring Boot:**
   * En el menú lateral: **Dashboards** > **New** > **Import**.
   * En **Import via grafana.com**, ingresa el ID: `19004` (Spring Boot 3.x Observability).
   * Clic en **Load**.
   * En el selector inferior *Prometheus*, selecciona la fuente **Prometheus** predeterminada.
   * Clic en **Import**.

---

## 4. Arquitectura de Conexión (¿Cómo se comunican?)

```
[ Spring Boot Actuator ]  (:8080)
         ▲
         │ (HTTP GET /actuator/prometheus cada 5s)
         │ Scraping vía 'host.docker.internal:host-gateway'
[ eventia-prometheus ]    (:9090)
         ▲
         │ (Consultas PromQL vía red interna bridge 'monitoring')
[ eventia-grafana ]       (:3000)
```

> [!NOTE]
> `host.docker.internal` está mapeado mediante `extra_hosts` en `docker-compose.yml`, permitiendo que el contenedor de Prometheus alcance el puerto `8080` del host sin problemas de aislamiento de red Docker.

---

## 5. Comandos de Diagnóstico y Mantenimiento

```bash
# Ver métricas crudas expuestas por el backend
curl -s http://localhost:8080/actuator/prometheus | head -n 20

# Ver logs de scraping de Prometheus (comprobar si conecta al backend)
docker logs --tail 50 eventia-prometheus

# Ver logs de Grafana
docker logs --tail 50 eventia-grafana

# Monitorear consumo de RAM y CPU de todos los contenedores en tiempo real
docker stats

# Reiniciar el stack tras cambios de configuración
docker-compose restart

# Detener el stack de monitoreo
docker-compose down
```
