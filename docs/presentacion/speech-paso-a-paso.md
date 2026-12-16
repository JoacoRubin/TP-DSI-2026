# DonaTrack — Speech paso a paso, siguiendo el HTML

Este es el speech completo, cortado según lo que muestra [`donatrack-de-punta-a-punta.html`](donatrack-de-punta-a-punta.html) en cada toque de flecha. Son **67 pasos** con → (o el clicker). Dura **unos 30 minutos**: 26 de texto y el resto para clics, demo y pases. El bloque 3 lo cuentan dos personas: **3A, dominio** (pasos 21 a 28, unos 3 minutos y medio) y **3B, patrones** (pasos 29 a 39, unos 6 y medio).

## Cómo leerlo

- **→ N · Título** es lo que aparece en pantalla al tocar la flecha. N es el número de paso desde el principio.
- El texto entre comillas es lo que se dice.
- Lo que está en *cursiva* **no está en pantalla**: es el dato técnico o el concepto de la cursada que agrega quien habla.
- Entre [corchetes] va lo que hay que hacer en la pantalla interactiva.
- 📚 marca la frase que ata la decisión al **material de la cursada** (carpeta *Diseño*). Al final hay un mapa con de qué apunte sale cada una.

Cada decisión se cuenta siempre con la misma forma:

> **Problema → evaluamos A, B y C → elegimos A porque… → B no, porque… → C no, porque… → lo que cedemos es… → qué atributo de la ISO 25010 cuida → con qué test lo probamos.**

La idea de fondo es una sola: **cada decisión es un trade-off**, y lo que defendemos es el porqué, no el cómo. En pantalla, el "Qué evaluamos" muestra la lista corta; ustedes ponen el motivo.

Al final de cada bloque hay una tabla **"Si preguntan ¿por qué no…?"**, con las comparaciones de reserva.

Las comparaciones salen de [`docs/justificaciones.md`](../justificaciones.md), del código y de los apuntes. 📚 **Todo lo que se cita es de la cursada de este año**: en el primer parcial, Pressman, los modelos de calidad, cohesión y acoplamiento y los patrones; en el segundo, DER, ORM, OWASP Top 10:2025 y para LLM, OAuth 2.0 y sistemas enlatados. Las que **no** salen de ninguno de esos lugares van marcadas **(nuevo)**: son argumentos razonables, pero confirmen entre ustedes que los comparten antes de decirlos.

---

## Integrante 1 — Problema y calidad (pasos 1 a 7)

**→ 1 · Lo que se dona tiene que llegar, y se tiene que saber.**
> "Buenas, profe. Somos el grupo de DonaTrack. Le vamos a contar qué diseñamos, por qué, y qué descartamos en cada decisión. Cada uno toma una parte, la ata a un tema de la materia y responde la pregunta de discusión de su entrega.
>
> El objetivo del enunciado entra en una línea: mejorar la distribución de lo donado y fortalecer la confianza de donantes y entidades. Son dos problemas distintos: uno de **asignación** y otro de **trazabilidad**."

**→ 2 · El cruce se hace a mano**
> "Hoy una ONG recibe ropa, alimentos, muebles y útiles. Del otro lado hay comedores, escuelas y merenderos que necesitan cosas concretas, a veces una vez y a veces todos los meses. Entre unos y otros hay una planilla, y nadie sabe bien quién recibe qué."

**→ 3 · Todo entra por Medrano o por Mozart**
> "Todo entra por dos sedes de la UTN, Medrano y Mozart. Ahí se registra, se separa por tipo y espera a la entidad que más lo necesita. *En la otra pantalla está la portada, con un remito de los datos de prueba: cuarenta paquetes de arroz para un merendero.*"

**→ 4 · El donante tiene que ver dónde terminó**
> "Y lo que más nos importó: el donante tiene que ver dónde terminó lo que dio. *El circuito no termina cuando sale el camión, sino cuando la entidad confirma la recepción con una foto, y cada cambio de estado queda registrado con quién, cuándo y por qué.* Para nosotros, la confianza fue un requisito de diseño, no un adorno."

**→ 5 · Antes del código, los atributos de calidad**
> "📚 *Pressman dice que el diseño es el lugar donde se unen los requerimientos, las necesidades del negocio y las consideraciones técnicas.* Por eso, antes del código, elegimos un modelo de calidad.
>
> Evaluamos los tres de la cursada: 📚 **FURPS**, **las dimensiones de Garvin** y la **ISO/IEC 25010**, que reemplaza a la 9126. Elegimos la ISO porque es el estándar vigente y porque separa la **calidad del producto** de la **calidad de uso**. 📚 *Como dice el apunte, un sistema técnicamente correcto que el usuario no puede usar bien no es de calidad.*
>
> De las ocho características elegimos cuatro, y cada una sale del enunciado:
> - **Fiabilidad**: una donación perdida o duplicada rompe la confianza.
> - **Seguridad**: manejamos DNI, direcciones y teléfonos, con la Ley 25.326.
> - **Mantenibilidad**: el enunciado pide poder sumar algoritmos y canales.
> - **Usabilidad**: ONGs y donantes con cualquier celular y cualquier conexión.
>
> *¿Por qué no las ocho? Porque si todo es prioridad, nada lo es.*"

**→ 6 · Diseñar es convertir requerimientos en decisiones.**
> "Esos cuatro atributos se volvieron **impulsores de arquitectura**. Cada decisión que le vamos a mostrar tiene la misma forma: el problema, las alternativas, la elegida, lo que cedemos y cómo lo probamos. Y cada uno cierra con el atributo que cuida su parte."

