# Guía de Despliegue y Monitoreo (Actuator + Prometheus + Grafana) en Azure VM

Esta guía describe los pasos para aplicar los nuevos cambios de **Monitoreo (Actuator + Prometheus + Grafana)** y **Cloudinary** en la Máquina Virtual de Azure.

---

> [!TIP]
> ## 🚀 Vía Rápida: Si ya tienes el backend y la VM funcionando
> Si el backend ya está desplegado en la VM, solo debes aplicar estos 3 pasos:
>
> 1. **Traer los últimos cambios en la VM**:
>    ```bash
>    cd ~/Eventia/Eventia-Backend(asi es como tengo la carpeta)
>    git pull origin <la-rama>
>    ```
>
> 2. **Reconstruir y reiniciar el backend con las variables de Cloudinary**:
>    ```bash
>    # Detener y remover el contenedor anterior
>    docker stop eventia-backend && docker rm eventia-backend
>
>    # Reconstruir la imagen con las nuevas dependencias (Actuator + Cloudinary)
>    docker build -t eventia-backend .
>
>    # Volver a correr el backend con las variables de entorno de Cloudinary
>    docker run -d \
>      --name eventia-backend \
>      -p 8080:8080 \
>      --restart unless-stopped \
>      -e CLOUDINARY_CLOUD_NAME="(te lo dare)" \
>      -e CLOUDINARY_API_KEY="(te lo dare)" \
>      -e CLOUDINARY_API_SECRET="(te lo dare)" \
>      eventia-backend
>    ```
>
> 3. **Levantar el stack de monitoreo**:
>    ```bash
>    cd monitoring
>    docker-compose up -d
>    ```
>    *(Asegúrate de tener abierto el puerto **3000** en el NSG de Azure Portal para acceder a Grafana en `http://<IP_PUBLICA>:3000`).*

---

## 1. Requisitos previos en el Portal de Azure

En el recurso de tu **Máquina Virtual** dentro de Azure Portal:
1. Dirígete a **Redes** (*Networking*) > pestaña **Reglas de puerto de entrada** (*Inbound port rules*).
2. Asegúrate de tener abiertas las siguientes reglas:
   - **Puerto 22 (TCP)**: Acceso SSH para administración remota.
   - **Puerto 8080 (TCP)**: Backend Spring Boot (API REST y `/actuator/prometheus`).
   - **Puerto 3000 (TCP)**: Interfaz web de Grafana.
   - *(Opcional)* **Puerto 9090 (TCP)**: Interfaz de Prometheus (se recomienda dejarlo cerrado a internet público y consultarlo vía Grafana).

---

## 2. Preparar la Máquina Virtual (Instalar Docker)

Conéctate por SSH a tu VM desde tu terminal:
```bash
ssh -i "ruta/a/tu_clave.pem" azureuser@<IP_PUBLICA_AZURE>
```

Dentro de la VM, instala Docker, Docker Compose y Git:
```bash
# 1. Actualizar repositorios
sudo apt update && sudo apt upgrade -y

# 2. Instalar Docker, Docker Compose y Git
sudo apt install -y docker.io docker-compose git

# 3. Permitir ejecutar Docker sin anteponer 'sudo'
sudo usermod -aG docker $USER

# 4. Habilitar e iniciar el servicio
sudo systemctl enable --now docker
```
> **Nota:** Cierra la sesión (`exit`) y vuelve a conectarte por SSH para que los permisos del grupo `docker` se apliquen.

---

## 3. Descargar el Proyecto y Levantar el Backend

1. Clona el repositorio en la VM:
   ```bash
   git clone <URL_DEL_REPOSITORIO_GIT>
   cd Eventia/Eventia-Backend
   ```

2. Construye la imagen Docker del backend:
   ```bash
   docker build -t eventia-backend .
   ```

3. Inicia el contenedor del backend con sus variables de entorno:
   ```bash
   docker run -d \
     --name eventia-backend \
     -p 8080:8080 \
     --restart unless-stopped \
     -e JWT_SECRET="tu-clave-jwt-secreta-de-produccion-12345" \
     -e CLOUDINARY_CLOUD_NAME="tu_cloud_name" \
     -e CLOUDINARY_API_KEY="tu_api_key" \
     -e CLOUDINARY_API_SECRET="tu_api_secret" \
     eventia-backend
   ```

4. Verifica que el endpoint de salud y métricas responda:
   ```bash
   curl http://localhost:8080/actuator/health
   curl http://localhost:8080/actuator/prometheus
   ```

---

## 4. Levantar el Stack de Monitoreo (Prometheus + Grafana)

1. Ingresa a la carpeta `monitoring`:
   ```bash
   cd ~/Eventia/Eventia-Backend/monitoring
   ```

2. Inicia los servicios con Docker Compose en segundo plano:
   ```bash
   docker-compose up -d
   ```

3. Comprueba que ambos contenedores estén en estado `Up`:
   ```bash
   docker ps
   ```
   Deberías ver `eventia-prometheus` (puerto 9090) y `eventia-grafana` (puerto 3000).

---

## 5. Configurar el Dashboard en Grafana

1. Abre tu navegador web e ingresa a:
   ```
   http://<IP_PUBLICA_AZURE>:3000
   ```
2. Inicia sesión con las credenciales por defecto:
   - **Usuario**: `admin`
   - **Contraseña**: `admin` *(te solicitará cambiarla la primera vez)*.

3. En el menú lateral izquierdo:
   - Ve a **Dashboards** > **New** > **Import**.
   - En el campo **Find and import dashboards for common applications at grafana.com/dashboards**, ingresa uno de los siguientes IDs oficiales:
     - **`19004`** (Spring Boot 3.x / 4.x Observability - Recomendado).
     - **`4701`** (JVM Micrometer).
   - Haz clic en **Load**.
   - En el selector de fuente de datos (*Prometheus*), selecciona la opción **Prometheus** (que ya viene preconfigurada automáticamente).
   - Haz clic en **Import**.

4. ¡Listo! Verás en tiempo real:
   - Uso de memoria Heap y Non-Heap.
   - Peticiones HTTP por segundo (*Throughput*).
   - Tiempos de respuesta y latencias (p95, p99).
   - Conexiones al pool de base de datos HikariCP.
   - Registros de logs clasificados por `INFO`, `WARN` y `ERROR`.

---

## 6. Monitoreo y Comandos Útiles de Terminal

Para soporte y visualización de logs en la máquina virtual:

```bash
# Ver los logs del backend en tiempo real
docker logs -f eventia-backend

# Ver las últimas 100 líneas de logs en vivo
docker logs -f --tail 100 eventia-backend

# Filtrar solo errores o advertencias en los logs
docker logs eventia-backend | grep -E "ERROR|WARN"

# Ver uso de CPU y memoria de todos los contenedores en vivo
docker stats

# Reiniciar el stack de monitoreo si se edita la configuración
docker-compose restart

# Detener el stack de monitoreo
docker-compose down
```
