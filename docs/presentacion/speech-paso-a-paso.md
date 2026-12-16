# DonaTrack — Speech paso a paso, siguiendo el HTML

Este es el speech completo, cortado según lo que muestra [`donatrack-de-punta-a-punta.html`](donatrack-de-punta-a-punta.html) en cada toque de flecha. Son **67 pasos** con → (o el clicker). Es la versión larga: unos **5 minutos por integrante**. El bloque 3 lo cuentan dos personas: **3A, dominio** (pasos 21 a 28, unos 5 minutos) y **3B, patrones** (pasos 29 a 39, unos 11 minutos).

## Cómo leerlo

- **→ N · Título** es lo que aparece en pantalla al tocar la flecha. N es el número de paso desde el principio.
- El texto entre comillas es lo que se dice.
- Lo que está en *cursiva* **no está en pantalla**: es el dato técnico o el concepto de la cursada que agrega quien habla.
- Entre [corchetes] va lo que hay que hacer en la pantalla interactiva.
- 📚 marca la frase que ata la decisión al **material de la cursada** (carpeta *Diseño*). Al final hay un mapa con de qué apunte sale cada una.

Cada decisión se cuenta siempre con la misma forma:

> **Problema → evaluamos A, B y C → elegimos A porque… → B no, porque… → C no, porque… → lo que cedemos es… → qué atributo de la ISO 25010 cuida → con qué test lo probamos.**

Es lo que pide la cátedra con las **leyes de la arquitectura**: *todo es un trade-off, el porqué es más importante que el cómo, y las decisiones no son binarias*. En pantalla, el "Qué evaluamos" muestra la lista corta; ustedes ponen el motivo.

Al final de cada bloque hay una tabla **"Si preguntan ¿por qué no…?"**, con las comparaciones de reserva.

Las comparaciones salen de [`docs/justificaciones.md`](../justificaciones.md), del código y de los apuntes. Las que **no** salen de ninguno de esos lugares van marcadas **(nuevo)**: son argumentos razonables, pero confirmen entre ustedes que los comparten antes de decirlos.

---

## Integrante 1 — Problema y calidad (pasos 1 a 7)

**→ 1 · Lo que se dona tiene que llegar, y se tiene que saber.**
> "Buenas, profe. Somos el grupo de DonaTrack. Le vamos a contar no solo qué hicimos, sino por qué lo diseñamos así y qué descartamos en cada decisión. Cada uno de nosotros toma una parte del sistema, la ata a un tema de la materia y responde la pregunta de discusión de la entrega que le tocó.
>
> El objetivo del enunciado entra en una línea: mejorar la distribución de lo donado y fortalecer la confianza de donantes y entidades. Son dos objetivos distintos, y los dos pesaron en el diseño: el primero es un problema de **asignación**, y el segundo, de **trazabilidad**."

**→ 2 · El cruce se hace a mano**
> "Hoy una ONG recibe ropa, alimentos, muebles y útiles, de personas y de empresas. Del otro lado hay comedores, escuelas y merenderos que necesitan cosas concretas, a veces una sola vez y a veces todos los meses. Entre unos y otros hay una planilla, y nadie sabe bien quién recibe qué. *Con una planilla no hay forma de saber qué entidad viene recibiendo poco, ni de avisarle a nadie que lo suyo llegó.*"

**→ 3 · Todo entra por Medrano o por Mozart**
> "Todo entra por dos sedes de la UTN FRBA, *Medrano 951 y el Campus Mozart 2300*. Ahí se registra, se separa por tipo y espera a la entidad que más lo necesita. *Una sola carga de un donante puede convertirse en varias donaciones, porque no se puede asignar 'una caja de cosas': eso lo va a explicar [Integrante 3A].*
>
> *En la otra pantalla está la portada: ese remito es una entrega de los datos de prueba, cuarenta paquetes de arroz para el merendero Los Pibitos, con la foto y el recorrido completo.*"

**→ 4 · El donante tiene que ver dónde terminó**
> "Y esto es lo que más nos importó: el donante tiene que ver dónde terminó lo que dio. *Por eso el circuito no termina cuando sale el camión, sino cuando la entidad confirma la recepción con una foto. Y cada cambio de estado queda registrado con quién, cuándo y por qué.* Si esa vuelta no existe, la gente deja de donar. Por eso, para nosotros, la confianza fue un requisito de diseño y no un adorno."

**→ 5 · Antes del código, los atributos de calidad**
> "📚 *Pressman define el diseño como el lugar donde se unen los requerimientos de los interesados, las necesidades del negocio y las consideraciones técnicas.* Por eso, antes de escribir una línea de código, elegimos un modelo de calidad.
>
> Evaluamos los tres que vimos en la cursada. 📚 **FURPS**, de Hewlett-Packard, mira funcionalidad, usabilidad, confiabilidad, rendimiento y mantenibilidad. **Las ocho dimensiones de Garvin** miran la calidad desde el producto como algo que se compra. Y la **ISO/IEC 25010**, que reemplaza a la 9126. Nos quedamos con la ISO por dos motivos. Es el estándar vigente, de la familia SQuaRE. Y separa dos dimensiones que FURPS y Garvin no separan: la **calidad del producto**, con ocho características, y la **calidad de uso**, que mide si la persona logra lo que vino a hacer. 📚 *Como dice el apunte: un sistema puede ser técnicamente correcto, pero si el usuario no puede usarlo bien, no es de calidad.*
>
> De las ocho características elegimos cuatro, y cada una sale del enunciado.
> - **Fiabilidad**: una donación perdida o duplicada rompe la confianza, que es el segundo objetivo.
> - **Seguridad**: manejamos DNI, direcciones y teléfonos, así que entra la Ley 25.326 de datos personales.
> - **Mantenibilidad**: el enunciado pide textualmente poder sumar algoritmos de asignación y canales de notificación.
> - **Usabilidad**: los usuarios son ONGs, escuelas y donantes con cualquier celular y cualquier conexión.
>
> *¿Por qué no las ocho? Porque si todo es prioridad, nada lo es. La adecuación funcional, la eficiencia, la compatibilidad y la portabilidad las cumplimos, pero cuando dos opciones empataban, no fueron las que desempataron.*"

**→ 6 · Diseñar es convertir requerimientos en decisiones.**
> "Esos cuatro atributos, sumados a lo que fija el enunciado, se volvieron **impulsores de arquitectura**. Cada decisión que le vamos a mostrar tiene la misma estructura: un problema, alternativas que evaluamos, una elegida, lo que cedemos y cómo lo probamos. Y cada uno va a cerrar diciendo qué atributo de calidad cuida su parte, así puede seguir el hilo de punta a punta."

