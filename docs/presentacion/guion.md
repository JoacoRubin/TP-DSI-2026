# DonaTrack — Guion de la presentación final

## Reparto del tiempo (unos 30 minutos)

Seis bloques de entre 3 y 5 minutos, y el de patrones, el más importante de la materia, cerca de 6 y medio. El bloque 3 se parte en dos voces: **3A, dominio**, y **3B, patrones**. El speech completo, paso por paso del HTML, con las alternativas descartadas de cada decisión y las citas del material de la cursada, está en **[`speech-paso-a-paso.md`](speech-paso-a-paso.md)**: ese es el que se dice. Este guion queda como la versión corta, para ensayar rápido y para el "Si se traba". Cada integrante cuenta una parte de DonaTrack, la ata a un tema de la materia y responde la **pregunta de discusión** de la consigna que le toca. En la pantalla principal va la página **[`donatrack-de-punta-a-punta.html`](donatrack-de-punta-a-punta.html)** (en esta misma carpeta): un bloque por integrante, en el mismo orden que este guion. El recorrido de la app corre en la compu secundaria ([`herramientas/recorrido-demo`](../../herramientas/recorrido-demo/README.md)), sincronizado con el guion. La PPT (`DonaTrack-Presentacion-Final.pptx`) queda de respaldo, por si falla la compu.

| Minuto | Integrante | Bloque | Concepto de la materia | Sección del HTML | Compu secundaria |
| --- | --- | --- | --- | --- | --- |
| 0:00–4:00 | Integrante 1 | Problema y atributos de calidad | Requerimientos, ISO/IEC 25010 (producto y uso), impulsores de arquitectura | Portada, *1 · Problema y calidad* y *El hilo* | Portada pública con la última entrega |
| 4:00–9:00 | Integrante 2 | Arquitectura | Enlatados integrados por API y SSO, cohesión y acoplamiento, estilos de arquitectura, hexagonal, BFF, SSR vs. SPA | *2 · Arquitectura*, con la pregunta de la entrega 5 | Login |
| 9:00–12:30 | Integrante 3A | Dominio | Modelo rico contra anémico y Transaction Script, Value Object, servicio de dominio | *3 · Dominio* | Asignaciones y matchmaking como admin (el bloque 3 del recorrido corre entero durante 3A y 3B) |
| 12:30–19:00 | Integrante 3B | Patrones de diseño | Strategy, Template Method, Repository y Adapter, enum contra State, fábricas con nombre contra Factory Method y Builder | *3 · Patrones* | (sigue el bloque 3) |
| 19:00–23:30 | Integrante 4 | Persistencia e integración | ORM de Ambler, DER, NoSQL, mensajería, Observer, outbox, idempotencia | *4 · Persistencia* | Planificación, ruta del chofer y seguimiento del camión |
| 23:30–27:00 | Integrante 5 | Seguridad y privacidad | OWASP Top 10:2025 y para LLM, el parcial 2025 contra DonaTrack, OAuth 2.0, Ley 25.326 | *5 · Seguridad* | Panel de la donante y el acceso denegado a una donación ajena |
| 27:00–30:00 | Integrante 6 | Validación y cierre | Pruebas, observabilidad, GraphQL, despliegue, límites reconocidos | *6 · Validación* y *Llegada* | Grafana, la entidad recibe y la portada |

Reemplacen "Integrante N" por los nombres. Los tiempos salen de contar las palabras de `speech-paso-a-paso.md` a unas 140 por minuto, un ritmo tranquilo: 459, 609, 415 (3A), 819 (3B), 558, 417 y 412 palabras, unos 26 minutos de texto. Los otros 4 son para los clics, la demo de la otra pantalla y los pases. Ensayen con cronómetro, y 3A y 3B tienen que ensayar juntos el pase del paso 28 al 29.

### Las preguntas de discusión de la consigna, con dueño

Cada entrega de la consigna termina con una pregunta de discusión. El profe las conoce y las va a hacer, así que cada una tiene un integrante que la responde **dentro de su speech**. En el HTML, cada una está en un recuadro amarillo dentro de su bloque.

