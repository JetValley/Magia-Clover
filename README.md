# Magia Clover

Mod de magia con grimorios al estilo Black Clover para **Minecraft Java 1.20.1 (Forge)**.
Diseño completo en [docs/DISENO.md](docs/DISENO.md).

## Novedades de la v0.13.1

- **Sonido de carga** (síntesis propia, parecido a un remolino que acelera con chispas) al mantener R en Estampida Relámpago y Rayo Cinético.
- **Afterimages al tamaño exacto del jugador** (el modelo fantasma usaba proporciones de bebé).
- **Torbellino Godspeed**: al terminar vuelves exactamente al punto donde lo lanzaste; dentro de una mazmorra corres siempre sobre el suelo de la sala (ya no sales por encima del domo) y los jefes ya no salen despedidos. Imágenes residuales por todo el círculo y delante del corredor.
- **Mazmorra de Godspeed mucho más larga**: carril de impulso (230), circuito de saltos (~260, 5 secciones con plataformas de descanso), galería del trueno (210) y pista de aceleración (160), con más pads y pulsos.

## Novedades de la v0.13.0

- **Mazmorra de Godspeed completa** (dimensión `velocidad`): circuito flotante de cuarzo y cobre con 9 salas (hangar, carril de impulso, arena, circuito de saltos, centinela, galería del trueno, descanso, pista de aceleración y arena del jefe). Ruina de entrada en el overworld y portal de salida.
- **Trampas de velocidad**: pads de impulso (Velocidad IV + lanzamiento) y pulsos eléctricos que barren el carril (salta o corre para esquivarlos).
- **Mobs nuevos**: Chispa Veloz, Corredor Eléctrico, Centinela del Trueno (mini-jefe).
- **Jefe KAIRÓS, EL CORREDOR ETERNO** con varias fases y ataques (dash, ráfaga, circuito, overdrive...). Nunca suelta un grimorio de 4 tréboles.
- Reliquias: Esencia de Relámpago y Chispa de Kairós (Velocidad II en el inventario).
- Rayo Cinético: animación de carga más rápida, un único círculo a los pies, saltos laterales más cortos y postimágenes más grandes (ya no más pequeñas que el jugador).

## Novedades de la v0.12.2

- Godspeed: el Agarre Downslam ya no se encima con el secreto en el árbol; las imágenes residuales tienen el tamaño exacto del jugador.
- Estela Eléctrica corregida: velocidad mucho mayor (Velocidad X), daño real al pasar cerca de enemigos y correr sobre el agua sin crear hielo (Shift para hundirte).
- Escoba Godspeed: rayos azure animados, vuelo más ágil y propulsión (boost) mucho más rápida con chispas.
- Círculos de hechizo en primera persona más transparentes para todos los libros.

## Novedades de la v0.12.1

- Animaciones articuladas (Player Animator) para todos los hechizos de Godspeed: embestida, carga del dash, carga y disparo del Rayo Cinético (saltos laterales), lluvia de golpes alternados, cámara lenta, carrera de la estela, agarre, espera en el aire, remate de Downslam, Fuerza de la Velocidad y la carrera del Torbellino.

## Novedades de la v0.12.0

- **Libro 3: Godspeed** (velocidad extrema, rayos AZURE e imágenes residuales azul/moradas). Aparece en el altar junto a Plantas y Cuervos.
  - Estampida Relámpago (dash cargable de 6 a ~50 bloques), Rayo Cinético (saltos laterales mientras cargas, rompe bloques a carga máxima fuera de mazmorras), Ráfaga de Mil Golpes, Cámara Lenta, Estela Eléctrica (corre sobre el agua) y **Agarre: Downslam** (uppercut + remate con grieta visual, sin romper el suelo).
  - Secreto: Fuerza de la Velocidad (200 enemigos golpeados con Godspeed). Ultimate: Torbellino Godspeed (radio 90, tornado translúcido, no modifica el terreno).
  - Extras: Impulso (encadenar hechizos reduce enfriamientos) y Estática (marca que potencia el siguiente golpe).
- Comando de pruebas `/magiaclover todo <jugador>` (op).
- Nota: la música de la ultimate es para uso privado; quítala si el mod se publica.