**→ 7 · ¿Microservicios? Sólo si el problema los pide.**
> "La primera gran decisión fue justamente el estilo de arquitectura. Somos un equipo chico, la demo corre en una notebook y la consistencia entre servicios cuesta caro. Cómo elegimos se lo cuenta [Integrante 2]."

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
> "Gracias. 📚 *En la materia vimos las leyes de la arquitectura: todo es un trade-off, el porqué importa más que el cómo, y las decisiones no son binarias.* Con eso en la cabeza elegimos el estilo: comparando candidatos contra los impulsores que contó [Integrante 1]."

**→ 9 · El enunciado ya fija la forma**
> "El enunciado ya fija bastante: los servicios de Donaciones, Logística, Incentivos, Notificaciones y Autenticación; que las notificaciones vayan por cola para aguantar picos y caídas; y que Logística sea documental. *Eso son restricciones, no decisiones nuestras. Lo que sí decidimos fue el grano: qué tan grande es cada servicio, cómo se hablan y qué pasa cuando uno se cae.*"

**→ 10 · Cinco estilos sobre la mesa**
> "Pusimos cinco estilos sobre la mesa.
>
> El **monolito en capas** era lo más simple de construir. Pero tiene una sola base, y el enunciado pide una documental para Logística y una relacional para el resto. *📚 Además, como vimos en el caso del parcial, escalar un monolito tiene techo: más hardware mejora el rendimiento a corto plazo, pero el despliegue sigue acoplado.*
>
> **Serverless** no corre bien en local, que es donde va la demo, *y tiene límites de tiempo por ejecución que no encajan con importar veinte mil filas* **(nuevo)**.
>
> [Clic en *monolito modular*.] El **monolito modular** fue el que más nos tentó. Es el mejor punto de partida en un proyecto real: módulos bien separados, un solo despliegue. Pero sigue siendo un solo proceso, sin una cola real entre los módulos ni bases separadas, y eso choca con el enunciado.
>
> [Clic en *microservicios*.] En el otro extremo, los **microservicios finos**. 📚 *La cátedra lo dice claro: mejoran el escalado selectivo y el despliegue independiente, pero suman complejidad operativa, latencia de red y consistencia de datos distribuida.* Serían decenas de procesos y transacciones distribuidas, para un equipo de seis que corre todo en una notebook."

**→ 11 · Arquitectura basada en servicios**
> "Nos quedamos con la **arquitectura basada en servicios**, que es el punto medio: seis servicios de grano grueso, uno por área del negocio. Son Donaciones, Logística, Incentivos, Notificaciones, Autenticación y el front, y cada uno tiene su propia base. *Nadie hace un JOIN contra la base de otro: si necesita un dato, lo pide por la API o lo recibe por un evento.* 📚 *Es el 'las decisiones no son binarias': ni monolito ni microservicios.* Lo que cedemos es la simplicidad de un solo proceso.
>
> Por dentro, cada servicio es **hexagonal**. El dominio está en el centro y no importa nada de Spring ni de la base, y alrededor van los adaptadores: web, JPA, Mongo y la cola. Eso nos da **alta cohesión**, porque cada paquete agrupa lo del negocio y no la tecnología. Y **bajo acoplamiento**: cambiar H2 por PostgreSQL es tocar un adaptador, no el dominio. *De hecho, el perfil de PostgreSQL ya existe.*"

**→ 12 · Si hace falta respuesta ya: REST**
> "Después, cómo se hablan. También evaluamos tres opciones.
>
> Cuando alguien espera el resultado, es un **comando** y va por **REST sincrónico**: el front pide, Donaciones da de alta la cuenta en Autenticación, y le pide la entrega a Logística. *En el código es un `RestClient` de Spring detrás de un puerto, así que el caso de uso no sabe que del otro lado hay HTTP.*"

**→ 13 · Si algo ya ocurrió: un evento**
> "Cuando algo ya pasó, como 'el camión salió', es un **hecho** y va por **cola**. *Usamos Artemis con tres colas: las solicitudes de notificación, los eventos de Logística hacia Donaciones y los de Donaciones hacia Incentivos.*
>
> ¿Y por qué no una sola forma para todo? **Todo REST** lo descartamos porque Logística y Donaciones se llamarían en las dos direcciones, y con ese ciclo, si uno cae, el otro se traba. **Todo por eventos** tampoco, porque hay comandos que necesitan respuesta en el momento: *dar de alta una cuenta necesita que Autenticación devuelva el token de activación.*"

**→ 14 · El precio: consistencia eventual**
> "El precio de los eventos es la **consistencia eventual**: por unos segundos, Donaciones puede no saber que el camión salió. Lo aceptamos y lo acotamos. *Los consumidores son idempotentes, porque la cola garantiza que el mensaje llega 'al menos una vez', no 'exactamente una'. Y si los eventos llegan desordenados, Donaciones se pone al día: una recepción confirmada implica que la ruta ya había salido, aunque ese aviso no haya llegado.*"

**→ 15 · El token nunca llega al navegador.**
> "Lo último de mi parte es el front, y acá va la pregunta de discusión de la entrega 5: ¿SSR o SPA?"

**→ 16 · ONGs con cualquier celular y datos sensibles**
> "El contexto decide: escuelas y comedores con celulares de gama baja y conexiones malas, y datos sensibles de por medio."

**→ 17 · Una SPA habla directo con cada servicio**
> "Evaluamos tres opciones.
>
> **Una SPA que habla directo con cada servicio**. El token queda en el navegador, al alcance de cualquier script que se cuele, y los seis servicios quedan expuestos a internet, cada uno con su configuración de CORS. Además, la primera carga es pesada. *📚 Y hay algo más: según OAuth, una SPA es un cliente público, que no puede guardar un secreto y necesita PKCE.*
>
> **Una SPA con un API Gateway** reduce la exposición, porque hay una sola puerta, pero el token sigue en el navegador."

**→ 18 · SSR con un Backend for Frontend**
> "Elegimos **SSR con el patrón Backend for Frontend**. El front es un servidor que arma las páginas y guarda el JWT del usuario en la sesión, así que el navegador nunca ve el token ni los servicios internos: solo tiene una cookie de sesión. Además, el front junta los datos de varios servicios en una sola pantalla. *La primera carga es liviana y es más fácil de hacer accesible. Una SPA tendría sentido para un producto de uso intensivo o sin conexión, y no es nuestro caso.*"

**→ 19 · Mejora progresiva**
> "Lo que cedemos es **interactividad**, y lo compensamos con **mejora progresiva**: todo funciona sin JavaScript, y el mapa en vivo, los avisos y el progreso de la importación se suman encima. *El mapa consulta cada diez segundos y los avisos cada quince, solo con la pestaña visible, para no gastar los datos del celular.* Y la accesibilidad está verificada: contraste AA, foco visible y áreas táctiles de 48 píxeles."

**→ 20 · ISO · Integrante 2**
> "Esta parte cuida dos atributos: la **mantenibilidad**, por la hexagonal, y la **seguridad**, por el BFF. Esa es la estructura del edificio. Lo que vive adentro de cada servicio es el dominio, y ahí aparecen los patrones de diseño. Eso lo cuentan [Integrante 3A] y [Integrante 3B]."