**→ 7 · ¿Microservicios? Sólo si el problema los pide.**
> "La primera gran decisión fue el estilo de arquitectura. Somos un equipo chico y la demo corre en una notebook. Cómo elegimos se lo cuenta [Integrante 2]."

**Si se traba:** "ISO 25010 y no FURPS ni Garvin, porque separa producto y uso; elegimos fiabilidad, seguridad, mantenibilidad y usabilidad porque cada una sale del enunciado".

**Si preguntan «¿por qué no…?»**

| Alternativa | Por qué no |
|---|---|
| FURPS | Es de 1987 y no tiene la dimensión de calidad de uso. La 25010 es el estándar vigente de la familia SQuaRE. |
| Priorizar la eficiencia de desempeño | El volumen de una ONG es bajo. El único pico real, importar 20.000 filas, se resolvió con lotes y procesamiento asincrónico, sin que guiara la arquitectura. |
| Priorizar la portabilidad | Todo corre en contenedores y JVM. La portabilidad sale casi gratis y no desempató ninguna decisión. **(nuevo)** |

---

## Integrante 2 — Arquitectura (pasos 8 a 20)

**→ 8 · Pocos servicios, cada uno dueño de su área.**
> "Gracias. Para elegir el estilo usamos dos criterios del primer parcial: 📚 *más **cohesión**, que cada módulo se centre en una sola tarea, y menos **acoplamiento** entre módulos.*"

**→ 9 · El enunciado ya fija la forma**
> "El enunciado ya fija bastante: los servicios, las notificaciones por cola y Logística documental. Lo que decidimos nosotros fue el grano.
>
> Y del segundo parcial aplica el tema de **enlatados**, en lo que no es el núcleo. Para el login social, los SMS, la difusión de insignias y el monitoreo usamos productos que ya existen: Google, Twilio, n8n y Grafana. 📚 *Como dice el apunte, a un enlatado no se le toca el código: se lo integra por su API.* Y 📚 *para no replicar usuarios con otra contraseña, el apunte pide SSO*: el login con Google va por OpenID Connect."

**→ 10 · Cinco estilos sobre la mesa**
> "Pusimos cinco estilos sobre la mesa. El **monolito en capas** tiene una sola base, y el enunciado pide una documental y una relacional. **Serverless** no corre bien en local, que es donde va la demo.
>
> [Clic en *monolito modular*.] El **monolito modular** fue el que más nos tentó, pero es un solo proceso, sin cola real ni bases separadas. [Clic en *microservicios*.] Y los **microservicios finos**: *mejoran el escalado y el despliegue independiente, pero suman latencia de red y consistencia distribuida.* Serían decenas de procesos y transacciones distribuidas para un equipo de seis."

**→ 11 · Arquitectura basada en servicios**
> "Elegimos la **arquitectura basada en servicios**: seis servicios de grano grueso, uno por área del negocio, cada uno con su base. *Nadie hace un JOIN contra la base de otro: lo pide por la API o lo recibe por un evento.* Lo que cedemos es la simplicidad de un solo proceso.
>
> Por dentro, cada servicio es **hexagonal**: el dominio en el centro, sin Spring ni base, y los adaptadores alrededor. Eso da **alta cohesión** y **bajo acoplamiento**: cambiar H2 por PostgreSQL es tocar un adaptador, no el dominio."

**→ 12 · Si hace falta respuesta ya: REST**
> "Para comunicarlos evaluamos tres opciones. Cuando alguien espera el resultado, es un **comando** y va por **REST**: por ejemplo, dar de alta una cuenta en Autenticación."

**→ 13 · Si algo ya ocurrió: un evento**
> "Cuando algo ya pasó, como 'el camión salió', es un **hecho** y va por **cola**. *Usamos Artemis, con tres colas.*
>
> **Todo REST** lo descartamos porque Logística y Donaciones quedarían en ciclo: si uno cae, el otro se traba. **Todo por eventos** tampoco, porque un comando necesita respuesta en el momento."

**→ 14 · El precio: consistencia eventual**
> "El precio es la **consistencia eventual**: por unos segundos, Donaciones puede no saber que el camión salió. Lo acotamos con consumidores idempotentes, porque la cola entrega 'al menos una vez', y si los eventos llegan desordenados, Donaciones se pone al día."

**→ 15 · El token nunca llega al navegador.**
> "Lo último de mi parte es el front, y la pregunta de la entrega 5: ¿SSR o SPA?"

**→ 16 · ONGs con cualquier celular y datos sensibles**
> "El contexto decide: celulares de gama baja, conexiones malas y datos sensibles."

**→ 17 · Una SPA habla directo con cada servicio**
> "Evaluamos tres opciones. Una **SPA que habla directo con cada servicio** deja el token en el navegador y expone los seis servicios a internet. 📚 *Y según OAuth, una SPA es un cliente público: no puede guardar un secreto.* Una **SPA con API Gateway** reduce la exposición, pero el token sigue en el navegador."

**→ 18 · SSR con un Backend for Frontend**
> "Elegimos **SSR con Backend for Frontend**: el front arma las páginas y guarda el JWT en la sesión. El navegador nunca ve el token ni los servicios internos, solo una cookie."

**→ 19 · Mejora progresiva**
> "Cedemos **interactividad**, y la compensamos con **mejora progresiva**: todo funciona sin JavaScript, y el mapa en vivo y los avisos se suman encima. La accesibilidad está verificada: contraste AA, foco visible y áreas táctiles de 48 píxeles."

