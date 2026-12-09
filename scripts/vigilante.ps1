# =============================================================================
#  DonaTrack - vigilante: monitoreo proactivo con reinicio automático (Entrega 6)
#  Lo lanza iniciar.ps1 en segundo plano. También se puede correr a mano:
#     .\scripts\vigilante.ps1 [-Intervalo 15] [-FallosParaReiniciar 3]
#
#  Política:
#   - Cada $Intervalo s verifica que el proceso exista y que /actuator/health dé 200.
#   - Reinicia si el proceso murió, o tras $FallosParaReiniciar chequeos fallidos seguidos.
#   - Gracia: después de (re)iniciar no evalúa hasta que pase el tiempo de arranque del componente.
#     Lo que ya responde al iniciarse el vigilante no tiene gracia: se vigila desde el primer ciclo.
#   - Freno anti-bucle: $MaxReinicios reinicios en la ventana => deja de reiniciar ese componente y
#     registra ERROR (un error de configuración no se arregla reiniciando). La ventana es de
#     $VentanaMin minutos o más: al menos $MaxReinicios × (gracia + $FallosParaReiniciar chequeos),
#     porque con gracias de 2-4 min una ventana fija de 10 min nunca juntaría los reinicios.
#   - Si falta logs\pids\vigilante.pid (lo borra detener.ps1), DonaTrack se está apagando: termina.
#  Todo queda en logs\vigilante.json (visible en Grafana vía Loki).
# =============================================================================
param(
    [int]$Intervalo = 15,
    [int]$FallosParaReiniciar = 3,
    [int]$MaxReinicios = 5,
    [int]$VentanaMin = 10
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "comun.ps1")

New-Item -ItemType Directory -Force -Path $DirPids | Out-Null
$archivoPid = Join-Path $DirPids "vigilante.pid"
$PID | Set-Content $archivoPid # lo usa detener.ps1 (y la barrera de apagado, más abajo)

$componentes = Get-Componentes
$estado = @{}
foreach ($c in $componentes) {
    $gracia = if (Test-Salud $c.salud) { Get-Date } else { (Get-Date).AddSeconds([int]$c.espera) }
    $ventana = [Math]::Max($VentanaMin * 60, $MaxReinicios * ([int]$c.espera + $Intervalo * $FallosParaReiniciar))
    $estado[$c.nombre] = @{ fallos = 0; reinicios = @(); graciaHasta = $gracia; ventanaSeg = $ventana; abandonado = $false; ajeno = $false }
}
Escribir-LogJson "vigilante" "INFO" "Vigilante iniciado: cada $Intervalo s, reinicio tras $FallosParaReiniciar fallos, máx. $MaxReinicios reinicios en $VentanaMin min (o más, según la gracia de cada componente)"

while ($true) {
    foreach ($c in $componentes) {
        if (-not (Test-Path $archivoPid)) { Escribir-LogJson "vigilante" "INFO" "Vigilante detenido (DonaTrack se está apagando)"; exit 0 }
        $e = $estado[$c.nombre]
        if ($e.abandonado -or (Get-Date) -lt $e.graciaHasta) { continue }

        $vivo = Test-ProcesoVivo (Get-PidComponente $c.nombre)
        # Igual que vigilante.sh: el PID registrado no está vivo, pero el puerto responde. Si quien escucha
        # es nuestro servicio (el PID que anotó en su log), se adopta. Si es otro proceso, relanzar no sirve:
        # el nuevo muere por el puerto o la base tomada, y se entraba en un bucle de reinicios.
        if (-not $vivo -and (Test-Salud $c.salud)) {
            $escucha = Get-PidEnPuerto ([int]$c.puerto)
            if ($escucha -and $escucha -eq (Get-PidDelLog $c.nombre)) {
                $escucha | Set-Content (Join-Path $DirPids "$($c.nombre).pid")
                $vivo = $true
            } else {
                if (-not $e.ajeno) {
                    Escribir-LogJson "vigilante" "ERROR" "$($c.nombre): el puerto $($c.puerto) lo atiende otro proceso (PID $escucha), no el registrado. No se reinicia: detené DonaTrack, cerrá ese proceso y volvé a iniciar."
                    $e.ajeno = $true
                }
                continue
            }
        }
        $sano = $vivo -and (Test-Salud $c.salud)
        if ($sano) {
            if ($e.fallos -gt 0) { Escribir-LogJson "vigilante" "INFO" "$($c.nombre) se recuperó sin reiniciar" }
            $e.fallos = 0
            continue
        }

        $e.fallos++
        if ($vivo -and $e.fallos -lt $FallosParaReiniciar) {
            Escribir-LogJson "vigilante" "WARN" "$($c.nombre) no responde al health check ($($e.fallos)/$FallosParaReiniciar)"
            continue
        }

        $desde = (Get-Date).AddSeconds(-$e.ventanaSeg)
        $e.reinicios = @($e.reinicios | Where-Object { $_ -gt $desde })
        if ($e.reinicios.Count -ge $MaxReinicios) {
            $e.abandonado = $true
            Escribir-LogJson "vigilante" "ERROR" "$($c.nombre) se reinició $MaxReinicios veces en $([Math]::Ceiling($e.ventanaSeg / 60)) min: NO se reintenta más. Revisá logs\$($c.nombre).anterior.log"
            continue
        }

        if (-not (Test-Path $archivoPid)) { Escribir-LogJson "vigilante" "INFO" "Vigilante detenido (DonaTrack se está apagando)"; exit 0 }
        $motivo = if ($vivo) { "health check fallido $($e.fallos) veces" } else { "el proceso terminó" }
        Escribir-LogJson "vigilante" "WARN" "Reiniciando $($c.nombre) ($motivo)"
        Detener-Componente $c.nombre
        $nuevoPid = Iniciar-Componente $c
        $e.reinicios += Get-Date
        $e.fallos = 0
        $e.graciaHasta = (Get-Date).AddSeconds([int]$c.espera)
        Escribir-LogJson "vigilante" "INFO" "$($c.nombre) relanzado (PID $nuevoPid, reinicio $($e.reinicios.Count) en la ventana)"
    }
    Start-Sleep -Seconds $Intervalo
}