| Entrega | Pregunta | Responde | Nuestra postura en una línea |
| --- | --- | --- | --- |
| 1 | ¿Modelo rico o anémico? | Integrante 3A | Rico: las reglas se cruzan y cada una vive en un solo lugar |
| 2 | ¿Asignar en tiempo real o en batch? | Integrante 3B | Las dos: batch nocturno a las 3:00 y "Ejecutar ahora" a demanda; confirma siempre una persona |
| 3 | ¿GPS dedicado o app móvil? | Integrante 4 | App: el chofer reporta desde el navegador del celular, sin hardware extra |
| 4 | ¿NoSQL en Logística, acierto o capricho? | Integrante 4 | Acierto: la ruta es un árbol que se lee y se escribe entero |
| 5 | ¿SSR o SPA? | Integrante 2 | SSR con BFF: el token nunca llega al navegador; la interactividad se suma encima |
| 6 | ¿gRPC o GraphQL? | Integrante 6 | Depende del contexto: GraphQL, porque el problema eran los filtros dinámicos del admin |

### La ISO como hilo conductor

El integrante 1 presenta los cuatro atributos de calidad y cada bloque cierra con una frase que nombra el que cuida. En el HTML es la línea "ISO/IEC 25010 · Integrante N" al final de cada bloque. Así la norma no queda suelta al principio.

| Bloque | Cierra con |
| --- | --- |
| 2 · Arquitectura | **Mantenibilidad** por la hexagonal y **seguridad** por el BFF |
| 3A · Dominio | **Fiabilidad**: un dato inválido no entra y ninguna donación salta de estado (lo dice al cerrar; en el HTML no tiene línea propia) |
| 3B · Patrones | **Mantenibilidad**: sumar algoritmos y canales sin tocar el motor |
| 4 · Persistencia | **Fiabilidad**: ni un mensaje perdido ni una entrega duplicada |
| 5 · Seguridad | **Seguridad**, con la Ley 25.326 |
| 6 · Validación | Las pruebas son la evidencia de los cuatro |

## Integrante 1 — El problema y los atributos de calidad (0:00–4:00)

**Pantalla:** portada de DonaTrack: el flujo con las dos sedes, el simulador con el auto entrando a Medrano y el remito de la última entrega con la foto real.

> Buenas, profe. Somos el grupo de DonaTrack y le vamos a contar no solo qué hicimos, sino por qué lo diseñamos así, usando lo que vimos en la materia durante el año.
>
> Arranquemos por el problema. Una ONG recibe donaciones de personas y de empresas: alimentos, ropa, muebles, útiles. Por otro lado hay comedores, escuelas y merenderos que necesitan cosas concretas. Hoy ese cruce se hace a mano, con planillas, y el donante nunca sabe dónde terminó lo que dio. DonaTrack resuelve tres cosas: registra lo que entra a sus dos sedes de la UTN FRBA, Medrano 951 y el Campus Mozart 2300, lo asigna a la entidad que más lo necesita y lo sigue hasta que llega, con el camión en el mapa.
>
> En la otra pantalla está la portada. Ese remito es una entrega real de los datos de prueba: cuarenta paquetes de arroz para el merendero Los Pibitos, con la foto y el recorrido completo.
>
> Como vimos con Pressman, el diseño es el lugar donde los requerimientos se convierten en decisiones. Por eso, antes de escribir código, usamos la norma **ISO/IEC 25010** como checklist. La norma mira la calidad desde dos lados: la **calidad del producto**, con ocho características, y la **calidad de uso**, que es si la persona logra lo que vino a hacer. Un sistema puede ser técnicamente correcto y, si el usuario no puede usarlo, no es de calidad.
>
> De las ocho del producto elegimos cuatro como prioridad. **Fiabilidad**: una donación no se puede perder ni duplicar aunque se caiga un servicio. **Seguridad**: manejamos DNI, direcciones y teléfonos, así que entra la Ley 25.326 de protección de datos. **Mantenibilidad**: el enunciado pide sumar algoritmos de asignación y canales de notificación sin reescribir todo. Y **usabilidad**: los usuarios son ONGs y donantes con cualquier celular y cualquier conexión.
>
> Esos atributos, junto con lo que fija el enunciado, se convirtieron en impulsores de arquitectura: servicios separados por área, notificaciones por cola para no caernos en un pico, una base documental para logística y un equipo chico que corre todo en una notebook.
>
> Cada uno de nosotros toma una parte, la ata a un concepto de la cursada y responde la pregunta de discusión de la entrega que le toca. Y cada uno va a cerrar diciendo qué atributo de calidad cuida su parte. Ninguna decisión fue por moda: cada una tiene una alternativa descartada y un motivo.
>
> La primera gran decisión fue el estilo de arquitectura. Eso se lo cuenta [Integrante 2].