**Si preguntan «¿por qué no…?»**

| Alternativa | Por qué no |
|---|---|
| SOA clásica con un bus (ESB) | 📚 Está entre los estilos de la materia, pero el bus central concentra la lógica de integración. Nosotros usamos colas simples y la lógica queda en cada servicio. **(nuevo)** |
| Un PaaS en vez de una VM con Docker Compose | Son 8 procesos JVM que se hablan por una red interna. El broker JMS va por TCP, que los PaaS gratuitos no exponen entre servicios, y esos planes dan 512 MB por servicio. |
| Un API Gateway implementado | Está diagramado como evolución hacia microservicios (bonus de la entrega 6). Con un solo front, el BFF ya es la única puerta. |
| 12-Factor | 📚 Lo aplicamos donde suma: la configuración va por variables de entorno (*Config*) y la base y el broker son recursos conectables (*Backing services*). El `docker-compose.yml` toma la configuración de variables de entorno. |

---

## Integrante 3A — Dominio (pasos 21 a 28)

La primera mitad del bloque 3: dónde viven las reglas, y el primer patrón, Value Object.

**→ 21 · Las reglas viven en el objeto que las cuida.**
> "Gracias. Mi parte se resume en esa frase, y arranca con la pregunta de discusión de la entrega 1: ¿modelo rico o anémico?"

**→ 22 · ¿Quién impide que una donación "se entregue" sin viajar?**
> "Una donación pasa por siete estados: en depósito, asignada, lista para entregar, en traslado, entregada, entrega fallida y vencida. [Probar un salto inválido en el gráfico.] Si cualquier parte del código puede hacer `setEstado`, tarde o temprano alguien la deja Entregada sin haber pasado por En traslado. Y el donante vería que lo suyo llegó cuando en realidad sigue en el depósito."

**→ 23 · Tres formas de ubicar las reglas**
> "Evaluamos tres lugares para poner las reglas.
>
> **Modelo anémico**: las entidades son bolsas de getters y setters, y las reglas quedan repartidas en services, controllers y validadores. Cualquiera puede hacer `setEstado`.
>
> **Transaction Script**: un procedimiento por caso de uso. Es simple, pero si dos casos de uso necesitan la misma regla, la regla termina duplicada, y algún día las copias divergen.
>
> **Modelo rico**: cada regla vive dentro del objeto que la cuida."

**→ 24 · Rico, porque las reglas se cruzan**
> "Elegimos el **modelo rico**, porque en DonaTrack las reglas son muchas y se cruzan: la segmentación, las transiciones de estado, las necesidades que se cubren en partes y las misiones encadenadas. *Por ejemplo, confirmar una asignación tiene que cambiar el estado de la donación y además reservar cantidad en la necesidad, para que otra donación no la sobrecubra. Son dos objetos con reglas, coordinados por un caso de uso.*
>
> Lo que cedemos es tener dos modelos, el de dominio y el de JPA, y mapear entre ellos. Es mecánico, y a cambio el dominio no tiene ni una anotación de base de datos. *Y no es dogma: para el ABM de camiones usamos algo simple, porque ahí no hay reglas. La riqueza se invierte donde está la complejidad.*"

**→ 25 · Un CUIT inválido no puede existir**
> "El primer patrón es el **Value Object**. El problema es que el enunciado pide validar CUIT y DNI, y los datos entran por dos lados: el formulario y la importación de un CSV histórico de veinte mil filas.
>
> Evaluamos tres opciones. **Un String que se valida en el controller**: la importación entra por otro lado y se saltea la validación. **Anotaciones de Bean Validation**: validan en el borde, cuando llega el pedido, no en el dominio, así que un objeto construido por otro camino puede ser inválido. Elegimos un **Value Object**: `Documento` es un record de Java que valida en su constructor y no cambia nunca.
>
> *El CUIT se valida con módulo 11: cada dígito se multiplica por 5, 4, 3, 2, 7, 6, 5, 4, 3, 2, y el dígito verificador tiene que cerrar la cuenta.* [Cambiar un número y mostrar cómo falla.]
>
> La consecuencia es que **un CUIT inválido directamente no puede existir** en el sistema: no hay que acordarse de validarlo. *Y no es el único: `Direccion`, `Coordenadas`, que rechaza latitudes fuera de rango, `MediosContacto`, `Posicion` y `PesosSemanticos`, que exige que los pesos del algoritmo sumen exactamente 1, son todos Value Objects.* Aporta **fiabilidad**, porque los datos inválidos no entran, y **mantenibilidad**, porque la regla está en un solo lugar. Lo prueba `DocumentoTest`."

**→ 26 · Una carga, varias donaciones**
> "*Un caso de servicio de dominio:* `Segmentador`. *Es una operación que no pertenece a una sola entidad:* separa una carga por subcategoría, unidad, vencimiento y estado de uso. Fideos que vencen en enero no viajan con los de marzo, y camperas nuevas no se mezclan con usadas. *Si mezclara kilos con paquetes, el cálculo de cobertura del algoritmo no tendría sentido.*"

**→ 27 · Probado sin Spring ni base**
> "Todo esto se prueba sin levantar Spring ni una base. `SegmentadorTest` usa los ejemplos del propio enunciado, la de Arcos Plateados y la planta de pastas, y `DonacionEstadosTest` recorre las transiciones. Corren en milisegundos."

**→ 28 · Pregunta de la entrega 1**
> "Así que, a la pregunta de la entrega 1, en DonaTrack el modelo rico es una inversión necesaria, no sobreingeniería. Con un anémico, cualquier controlador podría dejar una donación entregada sin viajar.
>
> Esta parte cuida la **fiabilidad**: un dato inválido no entra al sistema y ninguna donación salta de estado. Sobre ese dominio aplicamos los patrones del primer parcial, y eso lo cuenta [Integrante 3B]."

**Si se traba:** "rico, porque las reglas se cruzan; Value Object, porque un CUIT inválido no puede existir", y dar el pie.

---

## Integrante 3B — Patrones (pasos 29 a 39)

Este es el bloque central de la materia: va con tiempo. Para cada patrón, el orden es siempre el mismo: **problema del enunciado → qué dice el apunte → cómo lo aplicamos, con las clases reales → qué descartamos → qué aporta a la ISO 25010 → con qué test lo probamos.**

**→ 29 · Cada patrón, por el problema que resuelve.**
> "Gracias. Con los patrones del primer parcial hicimos lo mismo. No salimos a 'usar patrones': buscamos el lugar donde el cambio iba a doler y ahí pusimos la costura. 📚 *Y para cada uno dijimos qué atributo de la 25010 aporta, como pide la cátedra.*"

**→ 30 · Mañana van a pedir otro criterio**
> "El segundo patrón es **Strategy**. El problema: el enunciado define dos algoritmos para decidir a qué entidad va una donación, y pide textualmente contemplar la incorporación de algoritmos nuevos. Si el criterio está metido adentro del motor, cada pedido nuevo es una cirugía."

