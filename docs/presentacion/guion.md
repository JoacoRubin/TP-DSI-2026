# DonaTrack — Guion de la presentación final

## Reparto de los 20 minutos

Seis bloques de 3 min 20 s cada uno, en 19 diapositivas más un anexo para las preguntas. Cada integrante cuenta una parte de DonaTrack y la ata a un tema de la materia. La PPT va en la pantalla principal y el recorrido de la app corre en la compu secundaria ([`herramientas/recorrido-demo`](../../herramientas/recorrido-demo/README.md)), sincronizado con el guion.

| Minuto | Integrante | Bloque | Concepto de la materia | Compu secundaria |
| --- | --- | --- | --- | --- |
| 0:00–3:20 | Integrante 1 | Apertura y problema | Requerimientos, ISO/IEC 25010, impulsores de arquitectura | Portada pública con la última entrega |
| 3:20–6:40 | Integrante 2 | Arquitectura | Estilos de arquitectura, cohesión y acoplamiento, hexagonal, BFF, SSR vs SPA | Diagrama de componentes (PPT) y login |
| 6:40–10:00 | Integrante 3 | Dominio y patrones | Strategy, State, Template Method, Factory Method, Value Object, Repository/Adapter, modelo rico | Asignaciones y matchmaking como admin |
| 10:00–13:20 | Integrante 4 | Persistencia e integración | ORM de Ambler, DER, NoSQL, mensajería, Observer, outbox | Planificación, ruta del chofer y seguimiento del camión |
| 13:20–16:40 | Integrante 5 | Seguridad | OWASP Top 10:2025, OAuth 2.0, Ley 25.326 | Panel de la donante y el acceso denegado a una donación ajena |
| 16:40–20:00 | Integrante 6 | Calidad, despliegue y cierre | Pruebas, observabilidad, despliegue, honestidad técnica | Grafana, la entidad recibe y la portada |

Reemplacen "Integrante N" por los nombres. Cada speech tiene unas 430 palabras: a ritmo tranquilo son 3 minutos, y quedan 20 segundos para pasar de diapositiva y dar el pie al siguiente.

## Integrante 1 — Apertura: el problema y la calidad que buscamos (0:00–3:20)

**Pantalla:** portada de DonaTrack: el flujo con las dos sedes, el simulador con el auto entrando a Medrano y el remito de la última entrega con la foto real.

> Buenas, profe. Somos el grupo de DonaTrack y en veinte minutos le vamos a contar no solo qué hicimos, sino por qué lo diseñamos así, usando lo que vimos en la materia durante el año.
>
> Arranquemos por el problema. Una ONG recibe donaciones de personas y de empresas: alimentos, ropa, muebles, útiles. Por otro lado hay comedores, escuelas y merenderos que necesitan cosas concretas. Hoy ese cruce se hace a mano, con planillas, y el donante nunca sabe dónde terminó lo que dio. DonaTrack resuelve tres cosas: registra lo que entra a sus dos sedes de la UTN FRBA, Medrano 951 y el Campus Mozart 2300, lo asigna a la entidad que más lo necesita y lo sigue hasta que llega, con el camión en el mapa.
>
> Lo que ve en la otra pantalla es la portada. Ese remito es una entrega real de los datos de prueba: cuarenta paquetes de arroz para el merendero Los Pibitos, con la foto y el recorrido completo, desde el depósito hasta la entidad.
>
> Ahora, como vimos con Pressman, el diseño es el lugar donde los requerimientos se convierten en decisiones. Entonces antes de escribir una línea de código nos preguntamos qué atributos de calidad importaban, y usamos la norma ISO/IEC 25010 como checklist.
>
> Elegimos cuatro como prioridad. **Fiabilidad**: una donación no se puede perder ni duplicar aunque se caiga un servicio. **Seguridad**: manejamos DNI, direcciones y teléfonos de los donantes, así que entra la Ley 25.326 de protección de datos. **Mantenibilidad**: el enunciado pide poder sumar algoritmos de asignación y canales de notificación nuevos sin reescribir todo. Y **usabilidad**: los usuarios son ONGs y donantes con cualquier celular y cualquier conexión.
>
> Esos atributos, junto con lo que fija el enunciado, se convirtieron en lo que llamamos impulsores de arquitectura: servicios separados por área, notificaciones por cola para no caernos en un pico, una base documental para logística y un equipo chico que tiene que poder correr todo en una notebook.
>
> Cada uno de nosotros va a tomar uno de esos impulsores y mostrar cómo lo resolvimos y con qué concepto de la cursada. Lo que más nos interesa que se lleve es que ninguna decisión fue por moda: cada una tiene una alternativa que descartamos y un motivo.
>
> Y la primera gran decisión fue el estilo de arquitectura. Eso se lo cuenta [Integrante 2].