**Si se traba:** "la norma tiene calidad del producto y calidad de uso; elegimos fiabilidad, seguridad, mantenibilidad y usabilidad", y pasar el pie.

## Integrante 2 — Arquitectura: por qué servicios y no microservicios (4:00–9:00)

**Pantalla:** el gráfico de arquitectura del HTML (se elige cada estilo) y la escena del BFF; en la compu secundaria, el login.

> Gracias. Del segundo parcial aplica el tema de **enlatados**, en lo que no es el núcleo: el login con Google, los SMS con Twilio, la difusión con n8n y el monitoreo con Grafana son productos existentes, integrados por su API sin tocar su código. Y el login con Google es SSO, para no replicar usuarios con otra contraseña.
>
> Después elegimos el estilo de arquitectura comparando alternativas contra esos impulsores, con los dos criterios del primer parcial: **alta cohesión y bajo acoplamiento**.
>
> Pusimos cinco candidatos en la mesa. El **monolito en capas** era lo más simple, pero una sola base contradice el enunciado, que pide que logística sea documental y el resto relacional. El **monolito modular** era un buen punto de partida, pero sigue siendo un solo proceso: no hay una cola real entre servicios. Los **microservicios puros** eran sobreingeniería para un equipo de estudiantes. Y **serverless** lo descartamos porque no se puede correr bien en local y no encaja con el procesamiento por lotes.
>
> Nos quedamos con una **arquitectura basada en servicios**: seis servicios de grano grueso, uno por área del negocio. Donaciones, Logística, Incentivos, Notificaciones, Autenticación y el Front. Cada uno con su propia base. Nadie hace un JOIN contra la base de otro.
>
> ¿Cómo se hablan? Acá aplicamos el criterio de **acoplamiento** de la materia. Cuando necesito una respuesta ya, como el front pidiendo las donaciones, uso REST sincrónico. Pero cuando algo ya pasó, como "el camión salió", Logística publica un evento en una cola y Donaciones reacciona cuando puede. Si Logística llamara a Donaciones por REST, tendríamos un ciclo: si uno se cae, el otro queda colgado. Con eventos, ese ciclo desaparece.
>
> Adentro de cada servicio usamos **arquitectura hexagonal**: el dominio en el centro, sin saber nada de Spring ni de la base, y alrededor los adaptadores. Eso nos da **alta cohesión**, porque cada paquete grita lo que hace del negocio, no la tecnología, y **bajo acoplamiento**, porque cambiar H2 por PostgreSQL es tocar un adaptador, no el dominio.
>
> Lo último es el front, y acá va la pregunta de discusión de la entrega 5: ¿SSR o SPA? Elegimos **SSR con el patrón Backend for Frontend**. El front es un servidor que arma las páginas y guarda el token del usuario en la sesión: el navegador nunca ve el token ni los servicios internos. Lo que cedemos es interactividad, y la compensamos con mejora progresiva: las páginas funcionan sin JavaScript, y el mapa del camión y los avisos se actualizan solos encima.
>
> Esta parte cuida dos atributos: **mantenibilidad**, por la hexagonal, y **seguridad**, por el BFF. Esa es la estructura del edificio. Lo que vive adentro de cada servicio es el dominio, y ahí aparecen los patrones de diseño. Eso lo cuentan [Integrante 3A] y [Integrante 3B].

**Si se traba:** "lo periférico, enlatados integrados por API; comparamos cinco estilos, elegimos servicios por área; REST cuando necesito respuesta, cola cuando informo un hecho; SSR con BFF porque el token no llega al navegador".

## Integrantes 3A y 3B — Dominio y patrones de diseño (9:00–19:00)

**Pantalla:** sesión de admin, pantalla de asignaciones con las sugerencias del matchmaking; después, el detalle de una donación con su trazabilidad.

El bloque 3 lo cuentan dos personas: **3A, el dominio** (pasos 21 a 28 del HTML) y **3B, los patrones** (pasos 29 a 39). En la compu secundaria corre el bloque 3 del recorrido completo mientras hablan los dos.