**→ 31 · Tres patrones posibles**
> "Evaluamos tres opciones.
>
> **Un switch en el motor**: cada algoritmo nuevo es un `case` más, y tocás código que ya andaba y estaba probado.
>
> **Template Method**: el motor sería una clase abstracta con un paso 'puntuar' que redefine cada subclase. Pero así el algoritmo queda fijado por herencia en tiempo de compilación, y cambiar de algoritmo sería cambiar de motor.
>
> Elegimos **Strategy**. 📚 *El apunte lo define como una familia de algoritmos, encapsulados e intercambiables en tiempo de ejecución, y dice que se usa cuando hay muchas variantes de un algoritmo y para evitar condicionales.* Es exactamente nuestro caso."

**→ 32 · Mismo motor, otra estrategia**
> "Así está armado. La interfaz es `AlgoritmoMatchmaking`, con un método, `puntuar(donación, necesidad, contexto)`, que devuelve un puntaje. Las estrategias concretas son dos.
>
> **`CompatibilidadSemantica`** suma tres factores con pesos: el parecido de texto entre el bien y la necesidad, medido con la distancia de Levenshtein; cuánto cubre del volumen pendiente, castigando el desperdicio; y el tipo de necesidad. *Los pesos son 0,4, 0,4 y 0,2, y la administración los puede cambiar.*
>
> **`PrioridadSubAtendidos`** sube a la entidad que menos recibió en el último trimestre: *el puntaje es uno sobre uno más k por la cantidad de donaciones recibidas.*
>
> El contexto es `MotorMatchmaking`. [Alternar los dos algoritmos en pantalla.] *Un detalle que no se ve: el motor recibe la lista de todas las estrategias y las corre a todas. Arma un top 10 por algoritmo y marca como 'coincidencias' las necesidades que aparecen en todos los rankings, que son las recomendaciones más sólidas. La administración ve las dos miradas y decide.*"

**→ 33 · Sumar un algoritmo es sumar una clase**
> "Sumar un tercer algoritmo es escribir una clase que implemente `AlgoritmoMatchmaking`, y el motor no se toca. Es el **principio abierto-cerrado**: abierto a extensión, cerrado a modificación.
>
> Usamos el mismo patrón en dos lugares más.
> - **`CanalNotificacion`**, con `CanalSimulado`, `CanalEmailSmtp` y `CanalTwilio` para SMS y WhatsApp. *Qué canal se usa lo decide la configuración al arrancar: en local, el simulado; con credenciales, el real.* Pasar de simulado a real es configuración, no código.
> - **`TipoMision`**, en Incentivos: *es un enum donde cada misión implementa su propio cálculo de progreso. Racha, completitud, hábil donador y donaciones exitosas son estrategias, con una sintaxis más compacta.*
>
> 📚 *Según el apunte, Strategy aporta mantenibilidad, porque se agregan o cambian algoritmos sin afectar a los clientes, y reusabilidad.* Lo prueban `AlgoritmosMatchmakingTest`, con los valores de las fórmulas, y `MotorMatchmakingTest`."

**→ 34 · Pregunta de la entrega 2**
> "Y la pregunta de discusión de la entrega 2: ¿asignar en tiempo real o en un batch asincrónico?
>
> En tiempo real, cada carga dispararía el cálculo contra todas las necesidades, y el resultado cambia apenas se confirma otra asignación. Además, el segundo algoritmo depende de lo que recibió cada entidad en el trimestre, y competiría por la base con los usuarios en hora pico. Y como la confirmación final siempre la da una persona, la latencia de segundos no aporta nada.
>
> Elegimos **batch**: un cron lo corre a las 3 de la mañana, hora de Buenos Aires. Y la administración también lo puede ejecutar a demanda: *responde enseguida y procesa en segundo plano, que es el patrón Asynchronous Request-Reply.*"

**→ 35 · Lo común arriba, lo que cambia abajo**
> "El tercer patrón es **Template Method**. El problema: una entidad puede pedir sesenta frazadas una sola vez, que es una necesidad extraordinaria, o cuarenta latas de leche por mes, que es recurrente. Las dos se comprometen, se liberan, dicen cuánto falta y si admiten donaciones. Lo único distinto es cómo cuentan lo recibido: la extraordinaria acumula todo, y la recurrente solo cuenta lo de su período.
>
> Evaluamos tres opciones.
> - **Un if por tipo**: una sola clase con un campo tipo, donde cada regla pregunta '¿sos recurrente?'. Deja campos nulos y repite el mismo if en cada regla.
> - **Una Strategy de conteo**: le inyectás a la necesidad un objeto que sabe contar. Pero una necesidad nunca cambia de tipo, así que es flexibilidad que nadie usa.
> - **Template Method**: 📚 *el apunte dice que se usa cuando hay un flujo fijo con variaciones en pasos específicos, para evitar duplicación.* Es exactamente esto.
>
> Así está armado. `Necesidad` es abstracta y tiene los métodos plantilla: `cantidadPendiente`, que es lo requerido menos lo recibido menos lo comprometido; `admiteDonaciones`; y `registrarRecepcion`, que primero libera lo comprometido y después acumula. Y deja abstractos dos pasos, que es lo que cambia: `cantidadRecibida` y `acumularRecepcion`. `NecesidadExtraordinaria` y `NecesidadRecurrente` redefinen solo esos dos. [Mover el mes en pantalla: la extraordinaria no cambia y la recurrente vuelve a pedir.]
>
> 📚 *Según el apunte, aporta mantenibilidad, porque se agregan variantes sin tocar el esqueleto; reusabilidad, porque las subclases aprovechan la lógica común; y fiabilidad, porque el proceso siempre sigue un flujo válido.* Lo prueba `NecesidadTest`."

**→ 36 · El dominio no sabe dónde se guarda**
> "El cuarto es **Repository**, con **puertos y adaptadores**. El problema: si el dominio sabe de JPA, cada test necesita una base, y cambiar de base es reescribir reglas.
>
> Evaluamos tres opciones.
> - **Active Record**: la entidad se guarda sola, con `donacion.save()`. Es cómodo, pero ata el dominio a JPA.
> - **JPA directo en el caso de uso**: el caso de uso usa el `EntityManager`, y cada test necesita levantar una base.
> - **Repository como puerto**: el dominio declara lo que necesita, la interfaz `DonacionRepositorio`, y la infraestructura lo implementa.
>
> [Elegir otro adaptador en pantalla.] En producción el adaptador es JPA, en Logística es Mongo y en los tests es una lista en memoria, y las reglas son exactamente el mismo código. *El adaptador es, en el fondo, el patrón Adapter del apunte: traduce entre lo que pide el dominio y la tecnología. 📚 Aporta compatibilidad y portabilidad.* *¿Y quién decide qué adaptador va en cada puerto? Un solo lugar, la Composition Root: `ConfiguracionCasosDeUso` arma todo el grafo de objetos.*"