## Novedades de la v0.11.11
- Las ultimates ya no modifican el terreno dentro de las mazmorras (sin pozo de ácido, cráter, cambio de bioma ni devastación); el daño y los efectos visuales siguen igual.
- Círculos de hechizo propios en primera persona mucho más transparentes para poder apuntar.
- Menos partículas ambientales en las mazmorras para aligerar el servidor.

## Novedades de la v0.11.10
- Clic derecho al grimorio o a la escoba los equipa solos en su ranura de Curios.
- Ultimates: solo se lanzan con la mitad de vida o menos, y la barra se carga ~3 veces más lento (poder intacto).
- Catedral de Cuervos: el atrio ahora se abre a la gran escalinata de descenso.

## Novedades de la v0.11.9
- Cesta de Flores: solo unas pocas flores (menos lag).
- Salidas de jefe: se construyen sobre cimientos sólidos (aunque el jefe haya destrozado el suelo) y el estanque queda hundido y contenido; al desvanecerse la salida el suelo se queda.
- Mazmorras: no puedes saltarte salas de combate/mini-jefe sin despejar (por techos, aire o escaleras): vuelves a la entrada de la sala.
- Las escobas no se pueden usar en mazmorras (salvo futuras mazmorras especiales).

## Novedades de la v0.11.8
- Dionea Voraz: mantén R para apuntar (aparece el círculo en el suelo donde brotará) y suelta para plantarla. Un toque rápido la lanza como antes.
- Hechizos cargables (Cañón de Flor, Látigo, Plumas, Bandada) y Dionea: mientras mantienes R aparece un círculo mágico delante de ti que crece con la carga.
- Plumas Afiladas cargadas (≥35%): en vez de 5 plumas salen 3 más grandes, más lejanas y con 2.2× de daño.

## Novedades de la v0.11.6
- Easter eggs: 5% + 5% de las veces el título de expulsión cambia por una broma interna.

## Novedades de la v0.11.5
- Cesta de Flores Sanadoras: modelo 3D rehecho, ahora solo flores que brotan del suelo en anillos (mucho más ligero, sin lag).
- Cortina de Flores: el escudo de absorción dura lo mismo que su cooldown (15 s).
- Sala del jefe de Cuervos: techo del área de la sala ajustado a la nueva altura.

## Novedades de la v0.11.4
- Los jefes de mazmorra ya no despiertan al acercarse: despiertan solo cuando **todo el grupo** está dentro de la arena (y sellan la entrada entonces). Mientras faltan aliados aparece un aviso. Arregla que Yggra despertara y sellara la escalera con el jugador todavía subiendo.

## Novedades de la v0.11.3
- Plantas: el manantial del bosque ahora también cura (antes solo curaba el piso de descanso del árbol). Las mazmorras ya creadas conservan su único punto de descanso; las nuevas tienen los dos.

## Novedades de la v0.11.2
- Salidas únicas por jefe: **Plantas** = arco de raíces vivas que crece del suelo junto a un estanque con nenúfares y portal verde; **Cuervos** = portal gótico apuntado con círculo rúnico, cuervos de piedra y linternas de almas. Se construyen animadas al vencer al jefe y se desvanecen a los 5 minutos. El Guardián de la Torre conserva su libro.
- Comando de depuración: `/magiaclover mazmorra salida`.

## Novedades de la v0.11.1
- **"No eres digno"**: en las mazmorras ya no se muere. El golpe mortal te deja en pie unos segundos (título, partículas y sonido temáticos) y te expulsa a la entrada de la ruina, mientras el portal se marchita (Plantas) o se sella (Cuervos). Conservas tu inventario; recibes Debilidad 1 min y el portal te rechaza 45 s.
- El libro-portal de salida de los jefes ahora desaparece a los 5 minutos de tiempo de juego aunque nadie esté cerca.

## Novedades de la v0.11.0 — mazmorras temáticas
- **Plantas**: isla flotante de bosque mágico (senda, claro de combate, pantano venenoso, claro del mini-jefe, manantial) y el **Gran Árbol**: se sube por dentro 4 pisos (combate, trampas, mini-jefe, descanso) hasta la copa, donde está Yggra.
- **Cuervos**: isla árida bajo noche estrellada (cementerio, camino, pueblo medieval, iglesia), descenso a la catedral gótica subterránea y, al fondo, Morvath.
- Dos dimensiones separadas (`magiaclover:bosque` de día, `magiaclover:mazmorra` de noche), arenas de jefe mucho más amplias (radio 46), partículas ambientales, cofres secretos.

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