### Integrante 3A — Dominio (9:00–12:30)

> Gracias. La pregunta de discusión de la entrega 1 fue: ¿modelo rico o anémico? Elegimos **modelo rico**, porque en DonaTrack las reglas son muchas y se cruzan. Con un modelo anémico, cualquier controlador podría dejar una donación "Entregada" sin pasar por "En traslado". Con el modelo rico, cada regla vive en un solo lugar, y tenemos más de noventa tests de reglas de negocio que corren sin levantar Spring ni una base.
>
> **Value Object.** El `Documento` valida en su constructor: un CUIT con tres dígitos no puede existir. Por eso la importación por CSV, que procesa veinte mil filas en lotes de quinientos, rechaza cada fila mala con su número de línea sin ensuciar la base.
>
> Esta parte cuida la **fiabilidad**: un dato inválido no entra al sistema y ninguna donación salta de estado. Sobre ese dominio aplicamos los patrones del primer parcial, y eso lo cuenta [Integrante 3B].

**Si se traba:** "rico, porque las reglas se cruzan; Value Object, porque un CUIT inválido no puede existir".

### Integrante 3B — Patrones de diseño (12:30–19:00)

> Gracias. Sobre ese dominio aplicamos los patrones del primer parcial, cada uno por un problema concreto del enunciado.
>
> **Strategy.** Hay que poder sumar algoritmos de asignación. Lo que ve en pantalla es el matchmaking: uno por compatibilidad semántica y otro que prioriza a las entidades menos atendidas del trimestre. Los dos implementan `AlgoritmoMatchmaking`; sumar un tercero es una clase nueva y el motor no se toca. Eso es abierto-cerrado. La misma idea está en las notificaciones: mail, SMS o WhatsApp son estrategias de `CanalNotificacion`, y cambiar de canal es configuración.
>
> **Template Method.** Una necesidad puede ser extraordinaria, como "cien frazadas", o recurrente, como "cincuenta litros de leche por mes". La clase base tiene el algoritmo común y cada subclase redefine un solo paso: cómo cuenta lo recibido.
>
> **Repository.** El dominio le pide a un puerto "guardá esta donación"; atrás hay un adaptador JPA o Mongo, y el dominio no sabe cuál.
>
> Y somos precisos con los nombres. Los estados de la donación son un **enum con transiciones declaradas**, no el State de GoF: son siete estados sin comportamiento propio, y siete clases para una tabla de transiciones sería sobrediseño. Lo mismo con el alta: `registrar` e `importada` son fábricas con nombre, no un Factory Method con jerarquía.
>
> La pregunta de la entrega 2 fue si asignar en tiempo real o en batch. Hicimos las dos: los algoritmos corren todas las noches a las tres, en horario de baja carga, y la administración puede ejecutarlos a demanda. La confirmación siempre la da una persona.
>
> Todo esto cuida la **mantenibilidad**. Cada patrón le ganó a una alternativa: es el "Qué evaluamos" de cada uno. Y hay dos descartes que no son teoría, publicar después del commit y buscar antes de insertar: estuvieron en nuestro código y las pruebas los hicieron caer. Cómo las reemplazamos lo cuenta [Integrante 4].

**Si se traba:** nombrar el patrón y su problema en una frase: Strategy = algoritmos y canales nuevos; Template Method = necesidades; Repository = el dominio no sabe de la base. Y la pregunta de la entrega 2: "batch de noche y a demanda".

Si preguntan **por qué no State ni Factory Method**: el HTML de la presentación lo muestra tachado a propósito. No le ponemos a la implementación un nombre más fuerte del que tiene.

## Integrante 4 — Persistencia e integración (19:00–23:30)

**Pantalla:** la administración planifica la ruta, el chofer la inicia y la donante ve el camión moverse en el mapa.

