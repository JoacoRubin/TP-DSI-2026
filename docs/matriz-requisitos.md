# Matriz de requisitos → evidencia

Para cada requerimiento del enunciado (TP Anual 2026): dónde está implementado, qué prueba
automatizada lo respalda y qué pantalla lo muestra. Las pruebas se nombran `Clase.metodo`; todas
corren con `./mvnw test` (Java) y `node --test front/src/test/js` (JavaScript del front). Las capturas
están en [`docs/bocetos`](bocetos/README.md).

**Estado:** ✅ cumplido con prueba automatizada · 🟡 cumplido sin prueba automatizada o con verificación
parcial · ❌ no implementado (decisión explícita, ver
[Limitaciones](justificaciones.md#6-limitaciones-conocidas-honestidad-técnica)).

## Entrega 1: Arquitectura y modelado en objetos (I)

| # | Requerimiento | Implementación | Evidencia | Estado |
|---|---|---|---|---|
| 1 | Gestión de personas donantes | `donaciones/donantes` (humanas y jurídicas) | `DonanteTest` (9 reglas), `CasosDeUsoUsuariosTest`, `FormularioRegistroTest`; capturas 03 y 05 | ✅ |
| 2 | Gestión de donaciones resultantes | `donaciones/donaciones` (`Segmentador`, `Donacion`) | `SegmentadorTest` (ejemplos Arcos Plateados y planta de pastas), `DonacionEstadosTest`, `DonacionesApiIntegracionTest.flujoCompleto_registrarCargaSegmentarConsultarYVencer`; captura 05 | ✅ |
| 3 | Entidades beneficiarias y sus necesidades | `donaciones/beneficiarias` | `NecesidadTest` (parciales, recurrentes, baja), `AltaAntesDeCuentaRemotaJpaTest`; capturas 10 y 11 | ✅ |
| 4 | Importación masiva de donantes en CSV | `donaciones/importacion` | `FormatoCsvDonantesTest`, `ProcesarImportacionTest.veinteMilFilasSeProcesanEnLotesSinConsultasFilaPorFila`, `ProcesarImportacionTest.lasFilasConErrorSeListanEnElOrdenDelArchivo`, `ImportacionesInconclusasTest`, `ProcesadorImportacionAsincronicoTest`; archivo `docs/datos/donantes-20000.csv`; captura 15 | ✅ |
| 5 | Notificaciones simuladas por distintos medios | servicio `notificaciones` | `EnviarNotificacionTest.usaElMedioPreferidoDelDestinatario`, `siElMedioPreferidoNoTieneDatosCaeAEmail`, `DonanteTest.elDestinatarioRespetaElMedioPreferido`; `HistoriaNotificacionesTest` (la historia de una donación para la presentación: cada aviso de Ana y del Hogar, por su medio, en su bandeja, leída/no leída); `NotificacionesDemoTest` (cada cuenta demo arranca con su bandeja, coherente con la historia sembrada); captura 08 | ✅ |
| 6 | Aplicación multimódulo | `pom.xml` raíz (servicios, plataforma, front, externos) | `./mvnw test` compila y prueba todos los módulos | ✅ |
| 7 | `GET` que responde "Hola desde el servicio de Donaciones." | `GET /api/saludo` | `DonacionesApiIntegracionTest.saludoPublico` | ✅ |
| E | Modelo de dominio por servicio, arquitectura, casos de uso, bocetos | `docs/modelo-dominio.md` §1-4, `docs/arquitectura.md`, `docs/diagramas/*.puml`, `docs/bocetos` | revisión documental | ✅ |

## Entrega 2: Arquitectura y modelado en objetos (II)

| # | Requerimiento | Implementación | Evidencia | Estado |
|---|---|---|---|---|
| 1 | Trazabilidad de estados de la donación | `Donacion` + historial auditado | `DonacionEstadosTest.recorridoFelizCompletoQuedaAuditado`, `noSePuedeSaltearEstados`, `unaEntregaFallidaExigeJustificacionYPuedeReplanificarse`; `docs/modelo-dominio.md` §5; captura 09 | ✅ |
| 2a | Notificación por inactividad del donante | `TareasProgramadas` (cron 09:00) | `DonanteTest.seLeAvisaUnaSolaVezPorPeriodoDeInactividad` | ✅ |
| 2b | Notificación al asignar (entidad y donante) | `ConfirmarAsignacion` | `ConfirmarAsignacionTest.confirmarAsignaComprometeSolicitaEntregaYNotificaAAmbos` | ✅ |
| 2c | Notificación al cumplir una misión (y al cambiar de categoría) | `AplicadorProgreso` → `NotificadorPorCola` → outbox → cola `notificaciones` | `AvisosIncentivosPorColaTest` (4 casos: el aviso queda encolado con el medio preferido del donante; sin misión no hay aviso; un evento repetido no lo duplica; las 3 misiones de Colaborador avisan cada misión y el ascenso a Sostenedor), `DominioIncentivosTest`, `OutboxIncentivosTest` (despacho al broker) | ✅ |
| 3 | Asignación asincrónica de donaciones en depósito | `TareasProgramadas` (cron 03:00, hora argentina) + `POST` a demanda que responde 202 | `MatchmakingAsincronicoTest` (3 casos, contexto Spring real: responde 202 mientras el algoritmo sigue corriendo en otro hilo; sólo ADMIN puede dispararlo; el cron nocturno queda registrado a las 3 en hora argentina), `MotorMatchmakingTest`, `AlgoritmosMatchmakingTest` (fórmulas) | ✅ |
| 4 | Gestión de incentivos | servicio `incentivos` (misiones, insignias, racha, ranking) | `DominioIncentivosTest` (8 casos); capturas 07 y 14 | ✅ |
| 5 | Operaciones vía API REST | controladores `*Controller` de cada servicio | `DonacionesApiIntegracionTest` (401, 403, 422 y 400 incluidos) | ✅ |
| 6 | Automatización de publicación de insignias | flujo n8n `docs/n8n/difusion-insignias.json`, `DifusorN8n` | `DifusorN8nTest`, `TextoDifusionTest`; **probado de punta a punta**: una donante nueva registra su primera donación → Incentivos le otorga "Primer paso" → n8n genera la tarjeta PNG y el post con mención ([ejemplo](n8n/ejemplo-tarjeta-insignia.png)). **No se publica en redes** (decisión del equipo). Difusión **opt-in** (Ley 25.326): sólo si la donante lo aceptó al registrarse o lo activó en su panel — `ProcesarDonacionRegistradaTest`, `ConsentimientoDifusionTest`, `ConsentimientoDifusionJpaTest`, `ResumenDonanteTest`, `PersonaHumanaRequestTest`, `FormularioRegistroTest` | ✅ |

## Entrega 3: Arquitectura y modelado en objetos (III)

| # | Requerimiento | Implementación | Evidencia | Estado |
|---|---|---|---|---|
| — | Integración con Notificaciones por cola de mensajes | Artemis embebido, `ReceptorSolicitudesNotificacion` (`@JmsListener`) | `EnviarNotificacionTest.esIdempotenteAnteMensajesDuplicados`, `siElProveedorFallaQuedaFallidaYLuegoSeReintenta` | ✅ |
| D1 | API REST de Logística | `LogisticaController` | `CasosDeUsoLogisticaTest`, `EntregasDeDonacionesTest` | ✅ |
| D2 | Planes de ruta en horario de baja carga | cron 02:00 en `ConfiguracionLogistica` | `CasosDeUsoLogisticaTest.planificar250EntregasGeneraTresLotesRespetandoElMaximoDe100` | ✅ |
| D3 | El chofer informa el comienzo de la ruta | `IniciarRuta`, sección `/chofer` | `CasosDeUsoLogisticaTest.soloElChoferDelCamionPuedeIniciarLaRutaYSeNotificanLasDonaciones` | ✅ |
| D4 | Ubicación del camión en tiempo real para donante y entidad | `POST /api/rutas/{id}/posiciones`, `/front-api/seguimiento` | `DominioLogisticaTest.ignoraPosicionesFueraDeOrdenYRechazaLasInvalidas`, `PosicionConcurrenteMongoTest`, `AccesoARutaTest`; captura 09 | ✅ |
| D5 | Recepción de la entrega en todos los casos | `ConfirmarRecepcion`, `InformarNoRecepcion`, `ReprogramarEntrega` | `CasosDeUsoLogisticaTest.laEntidadConfirmaRecepcionYLaRutaSeFinalizaAlCompletarse`, `DominioLogisticaTest.unaEntregaNoRecibidaRequiereMotivoYPuedeReprogramarse` | ✅ |
| I1 | URL de callback del planificador | `POST /api/planificaciones/callback` (secreto compartido) | `CasosDeUsoLogisticaTest.elCallbackCreaRutasYDevuelveAPendienteLasNoAsignadas` | ✅ |
| I2 | Lotes de hasta 100 donaciones | `PlanificarRutas` | `DominioLogisticaTest.lasSolicitudesAlPlanificadorSeParticionanEnLotesDeCien` | ✅ |
| I3 | Replanificar lo no asignado | callback → vuelve a pendiente | `CasosDeUsoLogisticaTest.elCallbackCreaRutasYDevuelveAPendienteLasNoAsignadas`, `siElPlanificadorFallaElLoteVuelveAPendiente`; `AlgoritmoTest` (planificador) | ✅ |
| — | Consistencia Donaciones → Logística | Transactional Outbox + entrega idempotente | `OutboxLogisticaTest`, `OutboxTransaccionalJpaTest`, `CrearEntregaIdempotenteMongoTest` | ✅ |

## Entrega 4: Persistencia y UI

| # | Requerimiento | Implementación | Evidencia | Estado |
|---|---|---|---|---|
| 1 | Persistir las entidades de cada servicio | JPA en Donaciones, Autenticación, Notificaciones e Incentivos; Spring Data Mongo en Logística | `OutboxTransaccionalJpaTest`, `AltaAntesDeCuentaRemotaJpaTest`, `DonacionesApiIntegracionTest`, los 5 tests `*MongoTest` | ✅ |
| 2 | Logística documental, el resto relacional | MongoDB (embebido 7.0.14) en Logística; H2 en modo PostgreSQL en el resto | tests `@DataMongoTest` y `@SpringBootTest` | ✅ |
| 3 | Desnormalización para lecturas | `Entrega` embebe destino y detalle; índices en `IndicesMongo` | `docs/modelo-dominio.md` §9, `ResumenPublicoMongoTest`, `BuscarEntregasMongoTest` | ✅ |
| 4 | Implementar los bocetos de la Entrega 1 | front Thymeleaf, estilos `donatrack.css` | 16 capturas reales en `docs/bocetos`, `AutorizacionPorRolTest` (navegación por rol) | ✅ |
| E | DER físico por servicio y justificación relacional | `docs/modelo-dominio.md` §8 | revisión documental | ✅ |
| — | UI/UX y accesibilidad (WCAG 2.1 AA, 48×48, responsive) | `docs/justificaciones.md` §3 | `AccesibilidadTest` (13 casos sobre las 50 plantillas y el CSS: idioma, viewport sin bloquear el zoom, enlace para saltar al contenido, un `<main>` y un `<h1>` por página, `alt` en imágenes, etiqueta en cada campo, nombre en botones y enlaces, contraste AA de 19 pares de colores, bordes y foco ≥ 3:1, hit área de 48 px, foco visible, movimiento reducido, breakpoints). **Encontró** que el borde de los campos tenía 2.5:1 (corregido a 3.4:1). No reemplaza una prueba con lector de pantalla; `donatrack.test.mjs` (XSS); capturas | ✅ |

## Entrega 5: Arquitectura web MVC

| # | Requerimiento | Implementación | Evidencia | Estado |
|---|---|---|---|---|
| 1 | Cliente liviano desacoplado con motor de plantillas | módulo `front` (BFF + Thymeleaf) que sólo consume APIs REST vía `ClienteApi` | `DonacionesEntidadPaginadasTest`, `MetricasPublicasTest`, `FormularioRegistroTest` (validación y cuerpo enviado a Donaciones) | ✅ |
| 2 | Servicio de Autenticación que emite los tokens front → servicios | servicio `autenticacion` (JWT), `ProveedorAutenticacionApi` | `UsuarioTest`, `CasosDeUsoUsuariosTest`, `PoliticaClavesTest`, `PoliticaAltaCuentasTest` (sin escalada a ADMIN), `DonacionesApiIntegracionTest.sinTokenNoSePuedeRegistrarDonaciones` | ✅ |
| — | Autorización por rol y CSRF en el front | `ConfiguracionSeguridadFront` | `AutorizacionPorRolTest` (60 casos: cada rol contra cada sección, anónimo al login, CSRF obligatorio, incentivos sólo para humanas, GPS sólo del chofer) | ✅ |
| B | Bonus: SSO con social login | "Ingresar con Google" (OpenID Connect) en el front: Spring valida el id_token; el front, autenticado como servicio, canjea el email verificado en `POST /api/auth/social` (`IniciarSesionSocial`: sólo el sujeto `servicio:front`, sin alta automática, respeta bajas). Se activa con `GOOGLE_CLIENT_ID` y `GOOGLE_CLIENT_SECRET` | `CasosDeUsoUsuariosTest` (4 casos de login social), `CanjeSesionSocialTest`, `LoginSocialConfiguradoTest`, `LoginSocialSinConfigurarTest` | ✅ (requiere credenciales propias de Google) |

## Entrega 6: Despliegue, observabilidad y seguridad

| # | Requerimiento | Implementación | Evidencia | Estado |
|---|---|---|---|---|
| 1 | Despliegue en la nube con acceso público | [`despliegue/`](../despliegue/README.md): imagen Docker única, `docker-compose.yml` (8 componentes + MongoDB + Caddy con HTTPS automático), `desplegar.sh`; diagrama `docs/diagramas/despliegue-nube.puml` | **probado con Docker Desktop en Windows 11 (05/12/2026)**, con `DOMINIO=localhost`: los 10 contenedores arrancan sanos en orden; login de los 4 roles por HTTPS con cookie `Secure`; HTTP redirige a HTTPS; `/actuator` da 404 desde afuera; matchmaking → asignación → planificación con el callback del planificador por la red interna; reinicio tras la caída de un servicio (~15 s); los datos sobreviven a `down` + `desplegar.sh` (94 s). **Falta**: correrlo en una VM pública y anotar acá la URL | 🟡 |
| 2 | Observabilidad: métricas, trazas y logs | módulo `plataforma/observabilidad`; stack Prometheus, Tempo, Loki, Alloy y Grafana en `infraestructura-local/observabilidad` | `ValoresObservabilidadTest`, `SinObservarActuatorTest`, `DonacionesApiIntegracionTest.exponeMetricasParaPrometheusEtiquetadasConElServicio`; stack validado en vivo: 7/7 targets, 260/260 líneas de log en Loki, trazas que cruzan servicios en Tempo ([detalle](observabilidad.md#validación-en-vivo-git-bash-24112026)) | ✅ |
| 3 | Monitoreo proactivo y reinicio automático | local: `scripts/vigilante.*` con freno anti-bucle; nube: `restart: unless-stopped` + healthcheck de cada contenedor (`despliegue/docker-compose.yml`), verificado: un servicio que se cae vuelve *healthy* en ~15 s; alertas en `alertas.yml` | validado en Git Bash: `taskkill /F` a un servicio → el vigilante lo relanza; `detener.sh` apaga todo sin que el vigilante reviva nada; en Windows PowerShell 5.1 (05/12/2026): `iniciar.ps1` levanta los 8 componentes; `Stop-Process -Force` a Incentivos → `vigilante.ps1` lo relanza (detecta en ≤ 15 s; dentro de los 120 s de gracia tras un arranque espera a que termine); `detener.ps1` apaga todo y el vigilante no revive nada. Para lograrlo se corrigieron 2 fallas de los `.ps1` (ver "Prueba en Windows") | ✅ |
| 4 | Rate limiting | `front/limites` (Bucket4j: autenticación 10/min, GPS 60/min, general 300/min) | `LimiteSolicitudesTest`, `LimiteSolicitudesIntegracionTest.elLoginRepetidoDesdeLaMismaIpTermina429` | ✅ |
| 5 | GraphQL en Logística (filtros dinámicos y selección de campos) | `logistica.graphqls`, `EntregasGraphQl` | `EntregasGraphQlTest.filtraDinamicamenteYDevuelveSoloLosCamposPedidos`, `BuscarEntregasMongoTest` | ✅ |
| 6 | Bonus: registry + gateway | propuesta en `docs/arquitectura.md` §7 | no implementado | ❌ |
| 7 | Bonus: Transactional Outbox para eventos de notificación | outbox en Donaciones para **comandos a Logística, notificaciones y eventos a Incentivos**, en Incentivos para **avisos de misión cumplida y categoría**, y en Logística para **sus eventos a Donaciones** (sobre Mongo, sin atomicidad) (`PublicadorColasConOutbox` + `DespachadorOutbox`) | `OutboxIncentivosTest`, `OutboxIncentivosJpaTest`, `OutboxColasTest`, `OutboxLogisticaTest` (Donaciones y Logística), `BandejaSalidaMongoTest`, `OutboxTransaccionalJpaTest` | ✅ |
| E | Diagrama de despliegue actual | `docs/diagramas/despliegue.puml` (local) y `docs/diagramas/despliegue-nube.puml` (nube) | revisión documental | ✅ |

## Correcciones de la auditoría, cada una con su prueba de regresión

| Hallazgo | Prueba |
|---|---|
| XSS en íconos del front | `donatrack.test.mjs` |
| Cualquier usuario veía cualquier ruta | `AccesoARutaTest.usuariosAjenosNoAcceden` |
| Comando a Logística perdido o duplicado | `OutboxTransaccionalJpaTest`, `OutboxLogisticaTest`, `CrearEntregaIdempotenteMongoTest` |
| Cuenta huérfana por email duplicado | `AltaAntesDeCuentaRemotaJpaTest` |
| Entidad con más de 100 donaciones | `DonacionesEntidadPaginadasTest`, `EntregasDeDonacionesTest` |
| Cifras públicas truncadas | `ResumenPublicoMongoTest`, `MetricasPublicasTest` |
| Importación colgada en `EN_CURSO` | `ImportacionesInconclusasTest`, `ProcesadorImportacionAsincronicoTest` |
| GPS que retrocede | `PosicionConcurrenteMongoTest` |
| Servicio que crea cuentas ADMIN | `PoliticaAltaCuentasTest` |
| Sin pruebas de autorización en el front | `AutorizacionPorRolTest`, `FormularioRegistroTest` |

## Hallazgos de la validación en vivo (con Docker)

| Hallazgo | Corrección | Evidencia |
|---|---|---|
| El vigilante no se detenía y relanzaba lo que `detener.sh` apagaba | el vigilante registra su propio PID de Windows y además termina solo si desaparece su pid file | 45 s después de `detener.sh`: 0 procesos vivos |
| `detener.sh` dejó vivos front e Incentivos: borró sus `.pid` sin matarlos (el PID registrado no era el del `java.exe`) | PID real tomado del log del servicio (`with PID N`) y verificado contra el puerto; `detener.sh` exige puerto libre y nunca mata un proceso ajeno | 3 escenarios en vivo (ver `docs/observabilidad.md`) |
| `--recompilar` dejaba JARs viejos si sólo cambiaba un módulo compartido | `clean package` en `iniciar.sh` / `iniciar.ps1` | los 7 JARs con la versión nueva de `observabilidad` |
| Tempo lleno de trazas de `/actuator`, Spring Security y `@Scheduled` | `ObservacionesWeb` + 2 propiedades | `SinObservarActuatorTest`, `ValoresObservabilidadTest`; en vivo, 12 de 12 trazas son acciones reales |
| **La cola de Incentivos quedaba bloqueada para siempre**: el HttpClient del JDK pide `Upgrade: h2c`, n8n no responde y la llamada no tenía timeout | HTTP/1.1 explícito + timeouts (2 s conexión, 5 s lectura) en `DifusorN8n` | `DifusorN8nTest`; en vivo, el evento trabado se re-entregó al reiniciar y se procesó |
| Post de n8n con emoji y hashtags duplicados | Incentivos manda el hecho; el formato de red social es del flujo | `TextoDifusionTest` |
| Panel del donante (7) distinto de su listado (6): cada servicio sembraba su propia historia | Historia demo única en `contratos/DatosDemo.HISTORIA` | `HistoriaDemoTest`; en vivo, 7 = 7 y 295 bienes |
| La hora del GPS del chofer decía "04:10" a las 16:10 (Chrome: `es-AR` en 12 h sin "p. m.") | `DonaTrack.hora`/`horaCorta` en 24 h y hora argentina | `donatrack.test.mjs` |
| "1 unidades", "1 misiones", "1 paradas", "lote(s)" | singular en `Donacion.descripcionCorta` y `@fmt.cantidad` | `DescripcionCortaTest`, `FormatoCantidadTest`, `MetricasPublicasTest` |

## Informe de pruebas funcionales (30/11/2026) · tanda 1

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | Un ranking de un mes futuro ocultaba el podio público | No se genera el ranking de un mes que no empezó; el podio muestra el último mes **cerrado** | `RankingsPeriodoTest` |
| 2 | Las fotos se validaban con el `Content-Type` del cliente | El formato se decide por el contenido (magic bytes PNG/JPEG/WEBP), en Donaciones y Logística | `FormatoImagenTest`, `AlmacenFotosTest` (×2) |
| 3 | Dos donantes con el mismo DNI (o CUIT) | Chequeo en el alta y en la importación CSV (una consulta por lote) + índice único en la base | `DocumentoUnicoTest`, `ProcesarImportacionTest`, `AltaAntesDeCuentaRemotaJpaTest` |
| 4 | Peso o volumen negativos | `@Positive` en la API y regla en el dominio (`Segmentador`) | `SegmentadorTest` |
| — | `detener.ps1` dejaba vivo el `mongod` de Logística | `taskkill /T` (árbol de procesos) y limpieza de `mongod` huérfanos | manual (PowerShell) |

## Informe de pruebas funcionales · tanda 2

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 5 | Texto más largo que su columna → 500 | `@Size` alineado con cada columna (400 con el campo) + red de seguridad: violación de la base → 409 sin detalles internos, en todos los servicios | `DonacionesApiIntegracionTest`, `ErroresSin500Test` |
| 6 | Período de ranking inválido → 500 | Fecha o período mal formado → 400 que explica el formato, en todos los servicios | `ErroresSin500Test` |
| 7 | GraphQL: fecha inválida → `INTERNAL_ERROR` | `ErroresGraphQl`: las excepciones de dominio llegan con su tipo (`BAD_REQUEST`...) y su mensaje | `EntregasGraphQlTest` |
| 8 | CSV: email repetido sin contarse, mensaje con detalle interno, formato desparejo | Gana la primera fila y las repetidas son error; tipos inválidos explicados ("HUMANA o JURIDICA"); todo error con "Línea N:" | `ProcesarImportacionTest`, `FormatoCsvDonantesTest` |
| 9 | El chofer iniciaba hoy una ruta de mañana | **Decisión del equipo:** se permite adelantarla sólo con confirmación; el diálogo muestra la fecha y Logística exige `adelantar=true` | `DominioLogisticaTest`, `CasosDeUsoLogisticaTest`, `AdelantoDeRutaTest` |

## Informe de pruebas funcionales · tanda 3

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 11 | Un cambio de nombre por CSV no llegaba a Incentivos | Evento `DonanteActualizado` por el outbox (importación y edición de contacto) → Incentivos actualiza el perfil | `ProcesarDonanteActualizadoTest`, `ProcesarImportacionTest`, `ActualizarContactoDonanteTest`, `TiposMensajeTest`; **en vivo**: el nombre llega a Incentivos en 2 s |
| 12 | El bloqueo por rate limiting era texto plano | Navegador: página con el estilo del sitio y enlace para volver; JavaScript: Problem Details | `LimiteSolicitudesIntegracionTest`; en vivo |
| 13 | "1 donaciones" (y "1 coincidencias", "1 rutas", "+1 fotos más"...) | Singular en el gráfico, listados y contadores | en vivo |
| 14 | "… ya viaja" con varios bienes | "Tu donación (…) ya viaja" / "Tus donaciones (…) ya viajan" | `AvisoInicioDeRutaTest` |
| 15 | El error de un DNI con letras no mostraba el valor (y "1234abc5678" se aceptaba como 12345678) | Se muestra lo ingresado; las letras no se descartan en silencio | `DonanteTest` |
| — | Con JDK 23+ el broker no arranca | `maven-enforcer-plugin` [21,23) y control en `iniciar.sh`/`.ps1` | verificado con un rango forzado |
| 10 | Se aceptaban donantes de 0 años | **Decisión del equipo:** sólo mayores de 18 (Ley 25.326); un menor dona a través de un adulto registrado. La edición de datos tampoco puede saltarse la regla | `DonanteTest` |

## Pruebas exploratorias (01/12/2026)

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | Un donante o una entidad dados de baja seguían pudiendo iniciar sesión | La baja en Donaciones bloquea todas las cuentas de esa referencia (`POST /api/usuarios/bajas`); si Autenticación falla, la baja se revierte. Por ese camino sólo se bloquean cuentas de donantes y entidades, ni siquiera un admin puede bloquear administración o choferes | `CasosDeUsoUsuariosTest`, `BajaDeCuentasTest`; **en vivo** sobre una base existente |
| 2 | Una entidad dada de baja con entregas en curso seguía entrando en la planificación de rutas | **Decisión del equipo:** se rechaza la baja ("La entidad tiene N entregas en curso: reasigná esas donaciones o devolvelas al depósito…") | `BajaDeEntidadConEntregasTest`; **en vivo**: rechazo, devolución al depósito y baja |
| 3 | Una contraseña de más de 72 bytes daba "password cannot be more than 72 bytes" | Límite de 72 bytes en `PoliticaClaves` con mensaje en español (la ñ y las tildes cuentan doble) | `PoliticaClavesTest`; en vivo |
| 4 | En el registro y en las necesidades, un texto largo daba un 409 genérico | `@Size` con el largo real de cada columna: 400 con el campo marcado | `DonacionesApiIntegracionTest`; en vivo |
| — | Los errores por campo salían en inglés ("size must be between 0 and 255", "must not be blank") y el front los muestra tal cual | `ValidationMessages.properties` en castellano, compartido por todos los servicios | `MensajesDeValidacionTest`; en vivo |
| 5 | El front no enviaba Content-Security-Policy | CSP con un nonce por pedido: sólo corren los scripts propios, Leaflet y los inline con el nonce; sin `unsafe-eval`. Concesión: estilos con `'unsafe-inline'` (las plantillas usan `style`) | `PoliticaDeContenidoTest`; **en un navegador limpio**: 9 páginas sin violaciones y un script inyectado bloqueado |
| 6 | Swagger es público | **Decisión:** se mantiene para la entrega (documenta la API; cada endpoint sigue exigiendo su token) y se apaga con `SPRINGDOC_API_DOCS_ENABLED=false` / `SPRINGDOC_SWAGGER_UI_ENABLED=false` | `DocumentacionApiApagadaTest` |
| 7 | Se aceptaba una necesidad de 2.000.000.000 unidades (y sumar lo comprometido desbordaba el `int`) | Tope de 1.000.000 unidades para necesidades y bienes, en el dominio | `NecesidadTest`, `BienTest`; en vivo |

## Dos sedes: Medrano 951 y Campus Mozart 2300 (entrega final)

| # | Comportamiento | Implementación | Prueba |
|---|---|---|---|
| 1 | Catálogo cerrado de depósitos; sin dato, Medrano | `Deposito` en `plataforma/contratos` | `DepositoTest` (3), `OutboxLogisticaTest.unMensajeEncoladoAntesDeLosDosDepositosSigueSiendoValido` |
| 2 | La carga queda en la sede elegida y cada donación la hereda | `Segmentador`, `DonacionesController` | `SegmentadorTest.cadaDonacionQuedaEnElDepositoDondeEntroLaCarga`, `DonacionesApiIntegracionTest.laCargaQuedaEnElDepositoElegidoYUnDepositoInexistenteEsUn400`, `DepositosEnAdminTest.laCargaSeRegistraEnElDepositoElegido` |
| 3 | Sin el catálogo (Logística caída) la carga se frena y lo avisa, en vez de ir a Medrano en silencio | `AdminController`, `admin/donacion-nueva.html` | `DepositosEnAdminTest.sinElCatalogoDeDepositosLaCargaQuedaFrenadaYLoAvisa`, `DepositosEnAdminTest.unaCargaSinDepositoNoSeRegistra` |
| 4 | Cada camión pertenece a una sede y se puede mudar | `Camion`, `GestionarFlota` | `DominioLogisticaTest.cadaCamionTieneSuDepositoYPuedeMudarseAlOtro`, `CasosDeUsoLogisticaTest.laFlotaRegistraCadaCamionEnSuDepositoYPermiteMudarlo`, `DepositosEnAdminTest.elCamionSeRegistraEnSuDeposito` |
| 5 | Cada sede se planifica desde su ubicación y con sus camiones; una sede sin camiones no frena a la otra | `PlanificarRutas` | `CasosDeUsoLogisticaTest.cadaDepositoSePlanificaDesdeSuUbicacionYConSusCamiones`, `CasosDeUsoLogisticaTest.unDepositoSinCamionesDejaSusEntregasEnEsperaYElOtroSePlanificaIgual`, `AlgoritmoTest.ordenaLasParadasPorCercaniaDesdeElDeposito` |
| 6 | La ruta guarda su sede y el GPS simulado del chofer arranca ahí | `Ruta`, `Vistas.RutaVista`, `chofer/ruta.html` | `DominioLogisticaTest.unaRutaSaleDeLaSedeDeSuCamion`, `DominioLogisticaTest.unaRutaGuardadaAntesDeLasDosSedesSaleDeMedrano`, `PosicionConcurrenteMongoTest.laSedeDeLaRutaSobreviveAlGuardado`, `RutaVistaTest` |
| 7 | La portada, la constancia y el catálogo público muestran las sedes | `PublicoController`, `CatalogoDepositos`, `GET /api/publico/depositos` | `PortadaDosSedesTest` (2), `DepositosPublicosTest`, `ComprobanteDonacionTest.laConstanciaDiceEnQueSedeSeRecibioLaDonacion` |
| 8 | Datos demo repartidos entre las sedes, con un chofer por camión | `DatosDemo` | `HistoriaDemoTest.lasDonacionesSeRepartenEntreLosDosDepositosSegunElCamion`, `HistoriaDemoTest.cadaCamionDemoTieneSuChoferParaQueLasRutasDeLasDosSedesPuedanIniciarse`, `HistoriaDemoTest.lasSillasDelRecorridoDelReadmeEsperanEnMozart` |

## Auditoría en vivo con varios agentes (08/12/2026): integridad de datos

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | **Crítico.** Con el broker caído, iniciar una ruta o confirmar una recepción daba 500 con el cambio ya guardado; el reintento daba 422 y Donaciones nunca se enteraba | Outbox de Logística sobre Mongo (`PublicadorEventosConOutbox`, `BandejaSalidaMongo`) | `OutboxLogisticaTest` (Logística), `BandejaSalidaMongoTest` |
| 2 | Un `EntregaRealizada` sin su `RutaIniciada` se descartaba en silencio y la donación quedaba lista para entregar | La recepción confirmada implica los pasos que faltan (quedan en el historial); lo imposible se loguea | `RegistrarEntregaRealizadaTest` (3) |
| 3 | Si el callback del planificador no llegaba, las entregas quedaban en planificación para siempre | Al planificar, las solicitudes con más de 2 min sin respuesta vencen y sus entregas se replanifican; la respuesta tardía se ignora | `CasosDeUsoLogisticaTest.unaSolicitudSinRespuestaVenceYSusEntregasSeVuelvenAPlanificar`, `…mientrasElPlanificadorEstaEnPlazoNoSeReenvia` |
| 4 | Las donaciones eliminadas seguían sumando en las métricas del donante | Evento `DonacionEliminada` por el outbox; Incentivos borra la actividad. Las insignias ya otorgadas (y el ranking) se conservan | `EliminarDonacionTest`, `ProcesarDonacionRegistradaTest.unaDonacionEliminadaDejaDeContar`, `TiposMensajeTest` |

## Auditoría en vivo (08/12/2026): accesibilidad

| # | Hallazgo (WCAG) | Corrección | Prueba |
|---|---|---|---|
| 1 | **Crítico.** La ubicación de la entidad sólo se marcaba con el mouse y es obligatoria: sin mouse no había registro (2.1.1) | Mira en el centro del mapa; se mueve con las flechas y se marca con Enter o con "Marcar el centro del mapa" | `AccesibilidadTest.laUbicacionEnElMapaSePuedeMarcarConTeclado` |
| 2 | Los errores de formulario no marcaban campos, mostraban claves internas y dejaban el foco en el body (3.3.1, 3.3.3, 4.1.3) | Mensaje con el nombre que ve el usuario; cada campo con `aria-invalid` y su mensaje por `aria-describedby`; foco en el primero | `ErrorApiTest` (3), `AvisosTest` (2), `AccesibilidadTest.losErroresDeUnFormularioSeMarcanEnCadaCampo` |
| 3 | El "Volver" de las páginas de error (`javascript:`) lo bloqueaba la CSP | Botón con listener en `donatrack.js` | `AccesibilidadTest.ningunEnlaceEjecutaJavaScriptDesdeElHref` |
| 4 | A 740×360 el menú de admin dejaba "Salir" fuera de alcance (1.4.10) | Panel con alto máximo y scroll propio | `AccesibilidadTest.elMenuDesplegadoSeDesplazaSiNoEntraEnLaPantalla` |
| 5 | `/admin/importaciones` desbordaba a 360 px (1.4.10) | Columnas `minmax(0, …)` | `AccesibilidadTest.lasColumnasDeLaGrillaNoSeEstiranPorSuContenido` |
| 6 | Simulador de la portada: radios sin flechas, región viva que no se anunciaba, foco perdido o fuera de pantalla, bajada a 4.24:1 (4.1.2, 4.1.3, 2.4.7, 1.4.3) | Radiogroup con tabindex itinerante, foco al título de la tarjeta, `aria-disabled`, texto pleno | `AccesibilidadTest.losRadiosDelSimulador…`, `…ningunaRegionVivaArrancaOculta`, `…elFocoDelSimulador…`, `…laBajadaDelHeroe…` |

## Auditoría en vivo (08/12/2026): robustez de la API

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | Cuatro formatos de error; en endpoints públicos, un JSON mal formado o un 500 respondían 401 vacío | `ManejadorErroresApi` sobre `ResponseEntityExceptionHandler`, `ErroresDeSeguridad` para 401/403, `/error` en el `permitAll` | `ErroresUniformesTest` (8), `DonacionesApiIntegracionTest.sinToken…`, `…unDonanteNoPuede…`, `…unRegistroPublicoConJsonMalFormadoEsUn400` |
| 2 | Fotos e importaciones publicadas como JSON y con 500 al usarlas así | `consumes = multipart/form-data` | `DonacionesApiIntegracionTest.lasSubidasDeArchivosSeDeclaranMultipart` |
| 3 | `Infinity` y valores absurdos en peso, volumen y capacidad | `@DecimalMax` (también rechaza Infinity y NaN) | `LimitesDeBienesTest` (3), `LimitesDeCamionesTest` (2) |
| 4 | Pesos del matchmaking con `NaN`; la regla del constructor salía como 400 genérico | Comparación que falla con NaN; regla envuelta por Jackson → 422 | `PesosSemanticosTest` (2), `ErroresUniformesTest.unaReglaDeNegocioAlArmarElCuerpo…` |
| 5 | Elementos `null` en listas (bienes, representantes, lote de cuentas, planificador) → 500 o callback perdido | `List<@NotNull …>` | `DonacionesApiIntegracionTest.unElementoNuloEnUnaLista…`, `LoteConNulosTest`, `SolicitudConNulosTest` |
| 6 | `POST /api/entregas` con `{}` → 500 | `EntregaRequest` validado en la capa web | `EntregaRequestTest` (2) |
| 7 | Enums por número y decimales truncados en enteros | JSON estricto en soporte | `JsonEstrictoTest` |
| 8 | Textos largos en Notificaciones y Autenticación → 409 engañoso | `@Size` según cada columna | `TopesDeEnvioTest`, `TopesDeCuentaTest` |
| 9 | Seguimiento pedido por un chofer → 400 "Invalid UUID string" | La referencia se lee según el rol | `CasosDeUsoLogisticaTest.unChoferNoTieneSeguimiento…` |
| 10 | Vencimiento `+999999999-12-31` guardado corrupto | Tope de 10 años | `SegmentadorTest.unVencimientoAMasDeDiezAnios…` |
| 11 | `PATCH` con `{}` que borraba o cambiaba datos; `PUT` de camión que lo reactivaba | Lo que no viene no cambia; patente inmutable | `ActualizarDonacionTest` (2), `PreferenciasRequestTest`, `CasosDeUsoLogisticaTest.actualizarUnCamion…` |
| 12 | Códigos equivocados: asignación sin `@Valid`, estado automático como 400, página negativa, foto inexistente como 422 | `@Valid`, 422, página acotada, 404 | `DonacionesApiIntegracionTest` (4 tests) |

## Auditoría en vivo (09/12/2026): resiliencia y operación

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | El freno anti-bucle del vigilante era inalcanzable con las gracias reales (H4) | Ventana por componente de al menos 5 × (gracia + 3 chequeos) | `scripts/pruebas/probar-vigilante.sh` contra `.sh` y `.ps1` (sandbox: abandona tras 5 relanzamientos) |
| 2 | Al iniciarse, el vigilante no miraba nada durante 2-4 min (H13) | Sin gracia para lo que ya responde; el `.ps1` suma la barrera de apagado del `.sh` | `probar-vigilante.sh` (caída recién arrancado detectada; con `vigilante.pid` borrado termina sin relanzar) |
| 3 | El outbox daba por perdido un mensaje tras ~66 min de caída (H5) y tardaba hasta 5 min en reaccionar cuando volvía el broker (H14) | Reintentos técnicos sin tope, espera máxima de 30 s | `BackoffOutboxTest.unaCaidaLarga…` (Donaciones e Incentivos), `OutboxLogisticaTest.unaCaidaLargaDelBroker…` |
| 4 | Con el broker caído todo seguía "sano" y la DLQ no se veía (H15) | `donatrack_outbox_mensajes{estado}`, `donatrack_broker_dlq_mensajes` y tres alertas | `MetricasOutboxTest` (×3), `ProfundidadDlqTest` (2) |
| 5 | `/actuator/prometheus` publicaba la ruta del proyecto con el usuario de Windows (B-16) | Sin etiqueta `path` en las métricas de disco | `MetricasSinRutasTest` (3) |
| 6 | A 360 px `/admin/logistica` medía 524 px por un `style` inline de dos columnas (hallado al verificar en vivo) | Columnas en el CSS | `AccesibilidadTest.ningunaPlantillaPisaLasColumnas…` |
| 7 | Con dos sedes, el listado y el CSV de donaciones no decían dónde estaba cada una | Columna Depósito | `DepositosEnAdminTest.elListadoDeDonaciones…`, `ExportacionDonacionesTest` |

## Preparación de la demo final (10/12/2026)

| Mejora | Implementación | Prueba |
|---|---|---|
| Una donación en cada etapa del circuito y camiones en camino para cada entidad y cada donante | `DatosDemo.EN_CURSO` (contratos), sembrada con los mismos ids por Donaciones, Logística e Incentivos; 20 camiones en camino (2 o más por entidad, 2 por donante) que llegan el 20/12, cada ruta con su `llegadaEstimada`; `ViajesDemo` ubica cada camión según la hora y `SimuladorViajesDemo` lo reporta cada 10 s (perfil `local`) | `EnCursoDemoTest`, `ViajesDemoTest`, `DonacionesEnCursoDemoTest` (cada historial respeta `EstadoDonacion.siguientes()`), `LogisticaEnCursoDemoTest`, `SimuladorViajesDemoTest`, `IncentivosEnCursoDemoTest`, y en JS la estimación de avance y llegada. En vivo: 18 cuentas ven 2 o más camiones moviéndose en *Seguimiento*, los 7 estados en *Admin → Donaciones* y el recorrido automático completo (6 bloques) |
| Aviso en vivo de notificaciones nuevas | `/front-api/notificaciones/no-leidas` devuelve también la última no leída; `donatrack.js` consulta cada 15 s con la pestaña visible y muestra un toast con enlace | `AvisoDeNotificacionesTest` y 5 tests de `DonaTrack.avisoNuevo` (no avisa lo que ya estaba, ni repite, ni una más vieja). En vivo: el aviso apareció a los 10 s de un evento real y no se repitió |
| Archivo para mostrar la importación masiva | `docs/datos/donantes-demo.csv` (16 donantes, 4 con CUIT) | `DonantesDemoCsvTest` (mismo parser y validación que el importador). En vivo: 16 de 16 creados, 0 con error |

## Scripts de arranque en PowerShell 5.1 real (09/12/2026)

Probados en Windows 11 con PowerShell 5.1, política `RemoteSigned` y la carpeta del proyecto con espacios dentro de OneDrive.

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | Con un proceso de autenticación huérfano en el 8085, `iniciar.ps1` informó "OK" (le respondió el huérfano) mientras el propio moría por la base H2 tomada; `iniciar.sh` tenía el mismo problema | `iniciar.sh` e `iniciar.ps1` no arrancan si algún puerto está ocupado, e informan puerto y PID | Bash: con el 8090 ocupado, antes lanzaba 7 servicios y ahora 0. PowerShell: un segundo `iniciar.ps1` lista los 8 puertos y no arranca nada (antes cortaba con un error de `Move-Item`) |
| 2 | `vigilante.ps1` relanzó autenticación 5 veces en bucle hasta abandonarlo | Como `vigilante.sh`: si el PID registrado murió pero el puerto responde, adopta el proceso si es el suyo; si es ajeno, avisa una vez y no relanza | Con un `.pid` falso, el vigilante adoptó el PID real sin reiniciar |
| 3 | `detener.ps1` no verificaba que los puertos quedaran libres | Lo verifica, como `detener.sh` | Apagado sin java ni mongod vivos |
| 4 | Causa de origen: cortar `iniciar.sh` con Ctrl+C terminaba el script pero no los java ya lanzados (corren con `nohup`), que quedaban sueltos con su puerto y su base tomados | `iniciar.sh` atrapa `INT`/`TERM` durante el arranque y detiene lo que ya había lanzado; terminado el arranque, cortar el script ya no apaga nada | Cortes a los 4, 25 y 60 s con `INT` y a los 30 s con `TERM`: 0 java vivos (antes quedaban broker y autenticación). Un arranque completo sigue en pie |

Para leer `logs\vigilante.json` en PowerShell 5.1 hay que usar `Get-Content -Encoding UTF8`: el archivo está en UTF-8 sin BOM (lo exige Loki).

## Auditoría en vivo (09/12/2026): cierre

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | El error de formato de GraphQL nombraba `'$.entidadId'` (B-01) | `'entidadId'` | `EntregasGraphQlTest.unIdMalFormado…` |
| 2 | OpenAPI: respuestas `*/*`, `@NotBlank` con `minLength: 0`, sin requeridos en `cantidad` ni en las medidas del camión, sin el 202 de posiciones (M-02) | `OpenApiExacto` en soporte: JSON salvo binarios y mínimo 1; `@Schema(requiredMode = REQUIRED)`; 202 documentado. `latitud`/`longitud` descritas como obligatorias sólo para entidades (el DTO se comparte con donantes) | `OpenApiExactoTest` (2), `DonacionesApiIntegracionTest.elOpenApiDiceQue…` |
| 3 | A 360 px el nombre del archivo quedaba "Si…os" (B8) | Debajo de 700 px se oculta el texto nativo y se muestra el nombre completo debajo del botón | `AccesibilidadTest.enElCelularElNombreDelArchivo…` |

Verificado en vivo: el único `*/*` que queda en cada servicio es `GET /api/fotos/{nombre}` (imagen binaria). Con esto queda cerrada la auditoría; el único hallazgo sin cambios es B6, por privacidad.

## Auditoría en vivo (09/12/2026): bajas y mejoras de UI y accesibilidad

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | Páginas de error engañosas: un 404 decía "probá nuevamente", un filtro inválido era un 500 con el nombre del parámetro, un recurso inexistente mostraba el UUID (M8) | Título y texto según el código; 400/404 con texto propio; "inexistente" en lugar de "no encontrado/a" | `PaginasDeErrorTest` (3) |
| 2 | Sin sesión, un enlace roto mandaba al login (B3) | 404 si la ruta no existe; `/error/**` público | `RutaInexistenteSinSesionTest` (2) |
| 3 | Tablas de entidades y donantes sin estado vacío (B4) | "No encontramos…" | `TablasVaciasTest` (2) |
| 4 | Faltaba `autocomplete` en email, teléfono y razón social de la entidad (M9) | Agregado | `AccesibilidadTest.losCamposDeDatosPropiosDeclaranAutocomplete` |
| 5 | Id `confirmacion` repetido entre el campo y el diálogo (B5) | El campo pasa a `clave-confirmacion` | `AccesibilidadTest.ningunaPlantillaRepiteUnIdDelLayout` |
| 6 | Login: un h2 antes del h1 (E1) | Párrafo con el mismo estilo | `AccesibilidadTest.ningunSubtituloApareceAntesDelTituloPrincipal` |
| 7 | Emojis leídos en voz alta (E4): 26 en botones, títulos y avisos | `<span aria-hidden="true">` | `AccesibilidadTest.losEmojisDecorativosNoLosLeeElLector` |
| 8 | Tabla apilada de entidades desbordada a 360 px (M2) | Tabla en bloque y valores que se parten | `AccesibilidadTest.lasTablasApiladasNoSeDesbordanEnElCelular` |
| 9 | Ayudas "?" sin asociar al campo y sin cierre con Escape (B8) | `aria-describedby` y Escape | `AccesibilidadTest.lasAyudasEstanAsociadasAlCampoYSeCierranConEscape` |
| 10 | Con movimiento reducido, el flujo quedaba en blanco al cambiar el tamaño (B2) | Se redibuja | `AccesibilidadTest.conMovimientoReducido…` |
| 11 | A 360 px la tarjeta final se recortaba (M5) | La escena crece | `AccesibilidadTest.enPantallasAngostas…` |
| 12 | Iframe de la sede oculta expuesto al lector (B7); chips de 40 px (E3) | `visibility: hidden`; 48 px | `AccesibilidadTest.laPortadaRespeta…` |
| 13 | Fondos translúcidos anulados (E2); el cartel tapaba la etiqueta de Street View (E5) | Translúcidos (peor contraste 5,59:1); cartel a la derecha | `AccesibilidadTest.losPanelesDeLaPortada…` |
| 14 | `AccesibilidadTest` no revisaba `portada.css` ni ids, emojis o autocomplete (E6) | 10 reglas nuevas | las de arriba |

Verificado en vivo con Playwright a 360 y 1366 px. Sin cambios: los avisos de Permissions Policy de Street View (B6), porque darle el acelerómetro y el giroscopio a Google sólo para callarlos expone datos de quien visita.

## Auditoría en vivo (09/12/2026): bajas y mejoras de la API

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | GraphQL: un id mal formado o una fecha fuera de rango daban INTERNAL_ERROR (B-01) | BAD_REQUEST con el nombre del argumento | `EntregasGraphQlTest.unIdMalFormado…` |
| 2 | GraphQL: una página enorme desbordaba el salto y devolvía las primeras entregas (B-02) | Más allá del final, página vacía | `BuscarEntregasMongoTest.unaPaginaMasAllaDelFinal…` |
| 3 | GraphQL no mostraba el depósito ni filtraba por sede (B-03) | Campos `deposito`/`depositoNombre` y filtro; lo previo a las dos sedes cuenta como Medrano | `EntregasGraphQlTest.muestraElDeposito…`, `BuscarEntregasMongoTest.filtraPorDeposito` |
| 4 | Fotos subidas a una entrega que no las aceptaba quedaban huérfanas (B-08) | `AlmacenFotos.guardarPara` las borra si el caso de uso falla | `AlmacenFotosTest` (2 nuevos) |
| 5 | Una necesidad podía pedir menos de lo comprometido (B-09) | 422 sin cambiar nada | `NecesidadTest.noSePuedeBajarLaCantidad…` |
| 6 | Se borraba una donación que había vuelto al depósito (B-10) | Sólo se borra si nunca se movió | `DonacionEstadosTest.unaDonacionQueYaTuvoMovimientos…` |
| 7 | Se aceptaba un CUIT con el dígito verificador mal (B-11) | Módulo 11 al ingresar (alta e importación); lo ya guardado se sigue leyendo. CUIT demo y CSV corregidos | `DocumentoTest` (3), `ProcesarImportacionTest` |
| 8 | Buscar `%` o `_` devolvía todos los donantes y entidades (B-12) | Comodines escapados | `BusquedaSinComodinesJpaTest` |
| 9 | Token de servicio inválido: "Email o contraseña incorrectos" (B-17) | Mensaje de clientId/clientSecret | `CasosDeUsoUsuariosTest.unServicioConCredencialesInvalidas…` |
| 10 | Insignias de un donante inexistente: 200 [] (B-18) | 404 como /metricas | `ConsultasDonanteInexistenteTest` |
| 11 | SMS sin teléfono caía a email; "abc" quedaba ENVIADA (B-19) | Formato de número y número del medio pedido | `TelefonoSegunMedioTest` (3) |
| 12 | `Deposito.desde` era código muerto (M-01) | Borrado | — |
| 13 | El OpenAPI no documentaba errores (M-02) | 400/401/403/404/409/422/503 con ProblemDetail en cada operación | `DonacionesApiIntegracionTest.elOpenApiDocumentaLosErrores…` |
| 14 | El planificador hacía POST a cualquier URL (M-03) | Sólo a los orígenes configurados | `DestinosCallbackTest` (2) |
| 15 | Duplicados respondían 422 (M-04) | 409 con `ConflictoException` | `ErroresUniformesTest.unDatoQueYaEstaRegistrado…`, `DocumentoUnicoTest` |
| 16 | "Arroz USADO" (M-05) | El estado de uso se descarta donde la categoría no lo usa | `SegmentadorTest.enUnaCategoriaSinEstadoDeUso…` |
| 17 | Crear una entrega existente respondía 201 (M-06) | 200 si ya existía | `CrearEntregaIdempotenteMongoTest` |
| 18 | Se podía generar el ranking de 0001-01 (M-07) | Piso 2026-01 | `RankingsPeriodoTest.noSeGeneraElRankingDeAntes…` |

Sin cambios: introspección GraphQL (M-08), porque el despliegue también usa el perfil `local` y ya está restringida a ADMIN. Queda de M-02 marcar los campos obligatorios en los esquemas.

## Auditoría en vivo (09/12/2026): fallas parciales y concurrencia

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | Un lote que no llegaba al planificador frenaba el de la otra sede y el planificador caído era un 500 (H9, H10) | Cada lote por separado; si no salió ninguno, 503 con mensaje claro; el panel avisa qué lotes vuelven a la cola | `CasosDeUsoLogisticaTest.siFallaElLoteDeUnDeposito…`, `ErroresUniformesTest.unServicioExternoCaido…`, `DepositosEnAdminTest.siUnLoteNoLlega…` |
| 2 | Si el callback del planificador fallaba una vez, las entregas quedaban en planificación para siempre (H16) | Hasta 4 intentos con espera creciente; un 4xx no se reintenta | `ReintentosCallbackTest` (3) |
| 3 | Dos confirmaciones simultáneas de la misma recepción se aceptaban las dos (H11) | Guardado condicional por el estado leído (`findAndReplace`); la que pierde recibe 422 y no publica eventos | `RecepcionConcurrenteMongoTest`, `CasosDeUsoLogisticaTest.siOtraConfirmacionGano…` |
| 4 | Dos asignaciones simultáneas: a la segunda la frenaba de casualidad la clave del historial, con un 409 confuso (H12) | `SELECT … FOR UPDATE` al leer la donación para asignarla: la segunda espera y recibe el 422 de siempre | `AsignacionConcurrenteJpaTest` |
| 5 | Con un servicio caído, el inicio de cada rol era una página 503 entera (H7) | Degradación por bloque, como el panel de administración | `InicioPorBloquesTest` (4) |
| 6 | Con el broker caído, el callback del planificador recibía un 401 en lugar del error real (H8) | Ya resuelto: el evento sale por el outbox de Logística (no hay publish que falle después de guardar) y `/error` es público | `OutboxLogisticaTest`, `ErroresUniformesTest` |

## Prueba en Windows 11 + PowerShell 5.1 y tests nuevos (05/12/2026)

| # | Hallazgo | Corrección | Prueba |
|---|---|---|---|
| 1 | `iniciar.ps1` cortaba en la línea 17: con `$ErrorActionPreference = "Stop"`, PowerShell 5.1 trata como error el `java -version` redirigido con `2>&1` | `"Continue"` sólo en ese bloque (y en los `taskkill` de `comun.ps1`) | en vivo: levanta los 8 componentes |
| 2 | Tildes rotas en los mensajes ("mÃ³dulos"): los `.ps1` estaban en UTF-8 sin BOM | `.ps1` en UTF-8 con BOM | en vivo |
| 3 | **El vigilante moría al instante** si la carpeta del proyecto tiene espacios (p. ej. `TP DSI`): `Start-Process` de PowerShell 5.1 no cita los argumentos y `-File` recibía una ruta cortada (exit -196608) | ruta del `-File` entre comillas en `iniciar.ps1` | en vivo: el vigilante queda activo y relanza un servicio terminado a la fuerza |
| 4 | Borde de los campos `#9ca3af` con 2.5:1 contra blanco (WCAG 1.4.11 pide 3:1), aunque el CSS decía "3:1" | `--c-borde: #858c97` (3.4:1 contra blanco, 3.1:1 contra el fondo) | `AccesibilidadTest.losBordesYElFocoSeDistinguenDelFondo` |
| — | Requisitos que estaban en 🟡 por falta de prueba propia | tests nuevos | `AvisosIncentivosPorColaTest`, `MatchmakingAsincronicoTest`, `AccesibilidadTest` |