**→ 37 · Las transiciones válidas, en un solo lugar**
> "Y acá viene la comparación más fina del bloque: los estados de la donación.
>
> 📚 *El apunte dice que State se usa cuando un objeto puede estar en distintos estados y sus operaciones válidas dependen del estado actual, y para evitar condicionales gigantes.* A primera vista, es nuestro caso, así que lo evaluamos en serio.
>
> Evaluamos tres opciones.
> - **`setEstado` libre**: nadie valida el salto. Descartado de entrada.
> - **El State de GoF**: siete clases, una por estado, cada una con su comportamiento, y la donación delega en el estado actual. Conviene cuando **cada estado se comporta distinto**. Pero en DonaTrack, lo único que cambia de un estado a otro es **a qué estados se puede pasar**. Eso es una tabla, no comportamiento. Siete clases para una tabla es sobrediseño.
> - **Un enum con las transiciones declaradas**: `EstadoDonacion.siguientes()` dice a dónde puede ir cada estado. *Por ejemplo, de en traslado solo se puede ir a entregada o a entrega fallida, y de entrega fallida se puede reintentar.*
>
> Elegimos el enum. Evita los condicionales repartidos igual que State, porque la tabla está en un solo lugar. `Donacion` la consulta antes de cambiar y, si el salto no vale, lo rechaza con un mensaje claro. [Clic en un estado gris: se ve el rechazo.] Si vale, deja un `CambioEstado` en el historial con quién, cuándo y por qué: esa es la trazabilidad que ve el donante.
>
> *Si mañana un estado necesitara comportamiento propio, por ejemplo que 'vencida' dispare una devolución, ese sería el momento de migrar a State. Hoy no lo justifica.* Lo prueba `DonacionEstadosTest`, y además cada historial de la demo se valida contra `siguientes()`."

**→ 38 · No le ponemos a la implementación un nombre más fuerte del que tiene.**
> "Por eso, cuando lo nombramos, no le decimos State. Y lo mismo pasa con la creación de personas.
>
> El problema: una persona que se registra por el formulario tiene que dar todos los datos, como edad, género y dirección. Una que viene del CSV histórico trae solo lo mínimo para identificarla y contactarla.
>
> Evaluamos tres opciones.
> - **Un constructor con un flag booleano**, `new PersonaHumana(..., true)`. Ese `true` no dice qué validación se relaja.
> - **Builder**: 📚 *el apunte lo recomienda para construir paso a paso objetos complejos y evitar constructores con muchos parámetros.* Pero un Builder deja armar una persona a medias, y acá las reglas de completitud tienen que cumplirse sí o sí.
> - **Dos fábricas estáticas con nombre**: `PersonaHumana.registrar`, que exige todo, y `PersonaHumana.importada`, que exige lo mínimo. El nombre dice qué reglas aplican.
>
> Elegimos las fábricas con nombre, y somos precisos: **no es un Factory Method**. 📚 *En el Factory Method del apunte, son las subclases las que deciden qué clase instanciar.* Acá no hay subclases ni jerarquía de creadores: son dos constructores con intención. No le ponemos a la implementación un nombre más fuerte del que tiene."

**→ 39 · ISO · Integrante 3B**
> "Todo este bloque cuida la **mantenibilidad**: sumar algoritmos, canales y misiones sin tocar el motor, y cambiar la base sin tocar las reglas.
>
> Y para cerrar: hay dos alternativas que descartamos y que no son teoría, porque estuvieron en nuestro código y las pruebas las hicieron caer. Publicar el mensaje después del commit y buscar antes de insertar. Cómo las reemplazamos lo cuenta [Integrante 4]."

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
> "Gracias. Mi parte arranca donde terminaron [Integrante 3A] y [Integrante 3B]: ese dominio rico hay que guardarlo y hay que integrarlo entre servicios. 📚 *Para guardarlo usamos el artículo de Ambler del segundo parcial sobre cómo pasar de objetos a tablas.*"

**→ 41 · Dos subclases, una sola tabla**
> "La necesidad que contó [Integrante 3B] tiene dos subclases, y 📚 *Ambler presenta cuatro estrategias para mapear herencia*. Las comparamos todas.
>
> **Una tabla por clase**: una tabla padre con lo común y una por subclase. La PK de cada hija es a la vez FK a la padre, así que leer una necesidad exige un JOIN. El matchmaking siempre consulta las dos subclases juntas, así que cada búsqueda pagaría ese JOIN. 📚 *El apunte la recomienda cuando hay mucha superposición entre tipos o cambios de tipo frecuentes, y acá no hay ninguna de las dos cosas.*
>
> **Una tabla por clase concreta**: cada subclase repite las columnas comunes. 📚 *Ambler la evita, porque modificar la superclase obliga a tocar todas las tablas hijas, y si un objeto cambia de rol hay que copiar datos.* *Además, traer todas las necesidades sería un UNION.*
>
> **El esquema genérico por metadatos**: tablas de clases y atributos. Es demasiado para dos subclases.
>
> Elegimos **una tabla por jerarquía, con código de tipo**: una sola tabla `necesidades`, con una columna `tipo` que dice EXTRAORDINARIA o RECURRENTE. 📚 *El apunte la indica para jerarquías simples, poco profundas y sin superposición, y es nuestro caso: una necesidad es extraordinaria o recurrente, nunca las dos.* Sus ventajas son las que necesitábamos: acceso rápido y buen polimorfismo.
>
> Lo que cedemos son columnas vacías: la periodicidad solo la usan las recurrentes. Y el id es un UUID, 📚 *lo que Ambler llama información de sombra: un dato que el objeto necesita para persistirse, no del negocio. Lo genera la aplicación, así que la necesidad ya tiene identidad antes de guardarse.* *Y otra regla de Ambler que aplicamos: no todo atributo se persiste. La cantidad pendiente no tiene columna, porque es calculada.*"

**→ 42 · Una ruta se lee entera, todo el tiempo**
> "Logística es otra historia. El seguimiento pregunta cada diez segundos '¿qué camiones en curso llevan algo mío?', y el GPS escribe una posición tras otra."

**→ 43 · Tres tablas y sus JOIN**
> "En relacional serían ruta, parada y entrega normalizadas en tres tablas, con JOIN en cada lectura, y cada posición del GPS sería una fila más."

**→ 44 · Logística en documentos, el resto relacional**
> "Comparamos tres opciones.
> - **Todo relacional**: el JOIN en cada lectura del seguimiento.
> - **Todo en Mongo**: Donaciones necesita integridad referencial y transacciones, porque confirmar una asignación toca la donación y la necesidad a la vez.
> - **Cada base según la forma del dato**.
>
> Elegimos la tercera. La ruta es un agregado jerárquico, ruta, paradas y entregas, que se lee y se escribe completo, así que en Mongo es un solo documento. La consulta del donante es un campo embebido con índice. *Y el GPS se guarda con un `$set` de la última posición y un `$push` con `$slice`, que conserva las 300 más recientes: es una sola operación atómica en el servidor, sin leer el documento antes.* Donaciones e Incentivos, que tienen relaciones e integridad, van con JPA."