> Gracias. En el segundo parcial vimos cómo pasar de objetos a tablas con el artículo de Ambler, y lo aplicamos tal cual. Y del **DER**: el historial de estados va en una tabla aparte, una fila por transición, y el estado es una columna ENUM que la base valida.
>
> La necesidad que contó [Integrante 3B] tiene dos subclases. Para persistirla elegimos **una tabla por jerarquía con código de tipo**: una tabla `necesidades` con una columna `tipo`. Las dos comparten casi todos los atributos y el matchmaking siempre las consulta juntas; una tabla por clase obligaba a un JOIN en cada búsqueda. Lo que cedemos son columnas vacías, como la periodicidad en las extraordinarias. Y los ids son UUID sustitutos, lo que Ambler llama información de sombra.
>
> Logística usa **MongoDB**, y esa fue la pregunta de la entrega 4: ¿NoSQL es un acierto o un capricho? Un acierto, por la forma de los datos. Una ruta tiene paradas y cada parada tiene entregas: es un árbol que se lee y se escribe completo. En relacional serían tres JOINs para ver un camión, y las posiciones del GPS se agregan al documento con una sola operación atómica.
>
> La pregunta de la entrega 3 fue ¿GPS dedicado o app? Elegimos la **app**: el chofer reporta su posición desde el navegador del celular, sin hardware extra. Cedemos precisión y dependemos de la batería, pero para una ONG el costo manda.
>
> ¿Cómo se entera Donaciones de que el camión salió? Logística publica "ruta iniciada" en una cola y Donaciones lo consume. Es el patrón **Observer** llevado a sistemas distribuidos: el que publica no conoce a quién escucha. Con la misma idea, cada donación registrada le llega a Incentivos, que cuenta las misiones del donante y, cuando gana una insignia, dispara un flujo de n8n que genera la imagen para difundirla.
>
> Pero hay un problema clásico. Si guardo la donación, publico después y el proceso se cae en el medio, el mensaje se pierde. Para eso implementamos **Transactional Outbox**: el mensaje se guarda en la misma transacción que la donación. Si hay rollback, desaparece con ella. Si se confirma, un despachador lo envía cada tres segundos, con reintentos. Lo probamos apagando el broker en vivo: los mensajes esperaron y salieron cuando volvió.
>
> Y como la cola garantiza "al menos una vez", un mensaje puede llegar dos veces. Por eso los consumidores son **idempotentes**: un índice único impide dos entregas activas para la misma donación, y un test con ocho avisos concurrentes crea una sola.
>
> Esta parte cuida la **fiabilidad**. Y como todo esto mueve datos personales, cómo los protegemos lo cuenta [Integrante 5].

**Si se traba:** "tabla por jerarquía porque se consultan juntas; Mongo porque la ruta es un árbol; app y no GPS por costo; outbox para no perder mensajes; idempotencia para no duplicarlos".

## Integrante 5 — Seguridad: OWASP Top 10:2025 y OAuth (23:30–27:00)

**Pantalla:** panel de la donante; después, la misma donante pide por URL una donación ajena y recibe el rechazo.

> Gracias. Para seguridad no improvisamos: tomamos el **OWASP Top 10 en su versión 2025**, el del segundo parcial, y lo usamos como lista de control.
>
> **A01, control de acceso roto**, que es el número uno. Lo que acaba de ver: esta donante cambió el id en la URL para ver una donación de otra persona y el sistema la rechazó. Autorizamos en dos niveles: por rol en cada servicio y por **dueño del recurso** en los casos de uso. Siempre en el backend, nunca confiando en el front.
>
> Después hicimos una prueba que nos gustó: tomamos el ejercicio de OWASP del segundo parcial 2025, la plataforma de becas, y pasamos sus cinco fallas contra DonaTrack. Es la tabla que ve en pantalla. Contraseñas con SHA-1 sin salt: nosotros usamos **BCrypt**. Mensajes distintos si el mail no existe o si la clave está mal: nosotros damos **un solo mensaje genérico**, para que nadie descubra qué mails están registrados; eso es A07. El id en la URL sin validar al dueño: es el A01 que acaba de ver. SQL concatenado: usamos **consultas parametrizadas** y escapamos los comodines. Y comentarios sin escapar: Thymeleaf escapa todo por defecto, y además hay una **política de seguridad de contenido** con un nonce por pedido, así un script inyectado no corre.
>
> Sumamos lo que el parcial no pedía: CSRF en todos los formularios, fotos validadas por sus primeros bytes, errores sin stack trace, que es A10, la categoría nueva de 2025, y **rate limiting** en el login, que corta la fuerza bruta antes de mirar la clave.
>
> Y somos honestos con el punto débil: **A03, la cadena de suministro**. No tenemos análisis automático de dependencias; el próximo paso es OWASP Dependency-Check en el CI. Y el **OWASP para LLM** no aplica: DonaTrack no usa modelos de lenguaje.
>
> El segundo tema es **OAuth 2.0**. Entre servicios no hay usuario, así que usamos **client credentials**: cada servicio pide su propio token. Y el login con Google, el bonus, usa **authorization code**: Google es el servidor de autorización, el usuario es el dueño del recurso y nuestro front es el cliente.
>
> Por último, la **Ley 25.326**: las vistas públicas no muestran donantes, y difundir los logros de alguien es opt-in, con una casilla propia, desmarcada y separada de los términos.
>
> Esta parte cuida la **seguridad**. Que todo esto funcione hay que demostrarlo, no prometerlo. Eso lo cierra [Integrante 6].

