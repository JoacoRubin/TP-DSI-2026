#!/usr/bin/env bash
# =============================================================================
#  Prueba del vigilante en un sandbox, sin tocar DonaTrack.
#  Uso: ./scripts/pruebas/probar-vigilante.sh [sh|ps1|todos]   (por defecto: todos; ~3 min cada uno)
#  Copia el vigilante y sus funciones comunes sin cambios a una carpeta temporal y los corre contra
#  componentes falsos: uno que arranca y muere (un jar inexistente) y un health check servido por Python.
#  La versión .ps1 sólo se prueba en Windows.
# =============================================================================
set -uo pipefail
ORIGEN="$(cd "$(dirname "$0")/.." && pwd)"
source "$ORIGEN/comun.sh"
PY="$(command -v py >/dev/null 2>&1 && echo "py -3" || echo python3)"
CUAL="${1:-todos}"
FALLAS=0

sandbox() { # tipo -> crea el sandbox y devuelve su ruta
  local s; s="$(mktemp -d)"
  mkdir -p "$s/scripts" "$s/logs/pids" "$s/salud/actuator"
  cp "$ORIGEN/vigilante.$1" "$ORIGEN/comun.$1" "$s/scripts/"
  echo '{"status":"UP"}' > "$s/salud/actuator/health"
  echo "$s"
}

vigilar() { # tipo sandbox segundos: corre el vigilante con intervalo de 2 s y ventana base de 1 min
  if [[ $1 == sh ]]; then
    (cd "$2" && INTERVALO=2 VENTANA_MIN=1 MAX_REINICIOS=5 timeout "$3" bash scripts/vigilante.sh >/dev/null 2>&1)
  else
    timeout "$3" powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$(cygpath -w "$2/scripts/vigilante.ps1")" \
      -Intervalo 2 -VentanaMin 1 -MaxReinicios 5 >/dev/null 2>&1
  fi
}

# PowerShell tarda varios segundos en arrancar: antes de provocar la falla hay que esperar a que el
# vigilante haya hecho su chequeo inicial (si no, el componente ya está caído al empezar y le toca gracia).
esperar_inicio() { # sandbox
  for _ in $(seq 1 60); do grep -q 'Vigilante iniciado' "$1/logs/vigilante.json" 2>/dev/null && return 0; sleep 0.5; done
  return 1
}

veredicto() { # descripción condición
  if eval "$2"; then echo "OK    $1"; else echo "FALLA $1"; FALLAS=$((FALLAS + 1)); fi
}

probar() { # tipo
  local t=$1 S relanzados servidor winpid vigilante
  echo "--- vigilante.$t"

  # H4: con la gracia real (proporción 120 s / 10 min) el freno anti-bucle tiene que alcanzarse.
  S="$(sandbox "$t")"
  printf 'nombre,jar,puerto,espera\nroto,no-existe.jar,18999,12\n' > "$S/scripts/componentes.csv"
  vigilar "$t" "$S" 150
  relanzados=$(grep -c relanzado "$S/logs/vigilante.json")
  veredicto "un servicio que muere al arrancar se abandona (relanzado $relanzados veces)" \
    "grep -q 'NO se reintenta' '$S/logs/vigilante.json'"
  veredicto "y se abandona tras MAX_REINICIOS relanzamientos, no antes" "(( relanzados == 5 ))"

  # H13: un componente que ya respondía al iniciar el vigilante se vigila desde el primer ciclo.
  S="$(sandbox "$t")"
  printf 'nombre,jar,puerto,espera\nsano,no-existe.jar,18998,90\n' > "$S/scripts/componentes.csv"
  $PY -m http.server 18998 --bind 127.0.0.1 --directory "$S/salud" >/dev/null 2>&1 &
  servidor=$!; winpid="$(pid_windows "$servidor")"
  for _ in $(seq 1 20); do salud_ok "http://localhost:18998/actuator/health" && break; sleep 0.5; done
  echo "$winpid" > "$S/logs/pids/sano.pid"
  vigilar "$t" "$S" 45 &
  vigilante=$!
  esperar_inicio "$S"; sleep 2
  matar_pid "$winpid"; kill "$servidor" 2>/dev/null
  wait "$vigilante"
  veredicto "una caída en los primeros segundos se detecta sin esperar la gracia de 90 s" \
    "grep -q 'Reiniciando sano' '$S/logs/vigilante.json'"

  # Apagado: sin logs/pids/vigilante.pid (lo borra detener) el vigilante termina y no relanza nada.
  S="$(sandbox "$t")"
  printf 'nombre,jar,puerto,espera\nroto,no-existe.jar,18999,5\n' > "$S/scripts/componentes.csv"
  vigilar "$t" "$S" 30 &
  vigilante=$!
  esperar_inicio "$S"; rm -f "$S/logs/pids/vigilante.pid"
  wait "$vigilante"
  veredicto "si DonaTrack se está apagando, el vigilante se detiene sin relanzar" \
    "grep -q 'se está apagando' '$S/logs/vigilante.json' && ! grep -q 'relanzado' '$S/logs/vigilante.json'"
}

[[ $CUAL == sh || $CUAL == todos ]] && probar sh
[[ ($CUAL == ps1 || $CUAL == todos) ]] && { es_windows && probar ps1 || echo "--- vigilante.ps1: se omite (no es Windows)"; }

echo; (( FALLAS == 0 )) && echo "Vigilante: todo OK" || echo "Vigilante: $FALLAS fallas"
exit $(( FALLAS > 0 ))
