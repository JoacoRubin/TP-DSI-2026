# Prototipo web de DonaTrack

Prototipo navegable e independiente de la app (HTML, CSS y JS sin build). Sirve para mostrar la experiencia
propuesta: flujo animado donantes → depósitos → entidades, registro e ingreso simulados, simulador "Doná ahora"
con el auto entrando a la sede elegida y seguimiento de la entrega en el mapa.

## Cómo verlo

Abrir `index.html` en el navegador. Necesita internet (Leaflet, mapa de OpenStreetMap y Street View).

Cuentas demo (cualquier contraseña): `ana@donatrack.org` (donante) y `comedor@donatrack.org` (entidad).

## Qué es simulado

- No hay servidor: la sesión, el registro, la activación por correo y el remito viven solo en la página.
- Las dos sedes (Medrano 951 y Campus Mozart 2300) ya existen en la app: cada donación y cada camión pertenecen a una, y
  las rutas se planifican por sede. El prototipo las muestra, pero no consulta la app.

## Créditos

- Sedes: vistas de Google Street View insertadas con el código oficial de Google Maps (Av. Medrano 942 y Mozart 2391).
- Mapa: © colaboradores de OpenStreetMap.
- Fotos de entregas: Wikimedia Commons, las mismas de los datos demo:

| Archivo | Autor/a | Licencia | Original |
|---|---|---|---|
| `arroz.jpg` | Honsoiom Yuenha 01 | CC BY-SA 4.0 | [File:HK WTS 聯合道 Junction Road 樂富商場 Lok Fu Place mall 百佳超級市場 ParknShop supermarket December 2020 SSG 22.jpg](https://commons.wikimedia.org/wiki/File:HK_WTS_%E8%81%AF%E5%90%88%E9%81%93_Junction_Road_%E6%A8%82%E5%AF%8C%E5%95%86%E5%A0%B4_Lok_Fu_Place_mall_%E7%99%BE%E4%BD%B3%E8%B6%85%E7%B4%9A%E5%B8%82%E5%A0%B4_ParknShop_supermarket_December_2020_SSG_22.jpg) |
| `frazadas.jpg` | Hannah Clover | CC BY-SA 4.0 | [File:Grey knitted blanket.jpg](https://commons.wikimedia.org/wiki/File:Grey_knitted_blanket.jpg) |
| `mochilas.jpg` | Personal Creations | CC BY 2.0 | [File:Back to school snacks water bottle notebook backpack (20503811429).jpg](https://commons.wikimedia.org/wiki/File:Back_to_school_snacks_water_bottle_notebook_backpack_(20503811429).jpg) |
| `sabanas.jpg` | Farmer's Trading Company | CC BY 4.0 | [File:Sheet, bed (2) (AM 1991.288-2).jpg](https://commons.wikimedia.org/wiki/File:Sheet,_bed_(2)_(AM_1991.288-2).jpg) |