**Si se traba:** "A01 por dueño del recurso; el parcial 2025: BCrypt, mensaje genérico, dueño, consultas parametrizadas y escape con CSP; el débil es A03; LLM no aplica", y pasar a OAuth.

Si preguntan **qué numeración usan**: la 2025, la del apunte y el laboratorio. El resumen de la cátedra usa la 2021, donde A02 es criptografía, A03 inyección y A10 SSRF. La tabla del parcial en el HTML muestra las dos.

## Integrante 6 — Validación y cierre (27:00–30:00)

**Pantalla:** tablero de Grafana; después, la entidad confirma la recepción con foto y la portada muestra esa entrega como la última.

> Gracias. Yo les cuento cómo sabemos que todo lo que dijeron mis compañeros es cierto.
>
> Lo primero son las **pruebas**: 682 tests automatizados en Java y 14 en JavaScript, todos en verde. Están en capas: el dominio sin Spring ni base, los casos de uso con dobles en memoria, y arriba tests de integración con la seguridad real que verifican los 401, 403 y 422. Cada requisito del enunciado está en una matriz que dice qué clase lo implementa y qué test lo prueba. Trabajamos con **TDD**, los errores salen en el estándar Problem Details y la accesibilidad se verifica con tests. Además, un informe externo de pruebas exploratorias encontró quince problemas y los corregimos todos, cada uno con su test. Las pruebas son la evidencia de los cuatro atributos de calidad.
>
> Lo segundo es lo que pedía la entrega 6. **Observabilidad**: en pantalla está Grafana, con métricas en Prometheus, logs centralizados en Loki y trazas en Tempo; una sola traza sigue un pedido del front a Donaciones y a Logística. Hay alertas, como servicio caído o mensajes atascados, y eso responde a A09 del OWASP: si no registrás ni alertás, no te enterás. Y **monitoreo proactivo**: un vigilante revisa la salud de cada servicio y lo reinicia solo si se cae.
>
> La pregunta de la entrega 6 fue ¿gRPC o GraphQL? Depende del contexto, y en el nuestro el problema eran los filtros del tablero administrativo: por estado, sede, fechas o patente, combinados a demanda. Por eso pusimos **GraphQL en Logística**: el cliente pide solo los campos que muestra. gRPC conviene entre servicios con mucho tráfico, y ese no es nuestro cuello de botella.
>
> El **despliegue** está listo para la nube con Docker Compose: un contenedor por servicio, MongoDB real y Caddy como única puerta de entrada, con HTTPS automático. La demo de hoy corre local, con un script.
>
> Cierro con la **honestidad técnica**. En la nube sería una sola máquina virtual, un único punto de falla, aceptable para la escala de una ONG. El planificador de rutas es una simulación, no un optimizador real. El outbox de Logística no es atómico, porque eso necesita Mongo con réplica. Y los microservicios del bonus están como propuesta, no implementados. Cada límite tiene su próximo paso escrito.
>
> Y como ve en pantalla, los fideos que Ana donó al principio ya llegaron al comedor: es el mismo remito con el que arrancamos. Empezamos por los atributos de calidad, elegimos la arquitectura comparando alternativas, aplicamos patrones donde resolvían un problema real, persistimos según la forma de los datos y protegimos todo con el OWASP como guía. Lo que nos llevamos de la materia es eso: diseñar es decidir y poder justificar cada decisión.
>
> Muchas gracias, profe.

**Si se traba:** "682 tests, observabilidad con alertas y un vigilante que reinicia, GraphQL por los filtros del admin, despliegue listo en Docker y los límites documentados", y pasar directo al resumen final.

## Cómo manejar el HTML en la pantalla principal