**→ 20 · ISO · Integrante 2**
> "Esta parte cuida la **mantenibilidad**, por la hexagonal, y la **seguridad**, por el BFF. Adentro de cada servicio vive el dominio, y eso lo cuentan [Integrante 3A] y [Integrante 3B]."

**Si preguntan «¿por qué no…?»**

| Alternativa | Por qué no |
|---|---|
| Un CRM o un ERP parametrizado, en vez de construir DonaTrack | El enunciado pide construirlo. Y si fuera un proyecto real, el 📚 Gap Analysis daría brechas grandes (matchmaking, segmentación, GPS, misiones) que se cubrirían recién customizando o con una aplicación externa, las últimas opciones del orden de preferencia del apunte. |
| Un PaaS en vez de una VM con Docker Compose | Son 8 procesos JVM que se hablan por una red interna. El broker JMS va por TCP, que los PaaS gratuitos no exponen entre servicios, y esos planes dan 512 MB por servicio. |
| Un API Gateway implementado | Está diagramado como evolución hacia microservicios (bonus de la entrega 6). Con un solo front, el BFF ya es la única puerta. |
| Construir también lo periférico (envío de SMS, monitoreo, generación de imágenes) | No es el negocio de DonaTrack. Twilio, Grafana y n8n ya lo resuelven; 📚 se integran por API sin tocar su código, y un `CanalSimulado` permite trabajar sin ellos. |

---

## Integrante 3A — Dominio (pasos 21 a 28)

La primera mitad del bloque 3: dónde viven las reglas, y el primer patrón, Value Object.

**→ 21 · Las reglas viven en el objeto que las cuida.**
> "Gracias. Mi parte arranca con la pregunta de discusión de la entrega 1: ¿modelo rico o anémico?"

**→ 22 · ¿Quién impide que una donación "se entregue" sin viajar?**
> "Una donación pasa por siete estados: en depósito, asignada, lista, en traslado, entregada, entrega fallida y vencida. [Probar un salto inválido en el gráfico.] Si cualquier parte del código puede hacer `setEstado`, tarde o temprano alguien la deja Entregada sin haber viajado, y el donante ve que llegó algo que sigue en el depósito."

**→ 23 · Tres formas de ubicar las reglas**
> "Evaluamos tres lugares para las reglas. **Modelo anémico**: entidades con getters y setters, y las reglas repartidas en services y controllers. **Transaction Script**: un procedimiento por caso de uso; es simple, pero las reglas compartidas terminan duplicadas. **Modelo rico**: cada regla vive dentro del objeto que la cuida."

**→ 24 · Rico, porque las reglas se cruzan**
> "Elegimos el **modelo rico**, porque en DonaTrack las reglas son muchas y se cruzan: la segmentación, los estados, las necesidades que se cubren en partes y las misiones. *Por ejemplo, confirmar una asignación cambia el estado de la donación y además reserva cantidad en la necesidad, para que otra donación no la sobrecubra.* Lo que cedemos es tener dos modelos, el de dominio y el de JPA, y mapear entre ellos. *Y no es dogma: el ABM de camiones es simple, porque ahí no hay reglas.*"

**→ 25 · Un CUIT inválido no puede existir**
> "Y el primer patrón: **Value Object**. El enunciado pide validar CUIT y DNI, y los datos entran por el formulario y por un CSV de veinte mil filas.
>
> **Validar un String en el controller** deja pasar la importación. **Bean Validation** valida en el borde, no en el dominio. Elegimos un **Value Object**: `Documento` es un record que valida en su constructor y no cambia nunca, *con módulo 11 para el CUIT.* [Cambiar un número y mostrar cómo falla.]
>
> Un CUIT inválido directamente no puede existir: no hay que acordarse de validarlo. *Lo mismo hacen `Direccion`, `Coordenadas` y `PesosSemanticos`.* Lo prueba `DocumentoTest`."

**→ 26 · Una carga, varias donaciones**
> "Y un servicio de dominio, `Segmentador`: separa una carga por subcategoría, unidad, vencimiento y estado de uso. Fideos que vencen en enero no viajan con los de marzo. *Si mezclara kilos con paquetes, la cobertura del algoritmo no tendría sentido.*"

**→ 27 · Probado sin Spring ni base**
> "Todo esto se prueba sin Spring ni base, con los ejemplos del propio enunciado, y corre en milisegundos."

**→ 28 · Pregunta de la entrega 1**
> "Así que, a la pregunta de la entrega 1: en DonaTrack el modelo rico es una inversión necesaria, no sobreingeniería.
>
> Esta parte cuida la **fiabilidad**: un dato inválido no entra y ninguna donación salta de estado. Sobre ese dominio aplicamos los patrones del primer parcial, y eso lo cuenta [Integrante 3B]."

**Si se traba:** "rico, porque las reglas se cruzan; Value Object, porque un CUIT inválido no puede existir", y dar el pie.

---

## Integrante 3B — Patrones (pasos 29 a 39)

Este es el bloque central de la materia: va con tiempo. Para cada patrón, el orden es siempre el mismo: **problema del enunciado → qué dice el apunte → cómo lo aplicamos, con las clases reales → qué descartamos → qué aporta a la ISO 25010 → con qué test lo probamos.**