**Si se traba:** volver a los cuatro atributos (fiabilidad, seguridad, mantenibilidad, usabilidad) y pasar el pie.

## Integrante 2 — Arquitectura: por qué servicios y no microservicios (3:20–6:40)

**Pantalla:** diapositiva con el diagrama de componentes; después, el login en la compu secundaria.

> Gracias. Elegir el estilo de arquitectura fue lo primero que hicimos, y lo hicimos comparando alternativas contra esos impulsores, como vimos en clase.
>
> Pusimos cinco candidatos en la mesa. El **monolito en capas** era lo más simple, pero una sola base contradice el enunciado, que pide que logística sea documental y el resto relacional. El **monolito modular** nos encantaba como punto de partida, pero sigue siendo un solo proceso: no hay una cola real entre servicios. Los **microservicios puros** eran sobreingeniería para un equipo de estudiantes: decenas de procesos y transacciones distribuidas por todos lados. Y **serverless** lo descartamos porque no se puede correr bien en local y no encaja con el procesamiento por lotes.
>
> Nos quedamos con una **arquitectura basada en servicios**: seis servicios de grano grueso, uno por área del negocio. Donaciones, Logística, Incentivos, Notificaciones, Autenticación y el Front. Cada uno con su propia base. Nadie hace un JOIN contra la base de otro.
>
> ¿Cómo se hablan? Acá aplicamos el criterio de **acoplamiento** de la materia. Cuando necesito una respuesta ya, como el front pidiendo las donaciones, uso REST sincrónico. Pero cuando algo ya pasó, como "el camión salió", Logística publica un evento en una cola y Donaciones reacciona cuando puede. Si Logística llamara a Donaciones por REST, tendríamos un ciclo: Donaciones llama a Logística y Logística llama a Donaciones. Si uno se cae, el otro queda colgado. Con eventos, ese ciclo desaparece.
>
> Adentro de cada servicio usamos **arquitectura hexagonal**: el dominio en el centro, sin saber nada de Spring ni de la base, y alrededor los adaptadores. Eso nos da **alta cohesión**, porque cada paquete grita lo que hace del negocio, no la tecnología, y **bajo acoplamiento**, porque cambiar H2 por PostgreSQL es tocar un adaptador, no el dominio.
>
> Lo último es el front. La pregunta de la entrega 5 era SSR o SPA, y elegimos **SSR con el patrón Backend for Frontend**. El front es un servidor que arma las páginas y guarda el token del usuario en la sesión. El navegador nunca ve el token ni los servicios internos. Para una ONG con celulares viejos, eso además significa que la primera carga es rápida y funciona sin JavaScript.
>
> Esa es la estructura del edificio. Ahora, lo que vive adentro de cada servicio es el dominio, y ahí aparecen los patrones de diseño. Eso lo cuenta [Integrante 3].

**Si se traba:** "comparamos cinco estilos, elegimos servicios por área; REST cuando necesito respuesta, cola cuando informo un hecho".

## Integrante 3 — Dominio y patrones de diseño (6:40–10:00)