**→ 45 · Sin JOIN ni integridad referencial**
> "Lo que cedemos son los JOIN y la integridad referencial. Por eso la ruta copia lo que necesita, que es el nombre y la dirección del destino. *Si la entidad después se muda, la ruta ya planificada conserva la dirección a la que salió el camión. Y ninguna regla crítica vive en Mongo.*"

**→ 46 · Pregunta de la entrega 4**
> "Así que, a la pregunta de discusión de la entrega 4, NoSQL en Logística es una decisión acertada, por la forma de los datos y de las consultas, no por moda."

**→ 47 · Pregunta de la entrega 3**
> "Y la de la entrega 3: ¿GPS dedicado o app móvil?
>
> *El GPS dedicado suma hardware, instalación y abono de datos para los pocos camiones de una ONG, cuando el chofer ya lleva un celular con unos cinco metros de precisión, que alcanza para ver llegar el camión.* Elegimos la **app**: el chofer reporta desde el navegador con `watchPosition`, sin instalar nada. Lo que cedemos es precisión y depender de la batería.
>
> *Y mitigamos esas debilidades en el diseño. La plataforma valida cada posición: rangos, velocidad máxima y horas futuras. Descarta las que llegan desordenadas, solo acepta posiciones del chofer de ese camión con la ruta en curso, y el front acepta hasta sesenta por minuto por IP. Si mañana compran GPS, el contrato de la API es el mismo.*"

**→ 48 · Quien publica no conoce a quien escucha**
> "Ahora, la integración. ¿Cómo se entera Donaciones de que el camión salió? Con **Observer**, llevado a sistemas distribuidos.
>
> 📚 *El apunte dice que Observer se usa cuando un cambio en un objeto requiere que se actualicen otros, para suscripciones a eventos y para mantener el bajo acoplamiento. Y le atribuye compatibilidad, porque los sistemas trabajan juntos sin estar acoplados.* Acá el sujeto es Logística, que publica 'ruta iniciada' en una cola, y el observador es Donaciones, que la consume cuando puede. El que publica no conoce a quien escucha.
>
> *La alternativa, una llamada REST directa de Logística a Donaciones, era el ciclo que contó [Integrante 2].*
>
> En la tabla está quién le avisa a quién. Con la misma idea, cada donación registrada le llega a Incentivos, que cuenta las misiones del donante. Cuando gana una insignia, Incentivos dispara un flujo de **n8n** por webhook que genera la imagen para difundirla. *Y si n8n se cae, la insignia se otorga igual: la tarjeta es un extra, y un extra nunca puede romper lo principal.*"

**→ 49 · Un mensaje no se pierde porque el broker esté caído**
> "Y acá están los dos descartes que vivimos en carne propia.
>
> El **primer problema** es no perder eventos. Guardar en la base y publicar en la cola son dos operaciones, y no son atómicas.
> - **Publicar después del commit** lo tuvimos: con el broker caído, el usuario recibía un 500 con el cambio ya guardado, y el aviso se perdía.
> - **Una transacción distribuida XA** ata la base a que el broker esté arriba: si el broker cae, nadie puede guardar nada.
> - Elegimos **Transactional Outbox**: el mensaje se guarda en una tabla de la misma base, en la misma transacción que el cambio. Si hay rollback, desaparece con él. Un despachador lo publica cada tres segundos. *Si falla, espera 3, 6, 12 segundos, hasta un tope de 30, y no se rinde nunca. A los veinte intentos deja un ERROR en el log, y Prometheus tiene la alerta `OutboxAtrasado`.*
>
> [Confirmar asignación, apagar el broker y volver a prenderlo: los mensajes esperan y salen.]
>
> El **segundo problema** es no duplicar entregas, porque la cola entrega 'al menos una vez'.
> - **Buscar antes de insertar** también lo tuvimos: un test con ocho avisos simultáneos creaba ocho entregas, porque buscar e insertar no es atómico.
> - **Un candado en memoria** no sirve si hay dos instancias.
> - Elegimos que **la base arbitre**, con un índice único parcial: *solo cuenta las entregas activas, así que si una entrega falló, se puede crear otra para la misma donación.* Ocho avisos, una sola entrega."

**→ 50 · ISO · Integrante 4**
> "Esta parte cuida la **fiabilidad**: ni un mensaje perdido ni una entrega duplicada. Lo prueban `OutboxLogisticaTest` y `CrearEntregaIdempotenteMongoTest`. Y como todo esto mueve datos personales, cómo los protegemos lo cuenta [Integrante 5]."

**Si preguntan «¿por qué no…?»**

| Alternativa | Por qué no |
|---|---|
| Booleanos en vez de código de tipo | 📚 Ambler los sugiere cuando hay combinaciones de tipos, como alguien que es cliente y ejecutivo a la vez. Acá no las hay. |
| Llamar a Logística antes del commit | Si después había rollback, quedaba una entrega huérfana. Por eso el comando también pasa por el outbox. |
| Reintentar el outbox un número fijo de veces | Antes eran 20 intentos con tope de 5 min, y una caída de más de una hora perdía el mensaje para siempre. |
| Un módulo compartido para el outbox | Acoplaría a servicios que no usan JPA y mezclaría tablas de distintos dueños. Por eso está replicado. |
| Outbox atómico en Logística | Necesita transacciones de Mongo, que requieren réplica. Es un límite documentado. |
| Inyección NoSQL en Mongo | 📚 El apunte la nombra dentro de A05. Las consultas se arman con `Criteria` de Spring Data, no con texto concatenado. No hay `BasicQuery` ni `$where`. |

---

## Integrante 5 — Seguridad y privacidad (pasos 51 a 56)

**→ 51 · Lo ajeno no sale del servidor.**
> "Gracias. Para seguridad no improvisamos: tomamos 📚 *el OWASP Top 10 en su versión 2025, el del segundo parcial,* como lista de control. *Usamos la numeración 2025, la del apunte: hay dos categorías nuevas, A03 de cadena de suministro y A10 de manejo de condiciones excepcionales.* Y pasamos contra DonaTrack el ejercicio del parcial 2025, la plataforma de becas, con sus cinco fallas."

