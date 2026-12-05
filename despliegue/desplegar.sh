#!/usr/bin/env bash
# =============================================================================
#  DonaTrack - despliegue en una VM Linux con Docker (Entrega 6, req. 1)
#
#  Uso (desde cualquier carpeta):  ./despliegue/desplegar.sh
#  - La primera vez genera despliegue/.env con la IP pública de la VM y secretos aleatorios.
#  - Construye la imagen (5-15 min la primera vez) y levanta todo con docker compose.
#  - Para actualizar después de un "git pull": volver a correrlo. Los datos se conservan.
# =============================================================================
set -euo pipefail
cd "$(dirname "$0")/.."
ENV_FILE=despliegue/.env

if ! docker info >/dev/null 2>&1; then
  echo "Docker no responde. ¿Está instalado y tu usuario está en el grupo docker? (ver despliegue/README.md, paso 3)" >&2
  exit 1
fi

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Generando $ENV_FILE ..."
  IP=$(curl -fs4 --max-time 10 https://api.ipify.org || true)
  if [[ ! "$IP" =~ ^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
    echo "No pude detectar la IP pública. Copiá despliegue/.env.ejemplo a $ENV_FILE y completá DOMINIO." >&2
    exit 1
  fi
  secreto() { head -c 24 /dev/urandom | od -An -tx1 | tr -d ' \n'; }
  cat > "$ENV_FILE" <<EOF
# Generado por desplegar.sh el $(date -u +%Y-%m-%d). NO subir al repositorio.
DOMINIO=${IP//./-}.sslip.io
COOKIE_SEGURA=true
SECRETO_DONACIONES=$(secreto)
SECRETO_LOGISTICA=$(secreto)
SECRETO_INCENTIVOS=$(secreto)
SECRETO_FRONT=$(secreto)
TOKEN_CALLBACK=$(secreto)
EMAIL_MODO=simulado
TWILIO_MODO=simulado
EOF
  chmod 600 "$ENV_FILE"
fi
DOMINIO=$(grep -E '^DOMINIO=' "$ENV_FILE" | cut -d= -f2-)

echo "Construyendo la imagen (la primera vez tarda varios minutos)..."
docker build -t donatrack/app:latest -f despliegue/Dockerfile .

echo "Levantando los contenedores..."
docker compose -f despliegue/docker-compose.yml up -d --remove-orphans

echo "Esperando a que el sitio responda (hasta 8 min: los servicios arrancan en orden)..."
for _ in $(seq 1 96); do
  # --resolve: se prueba contra el Caddy de esta misma VM (no todas las nubes permiten que una VM
  # se conecte a su propia IP pública). -k: el certificado puede estar emitiéndose todavía.
  if curl -fsk --max-time 5 -o /dev/null --resolve "$DOMINIO:443:127.0.0.1" "https://$DOMINIO/"; then
    echo
    echo "DonaTrack está en línea:  https://$DOMINIO"
    echo "Cuentas de demostración con clave Demo1234!  (ej. admin@donatrack.org)"
    exit 0
  fi
  sleep 5
done

echo "El sitio todavía no responde. Estado de los contenedores:" >&2
docker compose -f despliegue/docker-compose.yml ps >&2
echo "Ver logs:  docker compose -f despliegue/docker-compose.yml logs --tail 100 <servicio>" >&2
exit 1
