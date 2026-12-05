# =============================================================================
#  DonaTrack - imagen única para la nube (Entrega 6, req. 1)
#
#  Una sola imagen con los 8 JAR; cada contenedor elige cuál corre con la variable COMPONENTE.
#  Se construye UNA vez (los módulos comparten plataforma/*) en vez de 8 builds de Maven.
#
#    docker build -t donatrack/app:latest -f despliegue/Dockerfile .     (desde la raíz del repo)
# =============================================================================

# ---- Etapa 1: compilar todos los módulos -----------------------------------
# JDK 21: con 23+ el broker Artemis no arranca (ver maven-enforcer-plugin en el pom raíz).
FROM maven:3.9.9-eclipse-temurin-21 AS compilacion
WORKDIR /src
COPY . .
# La caché de ~/.m2 sobrevive entre builds: recompilar tras un "git pull" tarda mucho menos.
RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -B -DskipTests package \
 && mkdir /jars \
 && cp infraestructura-local/broker/target/broker-1.0.0-SNAPSHOT.jar                  /jars/broker.jar \
 && cp servicios/autenticacion/target/servicio-autenticacion-1.0.0-SNAPSHOT.jar       /jars/autenticacion.jar \
 && cp servicios/notificaciones/target/servicio-notificaciones-1.0.0-SNAPSHOT.jar     /jars/notificaciones.jar \
 && cp servicios/donaciones/target/servicio-donaciones-1.0.0-SNAPSHOT.jar             /jars/donaciones.jar \
 && cp servicios/logistica/target/servicio-logistica-1.0.0-SNAPSHOT.jar               /jars/logistica.jar \
 && cp servicios/incentivos/target/servicio-incentivos-1.0.0-SNAPSHOT.jar             /jars/incentivos.jar \
 && cp externos/planificador-rutas/target/planificador-rutas-1.0.0-SNAPSHOT.jar       /jars/planificador.jar \
 && cp front/target/front-1.0.0-SNAPSHOT.jar                                          /jars/front.jar

# ---- Etapa 2: imagen de ejecución (sólo JRE) -------------------------------
FROM eclipse-temurin:21-jre
# curl: lo usan los healthchecks de docker-compose (/actuator/health).
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --create-home --home-dir /app donatrack
WORKDIR /app
COPY --from=compilacion /jars/ /app/
# Los servicios escriben en rutas relativas: ./data (H2, fotos, claves RSA, broker) y ./logs (JSON ECS).
RUN mkdir -p /app/data /app/logs && chown -R donatrack:donatrack /app
USER donatrack

ENV COMPONENTE=front \
    JAVA_OPTS="-Xmx320m -XX:+UseSerialGC -Duser.timezone=America/Argentina/Buenos_Aires"
# exec: java pasa a ser el PID 1 y recibe el SIGTERM de "docker compose stop" (apagado ordenado).
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/${COMPONENTE}.jar"]