**→ 52 · La tabla del parcial 2025**
> "Las recorro de a una.
>
> **Contraseñas en SHA-1 sin salt.** Es A04, fallas criptográficas, que en 2021 era A02. 📚 *El apunte da tres alternativas válidas: bcrypt, Argon2 y PBKDF2.* Elegimos **BCrypt**, porque viene integrado en Spring Security. *El problema de SHA-1 es que es rápido, y eso es justo lo malo para una contraseña: permite probar millones de claves por segundo. BCrypt es lento a propósito y genera un salt distinto por contraseña, así que dos claves iguales no dan el mismo hash.*
>
> **Mensajes distintos si el mail no existe o si la clave está mal.** 📚 *Permite enumerar usuarios, y es A07.* Damos **un solo mensaje genérico**: 'Email o contraseña incorrectos'.
>
> **El id en la URL sin validar al dueño.** Es A01, control de acceso roto, el número uno. Es el rechazo que ve en la otra pantalla: la donante cambió el id para ver una donación ajena. 📚 *Como dice el apunte, la autorización se valida siempre en el backend, y ocultar el botón no alcanza.* Autorizamos en dos niveles: por rol en cada servicio y por dueño del recurso en el caso de uso.
>
> **SQL armado concatenando texto.** Es A05, inyección. Usamos **consultas parametrizadas**, *y además escapamos el `%` y el `_` en las búsquedas, para que nadie arme un comodín.*
>
> **Comentarios sin escapar, o sea XSS.** También es A05. Thymeleaf escapa todo por defecto, y además hay una **política de seguridad de contenido con un nonce por pedido**: aunque un script se cuele, el navegador no lo ejecuta.
>
> Sumamos lo que el parcial no pedía. CSRF en todos los formularios. Fotos validadas por sus primeros bytes y no por la extensión. 📚 *Errores sin stack trace, que es A10, la categoría nueva, y que pide fallar cerrado.* Y **rate limiting**: *diez intentos por minuto por IP en el login, el registro y la activación, que se cortan antes de llegar a Spring Security.*
>
> Y el punto débil, con honestidad: **A03, la otra categoría nueva, la cadena de suministro**. No tenemos análisis automático de dependencias. El próximo paso es OWASP Dependency-Check y un SBOM en el CI."

**→ 53 · Cada uno ve sólo lo suyo del mismo camión**
> "Para la privacidad del seguimiento, el problema es que un mismo camión lleva donaciones de varias personas a varias entidades. Un donante no tiene por qué conocer la dirección de otro comedor.
>
> Evaluamos tres opciones.
> - **Ocultar en el navegador**: los datos viajan igual, y cualquiera los ve abriendo la red del navegador.
> - **Autorizar solo por rol**: Ana es donante y abriría donaciones ajenas cambiando el enlace.
> - **Filtrar en el servidor, por rol y por dueño**: `RutaVista.filtrada` le arma a cada actor solo sus paradas y entregas. *El filtro corre en Logística, así que lo ajeno no viaja ni siquiera entre nuestros servicios.*
>
> [Cambiar de cuenta y mostrar cómo cambia lo que se ve.] Lo prueban `RutaVistaTest` y `AutorizacionPorRolTest`, con sesenta casos: cada rol contra cada sección, y el CSRF obligatorio."

**→ 54 · Dos flujos, según quién pide el token**
> "El segundo tema es **OAuth 2.0**. 📚 *El apunte presenta varios flujos y dice cuál va en cada caso.* Usamos dos.
>
> **Entre servicios** no hay usuario, así que va **client credentials**, 📚 *el flujo máquina a máquina*: cada servicio pide su propio token con su clientId y su secreto. *¿Por qué no una clave fija compartida? Porque no vence, y si se filtra sirve para siempre. El token de servicio vence a los quince minutos.* **(nuevo)**
>
> Para **el login con Google**, el bonus, va **authorization code**. 📚 *Según el apunte, es el flujo de las apps con backend, que pueden guardar el client secret y canjean el código por el back channel.* Nuestro front es exactamente eso. *Una SPA tendría que usar PKCE, porque es un cliente público.* *Implicit y el de contraseña los descartamos, porque el RFC 9700 los da por obsoletos.* 📚 *Los roles son: la persona es la dueña del recurso, Google es el servidor de autorización y nuestro front es el cliente.*
>
> Y una precisión que pide la cátedra: 📚 *OAuth autoriza, no autentica.* *Para saber quién es la persona usamos OpenID Connect, que va montado sobre OAuth, y Spring valida el ID token: la firma, el emisor, la audiencia y el nonce.*
>
> *Nuestros propios tokens son JWT firmados con RSA. Autenticación publica la clave pública y cada servicio valida la firma solo, sin consultarle nada en cada pedido. El token de usuario dura ocho horas.*"

**→ 55 · Lo público se pide, no se supone**
> "Por último, la **Ley 25.326** de datos personales. Cuando alguien gana una insignia, se puede compartir una tarjeta pública con su nombre.
>
> Evaluamos tres opciones.
> - **Opt-out**: se publica hasta que alguien reclama, y la ley pide consentimiento expreso.
> - **Siempre privada**: se pierde el incentivo de compartir, que es parte del enunciado.
> - **Opt-in**: una casilla propia, que viene desmarcada y está separada de los términos.
>
> Elegimos opt-in. *Aceptar el servicio no es aceptar que te publiquen. Y un alta hecha por terceros, como la administración o el CSV, nunca otorga ese permiso.*"

**→ 56 · ISO · Integrante 5**
> "Esta parte cuida la **seguridad**. Que todo esto funcione hay que demostrarlo, no prometerlo, y eso lo cierra [Integrante 6]."

**Si preguntan «¿por qué no…?»**

| Alternativa | Por qué no |
|---|---|
| Mandar una contraseña por mail a las 20.000 cuentas importadas | 📚 El apunte pide un token aleatorio de un solo uso con expiración corta. Además, BCrypt × 20.000 son unos 25 minutos. |
| Argon2 en vez de BCrypt | 📚 Las dos son válidas según el apunte. BCrypt viene integrado en Spring Security. **(nuevo como motivo)** |
| Guardar el JWT en el navegador | Es justo lo que evita el BFF. |
| Rate limiting compartido (Redis o gateway) | Hoy vive en la memoria del front porque hay una sola instancia. Con varias, haría falta compartir el cupo. |
| La numeración 2021 | La tabla muestra las dos: A04 era A02, y A05 era A03. |

---

## Integrante 6 — Validación y cierre (pasos 57 a 67)

**→ 57 · Si no se puede comprobar, no lo afirmamos.**
> "Gracias. Yo les cuento cómo sabemos que todo lo que dijeron mis compañeros es cierto, y qué no hicimos."

**→ 58 · 682 tests en Java, y 14 en JavaScript**
> "Tenemos seiscientos ochenta y dos tests automatizados en Java y catorce en JavaScript, todos en verde. Cada cuadrado de la pantalla es un test real, contado de los reportes de la última corrida."

**→ 59 · 231 en Donaciones**
> "Cómo repartirlos también fue una decisión, y evaluamos tres opciones.
> - **Solo end-to-end**: prueban todo junto, pero son lentos y frágiles, y cuando fallan no dicen qué se rompió.
> - **Solo unitarios con mocks**: son rápidos, pero no prueban la seguridad real ni Mongo.
> - **La pirámide**: la base es el dominio sin Spring, que es lo que más pesa y corre en milisegundos. En el medio, los casos de uso con dobles en memoria. Y arriba, pocos tests de integración con la seguridad real: `DonacionesApiIntegracionTest` *verifica que la API devuelva 401, 403, 422 y 400 donde corresponde.*
>
> Elegimos la pirámide."

