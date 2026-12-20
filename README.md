# Magia Clover

Mod de magia con grimorios al estilo Black Clover para **Minecraft Java 1.20.1 (Forge)**.
Diseño completo en [docs/DISENO.md](docs/DISENO.md).

## Estado: etapa 1 (v0.1.0)

Incluye:
- **Altar de Grimorios**: bloque que entrega un grimorio al azar (Plantas o Cuervos). 3 hojas, con 5 % de probabilidad de 4 hojas (rayo visual y aviso a todos).
- **Maná** con regeneración y barra en pantalla.
- **Grimorio** con pantalla de árbol de habilidades (tecla G o clic derecho con el libro).
- **Nivel y puntos**: el grimorio sube de nivel al lanzar hechizos; cada nivel da 1 punto.
- **Hechizos funcionales**
  - Plantas: Cañón de Flor Mágica, Látigo de Enredaderas, Dionea Voraz, Poste de Flores, Cortina de Flores, Cesta de Flores Sanadoras.
  - Cuervos: Plumas Afiladas, Ojo del Cuervo (2 partes), Bandada Fugaz, Peste Negra, Remedio del Doctor, Torbellino de Cuervos.
- Los hechizos **secretos** y los **ultimates** ya aparecen en el árbol pero todavía no hacen nada (etapas siguientes).

Los efectos son de partículas. Los modelos y animaciones llegan después.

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
- `/magiaclover secreto <jugador>`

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
4. El jar queda en `build/libs/magiaclover-0.1.0.jar`.

Para probar sin compilar el jar: `./gradlew runClient`.

## Cómo jugarlo con amigos (Essential)

Todos necesitan:
- Minecraft 1.20.1 con **Forge 47.x** (la misma versión).
- El mismo `magiaclover-0.1.0.jar` en su carpeta `mods`.
- El mod Essential (para entrar al mundo del anfitrión).

El mundo corre en la PC del anfitrión.

## Siguientes etapas

1. Hechizos secretos y sus requisitos.
2. Ultimates y su barra de carga.
3. Misiones de ascenso de 3 a 4 hojas.
4. Jefes y dungeons.
5. Vuelo en escoba con transformación en cuervo.
