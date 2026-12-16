# DonaTrack — Sistema de Gestión y Trazabilidad de Donaciones

Trabajo Práctico Anual Integrador · Diseño de Sistemas de Información · UTN FRBA · 2026

DonaTrack organiza, registra y sigue las donaciones de **UTN Solidaria** desde que ingresan al depósito hasta que una
entidad beneficiaria las recibe: segmentación automática por subcategoría, asignación con algoritmos de *matchmaking*,
planificación de rutas, seguimiento de camiones en tiempo real, notificaciones por email/SMS/WhatsApp e incentivos con
misiones, insignias y ranking.

| Documento | Contenido |
|---|---|
| [`docs/arquitectura.md`](docs/arquitectura.md) | Análisis de estilos (monolito, monolito modular, servicios, microservicios) y decisión; componentes, mensajería, seguridad, evolución |
| [`docs/modelo-dominio.md`](docs/modelo-dominio.md) | Diagramas de clases por servicio, estados, secuencia, DER físico por servicio y modelo documental |
| [`docs/justificaciones.md`](docs/justificaciones.md) | Patrones, decisiones de modelado, UI/UX/WCAG, pruebas y **respuestas a las 6 preguntas de discusión** |
| [`docs/matriz-requisitos.md`](docs/matriz-requisitos.md) | **Cada requerimiento de las 6 entregas → implementación, prueba que lo respalda y captura**, con lo pendiente marcado |
| [`docs/diagramas/`](docs/diagramas) | Casos de uso y despliegue local y en la nube (PlantUML) |
| [`despliegue/README.md`](despliegue/README.md) | **Despliegue en la nube** paso a paso (VM + Docker Compose + HTTPS) |
| [`docs/n8n/difusion-insignias.json`](docs/n8n/difusion-insignias.json) | Flujo low-code de difusión de insignias: genera la tarjeta y la publica localmente (ver [`docs/n8n/README.md`](docs/n8n/README.md)) |

---

## Cómo correrlo en local