1. **Abrirlo en Chrome** con doble clic en `docs/presentacion/donatrack-de-punta-a-punta.html` y ponerlo en pantalla completa con **F11**. No necesita internet: todo está dentro del archivo.
2. **Avanzar con → y retroceder con ←** (o con el clicker, que manda esas teclas). Cada toque centra el paso siguiente: las tarjetas de cada escena, las preguntas de la consigna, la tabla del parcial y la línea de la ISO. Son 67 pasos en total, uno cada 25 segundos más o menos, y el speech está cortado con los mismos números.
3. **Las escenas son interactivas.** Algunas tienen botones que conviene tocar en vivo: modelo anémico contra rico, el CUIT que valida, los dos algoritmos del matchmaking, los estilos de arquitectura, las cuentas del seguimiento y la casilla de consentimiento. Quien habla los toca, o lo pide.
4. **El menú de la derecha** muestra en qué bloque están y sirve para saltar a uno si se pierden. El desplazamiento tarda alrededor de un segundo.
5. **"Abrir la app ↗"** abre `localhost:8080`, así que la app tiene que estar levantada.
6. **Probarlo antes en el proyector del aula.** Se probó en 1366×768 y 1024×768 sin desbordes. Si se lee chico, Ctrl + rueda del mouse agranda.
7. **Respaldo:** la PPT dice lo mismo, en el mismo orden, por si falla la compu.

## Recorrido en la compu secundaria

El recorrido está automatizado en [`herramientas/recorrido-demo`](../../herramientas/recorrido-demo/README.md). Abre el navegador en pantalla completa y corre cada bloque solo. Al terminar un bloque espera **Espacio** (o →, AvPág, el clicker) para arrancar el siguiente. Quien maneja la compu secundaria solo aprieta la tecla cuando el orador da el pie.

| Bloque | Qué hace el recorrido solo |
| --- | --- |
| 1 | Portada: las dos sedes, el simulador y el remito de la última entrega |
| 2 | Login visible como administración |
| 3 | Matchmaking de una donación de Ana con los dos algoritmos, elige el destino y muestra la trazabilidad |
| 4 | Planifica la ruta, el chofer la inicia y Ana ve el camión moverse en el mapa |
| 5 | Panel de Ana y "Acceso denegado · No podés ver esta donación" al pedir una ajena |
| 6 | Grafana, la entidad confirma la recepción con foto y la portada muestra esa entrega |

La historia cierra sola: la donación que se asigna en el bloque 3 es la que viaja en el 4 y la que la entidad recibe en el 6. Termina en el mismo remito de la portada con el que abrió el bloque 1.

**Antes de presentar:** regenerar los datos demo, porque cada pasada consume una donación de Ana. Levantar la observabilidad si quieren Grafana y correr `npm run recorrido`. Los pasos exactos están en el README de la carpeta. Para cronometrar los speeches usen `npm run recorrido -- --ensayo`, que avanza solo.

## En vivo, en video o en captura

La regla: **en vivo lo que demuestra que el sistema funciona de verdad, en video el respaldo de lo que depende de tiempos o de la red, y en captura lo que se explica mejor quieto.** Una demo en vivo que falla le resta más de lo que suma una que sale bien, así que todo lo que va en vivo tiene su clip de respaldo.

| Qué | Cómo | Por qué |
| --- | --- | --- |
| Recorrido de los 6 bloques | **En vivo**, en la compu secundaria | Es la prueba de que todo está conectado. Corre solo y está ensayado (`--ensayo`) |
| Camión moviéndose en el mapa | **En vivo**, con el clip 1 de respaldo | Depende del simulador de GPS y de los tiempos de refresco |
| Aviso de notificación nueva | **Clip 2** (en vivo solo si sobra tiempo) | Necesita dos sesiones abiertas y tarda hasta 15 s: corta el hilo del speech |
| Importación masiva de donantes | **Clip 3** | El archivo de 20.000 filas tarda un minuto. En vivo, solo el de 16 filas si preguntan |
| Matchmaking con los dos algoritmos | **En el HTML**, escena de Strategy: se alternan los dos algoritmos con un botón | Se explica señalando el ranking, no mirando cómo carga |
| Tablero de Grafana | **Captura** si no levantan la observabilidad | Consume mucha memoria en la notebook de la demo |
| Los siete estados de una donación | **Captura** de *Admin → Donaciones*, para las preguntas | Con datos recién generados se ven todos juntos sin tocar nada |