**→ 29 · Cada patrón, por el problema que resuelve.**
> "Gracias. Con los patrones hicimos lo mismo: no salimos a 'usar patrones', buscamos el lugar donde el cambio iba a doler. 📚 *Y para cada uno decimos qué atributo de la 25010 aporta, como pide la cátedra.*"

**→ 30 · Mañana van a pedir otro criterio**
> "El segundo patrón es **Strategy**. El enunciado define dos algoritmos para decidir a qué entidad va una donación, y pide textualmente poder sumar algoritmos nuevos. Si el criterio está metido adentro del motor, cada pedido nuevo es una cirugía."

**→ 31 · Tres patrones posibles**
> "Evaluamos tres opciones. **Un switch en el motor**: cada algoritmo nuevo toca código que ya andaba. **Template Method**: el algoritmo queda fijado por herencia, y cambiar de algoritmo sería cambiar de motor.
>
> Elegimos **Strategy**. 📚 *El apunte lo define como una familia de algoritmos encapsulados e intercambiables en tiempo de ejecución, para cuando hay muchas variantes y para evitar condicionales.* Es exactamente nuestro caso."

**→ 32 · Mismo motor, otra estrategia**
> "La interfaz es `AlgoritmoMatchmaking`, con un método, `puntuar`. Hay dos estrategias. **`CompatibilidadSemantica`** combina el parecido de texto, con la distancia de Levenshtein, la cobertura del pendiente y el tipo de necesidad, *con pesos 0,4, 0,4 y 0,2.* **`PrioridadSubAtendidos`** sube a la entidad que menos recibió en el trimestre: *el puntaje es uno sobre uno más k por las donaciones recibidas.*
>
> [Alternar los dos algoritmos en pantalla.] *El motor corre las dos y marca como coincidencias las necesidades que aparecen en ambos rankings.*"

**→ 33 · Sumar un algoritmo es sumar una clase**
> "Sumar un tercer algoritmo es sumar una clase, y el motor no se toca: es el principio **abierto-cerrado**. Usamos el mismo patrón en **`CanalNotificacion`**, con canal simulado, email y Twilio: pasar de simulado a real es configuración, no código. Y en **`TipoMision`**, en Incentivos: un enum donde cada misión calcula su propio progreso.
>
> 📚 *Según el apunte, Strategy aporta mantenibilidad y reusabilidad.* Lo prueban `AlgoritmosMatchmakingTest` y `MotorMatchmakingTest`."

**→ 34 · Pregunta de la entrega 2**
> "La pregunta de la entrega 2: ¿asignar en tiempo real o en batch? En tiempo real, cada carga recalcularía contra todas las necesidades y competiría con los usuarios en hora pico, y la confirmación final siempre la da una persona. Elegimos **batch**: un cron a las 3 de la mañana, y la administración también lo puede correr a demanda: *responde enseguida y procesa en segundo plano, que es el patrón Asynchronous Request-Reply.*"

**→ 35 · Lo común arriba, lo que cambia abajo**
> "El tercer patrón es **Template Method**. Una necesidad puede ser extraordinaria, sesenta frazadas una vez, o recurrente, cuarenta latas de leche por mes. Todo es igual salvo cómo cuentan lo recibido.
>
> Evaluamos tres opciones. **Un if por tipo** repite la misma pregunta en cada regla. **Una Strategy de conteo** es flexibilidad que nadie usa, porque una necesidad nunca cambia de tipo. Y **Template Method**: 📚 *un flujo fijo con variaciones en pasos específicos, para evitar duplicación.*
>
> `Necesidad` es abstracta: `cantidadPendiente`, `admiteDonaciones` y `registrarRecepcion` son los métodos plantilla, y deja abstractos dos pasos, `cantidadRecibida` y `acumularRecepcion`. [Mover el mes: la recurrente vuelve a pedir.] 📚 *Aporta mantenibilidad, reusabilidad y fiabilidad.* Lo prueba `NecesidadTest`."

**→ 36 · El dominio no sabe dónde se guarda**
> "El cuarto es **Repository**, con puertos y adaptadores. Si el dominio sabe de JPA, cada test necesita una base. **Active Record** ata la entidad a JPA, y **JPA directo en el caso de uso** también. Elegimos **Repository como puerto**: el dominio declara `DonacionRepositorio` y la infraestructura lo implementa.
>
> [Elegir otro adaptador en pantalla.] JPA, Mongo o una lista en memoria, y las reglas son el mismo código. *Cada adaptador es un 📚 Adapter: aporta compatibilidad y portabilidad.* *Y qué adaptador va en cada puerto lo decide un solo lugar, la Composition Root: `ConfiguracionCasosDeUso`.*"

**→ 37 · Las transiciones válidas, en un solo lugar**
> "Y la comparación más fina: los estados de la donación. 📚 *El apunte dice que State se usa cuando las operaciones válidas dependen del estado actual.* Parece nuestro caso, así que lo evaluamos en serio.
>
> **`setEstado` libre** no valida nada. **El State de GoF** son siete clases, y conviene cuando cada estado se comporta distinto. Pero acá lo único que cambia es a qué estado se puede pasar: eso es una tabla, no comportamiento. Elegimos **un enum con las transiciones**, `EstadoDonacion.siguientes()`: *por ejemplo, de en traslado solo se puede ir a entregada o a entrega fallida.* Evita los condicionales igual que State, porque la tabla está en un solo lugar. [Clic en un estado gris: se ve el rechazo.] Si el salto vale, queda un `CambioEstado` en el historial. *Si un estado necesitara comportamiento propio, ahí migraríamos a State.*"

