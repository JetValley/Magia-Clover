# Magia Clover

Mod de magia con grimorios al estilo Black Clover para **Minecraft Java 1.20.1 (Forge)**.
Diseño completo en [docs/DISENO.md](docs/DISENO.md).

## Estado: etapa 3 (v0.3.0): visuales y animaciones

Incluye:
- **Altar de Grimorios**: bloque que entrega un grimorio al azar (Plantas o Cuervos). 3 hojas, con 5 % de probabilidad de 4 hojas (rayo visual y aviso a todos).
- **Maná** con regeneración y barra en pantalla. Los grimorios de 4 hojas tienen además una **barra de Ultimate**.
- **Grimorio** con pantalla de árbol de habilidades (tecla G o clic derecho con el libro).
- **Nivel y puntos**: el grimorio sube de nivel al lanzar hechizos; cada nivel da 1 punto.
- **Hechizos normales** (6 por libro):
  - Plantas: Cañón de Flor Mágica, Látigo de Enredaderas, Dionea Voraz, Poste de Flores, Cortina de Flores, Cesta de Flores Sanadoras.
  - Cuervos: Plumas Afiladas, Ojo del Cuervo (2 partes), Bandada Fugaz, Peste Negra, Remedio del Doctor, Torbellino de Cuervos.
- **Hechizos secretos** (aparecen como "???" hasta descubrirlos; se desbloquean solos al cumplir el requisito):
  - Túnica de Princesa Sanadora (Plantas): cura en total 300 HP a otros jugadores.
  - Doctor Cuervo (Cuervos): 50 enemigos mueren bajo tu Peste Negra.
  Los dos números se cambian en `MagicManager` (`HEAL_FOR_SECRET`, `PLAGUE_KILLS_FOR_SECRET`).
- **Ultimates** (solo grimorios de 4 hojas, 4 puntos en el árbol): se cargan con el daño que haces, la curación a aliados y las derrotas (el daño a enemigos marcados o bajo peste carga el doble). Con la barra llena, lanza el ultimate con R.
  - Girasol: planta gigante de 28 bloques, carga, rayo con cráter (respeta `mobGriefing`) y luego pétalos que curan.
  - Noche de Mil Alas: 12 s de noche con cuervos, tajos continuos y un tajo final.

### Novedades de la v0.4.3
- El rayo del Girasol suena más largo (10 s), saturado y grave, como un rayo colosal.

### Novedades de la v0.4.2
- Arreglado el crash al lanzar la Dionea Voraz (error al crear un efecto dentro de otro).
- Arreglado que el grimorio no se podía poner a mano en la ranura de Curios.

### Novedades de la v0.4.1
- Sonidos propios para el Girasol, la Noche de Mil Alas, el Cañón, el Látigo, la Dionea, el Ojo de Cuervo y la Cesta.
- Animación al guardar el grimorio (se cierra y baja a la funda).
- La Noche de Mil Alas y el Girasol hacen mucho más daño, y la Noche arranca también el pasto y las flores.
- Se mantiene el modelo 3D del grimorio de la v0.3.0.

### Novedades de la v0.4.0
- **Requiere Curios API** (mod aparte, Forge 1.20.1, 5.14+): el grimorio se equipa en su propia ranura "Grimorio" (inventario, pestaña de Curios). Todos los jugadores deben tener Curios y el mismo `.jar`.
- **Tecla C**: saca o guarda el grimorio. Solo puedes lanzar hechizos con el grimorio equipado y abierto.
- **Mantén R** con Cañón, Látigo, Plumas y Bandada: más daño y alcance a cambio de más maná.
- **4 hojas**: los hechizos hacen más daño y son más grandes.
- **Girasol** gigante con rayo de barrido, temblor de cámara, ceguera y terreno devastado; **Noche de Mil Alas** con cuervo gigante que se estrella.
- Título épico en pantalla al lanzar un ultimate, barra de maná en gemas, Cesta de Flores rediseñada, Dionea que gira y muerde.

### Novedades de la v0.3.0
- **Altar animado**: los libros salen de los estantes, giran y bajan hasta ti mostrando hojas, color y tipo.
- **Grimorio 3D equipable**: flota a tu lado al usarlo y se guarda en una funda en la cadera. Se abre como libro real, pasa varias páginas al cambiar de hechizo y muestra el hechizo en la página. El trébol de la tapa indica 3 o 4 hojas.
- **Interfaz** del árbol de habilidades rediseñada, con iconos por hechizo.
- **Círculos mágicos** por libro (verde con plantas, violeta con cuervos; hoja y ojo de cuervo al centro).
- **Efectos 3D** para todos los hechizos (tallos, flores, dionea, cuervos con plumas, alas, etc.) y el Girasol gigante que brota de raíces en espiral.
- **Animaciones del jugador** al lanzar (visibles en tercera persona, F5), incluida la jeringa del Remedio del Doctor.
- Sonidos de cuervo.

Comandos de desarrollo extra (operador): `/magiaclover sfx|sfxat|anim|fx|girasolfx|tune`.

## Controles

| Tecla | Acción |
|---|---|
| G | Abrir el grimorio (árbol de habilidades) |
| R | Lanzar el hechizo seleccionado |
| X / Z | Siguiente / anterior hechizo |

Se pueden cambiar en Opciones > Controles > Magia Clover.

## Cómo probarlo

1. Consigue el altar con `/give @s magiaclover:altar_grimorios` (o en la pestaña creativa Magia Clover), colócalo y haz clic derecho.
2. Abre el grimorio con G y desbloquea hechizos con tus puntos.
3. Selecciona con X o Z y lanza con R.

Comandos de prueba (requieren ser operador):
- `/magiaclover dar <jugador> <plantas|cuervos> <3|4>`
- `/magiaclover reiniciar <jugador>`
- `/magiaclover nivel <jugador> <1-50>`
- `/magiaclover secreto <jugador>` (desbloquea el hechizo secreto)
- `/magiaclover carga <jugador>` (llena la barra de Ultimate; requiere 4 hojas)
- `/magiaclover autotest` (prueba automática de desarrollo, usa jugadores falsos)

## Cómo compilar

Necesitas **Java 17**.

**Opción A: GitHub Actions (más fácil)**
1. Sube el contenido de esta carpeta a tu repositorio.
2. En la pestaña *Actions* se ejecuta solo "Compilar mod" (o lánzalo a mano).
3. Al terminar, descarga el artefacto `magiaclover-jar`. Dentro está el `.jar` del mod.

**Opción B: en tu computadora**
1. Instala Gradle 8.1.1 (o usa SDKMAN: `sdk install gradle 8.1.1`).
2. En esta carpeta ejecuta `gradle wrapper --gradle-version 8.1.1` una sola vez.
3. Ejecuta `./gradlew build` (en Windows: `gradlew.bat build`).
4. El jar queda en `build/libs/magiaclover-0.2.0.jar`.

Para probar sin compilar el jar: `./gradlew runClient`.

## Cómo jugarlo con amigos (Essential)

Todos necesitan:
- Minecraft 1.20.1 con **Forge 47.x** (la misma versión).
- El mismo `magiaclover-0.2.0.jar` en su carpeta `mods`.
- El mod Essential (para entrar al mundo del anfitrión).

El mundo corre en la PC del anfitrión.

## Siguientes etapas

1. Misiones de ascenso de 3 a 4 hojas.
2. Vuelo en escoba con transformación en cuervo.
3. Jefes y dungeons (aquí entra GeckoLib).
4. Modelos y animaciones para plantas, alas y jefes.
