# Despliegue en la nube (Entrega 6, requerimiento 1)

DonaTrack se despliega en **una máquina virtual Linux con Docker**. Cada componente corre en su propio
contenedor; sólo **Caddy** queda expuesto a internet (puertos 80/443) y obtiene solo un certificado
HTTPS gratuito. El resultado es una URL pública del estilo `https://20-1-2-3.sslip.io`.

```
Internet ──HTTPS──► Caddy ──► front ──► autenticacion · donaciones · logistica · incentivos · notificaciones
                                              │            │            │
                                           broker (JMS)  H2 (volúmenes)  MongoDB 7       planificador (simulado)
```

| Archivo | Para qué sirve |
|---|---|
| [`Dockerfile`](Dockerfile) | Compila los módulos con Maven y arma **una** imagen con los 8 JAR (cada contenedor elige el suyo con `COMPONENTE`) |
| [`docker-compose.yml`](docker-compose.yml) | Los 8 componentes + MongoDB + Caddy, con healthchecks, orden de arranque, reinicio automático y volúmenes |
| [`Caddyfile`](Caddyfile) | Proxy inverso con HTTPS automático (Let's Encrypt); oculta `/actuator` |
| [`desplegar.sh`](desplegar.sh) | Hace todo: genera `.env` con secretos aleatorios, construye, levanta y espera a que responda |
| [`.env.ejemplo`](.env.ejemplo) | Referencia de las variables (dominio, secretos, SMTP/Twilio opcionales) |

**Diferencias con el entorno local** (`scripts/iniciar.*`), todas por configuración, sin tocar código:

| Local | Nube |
|---|---|
| Todo en `localhost` | Cada servicio se llama por su nombre en la red interna de Docker (`http://donaciones:8081`) |
| MongoDB embebido (flapdoodle) | Contenedor `mongo:7.0.14` (perfil `mongo`) |
| H2 en `./data` | H2 en un volumen de Docker por servicio (sobrevive a reinicios y actualizaciones) |
| `scripts/vigilante.*` relanza procesos caídos | `restart: unless-stopped`: Docker relanza el contenedor si el proceso termina. Los healthchecks ordenan el arranque y muestran el estado (`ps`), pero un contenedor *unhealthy* que sigue vivo no se reinicia solo (eso lo haría un orquestador como Kubernetes) |
| HTTP en el puerto 8080 | HTTPS en el 443; cookie de sesión `Secure`; el front lee la IP real de `X-Forwarded-For` (el rate limiting sigue contando por cliente) |
| Secretos de desarrollo | Secretos aleatorios generados en `despliegue/.env` (no se sube al repositorio) |

---

## Paso a paso

### 0. Antes de empezar

* **Acordarlo con el grupo:** el despliegue estaba marcado como "pendiente por decisión del equipo".
* **Recursos mínimos:** 2 vCPU y **4 GB de RAM** (son 8 JVM + MongoDB). Con 1 o 2 GB no alcanza.
* **Costo:** con las opciones de abajo puede ser gratis, pero **apagá o borrá la VM después de la
  corrección** para no gastar el crédito.

### 1. Crear la máquina virtual

Cualquier proveedor sirve. Dos opciones gratuitas para estudiantes:

**Opción A: Azure for Students (recomendada, sin tarjeta)**
1. Entrar a <https://azure.microsoft.com/es-es/free/students> con el **mail institucional** (`@frba.utn.edu.ar`). Da USD 100 de crédito.
2. Portal de Azure → *Máquinas virtuales* → *Crear*:
   * Imagen: **Ubuntu Server 24.04 LTS**
   * Tamaño: **Standard_B2s** (2 vCPU, 4 GB)
   * Autenticación: *Clave pública SSH* → *Generar nuevo par de claves* (se descarga un `.pem`: guardalo)
   * Puertos de entrada: **SSH (22), HTTP (80), HTTPS (443)**
3. Al terminar, anotar la **dirección IP pública**.

**Opción B: Oracle Cloud Always Free** (pide tarjeta para verificar identidad, no cobra)
* Instancia *VM.Standard.A1.Flex* (ARM) con 2 OCPU y 8 GB, Ubuntu 24.04. Además de la regla de
  entrada en la *Security List* de la VCN para 80 y 443, Ubuntu de Oracle trae un firewall propio:
  `sudo iptables -I INPUT -p tcp -m multiport --dports 80,443 -j ACCEPT && sudo netfilter-persistent save`
* La imagen se construye en la VM, así que funciona igual en ARM.

### 2. Conectarse a la VM

Desde PowerShell en Windows (ya trae `ssh`):

```powershell
ssh -i "$HOME\Downloads\mi-clave.pem" azureuser@<IP-PUBLICA>
```

(Si dice que los permisos del `.pem` son muy abiertos: clic derecho en el archivo → Propiedades →
Seguridad → dejar sólo a tu usuario.)

### 3. Instalar Docker (una sola vez)

```bash
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER
# 2 GB de swap: colchón para el pico de memoria mientras compila y arranca todo
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
exit
```

Volver a conectarse con `ssh` (para que tome el grupo `docker`).

### 4. Bajar el código y desplegar

```bash
git clone https://github.com/JoacoRubin/TP-DSI-2026.git
cd TP-DSI-2026
bash despliegue/desplegar.sh
```

La primera vez tarda **10–20 minutos** (descarga dependencias, compila y arranca en orden). Al final
muestra la URL: `https://<ip-con-guiones>.sslip.io`. [sslip.io](https://sslip.io) es un DNS público
gratuito que traduce ese nombre a la IP, así que no hace falta comprar un dominio.

### 5. Verificar

1. Abrir la URL en el navegador (también desde el celular, con datos móviles: es **público**).
2. Ingresar con `admin@donatrack.org` / `Demo1234!` y hacer el *recorrido sugerido* del README principal.
3. Con `chofer@donatrack.org` desde el celular: *Iniciar recorrido* → el GPS real funciona porque el sitio es HTTPS.
4. `https://<dominio>/actuator/health` debe dar **404** (no se expone afuera).

---

## Operación diaria

Todos los comandos, desde la carpeta `TP-DSI-2026` en la VM:

| Qué | Comando |
|---|---|
| Ver estado y salud | `docker compose -f despliegue/docker-compose.yml ps` |
| Ver logs de un servicio | `docker compose -f despliegue/docker-compose.yml logs -f --tail 100 donaciones` |
| Actualizar a la última versión del repo | `git pull && bash despliegue/desplegar.sh` |
| Reiniciar un servicio | `docker compose -f despliegue/docker-compose.yml restart logistica` |
| Detener todo (conserva datos) | `docker compose -f despliegue/docker-compose.yml down` |
| Empezar de cero (**borra los datos**) | `docker compose -f despliegue/docker-compose.yml down -v` |
| Probar el reinicio automático | `docker exec donatrack-donaciones-1 kill 1` (el proceso Java termina como en una caída) y a los ~15 s `ps` lo muestra de nuevo *healthy*. Ojo: `docker kill` o `docker stop` **no** sirven para probarlo, porque Docker los toma como una parada manual y respeta la decisión |

## Problemas frecuentes

| Síntoma | Causa probable |
|---|---|
| El navegador no conecta | Puertos 80/443 cerrados en el proveedor (grupo de seguridad / Security List / iptables en Oracle) |
| "Certificado no válido" los primeros minutos | Caddy todavía lo está pidiendo; si sigue, ver `logs caddy` (requiere el puerto 80 abierto) |
| Un servicio queda `unhealthy` o se reinicia en bucle | Falta de memoria: revisar `free -h`; usar una VM de 4 GB y el swap del paso 3 |
| `desplegar.sh` dice que Docker no responde | No se volvió a conectar después del `usermod` del paso 3 |
| Login que vuelve siempre al formulario | Se entra por `http://` o con `DOMINIO=:80`: con HTTP hay que poner `COOKIE_SEGURA=false` en `despliegue/.env` |

## Opcionales

* **Correo real / SMS / WhatsApp:** completar `EMAIL_MODO=smtp`, `SMTP_*`, `TWILIO_*` en `despliegue/.env`
  (ver `.env.ejemplo`) y volver a correr `desplegar.sh`.
* **Login con Google (bonus E5):** agregar `GOOGLE_CLIENT_ID` y `GOOGLE_CLIENT_SECRET` al servicio `front`
  en `docker-compose.yml`, con la redirect URI `https://<dominio>/login/oauth2/code/google` en Google Cloud Console.
* **Observabilidad:** los servicios ya escriben `logs/*.json` en el volumen `logs` y exponen
  `/actuator/prometheus` en la red interna; se puede sumar el stack de `infraestructura-local/observabilidad`
  a la misma red (no expuesto a internet).