Antes de grabar, regenerar los datos demo: los clips usan las donaciones que ya están cargadas en cada etapa (tabla en el [README](../../README.md#lo-que-ya-está-cargado-para-mostrar-sin-depender-de-nada-en-vivo)). Para grabar en Windows alcanza con la Barra de juegos (**Win + Alt + R** empieza y corta). Graben a pantalla completa, con el zoom del navegador al 125 % para que se lea desde el fondo del aula.

### Clip 1 · El camión en camino (≈ 25 s)

1. **0–5 s.** Sesión de **martin@donatrack.org** → *Seguimiento*. Se ve la donación "Camperas de abrigo talle niño", *En traslado*.
2. **5–20 s.** El mapa con los camiones de Martín (el AF456DE va al Hogar de Niños Medrano) dando vueltas por su zona. Esperar un refresco (10 s) para que se vean moverse y mostrar la tarjeta: "lleva hecho el N % del viaje · llega aprox. el 20/12".
3. **20–25 s.** Bajar hasta la línea de tiempo: registrada → asignada → lista → en traslado.

Locución sugerida: *"La donante no llama a nadie: ve dónde está el camión y en qué etapa va su donación."*

### Clip 2 · Aviso en vivo de una notificación (≈ 20 s)

1. **0–5 s.** Pantalla partida. A la izquierda, **martin@donatrack.org** en *Mis donaciones*, con el contador de *Notificaciones* en 0.
2. **5–12 s.** A la derecha, **hogar@donatrack.org** → *Donaciones recibidas* → *No la recibimos* sobre las camperas, con el motivo.
3. **12–20 s.** A la izquierda aparece abajo el aviso "🔔 Novedades sobre tu donación" y el contador pasa a 1, sin recargar la página. Clic en *Ver*.

Locución sugerida: *"El evento viaja por la cola hasta Notificaciones, y el front lo muestra sin que la persona recargue nada."*

### Clip 3 · Importación masiva (≈ 30 s)

1. **0–8 s.** **admin** → *Importar*. Mostrar el formato esperado en pantalla y elegir `docs/datos/donantes-20000.csv`.
2. **8–15 s.** *Importar*: la página de progreso se actualiza sola, porque el proceso corre en segundo plano y por lotes.
3. **15–30 s.** Cortar el tramo de espera en la edición y mostrar el resultado: filas procesadas, creados y los errores con su número de línea.

Locución sugerida: *"Veinte mil filas en menos de un minuto, sin bloquear a nadie: el servidor responde enseguida y procesa en lotes de quinientos."*

Si en las preguntas piden verlo en vivo, usar `docs/datos/donantes-demo.csv`: son 16 donantes y termina en segundos, sin errores.

## Cómo hablar fluido frente al profe

1. **Hablen mirando al profe, no a la pantalla.** La compu secundaria la maneja otra persona; ustedes solo la señalan.
2. **No lean.** Memoricen la estructura, no las palabras: cada speech es problema → decisión → alternativa descartada → concepto de la materia → atributo de calidad que cuida. La línea "Si se traba" de cada bloque es el resumen de emergencia.
3. **Digan el nombre del concepto en voz alta.** "Esto es Strategy", "esto es A01 del OWASP", "esto es tabla por jerarquía de Ambler".
4. **Siempre una alternativa descartada.** "Elegimos X porque Y; descartamos Z porque W" demuestra que se diseñó, no que se copió.
5. **El pie al siguiente es parte del speech.** Cada bloque termina nombrando el atributo de calidad, al compañero y su tema: así no hay silencios.
6. **Ensayen con cronómetro.** Si un bloque pasa de 3:30, recorten primero los ejemplos, nunca el concepto ni la pregunta de discusión. El bloque 6 es el más cargado: si hace falta, saquen el informe externo. En el 3 se puede saltear el párrafo de Repository y en el 5 el de "lo que el parcial no pedía".
7. **Por si hay preguntas:** tengan a mano las seis preguntas de discusión (tabla del principio de este guion), por qué no microservicios, por qué Mongo solo en Logística, qué pasa si se cae el broker (outbox), cómo se evita que una donante vea datos de otra y por qué no hablamos de State ni de Factory Method.
