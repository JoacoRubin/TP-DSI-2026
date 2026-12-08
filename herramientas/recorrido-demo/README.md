# Recorrido automático para la presentación

Maneja el navegador en la compu secundaria durante la presentación final. Son seis bloques, uno por integrante. Cada bloque corre solo y después espera una tecla para arrancar el siguiente.

| Bloque | Qué hace |
| --- | --- |
| 1 | Portada: el flujo con las dos sedes, el simulador entrando a Medrano y el remito de la última entrega |
| 2 | Login visible como administración |
| 3 | Matchmaking de una donación de Ana (los dos algoritmos), elige el destino y muestra la trazabilidad |
| 4 | Planifica la ruta, el chofer la inicia y Ana ve el camión moverse en el mapa |
| 5 | Panel de Ana y el acceso denegado a una donación ajena |
| 6 | Grafana, la entidad confirma la recepción con foto y la portada muestra esa entrega |

## Antes de presentar

1. Datos demo recién generados. El recorrido consume una donación de Ana, así que hay que regenerarlos antes de cada pasada. Desde la **raíz del repo**:

   ```powershell
   # Windows (PowerShell)
   .\scripts\detener.ps1
   Rename-Item data "data-respaldo-$(Get-Date -Format yyyyMMdd-HHmm)"
   .\scripts\iniciar.ps1
   ```

   ```bash
   # Linux / macOS / Git Bash
   ./scripts/detener.sh
   mv data data-respaldo-$(date +%Y%m%d-%H%M)
   ./scripts/iniciar.sh
   ```

   Si acabás de hacer `git pull`, iniciá con `-Recompilar` (PowerShell) o `--recompilar` (Bash).

2. Opcional, para el bloque 6: la observabilidad levantada (`docker compose up -d` en `infraestructura-local/observabilidad`). Si Grafana no responde, el bloque la saltea.
3. Una sola vez, instalar la dependencia: `npm install` en esta carpeta. Usa el Chrome o el Edge instalado. Si no hay ninguno: `npx playwright install chromium`.

## Uso

```bash
cd herramientas/recorrido-demo
npm run recorrido
```

Se abre el navegador en pantalla completa sobre la portada. **Espacio**, **→** o **AvPág** (también sirve el clicker de diapositivas) arranca el bloque siguiente. **Enter** en la terminal hace lo mismo. Para salir: `q` + Enter.

Una marca chica abajo a la derecha indica el bloque en curso y cuándo espera la tecla. Para ocultarla: `npm run recorrido -- --sin-marca`.

## Ensayo

`npm run recorrido -- --ensayo` avanza solo, con 2 s entre bloques. Sirve para cronometrar los speeches con la pantalla real. Después del ensayo, regenerar los datos.

Otras opciones: `--url` (otro front, por ejemplo el de la nube), `--grafana`, `--oculto` (sin ventana) y `--capturas <carpeta>` (una captura al final de cada bloque).