**Pantalla:** sesión de admin, pantalla de asignaciones con las sugerencias del matchmaking; después, el detalle de una donación con su trazabilidad.

> Gracias. Lo primero que decidimos en el dominio fue la pregunta de la entrega 1: ¿modelo rico o anémico? Elegimos **modelo rico**, porque en DonaTrack las reglas son muchas y se cruzan. Con un modelo anémico, cualquier controlador podría dejar una donación "Entregada" sin pasar por "En traslado". Con el modelo rico, cada regla vive en un solo lugar. Y la prueba de que funciona es que tenemos más de noventa tests de reglas de negocio que corren sin levantar Spring ni una base.
>
> Sobre ese dominio aplicamos los patrones que vimos en el primer parcial, y cada uno resuelve un problema concreto del enunciado.
>
> **Strategy.** El enunciado dice que hay que poder incorporar algoritmos de asignación nuevos. Lo que ve en pantalla es el matchmaking: hay dos algoritmos, uno por compatibilidad semántica y otro que prioriza a las entidades menos atendidas del trimestre. Los dos implementan la misma interfaz, `AlgoritmoMatchmaking`. Sumar un tercero es una clase nueva, y el motor no se toca. Eso es el principio abierto-cerrado. Usamos la misma idea para los canales de notificación: pasar del envío simulado a mail o WhatsApp real es configuración, no código.
>
> **State.** Una donación pasa por en depósito, asignada, lista para entregar, en traslado y entregada. Cada estado sabe a cuáles puede pasar. Lo implementamos como una máquina de estados declarativa: una transición ilegal es imposible por construcción y cada cambio queda auditado. Es lo que ve en la línea de tiempo de la donación.
>
> **Template Method.** Una necesidad puede ser extraordinaria, como "necesito cien frazadas", o recurrente, como "cincuenta litros de leche por mes". La clase base tiene el algoritmo común: comprometer, calcular lo pendiente, decidir si admite donaciones. Cada subclase redefine un solo paso, cómo cuenta lo recibido: acumulado o por período.
>
> **Factory Method.** Una persona puede registrarse por el formulario, donde exigimos todos los datos, o venir importada de un CSV histórico, donde aceptamos lo mínimo. En vez de un flag booleano en el constructor, hay dos métodos de fábrica con nombre: `registrar` e `importada`.
>
> Y como con los estilos de arquitectura, cada patrón le ganó a una alternativa concreta. Es la tabla que sigue. Strategy le ganó a un `switch` por tipo de algoritmo, que obligaba a tocar el motor cada vez. El State declarativo le ganó al State clásico con una clase por estado: son siete estados sin comportamiento propio, siete clases para lo que es una tabla de transiciones. Y el Factory Method le ganó a un flag booleano que cambia las reglas sin que se vea al leer el código.
>
> Las dos últimas filas no son teoría: publicar después del commit y buscar antes de insertar estuvieron en nuestro código, y las pruebas las hicieron caer. Cómo las reemplazamos lo cuenta [Integrante 4], junto con cómo persistimos y cómo se comunican los servicios.

**Si se traba:** nombrar el patrón y su problema en una frase: Strategy = algoritmos nuevos; State = transiciones válidas; Template Method = necesidades; Factory = dos formas de alta. Y la tabla: "cada uno le ganó a una alternativa, y dos de ellas las tuvimos y fallaron".

Si preguntan por **Value Object** y **Repository**, que salieron de la diapositiva para ganar tiempo: el `Documento` valida en su constructor, así que un CUIT con tres dígitos no puede existir; y el repositorio es un puerto del dominio con un adaptador JPA o Mongo atrás.

## Integrante 4 — Persistencia e integración (10:00–13:20)

**Pantalla:** la administración planifica la ruta, el chofer la inicia y la donante ve el camión moverse en el mapa.