**→ 38 · No le ponemos a la implementación un nombre más fuerte del que tiene.**
> "Por eso no le decimos State. Y lo mismo con la creación de personas: el formulario exige todos los datos, y el CSV trae lo mínimo. **Un constructor con un flag** no dice qué se relaja. 📚 **Builder** *evita constructores con muchos parámetros*, pero deja armar una persona a medias. Elegimos **dos fábricas con nombre**, `registrar` e `importada`. Y somos precisos: 📚 *no es Factory Method, porque ahí son las subclases las que deciden qué instanciar.*"

**→ 39 · ISO · Integrante 3B**
> "Este bloque cuida la **mantenibilidad**: sumar algoritmos y canales sin tocar el motor, y cambiar la base sin tocar las reglas. Hay dos descartes que no son teoría, porque estuvieron en nuestro código, y los cuenta [Integrante 4]."

**Si se traba:** "Strategy = algoritmos, canales y misiones nuevos sin tocar el motor; Template Method = necesidades, cambia solo cómo se cuenta lo recibido; Repository = el dominio no sabe de la base; enum y no State porque los estados no se comportan distinto; fábricas con nombre y no Factory Method porque no hay subclases".

**Si preguntan «¿por qué no…?»**

| Patrón del apunte | Por qué no lo usamos |
|---|---|
| Decorator | 📚 Sirve para sumar responsabilidades que se combinan, como la leche y el azúcar del ejemplo. Acá se elige **un** canal por aviso, no se apilan: Strategy alcanza. **(nuevo)** |
| Singleton | Spring ya garantiza una única instancia por bean. Un Singleton a mano esconde la dependencia y complica los tests con fakes. **(nuevo)** |
| Abstract Factory | 📚 Es para familias de objetos que tienen que usarse juntos. Los canales son independientes: email real con SMS simulado es una combinación válida. **(nuevo)** |
| Composite | 📚 Es para jerarquías recursivas. Categoría y subcategoría son dos niveles fijos, no un árbol de profundidad libre. **(nuevo)** |
| Observer dentro del dominio | Lo usamos entre servicios, por cola: lo cuenta [Integrante 4]. |
| Segmentar solo por subcategoría | Fideos que vencen en enero se mezclarían con los de marzo, y kilos con paquetes. |
| No reservar cantidad al confirmar | Dos donaciones podrían asignarse a la misma necesidad y sobrecubrirla. Por eso existe la cantidad comprometida. |

---

## Integrante 4 — Persistencia e integración (pasos 40 a 50)

**→ 40 · La base se elige por la forma de los datos.**
> "Gracias. Ese dominio hay que guardarlo e integrarlo. 📚 *Para guardarlo usamos el artículo de Ambler sobre cómo pasar de objetos a tablas.*"

**→ 41 · Dos subclases, una sola tabla**
> "La necesidad tiene dos subclases, y 📚 *Ambler presenta cuatro estrategias de herencia.* **Una tabla por clase** obliga a un JOIN en cada búsqueda del matchmaking, y 📚 *el apunte la recomienda cuando hay mucha superposición entre tipos, que acá no hay.* **Una tabla por clase concreta** repite las columnas comunes, y 📚 *Ambler la evita.* **El esquema genérico** es demasiado para dos subclases.
>
> Elegimos **una tabla por jerarquía, con código de tipo**: 📚 *es la indicada para jerarquías simples y sin superposición.* Cedemos columnas vacías. 📚 *El id es información de sombra, y la cantidad pendiente no se persiste, porque es calculada.*
>
> Y del 📚 **DER**: el historial de estados va en una tabla aparte, una fila por transición, y el estado es una columna ENUM que la base valida."

**→ 42 · Una ruta se lee entera, todo el tiempo**
> "Logística es otra historia: el seguimiento pregunta cada diez segundos qué camiones llevan algo mío, y el GPS escribe una posición tras otra."

**→ 43 · Tres tablas y sus JOIN**
> "En relacional serían ruta, parada y entrega en tres tablas, con JOIN en cada lectura."

**→ 44 · Logística en documentos, el resto relacional**
> "Evaluamos **todo relacional**, con ese JOIN; **todo en Mongo**, pero Donaciones necesita transacciones; y **cada base según la forma del dato**. Elegimos la tercera: la ruta con sus paradas y entregas es un solo documento en Mongo, *y cada posición del GPS es un `$push` atómico.*"

**→ 45 · Sin JOIN ni integridad referencial**
> "Cedemos los JOIN y la integridad referencial, así que la ruta copia el nombre y la dirección del destino. *Si la entidad se muda, la ruta ya planificada conserva la dirección a la que salió el camión.*"

**→ 46 · Pregunta de la entrega 4**
> "A la pregunta de la entrega 4: NoSQL en Logística es un acierto, por la forma de los datos, no por moda."

**→ 47 · Pregunta de la entrega 3**
> "Y la de la entrega 3: ¿GPS dedicado o app? El GPS suma hardware y abono para una ONG, cuando el chofer ya lleva un celular. Elegimos la **app**, cediendo precisión y batería, y la plataforma valida cada posición. Si mañana compran GPS, la API es la misma."

**→ 48 · Quien publica no conoce a quien escucha**
> "Para integrar usamos **Observer** entre servicios. 📚 *El apunte dice que se usa cuando un cambio en un objeto requiere actualizar otros, manteniendo bajo acoplamiento, y que aporta compatibilidad.* Logística publica 'ruta iniciada' en una cola y Donaciones la consume cuando puede. Igual con Incentivos, que cuenta misiones y dispara un flujo de n8n para la insignia. *Si n8n se cae, la insignia se otorga igual.*"

