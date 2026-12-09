# Detiene el vigilante (primero, para que no reinicie lo que estamos apagando) y todos los componentes.
. (Join-Path $PSScriptRoot "comun.ps1")
if (-not (Test-Path $DirPids)) { Write-Host "No hay procesos registrados."; Detener-MongodHuerfanos; exit 0 }
Detener-Componente "vigilante"
Get-ChildItem $DirPids -Filter *.pid | ForEach-Object {
    $nombre = $_.BaseName
    Detener-Componente $nombre
    Write-Host "Detenido $nombre"
}
Detener-MongodHuerfanos

# Como detener.sh: no dar por detenido lo que sigue escuchando. Si quien ocupa el puerto es nuestro
# servicio (el PID de su log), se lo detiene; si es otro proceso, se avisa y no se lo toca.
Start-Sleep -Seconds 2
foreach ($o in @(Get-PuertosOcupados)) {
    if ($o.proceso -eq (Get-PidDelLog $o.nombre)) {
        & { $ErrorActionPreference = "Continue"; & taskkill.exe /PID $o.proceso /T /F 2>&1 | Out-Null }
    }
}
Start-Sleep -Seconds 2
$siguen = @(Get-PuertosOcupados)
if ($siguen.Count -gt 0) {
    Write-Host "DonaTrack NO se detuvo por completo. Siguen ocupados:" -ForegroundColor Red
    $siguen | ForEach-Object { Write-Host ("  {0} (puerto {1}): PID {2}" -f $_.nombre, $_.puerto, $_.proceso) }
    Write-Host "Si son procesos de DonaTrack que quedaron sueltos: Stop-Process -Id <PID> -Force"
    exit 1
}
Write-Host "DonaTrack detenido."