> Gracias. En el segundo parcial vimos cómo pasar de objetos a tablas con el artículo de Ambler, y lo aplicamos tal cual.
>
> Recién [Integrante 3] contó que la necesidad tiene dos subclases. Para persistirla elegimos **una tabla por jerarquía con código de tipo**: una sola tabla `necesidades` con una columna `tipo` que dice si es extraordinaria o recurrente. ¿Por qué? Porque las dos comparten casi todos los atributos y siempre las consultamos juntas para el matchmaking. Una tabla por clase nos obligaba a hacer JOIN en cada búsqueda. Lo que cedemos son algunas columnas vacías, como la periodicidad en las extraordinarias.
>
> También aparece lo que Ambler llama **información de sombra**: los ids son UUID sustitutos, que el dominio usa pero que no son un dato del negocio. Y separamos el modelo de dominio del modelo JPA, así las anotaciones de la base no ensucian las reglas.
>
> Logística es distinta: usa **MongoDB**, una base documental. Fue la pregunta de la entrega 4, y la respuesta fue que sí, por la forma de los datos. Una ruta tiene paradas y cada parada tiene entregas: es un árbol que se lee y se escribe completo. En relacional serían tres JOINs para ver un camión. Y las posiciones del GPS se agregan al documento con una sola operación atómica. Como hay dos sedes, cada camión y cada entrega pertenecen a una: la planificación agrupa por sede y arma las rutas solo con los camiones de esa sede, saliendo desde su dirección.
>
> Ahora, ¿cómo se entera Donaciones de que el camión salió? Con mensajería. Logística publica el evento "ruta iniciada" en una cola y Donaciones lo consume. Es el patrón **Observer** llevado a sistemas distribuidos: el que publica no conoce a quién escucha.
>
> Pero hay un problema clásico. Si guardo la donación y después publico el mensaje, y el proceso se cae justo en el medio, el mensaje se pierde. Para eso implementamos **Transactional Outbox**: el mensaje se guarda en una tabla en la misma transacción que la donación. Si hay rollback, desaparece con ella. Si se confirma, un despachador lo envía cada tres segundos, con reintentos y espera exponencial. Lo probamos apagando el broker en vivo: los mensajes esperaron y salieron cuando volvió.
>
> Y como la cola garantiza "al menos una vez", un mensaje puede llegar dos veces. Por eso los consumidores son **idempotentes**: Logística tiene un índice único que impide crear dos entregas activas para la misma donación. Lo comprobamos con un test que manda ocho avisos concurrentes y crea una sola entrega.
>
> Todo esto mueve datos personales, así que la pregunta siguiente es cómo los protegemos. Eso lo cuenta [Integrante 5].

**Si se traba:** "tabla por jerarquía porque se consultan juntas; Mongo porque la ruta es un árbol; outbox para no perder mensajes; idempotencia para no duplicarlos".

## Integrante 5 — Seguridad: OWASP Top 10:2025 y OAuth (13:20–16:40)

**Pantalla:** panel de la donante; después, la misma donante pide por URL una donación ajena y recibe el rechazo.