**→ 49 · Un mensaje no se pierde porque el broker esté caído**
> "Y los dos descartes que vivimos en carne propia.
>
> El primero: no perder eventos. **Publicar después del commit** lo tuvimos, y con el broker caído el aviso se perdía. **Una transacción XA** ata la base a que el broker esté arriba. Elegimos **Transactional Outbox**: el mensaje se guarda en la misma transacción que el cambio, y un despachador lo publica. *Si falla, reintenta con espera creciente, y hay una alerta, `OutboxAtrasado`.* [Apagar el broker y prenderlo: los mensajes salen.]
>
> El segundo: no duplicar entregas. **Buscar antes de insertar** también lo tuvimos: ocho avisos simultáneos creaban ocho entregas. **Un candado en memoria** no sirve con dos instancias. Elegimos que **la base arbitre**, con un índice único parcial: ocho avisos, una sola entrega."

**→ 50 · ISO · Integrante 4**
> "Esta parte cuida la **fiabilidad**: ni un mensaje perdido ni una entrega duplicada. Lo prueban `OutboxLogisticaTest` y `CrearEntregaIdempotenteMongoTest`. Cómo protegemos los datos lo cuenta [Integrante 5]."

**Si preguntan «¿por qué no…?»**

| Alternativa | Por qué no |
|---|---|
| Tabla catálogo para los estados (como sugiere el DER del apunte) | 📚 El apunte la prefiere a un string libre. Lo nuestro es una columna ENUM: la base tampoco acepta un valor fuera de los siete. La ventaja del catálogo, sumar estados sin tocar el esquema, acá no existe, porque un estado nuevo necesita sus transiciones en el código. |
| Booleanos en vez de código de tipo | 📚 Ambler los sugiere cuando hay combinaciones de tipos, como alguien que es cliente y ejecutivo a la vez. Acá no las hay. |
| Llamar a Logística antes del commit | Si después había rollback, quedaba una entrega huérfana. Por eso el comando también pasa por el outbox. |
| Reintentar el outbox un número fijo de veces | Antes eran 20 intentos con tope de 5 min, y una caída de más de una hora perdía el mensaje para siempre. |
| Un módulo compartido para el outbox | Acoplaría a servicios que no usan JPA y mezclaría tablas de distintos dueños. Por eso está replicado. |
| Outbox atómico en Logística | Necesita transacciones de Mongo, que requieren réplica. Es un límite documentado. |
| Inyección NoSQL en Mongo | 📚 El apunte la nombra dentro de A05. Las consultas se arman con `Criteria` de Spring Data, no con texto concatenado. No hay `BasicQuery` ni `$where`. |

---

## Integrante 5 — Seguridad y privacidad (pasos 51 a 56)

**→ 51 · Lo ajeno no sale del servidor.**
> "Gracias. Para seguridad usamos como lista de control 📚 *el OWASP Top 10:2025, con sus dos categorías nuevas, A03 y A10.* Y pasamos contra DonaTrack el ejercicio del parcial 2025, la plataforma de becas, con sus cinco fallas."

**→ 52 · La tabla del parcial 2025**
> "**Contraseñas en SHA-1 sin salt**: A04. 📚 *El apunte acepta bcrypt, Argon2 o PBKDF2*; usamos **BCrypt**. *SHA-1 es rápido, y para una contraseña eso es malo: permite probar millones por segundo. BCrypt es lento a propósito y lleva un salt por contraseña.* **Mensajes distintos si el mail no existe**: 📚 *permite enumerar usuarios, A07*; damos un mensaje genérico. **El id en la URL sin validar al dueño**: A01, el rechazo que ve en la otra pantalla. 📚 *La autorización se valida en el backend*, por rol y por dueño. **SQL concatenado**: A05, consultas parametrizadas. **XSS**: también A05; Thymeleaf escapa y hay CSP con nonce.
>
> Sumamos CSRF, fotos validadas por sus bytes, 📚 *errores sin stack trace, que es A10*, y rate limiting en el login. El punto débil es **A03, cadena de suministro**: falta Dependency-Check en el CI. 📚 *Y el OWASP para LLM no aplica: no usamos modelos de lenguaje.*"

**→ 53 · Cada uno ve sólo lo suyo del mismo camión**
> "Un mismo camión lleva donaciones de varias personas. **Ocultar en el navegador** no sirve: los datos viajan igual. **Autorizar solo por rol** deja ver lo ajeno cambiando el enlace. Elegimos **filtrar en el servidor, por rol y por dueño**, con `RutaVista.filtrada`. [Cambiar de cuenta.] Lo prueban `RutaVistaTest` y `AutorizacionPorRolTest`."

**→ 54 · Dos flujos, según quién pide el token**
> "**OAuth 2.0**: 📚 *el apunte dice qué flujo va en cada caso.* Entre servicios no hay usuario, así que va **client credentials**, con un token que vence a los quince minutos. Para el login con Google va **authorization code**, 📚 *el de las apps con backend, que pueden guardar el secreto*; una SPA necesitaría PKCE. 📚 *Y OAuth autoriza, no autentica*: para saber quién es la persona usamos OpenID Connect, y Spring valida el ID token. 📚 *Los roles: la persona es la dueña del recurso, Google el servidor de autorización y nuestro front el cliente.* *Nuestros propios tokens son JWT firmados con RSA, y cada servicio valida la firma solo.*"