**Requisito único: JDK 21** (sirve 21 o 22; con 23 o más nuevo el broker Artemis no arranca y `iniciar` lo avisa).
Recomendado: [Temurin 21](https://adoptium.net), marcando "Set JAVA_HOME" al instalar. No hace falta instalar Maven, MongoDB, PostgreSQL ni un broker: el proyecto trae Maven
Wrapper, H2 en archivo, MongoDB embebido y un broker Artemis propio.

```bash
git clone https://github.com/JoacoRubin/TP-DSI-2026.git
cd TP-DSI-2026
```

```powershell
# Windows (PowerShell)
.\scripts\iniciar.ps1          # compila la primera vez y levanta los 8 procesos
.\scripts\detener.ps1
# Si PowerShell bloquea la ejecución de scripts:
powershell -ExecutionPolicy Bypass -File .\scripts\iniciar.ps1
```

```bash
# Linux / macOS / Git Bash
./scripts/iniciar.sh
./scripts/detener.sh
```

Abrí **<http://localhost:8080>**. La primera ejecución descarga dependencias y el binario de MongoDB (~1–3 min).
Los datos persisten en `./data/` y los logs quedan en `./logs/`.

**Regenerar los datos demo** (empezar de cero, o después de un cambio que toca los datos de ejemplo). Se cargan sólo si
`./data/` no existe, así que se renombra la carpeta (queda como respaldo) y se vuelve a iniciar:

```powershell
# Windows (PowerShell), desde la raíz del repo
.\scripts\detener.ps1
Rename-Item data "data-respaldo-$(Get-Date -Format yyyyMMdd-HHmm)"
.\scripts\iniciar.ps1
```

```bash
# Linux / macOS / Git Bash
./scripts/detener.sh
mv data data-respaldo-$(date +%Y%m%d-%H%M)
./scripts/iniciar.sh
```

**Problemas frecuentes**

- **Después de cada `git pull`, recompilá**: `iniciar` sólo compila si faltan los `.jar`, así que sin esto sigue
  corriendo el código anterior. `.\scripts\detener.ps1` y `.\scripts\iniciar.ps1 -Recompilar` (Windows), o
  `./scripts/detener.sh` y `./scripts/iniciar.sh --recompilar`. Si el cambio toca los datos demo (por ejemplo, las dos
  sedes), además regenerá los datos como se explica arriba: la base vieja no se reescribe sola.
- **El recorrido de la demo dice que Ana no tiene donaciones en Medrano**: la base es anterior a las dos sedes o ya se
  usó en un ensayo. Regenerá los datos.
- **"El proceso no tiene acceso al archivo" al compilar**: quedó una instancia anterior prendida. Corré `detener` y
  después `iniciar` de nuevo.
- **Puerto ocupado**: tienen que estar libres 8080–8085, 8090 y 61616 (ver [Servicios y puertos](#servicios-y-puertos)).
- **Algo no responde**: cada servicio deja su log en `./logs/`.

`iniciar` también lanza el **vigilante** (reinicio automático de componentes caídos) y termina con error si algún
componente no responde. **Observabilidad opcional** (requiere Docker): métricas, trazas, logs y alertas en Grafana,
ver [`docs/observabilidad.md`](docs/observabilidad.md).

### Cuentas de demostración (contraseña `Demo1234!`)

| Rol | Email | Para probar |
|---|---|---|
| Administración | `admin@donatrack.org` | Registrar donaciones, asignar, planificar rutas, monitoreo, ranking, importar CSV |
| Donante (persona humana) | `ana@donatrack.org` (y `martin`, `lucia`, `diego`, `valentina`, `javier`, `camila` @donatrack.org) | Mis donaciones con gráficos, seguimiento, **constancia de donación**, **incentivos** |
| Donante (persona jurídica) | `contacto@arcosplateados.com` · `manosunidas@donatrack.org` · `laestrella@donatrack.org` | Donaciones de la oficina en mudanza, ONG y supermercado |
| Entidad beneficiaria | `escuela10` · `comedor` · `hogar` · `merendero` · `biblioteca` · `ancianos` · `islamaciel` · `barriomitre` (todas @donatrack.org) | Necesidades, confirmar recepción con fotos |
| Chofer de Medrano (camión `AE123BC`) | `chofer@donatrack.org` | Iniciar ruta y reportar ubicación (GPS real o simulado) |
| Chofer de Mozart (camión `AF456DE`) | `chofer.mozart@donatrack.org` | Lo mismo, con las rutas que salen del Campus Mozart |

Los datos de demostración (10 donantes, 8 entidades y 54 donaciones a lo largo de 7 meses: 39 entregadas, 12 en
depósito para asignar durante la demo y 3 vencidas) son los mismos en todos los servicios (`DatosDemo`). Cada cuenta arranca además con su bandeja de **notificaciones**, derivada de esa misma historia (bienvenida, asignada, en camino, entregada o fallida, y las misiones de Ana): las de hace más de 3 días, leídas. Se cargan sólo si la base
está vacía: para regenerarlos, ver *Regenerar los datos demo* más arriba.

### Novedades de la entrega final

- **Portada renovada** con ilustraciones propias (SVG), impacto acumulado, pasos, podio y objetivos.
- **Dos depósitos reales**: Medrano 951 (Almagro) y Campus Mozart 2300 (Villa Lugano). Cada donación y cada camión
  pertenece a una sede, y Logística planifica las rutas de cada sede con sus propios camiones
  (`GET /api/publico/depositos`). Los datos anteriores, sin sede, se leen como Medrano; para ver los datos demo
  repartidos entre las dos sedes, borrá `./data/`.
- **Simulador en la portada**: elegís qué traés y a qué sede, y ves el auto entrar a la facultad sobre la vista de la
  calle de Google Street View. Es ilustrativo (no registra nada) y termina invitando a crear la cuenta.
- **Paneles con gráficos** (admin, donante y entidad): donaciones por mes, por estado y por categoría
  (`GET /api/donaciones/estadisticas`, acotado a lo que cada rol puede ver).
- **Exportar CSV** desde *Admin → Donaciones*, respetando los filtros (separador `;` y BOM para Excel,
  protegido contra inyección de fórmulas).
- **Constancia de donación** imprimible desde el detalle de cada donación del donante.
- **Ingresar con Google** (bonus SSO): queda apagado salvo que se definan `GOOGLE_CLIENT_ID` y
  `GOOGLE_CLIENT_SECRET` (credenciales OAuth del equipo en Google Cloud Console, con redirect URI
  `http://localhost:8080/login/oauth2/code/google`). Sólo ingresan cuentas que ya existen en DonaTrack.

### Recorrido sugerido de punta a punta (≈ 5 minutos)

1. **admin** → *Asignaciones* → *Ejecutar algoritmos ahora* → abrir "6 unidades de Sillas" → elegir la entidad (verás las coincidencias de ambos algoritmos).
2. **admin** → *Logística* → *Planificar rutas ahora* (el planificador externo responde por callback en ~2 s).
3. **chofer.mozart@donatrack.org** (las Sillas están en el Campus Mozart, así que salen en su camión) → *Mis rutas* → abrir la ruta → *Iniciar recorrido* → *Simular recorrido*: el camión arranca en Mozart.
4. **contacto@arcosplateados.com** → *Seguimiento*: el camión se mueve en el mapa (se actualiza cada 10 s).
5. **comedor@donatrack.org** (o la entidad elegida) → *Donaciones recibidas* → *Confirmar recepción* con una foto.
6. Mirá las *Notificaciones* de cada cuenta (incluye el comprobante con fecha, hora y camión), la *Galería* pública y el *Mapa*.
7. **admin** → *Importar* → subí `docs/datos/donantes-demo.csv` (16 donantes, termina en segundos y sin errores: ideal para mostrar en vivo) o `docs/datos/donantes-20000.csv` (20.000 filas, ~1 min; generalo con `./scripts/generar-csv-donantes.sh`).

### Lo que ya está cargado para mostrar (sin depender de nada en vivo)

Con datos recién generados, además de la historia de seis meses hay donaciones en cada etapa del circuito
(`DatosDemo.EN_CURSO`). Las quietas salen del Campus Mozart en el camión AF456DE, así no se mezclan con la ruta de Ana en Medrano:

| Etapa | Donación | Estado de la donación | Estado de la entrega | Dónde verla |
|---|---|---|---|---|
| Asignada | Arroz de Diego | Asignación realizada | Pendiente | *Admin → Logística* |
| Planificada | Cuadernos de Valentina | Lista para entregar | Planificada (ruta de mañana) | **chofer.mozart** → *Mis rutas* |
| **En camino** | 20 envíos (ver abajo), entre ellos las camperas de Martín al Hogar en el AF456DE | En traslado | En traslado | *Seguimiento* de cualquier entidad o donante, y *Admin → Monitoreo* |
| No recibida | Jabón de Camila | Entrega fallida | No recibida (con motivo) | *Admin → Donaciones* |
| Cancelada | Mesas de Javier | En depósito (volvió) | Cancelada | *Admin → Logística* |

**Camiones en camino, para todos:** cada una de las 8 entidades recibe 2 o 3 camiones (de las dos sedes) y cada uno de
los 10 donantes, Ana incluida, tiene 2 envíos arriba. Son 20 camiones (el AF456DE y 19 nuevos, patentes `AG2xxMZ` y `AH3xxMD`) que
**llegan a su entidad el 20/12/2026**, a horas distintas. En *Seguimiento* cada tarjeta dice cuánto del viaje lleva hecho
y a qué hora llega; al llegar, el camión se queda en la puerta hasta que la entidad confirme la recepción. Con el perfil
`local`, `SimuladorViajesDemo` (Logística) reporta la posición de cada uno cada 10 s por el mismo caso de uso que el GPS del
chofer: el camión **circula por su zona a velocidad de ciudad** (se lo ve moverse en cada refresco) mientras esa zona
avanza, en tiempo real, de la sede a la entidad. Es una simulación para la demo: línea recta y círculos, sin calles. Los
camiones de viaje quedan dados de baja para planificar, así el recorrido de Ana sigue saliendo en el AE123BC.

*Admin → Donaciones* muestra así los siete estados de una donación. Ojo: el bloque 4 del recorrido automático planifica
también la entrega "Asignada" (como en el sistema real, la planificación toma todas las pendientes).

**Avisos en vivo:** con cualquier cuenta, el contador de *Notificaciones* se actualiza cada 15 s y una notificación nueva
aparece como aviso abajo a la derecha, sin recargar. Para mostrarlo: dejá abierta la sesión de **martin@donatrack.org** y,
desde otra ventana, **hogar@donatrack.org** → *Donaciones recibidas* → *No la recibimos* sobre las camperas: el aviso
aparece en unos segundos.

### Servicios y puertos

| Proceso | Puerto | Swagger / salud |
|---|---|---|
| Front (SSR, BFF) | 8080 | — |
| Donaciones | 8081 | <http://localhost:8081/swagger-ui.html> |
| Logística | 8082 | <http://localhost:8082/swagger-ui.html> |
| Incentivos | 8083 | <http://localhost:8083/swagger-ui.html> |
| Notificaciones | 8084 | <http://localhost:8084/swagger-ui.html> |
| Autenticación | 8085 | <http://localhost:8085/swagger-ui.html> · JWKS en `/.well-known/jwks.json` |
| Broker Artemis | 61616 (8161 salud) | — |
| Planificador de rutas (simulación del proveedor externo) | 8090 | — |

Para usar Swagger con endpoints protegidos: `POST /api/auth/login` en Autenticación y pegar el `accessToken` en *Authorize*.

Swagger queda público a propósito para la entrega: documenta la API y cada endpoint sigue exigiendo su token. En un ambiente real se apaga con `SPRINGDOC_API_DOCS_ENABLED=false` y `SPRINGDOC_SWAGGER_UI_ENABLED=false` (lo cubre `DocumentacionApiApagadaTest`).

Requerimiento de la Entrega 1: `GET http://localhost:8081/api/saludo` → `Hola desde el servicio de Donaciones.`

---

## Estructura del repositorio

```
├── plataforma/
│   ├── contratos/            Shared kernel: eventos, mensajes y excepciones base (Java puro)
│   └── soporte/              Auto-configuración transversal: JMS, JWT, Problem Details, OpenAPI
├── servicios/
│   ├── autenticacion/        Usuarios, BCrypt, JWT RS256 + JWKS, activación de cuentas
│   ├── donaciones/           Donantes, entidades, necesidades, donaciones, matchmaking, importación CSV
│   ├── logistica/            Flota, entregas, rutas, seguimiento GPS (MongoDB)
│   ├── incentivos/           Misiones, insignias, métricas, ranking, difusión n8n
│   └── notificaciones/       Email / SMS / WhatsApp con reintentos
├── front/                    Cliente liviano Spring MVC + Thymeleaf (BFF)
├── infraestructura-local/broker/   Artemis embebido (reemplazable por un broker gestionado)
├── externos/planificador-rutas/    Simulación del componente externo de planificación
├── docs/                     Arquitectura, modelo, justificaciones, diagramas, n8n, datos de prueba
└── scripts/                  Arranque/parada y generador de CSV
```

Cada servicio sigue **Arquitectura Hexagonal** con estructura que "grita" el negocio:
`<contexto>/domain` (Java puro) → `<contexto>/application` (casos de uso) → `<contexto>/infrastructure` (adaptadores).

## Tests

```bash
./mvnw test        # 682 tests: dominio, casos de uso con fakes, integración HTTP + JPA + seguridad y accesibilidad (detalle: docs/justificaciones.md §4)
```

## Configuración para integraciones reales

| Variable | Efecto |
|---|---|
| `EMAIL_MODO=smtp` + `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `EMAIL_REMITENTE` | Envío real de correos (Notificaciones) |
| `TWILIO_MODO=real` + `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_NUMERO_SMS`, `TWILIO_NUMERO_WHATSAPP` | SMS y WhatsApp reales |
| `N8N_WEBHOOK_URL` | Activa la difusión de insignias en redes (Incentivos) |
| `SPRING_PROFILES_ACTIVE=postgres` + `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL en lugar de H2 (servicios relacionales) |
| `SPRING_PROFILES_ACTIVE=mongo` + `MONGO_URI` | MongoDB externo en lugar del embebido (Logística) |
| `SECRETO_DONACIONES`, `SECRETO_LOGISTICA`, `SECRETO_INCENTIVOS`, `TOKEN_CALLBACK` | Secretos de servicio (cambiar fuera de desarrollo) |

## Trazabilidad de requerimientos de UI/UX

Bocetos anotados de cada pantalla (capturas reales con marcadores por requerimiento): [`docs/bocetos/`](docs/bocetos/README.md).

| # | Requerimiento | Dónde |
|---|---|---|
| 1 | Landing pública con propósito, destacadas del último mes, accesos | `/` |
| 2 | Mapa de donaciones entregadas con detalle por marcador | `/mapa` |
| 3 | Registro de donantes y entidades | `/registro` |
| 4 | Inicio de sesión de todos los roles | `/login` |
| 5 | Donante filtra por estado y categoría/subcategoría | `/donante/donaciones` |
| 6 | Donante navega entidades beneficiarias | `/donante/entidades` |
| 7 | Persona humana: misiones e insignias | `/donante/incentivos` |
| 8 | Notificaciones al donante (asignación, misión, categoría, recepción) | `/notificaciones` + medio preferido |
| 9 | Donante sigue camiones en el mapa | `/donante/seguimiento` |
| 10 | Entidad registra necesidades | `/entidad/necesidades` |
| 11 | Entidad ve el estado de sus donaciones | `/entidad/donaciones` |
| 12 | Entidad confirma recepción con fotos | `/entidad/donaciones` |
| 13 | Notificaciones a la entidad | `/notificaciones` |
| 14 | Entidad sigue camiones en el mapa | `/entidad/seguimiento` |
| 15 | Admin registra donantes y donaciones | `/admin/donantes/nuevo`, `/admin/donaciones/nueva` |
| 16 | Admin marca donaciones vencidas | `/admin/donaciones/{id}` |
| 17 | Admin elige la entidad final según los algoritmos | `/admin/asignaciones/{id}` |
| 18 | Admin administra camiones | `/admin/camiones` |
| 19 | Ranking mensual e historial | `/admin/rankings` |
| 20 | Importación CSV de +10.000 filas | `/admin/importaciones` |