> Gracias. Para seguridad no improvisamos: tomamos el **OWASP Top 10 en su versión 2025**, que vimos en el segundo parcial, y lo usamos como lista de control. Le muestro los cinco puntos que más pesan en una app como esta.
>
> **A01, control de acceso roto**, que es el número uno. Lo que acaba de ver: esta donante cambió el id en la URL para ver una donación de otra persona, y el sistema la rechazó. Autorizamos en dos niveles: por rol en cada servicio, y por **recurso** en los casos de uso. Un donante solo ve sus donaciones y una entidad solo confirma sus entregas. Y siempre en el backend, nunca confiando en el front.
>
> **A04, fallas criptográficas.** Las contraseñas se guardan con BCrypt. Los tokens de sesión son JWT firmados con RS256 y vencen a las ocho horas. Los enlaces de activación de cuenta son aleatorios de 256 bits, de un solo uso, y en la base guardamos solo su hash.
>
> **A05, inyección.** Usamos consultas parametrizadas. En la búsqueda de Mongo, el texto del usuario se busca literal, para que nadie pueda inyectar una expresión regular. Y para las fotos, no le creemos al navegador: miramos los primeros bytes del archivo para confirmar que de verdad es una imagen.
>
> **A02, mala configuración.** Tenemos política de seguridad de contenido con un nonce por pedido, así un script inyectado no se ejecuta. Protección CSRF en todos los formularios, cookies HttpOnly, y en la nube los endpoints internos de monitoreo no son accesibles desde afuera.
>
> **A10, manejo de condiciones excepcionales**, que es nueva en 2025. Ante un error, el sistema falla cerrado y responde un mensaje genérico, sin stack trace ni detalles internos. Y contra el abuso, el front tiene **rate limiting** por IP.
>
> El segundo tema es **OAuth 2.0**. Entre servicios no hay usuario, así que seguimos la idea del flujo **client credentials**: cada servicio pide su propio token con rol de servicio. Y como bonus, el login con Google usa el flujo **authorization code**: Google es el servidor de autorización, el usuario es el dueño del recurso y nuestro front es el cliente.
>
> Por último, la **Ley 25.326 de datos personales**. Las vistas públicas no muestran donantes, y publicar en redes los logros de alguien es opt-in: una casilla propia, desmarcada y separada de los términos.
>
> Que todo esto funcione hay que demostrarlo, no prometerlo. Eso lo cierra [Integrante 6].

**Si se traba:** recitar la lista: "A01 acceso por recurso, A04 BCrypt y JWT, A05 consultas parametrizadas, A02 CSP y CSRF, A10 fallar cerrado".

## Integrante 6 — Calidad, despliegue y cierre (16:40–20:00)

**Pantalla:** tablero de Grafana; después, la entidad confirma la recepción con foto y la portada muestra esa entrega como la última.

> Gracias. Yo les voy a contar cómo sabemos que todo lo que dijeron mis compañeros es cierto.
>
> Lo primero son las **pruebas**. Tenemos 668 tests automatizados en Java y 14 en JavaScript, y todos pasan. Están organizados en capas: el dominio se prueba sin Spring ni base, los casos de uso con dobles en memoria, y arriba hay tests de integración que levantan la seguridad real y verifican los 401, 403 y 422. Y cada requisito del enunciado está en una matriz que dice qué clase lo implementa y qué test lo prueba.
>
> Esas pruebas son parte de un conjunto de **buenas prácticas** que se pueden comprobar, no solo declarar. Trabajamos con **TDD**: primero el test que falla y después el código. El **dominio está aislado**: no importa Spring ni la base. Todos los **errores** salen en un mismo formato, el estándar Problem Details, en castellano y campo por campo. La **accesibilidad** se verifica con tests: contraste, foco y etiquetas. Cada cambio es un **commit convencional** y la suite tiene que estar en verde antes de subir. Y todo se levanta con **un script**, que avisa si un puerto está ocupado.
>
> Además recibimos un **informe de pruebas exploratorias** externo. Encontró quince problemas, desde un ranking que aceptaba meses futuros hasta donantes de cero años, y los corregimos todos, cada uno con su test.
>
> Lo segundo es la **observabilidad**, que pedía la entrega 6. Lo que ve en pantalla es Grafana: métricas con Prometheus, logs centralizados con Loki y trazas distribuidas con Tempo. Una sola traza muestra un pedido que entra por el front, pasa por Donaciones y llega a Logística. Esto también responde al punto A09 de OWASP: si no registrás ni alertás, no te enterás de un ataque.
>
> Lo tercero es el **despliegue**. Todo corre en local con un script, y además lo llevamos a la nube con Docker Compose: un contenedor por servicio, MongoDB real y Caddy como única puerta de entrada, con HTTPS automático.
>
> Y quiero cerrar con algo que nos parece importante: la **honestidad técnica**. Hay cosas que sabemos que no son ideales y las documentamos. En la nube usamos una sola máquina virtual, que es un único punto de falla; para la escala de una ONG lo aceptamos, y el perfil de PostgreSQL ya está listo. El planificador de rutas es una simulación, no un optimizador real. Y el outbox de Logística no es atómico: se escribe justo después del cambio, porque hacerlo en la misma transacción necesita Mongo con réplica. Cada una tiene su próximo paso escrito.
>
> Y como ve en pantalla, los fideos que Ana donó al principio ya llegaron al comedor: es el mismo remito con el que arrancamos. Para resumir: empezamos por los atributos de calidad, elegimos una arquitectura comparando alternativas, aplicamos patrones donde resolvían un problema real, persistimos según la forma de los datos y protegimos todo con el OWASP como guía. Lo que nos llevamos de la materia es eso: diseñar es decidir y poder justificar cada decisión.
>
> Muchas gracias, profe.