**→ 55 · Lo público se pide, no se supone**
> "Por la **Ley 25.326**, la tarjeta pública de la insignia es **opt-in**: una casilla desmarcada y separada de los términos. Opt-out no cumple con el consentimiento expreso, y siempre privada pierde el incentivo de compartir. *Y un alta hecha por terceros, como la importación del CSV, nunca otorga ese permiso.*"

**→ 56 · ISO · Integrante 5**
> "Esta parte cuida la **seguridad**. Que todo esto funcione hay que demostrarlo, y eso lo cierra [Integrante 6]."

**Si preguntan «¿por qué no…?»**

| Alternativa | Por qué no |
|---|---|
| Analizar el OWASP para LLM | 📚 No aplica: DonaTrack no usa modelos de lenguaje. Si se sumara un asistente, lo primero sería Prompt Injection y no darle al modelo más permisos que los del usuario. |
| Mandar una contraseña por mail a las 20.000 cuentas importadas | 📚 El apunte pide un token aleatorio de un solo uso con expiración corta. Además, BCrypt × 20.000 son unos 25 minutos. |
| Argon2 en vez de BCrypt | 📚 Las dos son válidas según el apunte. BCrypt viene integrado en Spring Security. **(nuevo como motivo)** |
| Guardar el JWT en el navegador | Es justo lo que evita el BFF. |
| Rate limiting compartido (Redis o gateway) | Hoy vive en la memoria del front porque hay una sola instancia. Con varias, haría falta compartir el cupo. |
| La numeración 2021 | La tabla muestra las dos: A04 era A02, y A05 era A03. |

---

## Integrante 6 — Validación y cierre (pasos 57 a 67)

**→ 57 · Si no se puede comprobar, no lo afirmamos.**
> "Gracias. Yo cuento cómo sabemos que todo esto es cierto, y qué no hicimos."

**→ 58 · 682 tests en Java, y 14 en JavaScript**
> "Tenemos 682 tests automatizados en Java y 14 en JavaScript, todos en verde. Cada cuadrado de la pantalla es un test real."

**→ 59 · 231 en Donaciones**
> "Evaluamos **solo end-to-end**, que son lentos y frágiles; **solo unitarios con mocks**, que no prueban la seguridad real; y **la pirámide**. Elegimos la pirámide: mucho dominio sin Spring, los casos de uso en el medio, y arriba pocos tests de integración con la seguridad real, *que verifican que la API devuelva 401, 403 o 422 donde corresponde.*"

**→ 60 · 185 en el front**
> "En el front: permisos por rol, CSRF y accesibilidad."

**→ 61 · 86 en Logística**
> "Y en Logística: los ocho avisos concurrentes, el outbox con el broker caído y el filtro de privacidad."

**→ 62 · Cómo trabajamos**
> "Trabajamos con **TDD**: primero el test que falla. Y un informe externo de pruebas exploratorias encontró quince problemas: los corregimos todos, cada uno con su test. *Y unificamos los errores en Problem Details, el RFC 9457.*"

**→ 63 · Matriz de requisitos y observabilidad**
> "Cada requisito del enunciado está en esta matriz, con su clase y su test. [Bajar a *Observabilidad*.] Métricas en Prometheus, trazas en Tempo y logs en Loki, todo en Grafana, con ocho alertas: 📚 *es la mitigación de A09, logs centralizados y alertas.* Y un vigilante reinicia el servicio que se cae."

**→ 64 · Pregunta de la entrega 6**
> "La pregunta de la entrega 6: ¿gRPC o GraphQL? gRPC brilla entre servicios, pero lo crítico ya va por cola. GraphQL brilla cuando una pantalla combina filtros, como el tablero del admin: *con REST haría falta un endpoint por combinación de filtros.* Por eso, **GraphQL en Logística**: el cliente pide solo los campos que muestra, *y `/graphql` exige rol de administración, así que no abre una puerta nueva.*"

**→ 65 · Límites conocidos**
> "Y con honestidad técnica, los límites: el outbox de Logística no es atómico, el planificador es una simulación, el rate limiting vive en memoria, el esquema se actualiza solo, la nube es una sola máquina y los microservicios del bonus están propuestos, no implementados. Cada límite tiene escrito su próximo paso."

**→ 66 · ISO · Integrante 6**
> "Las pruebas son la evidencia de los cuatro atributos de calidad: fiabilidad, seguridad, mantenibilidad y usabilidad."

**→ 67 · Diseñar es decidir y poder justificar por qué.**
> "Y en la otra pantalla, los fideos que Ana donó al principio ya llegaron al comedor.
>
> Empezamos por los atributos de calidad, elegimos la arquitectura, aplicamos patrones donde resolvían un problema real, persistimos según la forma de los datos y protegimos todo con el OWASP. En cada decisión pusimos las alternativas en la mesa y escribimos qué cedíamos. Diseñar es decidir y poder justificar por qué.
>
> Muchas gracias, profe."

**Si preguntan «¿por qué no…?»**

| Alternativa | Por qué no |
|---|---|
| `ddl-auto=update` en producción | Sirve en local. En producción corresponden migraciones versionadas, con Flyway o Liquibase. |
| Kubernetes en vez de Docker Compose | Para 8 procesos en una sola máquina es más infraestructura que problema. **(nuevo)** |
| Pruebas de aceptación (UAT) | 📚 Las del apunte las definen los usuarios finales. Lo más cercano que tenemos es el informe externo de pruebas exploratorias. **(nuevo)** |