**→ 60 · 185 en el front**
> "En el front, que es la capa que más ve el usuario: permisos por rol, CSRF y accesibilidad estática."

**→ 61 · 86 en Logística**
> "Y en Logística, lo que contó [Integrante 4]: los ocho avisos concurrentes, el outbox con el broker caído y el filtro de privacidad."

**→ 62 · Cómo trabajamos**
> "Trabajamos con **TDD**: primero el test que falla, después el código que lo hace pasar. *Para los errores, antes convivían cuatro formatos distintos; los unificamos en Problem Details, el estándar RFC 9457, en castellano y campo por campo, así cualquier cliente los lee igual.* Y un **informe externo** de pruebas exploratorias encontró quince problemas. Los corregimos todos, y cada uno quedó con su test, *para que no vuelva.*"

**→ 63 · Matriz de requisitos y observabilidad**
> "Cada requisito del enunciado está en esta matriz, con la clase que lo implementa y el test que lo prueba.
>
> [Bajar a *Observabilidad*.] Lo que pedía la entrega 6: métricas con Micrometer en Prometheus, trazas en Tempo y logs en Loki, todo en Grafana. *Un mismo `traceId` sigue un pedido del front a Donaciones y a Logística. Hay ocho reglas de alerta, desde un servicio caído a los treinta segundos hasta el outbox atrasado.* 📚 *Es lo que el apunte pide para A09, que en 2025 pasó a llamarse fallas de registro y alerta: logs centralizados y alertas en tiempo real. Y lo que pide la ISO 27001: si no registrás ni alertás, no te enterás.*
>
> Y hay **monitoreo proactivo**: un vigilante revisa cada servicio cada quince segundos, lo reinicia después de tres fallos seguidos y deja de insistir si ya lo reinició cinco veces en poco tiempo, para no entrar en un bucle. *En contenedores, eso lo haría el orquestador; en local lo hace un script.*"

**→ 64 · Pregunta de la entrega 6**
> "La pregunta de la entrega 6: ¿gRPC o GraphQL? Depende del consumidor.
>
> **gRPC** brilla entre servicios, con mucho tráfico y contratos estrictos. *Las posiciones del GPS serían el candidato natural si la flota creciera. Pero nuestras integraciones críticas ya van por cola, y eso gRPC no lo reemplaza.*
>
> **GraphQL** brilla cuando el consumidor es una pantalla que combina filtros. El tablero del admin filtra por estado, sede, fechas, patente o texto, combinados a demanda. *Con REST haría falta un endpoint por combinación o una lista enorme de parámetros* **(nuevo)**.
>
> Por eso pusimos **GraphQL en Logística**: el cliente pide solo los campos que muestra. *Y `/graphql` exige rol de administración, así que no abrimos una puerta nueva para consultar todo.*"

**→ 65 · Límites conocidos**
> "Y cierro con **honestidad técnica**, porque saber qué no hicimos también es diseño.
> - El outbox de Logística no es atómico, porque necesita Mongo con réplica.
> - El planificador de rutas es una simulación, no un optimizador real.
> - El despachador del outbox y el rate limiting viven en la memoria de un proceso: con varias instancias harían falta un bloqueo distribuido y un cupo compartido.
> - El esquema se actualiza solo, lo que sirve en local. En producción corresponden migraciones versionadas.
> - La nube está preparada, con Docker Compose, Caddy y HTTPS, pero en una sola máquina, que es un único punto de falla. *Para la escala de una ONG es aceptable.*
> - Los microservicios del bonus están propuestos, no implementados.
>
> Cada límite tiene escrito su próximo paso."

**→ 66 · ISO · Integrante 6**
> "Las pruebas son la evidencia de los cuatro atributos de calidad: fiabilidad, seguridad, mantenibilidad y usabilidad."

**→ 67 · Diseñar es decidir y poder justificar por qué.**
> "Y como ve en la otra pantalla, los fideos que Ana donó al principio ya llegaron al comedor: es el mismo remito con el que arrancamos.
>
> Empezamos por los atributos de calidad, elegimos la arquitectura comparando cinco estilos, aplicamos patrones solo donde resolvían un problema real, persistimos según la forma de los datos y protegimos todo con el OWASP como guía. En cada decisión hicimos lo mismo: pusimos las alternativas en la mesa, elegimos una y escribimos qué cedíamos. 📚 *Es lo que nos enseñó la materia: todo es un trade-off.* Diseñar es decidir y poder justificar por qué.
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
| 2, 6 | Leyes de la arquitectura: todo es un trade-off, el porqué importa más que el cómo, las decisiones no son binarias | `DDS-Procopio2025/Modelos de parcial 1y2-Demian.pdf` |
| 2 | Monolito contra microservicios, con el trade-off de cada uno; estilos vistos y 12-Factor | `DISEÑO DE SISTEMAS CHOISE .pdf`, `Modelos de parcial 1y2-Demian.pdf` |
| 3 | Strategy, Template Method, State, Observer, Builder, Factory Method, Adapter, Decorator, Singleton, Abstract Factory y Composite: definición, cuándo usar cada uno y aporte a la ISO 25010 | `DDS-Procopio2025/1eParcial - Resumen PatronesPrincipales.pdf`, `RESUMEN 1ER PARCIAL DSI.pdf` |
| 4 | Ambler: las cuatro estrategias de herencia, con ventajas, desventajas y cuándo usar cada una; información de sombra; atributos que no se persisten | `Apunte 2do parcial Diseño de Sistemas.pdf`, `DISEÑO DE SISTEMAS.pdf` (bloque 4) |
| 4 | Observer: cuándo usarlo y su aporte a la compatibilidad | `1eParcial - Resumen PatronesPrincipales.pdf` |
| 5 | OWASP Top 10 2025, sus cambios respecto de 2021 y las mitigaciones | `Apunte 2do parcial Diseño de Sistemas.pdf`, `DISEÑO DE SISTEMAS.pdf` (bloque 1) |
| 5 | El ejercicio de la plataforma de becas | `Segundo parcial DDS 2025 (2).pdf`, `DISEÑO DE SISTEMAS CHOISE .pdf` |
| 5 | OAuth 2.0: roles, flujos, PKCE, state, RFC 9700, OpenID Connect | `Apunte 2do parcial Diseño de Sistemas.pdf`, `DISEÑO DE SISTEMAS.pdf` (bloque 3) |
| 6 | A09 y la ISO 27001 | `Apunte 2do parcial Diseño de Sistemas.pdf`, `2doParcial - Resumen.pdf` |
| 6 | UAT y tipos de prueba | `DISEÑO DE SISTEMAS.pdf` (bloque 5) |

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