**Si se traba:** "668 tests, buenas prácticas que se pueden comprobar, observabilidad con Grafana, despliegue en Docker, y las limitaciones documentadas", y pasar directo al resumen final.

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
| Aviso de notificación nueva | **Clip 2** (en vivo solo si sobra tiempo) | Necesita dos sesiones abiertas y tarda hasta 15 s: en 3 minutos de speech no hay margen |
| Importación masiva de donantes | **Clip 3** | El archivo de 20.000 filas tarda un minuto. En vivo, solo el de 16 filas si preguntan |
| Matchmaking con los dos algoritmos | **Captura** en la diapositiva 9 (ya está) | Se explica señalando columnas, no mirando cómo carga |
| Tablero de Grafana | **Captura** si no levantan la observabilidad | Consume mucha memoria en la notebook de la demo |
| Los siete estados de una donación | **Captura** de *Admin → Donaciones*, para las preguntas | Con datos recién generados se ven todos juntos sin tocar nada |

Antes de grabar, regenerar los datos demo: los clips usan las donaciones que ya están cargadas en cada etapa (tabla en el [README](../../README.md#lo-que-ya-está-cargado-para-mostrar-sin-depender-de-nada-en-vivo)). Para grabar en Windows alcanza con la Barra de juegos (**Win + Alt + R** empieza y corta). Graben a pantalla completa, con el zoom del navegador al 125 % para que se lea desde el fondo del aula.

### Clip 1 · El camión en camino (≈ 25 s)

1. **0–5 s.** Sesión de **martin@donatrack.org** → *Seguimiento*. Se ve la donación "Camperas de abrigo talle niño", *En traslado*.
2. **5–20 s.** El mapa con los camiones de Martín (el AF456DE va al Hogar de Niños Medrano) dando vueltas por su zona. Esperar un refresco (10 s) para que se vean moverse y mostrar la tarjeta: "lleva hecho el N % del viaje · llega aprox. el 15/12".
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
2. **No lean.** Memoricen la estructura, no las palabras: cada speech es problema → decisión → alternativa descartada → concepto de la materia. La línea "Si se traba" de cada bloque es el resumen de emergencia.
3. **Digan el nombre del concepto en voz alta.** "Esto es Strategy", "esto es A01 del OWASP", "esto es tabla por jerarquía de Ambler".
4. **Siempre una alternativa descartada.** "Elegimos X porque Y; descartamos Z porque W" demuestra que se diseñó, no que se copió.
5. **El pie al siguiente es parte del speech.** Cada bloque termina nombrando al compañero y su tema: así no hay silencios.
6. **Ensayen con cronómetro.** Si un bloque pasa de 3:30, recorten primero los ejemplos, nunca el concepto. Los bloques 3 y 6 son los más cargados: si hace falta, en el 3 nombren solo las dos primeras filas de la tabla de patrones, y en el 6 saquen el párrafo del informe externo.
7. **Por si hay preguntas:** tengan a mano por qué no microservicios, por qué Mongo solo en Logística, qué pasa si se cae el broker (outbox) y cómo se evita que una donante vea datos de otra.