---

## Mapa con el material de la cursada

Todo está en la carpeta *Diseño*. Antes de la defensa, cada integrante lee las páginas de su bloque.

| Bloque | Concepto que citan | De dónde sale |
|---|---|---|
| 1 | Pressman: el diseño une requerimientos, negocio y técnica | `RESUMEN 1ER PARCIAL DSI.pdf` |
| 1 | FURPS, Garvin e ISO 25010 (reemplaza a la 9126), con calidad del producto y de uso | `RESUMEN 1ER PARCIAL DSI.pdf` |
| 2 | Cohesión y acoplamiento | `RESUMEN 1ER PARCIAL DSI.pdf` |
| 2 | Enlatados: se integran por API sin tocar su código; SSO para no replicar usuarios; Gap Analysis (reserva) | `Apunte 2do parcial Diseño de Sistemas.pdf`, `DISEÑO DE SISTEMAS.pdf` (bloque 5) |
| 3 | Strategy, Template Method, State, Observer, Builder, Factory Method, Adapter, Decorator, Singleton, Abstract Factory y Composite: definición, cuándo usar cada uno y aporte a la ISO 25010 | `DDS-Procopio2025/1eParcial - Resumen PatronesPrincipales.pdf`, `RESUMEN 1ER PARCIAL DSI.pdf` |
| 4 | Ambler: las cuatro estrategias de herencia, con ventajas, desventajas y cuándo usar cada una; información de sombra; atributos que no se persisten | `Apunte 2do parcial Diseño de Sistemas.pdf`, `DISEÑO DE SISTEMAS.pdf` (bloque 4) |
| 4 | DER: historial de estados, tabla catálogo, persona común, reglas que el DER no garantiza | `Apunte 2do parcial Diseño de Sistemas.pdf` |
| 4 | Observer: cuándo usarlo y su aporte a la compatibilidad | `1eParcial - Resumen PatronesPrincipales.pdf` |
| 5 | OWASP Top 10 2025, sus cambios respecto de 2021 y las mitigaciones | `Apunte 2do parcial Diseño de Sistemas.pdf`, `DISEÑO DE SISTEMAS.pdf` (bloque 1) |
| 5 | El ejercicio de la plataforma de becas | `Segundo parcial DDS 2025 (2).pdf`, `DISEÑO DE SISTEMAS CHOISE .pdf` |
| 5 | OWASP Top 10 para LLM (por qué no aplica) | `Diseño de Sistemas - Lectura previa.pdf`, `DISEÑO DE SISTEMAS.pdf` (bloque 2) |
| 5 | OAuth 2.0: roles, flujos, PKCE, state, RFC 9700, OpenID Connect | `Apunte 2do parcial Diseño de Sistemas.pdf`, `DISEÑO DE SISTEMAS.pdf` (bloque 3) |
| 6 | A09: logs centralizados y alertas | `Apunte 2do parcial Diseño de Sistemas.pdf` |

## De dónde sale cada dato técnico

| Dato | Dónde está |
|---|---|
| Alternativas y motivos de cada decisión | `docs/justificaciones.md` y el "Qué evaluamos" del HTML |
| `AlgoritmoMatchmaking.puntuar`, sus dos estrategias y el motor que corre todas y marca coincidencias (top 10) | `AlgoritmoMatchmaking`, `CompatibilidadSemantica`, `PrioridadSubAtendidos`, `MotorMatchmaking` |
| Pesos 0,4 · 0,4 · 0,2 que suman 1 | `PesosSemanticos` |
| Canales simulados o reales según la configuración | `CanalNotificacion`, `ConfiguracionNotificaciones` |
| Misiones como estrategias en un enum | `TipoMision` |
| Métodos plantilla y los dos pasos abstractos | `Necesidad`, `NecesidadExtraordinaria`, `NecesidadRecurrente` |
| Transiciones y historial | `EstadoDonacion.siguientes()`, `Donacion`, `CambioEstado` |
| `registrar` contra `importada` | `PersonaHumana` |
| Composition Root | `ConfiguracionCasosDeUso` |
| Módulo 11 del CUIT; rango de `Coordenadas` | `Documento`, `Coordenadas` |
| La cantidad pendiente no se persiste | `NecesidadJpa` (solo requerida, comprometida y recibida) |
| Matchmaking a las 3:00 | `TareasProgramadas` |
| `$set` + `$push` con `$slice`, 300 posiciones | `RepositoriosMongo`, `Ruta.MAX_RECORRIDO` |
| Índice único parcial | `IndicesMongo` |
| Validación de las posiciones GPS | `justificaciones.md`, entrega 3 |
| Outbox: tope de 30 s y sin límite de intentos | `MensajeSaliente`, `justificaciones.md` |
| n8n como "best effort" | `DifusorN8n` |
| Rate limiting por IP | `PoliticaLimite`, `FiltroLimiteSolicitudes` |
| JWT con RSA; 8 h de usuario y 15 min de servicio | `JwtEmisorTokens`, `application.yml` de Autenticación |
| Login con Google por OpenID Connect | `FlujoLoginSocial` |
| `/graphql` solo para administración | `ConfiguracionLogistica` |
| Ocho alertas | `infraestructura-local/observabilidad/prometheus/alertas.yml` |
| Vigilante | `scripts/vigilante.sh` |
| Cuentas importadas con enlace de activación | `justificaciones.md`, decisión 8 |