### Novedades de la v0.4.4
- La Noche de Mil Alas aturde a todos los enemigos de la zona (no pueden moverse ni saltar) desde que empieza hasta el impacto, y su área pasa de 56 a 90 bloques.
## Novedades de la v0.10.0
- **Mazmorras**: ruinas raras en el mundo (Jardín Corrupto de Plantas / Catedral de la Noche Larga de Cuervos) con un portal. Cada ruina abre una mazmorra propia en la dimensión `magiaclover:mazmorra`: 11 estancias largas con salas de oleadas (puertas que se cierran), foso de ácido con plataformas que se rompen, mini-jefe, galería de trampas (dardos envenenados, pinchos, llamas, aplastadores), sala de descanso y arena circular del jefe.
- **Enemigos propios** animados con GeckoLib: Brote Espinoso, Espora Flotante, Guardián de Savia, Cuervo Sombrío, Cultista Corvino, Caballero Cuervo.
- **Jefes colosales**: **Yggra, la Raíz Eterna** (Plantas) y **Morvath, el Cuervo de Medianoche** (Cuervos), de ~12 bloques, 3 fases, ataques telegrafiados, escalan con la cantidad de jugadores y con barra de vida temática propia. Al vencerlos aparece el portal del libro de salida y un cofre de botín. **Nunca** sueltan un grimorio de 4 hojas.
- Reliquias pasivas: Semilla de Yggra (regeneración) y Pluma de Morvath (velocidad + caída lenta). Brújula de Ruinas para encontrar portales.
- Protección en la mazmorra: no se rompe ni se coloca nada, sin perlas ni frutas del coro.
- Comandos (op): `/magiaclover mazmorra info|ruina <plantas|cuervos>|entrar <plantas|cuervos>|salir|sala <n>|jefe`, `/magiaclover jefe anim <nombre>|congelar`.

## Novedades de la v0.9.1
- Noche de Mil Alas: quien la lanza y su grupo son inmunes al ácido (y al fuego) durante 1 minuto; después les afecta como a cualquiera.

## Novedades de la v0.9.0
- **Torre sellada**: al despertar el Guardián, la puerta se cierra con un sello mágico, los bloques de la torre no se pueden romper ni explotar y no se puede huir con teletransporte. Si todos los jugadores se alejan, el combate se reinicia.
- **Portal del Libro**: al vencer al Guardián desciende flotando un libro gigante, se abre con el efecto de pasar páginas y un portal mágico 2D cubre las dos páginas. Al cruzarlo sales a la entrada de la torre y se quita el sello.
- Comandos de prueba: `/magiaclover torre`, `torre ir`, `torre construir`, `torre portal`.
- Barra de jefe épica arriba al centro, Guardián de la Torre (GeckoLib; dependencia obligatoria).

## Novedades de la v0.8.1

- **Barra de jefe épica** arriba al centro: marco dorado con runas, vida violeta con destello, estela de daño, muescas en las fases (60% y 30%) y el nombre del Guardián ornamentado.

## Novedades de la v0.8.0

- **Nuevo requisito: GeckoLib** (instálalo junto a Curios y Player Animator).
- **Guardián de la Torre** (primer jefe, modelo y animaciones GeckoLib): duerme sobre el altar de la torre y despierta cuando se le acerca alguien que ya tiene grimorio. Tres fases: porrazo y rayos de saber; invoca Tomos Vivos; lluvia de libros. Su vida crece con el número de jugadores. Reaparece 30 minutos después de caer.
- **Recompensas**: +2 puntos de habilidad, Páginas Antiguas y experiencia. Con 6 Páginas + 2 oro + 1 amatista se craftea el **Marcapáginas del Archivista** (+25% de regeneración de maná mientras lo llevas). Los jefes nunca dan grimorios de 4 hojas: eso es solo de la misión y el altar.

## Novedades de la v0.7.0

- **Torre del Mago**: al crear el mundo se construye UNA sola torre cerca del spawn (`/magiaclover torre` te dice dónde). Por dentro es una biblioteca circular gigante con estantes hasta la cúpula, escalera en espiral, ventanales, el altar en el centro y libros de colores que flotan; de vez en cuando un libro sale de un estante y vuela a otro.
- **Estantería mágica** (crafteo: 4 lapislázuli + 4 fragmentos de amatista + 1 estantería): vale 3 puntos; la estantería normal vale 1. El altar pide **24 puntos** de estanterías en un radio de 7 bloques para que un libro te elija.
- **Noche de Mil Alas**: deja un pozo enorme y profundo lleno de **ácido** verde brillante (envenena y quema), con grietas, escombros y rayos.
- **Animaciones con Player Animator** para todos los hechizos y para subir/bajar de la escoba; en la pose de lado las piernas se balancean en sentidos opuestos.
- Modelo base de la escoba reutilizable (`BroomModel`): cada libro nuevo solo registra sus detalles.
- Comandos de prueba (op): `/magiaclover torre ir`, `/magiaclover torre construir`.


### Novedades de la v0.6.0
- **Escoba voladora.** Al llegar al nivel 5 el grimorio te avisa: lleva al altar 8 de trigo, 4 palos, 4 plumas y 2 hilos y aprenderás a volar. La escoba se equipa en su propia ranura de Curios.
- **V** monta y baja, **B** cambia la pose (sentado, de lado como Vanessa, de pie como Yuno), **N** abre las mejoras. En vuelo: mira hacia donde quieres ir, W avanza, Espacio sube, Ctrl acelera (gasta aguante) y Shift baja.
- **Requiere el mod Player Animator** (junto con Curios): permite mover brazos y piernas por separado. Sentado: inclinado al frente con las manos en el mango. De lado: piernas colgando que se columpian en paralelo y manos en los costados. Pasajero: abrazado a tu cintura (o colgado de los cuervos).
- Animaciones de subir y bajar, y una escoba 3D con paja que ondea. La de Plantas lleva enredadera con flores y deja pétalos; la de Cuervos te convierte en un cuervo gigante rodeado de una bandada y con estela oscura.
- **Pasajero:** otro jugador puede sentarse detrás de ti (clic derecho a la escoba) si compraste esa mejora. Con Cuervos va cargado y rodeado de cuervos.
- Volar da puntos de vuelo (1 por cada 400 bloques) que se gastan en 5 mejoras: velocidad, aguante, despegue, aterrizaje suave y pasajero.
- Servidor dedicado: activa `allow-flight=true` en server.properties o el servidor expulsará a quien vuele. Con Essential (mundo abierto desde tu PC) no hace falta.

### Novedades de la v0.5.0
- **PvP con los dos libros**: los hechizos de Plantas y Cuervos (y los ultimates) ahora dañan a otros jugadores. Respeta el ajuste `pvp` del servidor y no afecta a jugadores en creativo o espectador.
- **Grupos de aliados** (`/grupo`, o `/party`): `crear`, `invitar <jugador>`, `aceptar`, `rechazar`, `salir`, `expulsar <jugador>`, `lista`. Los miembros de un grupo no se hacen daño (hechizos, golpes ni flechas) y los hechizos de apoyo (curación, escudo, remedio) solo los benefician a ellos. Para pelear entre ustedes, salgan del grupo con `/grupo salir`.
- **Misión de ascenso 3 → 4 hojas**: al desbloquear todos los hechizos normales de un libro de 3 hojas empieza una misión. Plantas: sembrar 40 flores a mano y vencer 30 enemigos con el grimorio en mano. Cuervos: cazar 40 enemigos de noche y vencer 30 con el grimorio en mano. Al terminar, usa el altar: el libro pasa a 4 hojas, vuelve a nivel 1, **conserva tus hechizos** y da +20 de maná máximo. El progreso se ve en la ventana del grimorio.
- Los aliados del grupo se marcan con un pequeño trébol verde (☘) delante de su nombre.
- La Noche de Mil Alas aturde a todos los enemigos de la zona y su área pasa de 56 a 90 bloques.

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
