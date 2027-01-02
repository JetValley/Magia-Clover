# Magia Clover

Mod de magia con grimorios al estilo Black Clover para **Minecraft Java 1.20.1 (Forge)**.
Diseño completo en [docs/DISENO.md](docs/DISENO.md).

## Regla de diseño para cada grimorio nuevo

Todo grimorio nuevo debe incluir:

1. Grimorio nuevo con su temática y habilidades.
2. Mazmorra con la temática del grimorio.
3. Drop de jefe especial (reliquia) para desbloquear la ultimate: se ofrece en el altar para evolucionar el libro de 4 hojas.
4. Escoba con la temática del grimorio o vuelo personalizado (según el grimorio).
5. Drops especiales de la mazmorra y crafteo de su catalizador con esos drops.
6. Set de armadura del grimorio (modelo 3D, textura y sprites propios; se forja en el altar con el catalizador).

Los magos errantes aparecen con cualquier grimorio nuevo automáticamente (túnica teñida con el color del libro y ataques genéricos); solo si se quiere mejorar, se añaden sus texturas y ataques a medida.

## Novedades de la v0.37.0 — Marea en 3D e Hidra del Diluvio Primordial

**Todos los hechizos de Marea** pasan a ser efectos 3D de agua con corriente visible, igual que Agua pero más luminosos y con detalles dorados:

- **Aliento de la Marea:** chorro de agua continuo con cabeza de dragón acuático en la boca (en primera persona sale bajo la mano para no tapar la vista).
- **Esfera de Marea:** esfera ondulante con anillos que sigue al objetivo, se encoge y estalla.
- **Corona de la Marea:** aro con ocho gotas-lanza que giran sobre tu cabeza y salen disparadas como lanzas de agua 3D.
- **Maremoto:** gran ola con cresta de espuma y cabeza de dragón en la cima.
- **Escamas de Marea:** caparazón de agua con corrientes sobre la armadura y placas flotantes.
- **Alas, corona y gotas de la transformación:** alas de plumas-cinta de agua con corriente, punta que gotea y estelas; corona de agua y gotas orbitando.
- **Círculo mágico propio:** distinto al de Agua. Marco de olas trenzadas y glifos marinos, espiral de remolino, pétalos en forma de hoja de agua, escamas de dragón y, **en el centro, una gran ola (tsunami)** con espuma que se mece sobre las capas giratorias. Se dibuja en todos los hechizos de Marea y, enorme, bajo la ultimate.

**Ultimate: Hidra del Diluvio Primordial** (sustituye al dragón con arcoíris). Es el único grimorio con "fase 2", así que es la ultimate más fuerte del mod:

1. **Brote (2 s):** en el punto que apuntas (32-46 bloques) brota un lago y una hidra de agua de **siete cabezas**, cada una con un rol: **3 Mordedoras** (muerden, arrastran al enemigo, lo ahogan y lo estrellan contra el suelo), **2 de Aliento** (rayos de agua continuos que barren el campo), **1 de Torrente** (se alza, ruge y lanza una onda expansiva en anillo) y **1 Guardiana** (cura, da resistencia y absorción a tu grupo).
2. **División (tras 8 s):** cada cabeza se **parte en dos**: 14 cabezas más pequeñas que repiten su rol.
3. **Remolino (tras 13 s):** todo el campo se convierte en un remolino que **arrastra a los enemigos hacia el centro**.
4. **Fusión (tras 15 s):** las cabezas se funden en la **Cabeza Primordial**, gigantesca, que sube, ruge y se lanza en picado.
5. **Impacto:** explosión catastrófica (radio 50), **cráter con lago** (el terreno blando se destruye y queda agua en el fondo), **tsunami** que barre hasta 76 bloques destruyendo lo blando, y lluvia posterior. Los aliados se curan y reciben regeneración y absorción.

Daño medido en pruebas con 5 enemigos parados de 1024 de vida repartidos de 5 a 42 bloques del centro: **≈ 900-950 a cada uno** (tope por enemigo para que no se acumule sin control), frente a **≈ 725 del Girasol** (la siguiente más fuerte: Calamidad ≈ 525, Dragón de Tormenta ≈ 525, Godspeed ≈ 477, Santuario ≈ 430, Noche de Mil Alas ≈ 250-350). Quien quede fuera de la zona (unos 46-56 bloques del centro) no recibe el castigo completo.

- Comando de pruebas (op): `/magiaclover tune 15 <multiplicador>` (multiplica el daño de la Hidra; por defecto 1).
- Título de pantalla propio de la ultimate y textos actualizados (es/en).

## Novedades de la v0.36.0 — Agua en 3D

Todos los hechizos del grimorio de **Agua** pasan de ser solo partículas a efectos **3D animados** hechos de agua con corriente visible (texturas de flujo y celdas de espuma que se desplazan, cintas de espuma que giran, brillo propio):

- **Lanza de Agua:** proyectil con forma de lanza de agua (punta afilada, cintas de espuma helicoidales y estela) y corona de salpicadura al impactar. Arreglada la puntería: ahora el rayo comprueba la caja de colisión real de cada entidad, así que acierta a media y larga distancia (hasta 40 bloques) incluso contra Wardens.
- **Esfera de Agua:** esfera ondulante con anillos y burbujas que envuelve al objetivo y se ajusta a su tamaño.
- **Ola Rompiente:** gran ola con cresta de espuma y vetas de corriente.
- **Escudo de Agua:** cúpula de celdas de espuma con disco de agua en el suelo y borde brillante.
- **Remolino:** el agua brota del círculo de invocación y el embudo gira mostrando la corriente en espiral.
- **Espejismo Líquido:** deja un **clon hecho de agua** (entidad propia, translúcida, dura 25 s). Si te golpean mientras existe, **te disuelves en una animación de agua** y apareces donde lo dejaste; el clon se deshace y ese golpe se cancela.
- **Dragón de Tormenta Marina (ultimate):** dragón 3D de agua (cabeza con cuernos, colmillos, bigotes y ojo rojo; cuerpo con placas de espuma y aletas). Al usarla: **sale del círculo, sube y durante unos segundos va hacia donde apuntas**. Los enemigos que toca quedan **atrapados en su corriente** (túnel de agua con daño de ahogo); después sube, **ruge y cae en picado** sobre el centro: **explosión de agua catastrófica** en forma de cúpula (radio 38) que destruye el terreno, abre un cráter, **deja agua en el fondo** y una **lluvia breve**. Los arrastrados reciben daño extra. Aliados curados. Daño equiparado al resto de ultimates (≈525 a un atrapado, ≈350 a uno en el centro de la explosión que no fue atrapado).
- Comandos de pruebas (op): `/magiaclover tune 13 <ticks>` (congela la animación del agua; -1 la reanuda) y `tune 14 <modo>` (demo del dragón).

## Novedades de la v0.35.0 — Libro 7: Marea

**Marea** es un grimorio permanente y aparte que solo se obtiene **evolucionando el grimorio de Agua** (4 hojas). Se consigue con una misión larga en 4 actos:

1. **Sala secreta de Ilhara:** en el santuario del Templo Sumergido hay un puzle de fuentes de marea que abre una cámara secreta con **Ilhara, la Primera Marea** (no combate; solo te atiende de verdad si llevas el libro de Agua evolucionado). Tiene diálogo largo con pantalla propia.
2. **Tres Lágrimas de la Marea:** una en la cámara del Templo Sumergido, otra en una **fuente del Bosque Arcano** (solo de noche y con lluvia) y otra en una ruina marina. Se recogen en pedestales (cuarzo cincelado, obsidiana llorosa, linterna marina).
3. **Cuerno de la Marea Primera:** se forja con 3 Lágrimas + Perla de Marea + Perla Negra; al tocarlo invoca el **Santuario del Dragón** (instancia propia en el abismo) con el **Dragón de la Marea Primera**, jefe gigante de 3 fases (mordisco, cola, aliento, lluvia de agua, aplastamiento y diluvio), vida escalable por jugador, modelo propio con GeckoLib.
4. **El rito:** tras vencerlo, entrega el libro de Agua a Ilhara: cinemática con cámara orbital, libro flotante y partículas; el libro se convierte en **Marea**. Recompensa extra: **Aura de la Primera Marea** (cosmética, activable con `/magiaclover aura`).

Comandos de pruebas (op): `/magiaclover mareaquest <etapa 0-4> <lágrimas 0-7>`, `fuentemarea`, `aura`, `ilhara`. Protocolo de red: 15.

## Novedades de la v0.34.0 — Libro 6: Agua

Grimorio de Agua con estado Empapado, 6 hechizos y secreto, escoba surf, ultimate, mazmorra **Templo Sumergido** (jefe Leviatán), drops y catalizador, set de armadura Coraza Abisal y ruina marina.

## Novedades de la v0.31.0 — Godspeed y grupos

- **Estampida Relámpago (cargar con R):** ahora te pones en la pose de salida de una carrera (agachado, inclinado hacia delante con las manos hacia el suelo y una pierna adelante). Dejas imágenes residuales hacia atrás en esa misma pose y detrás de ellas sale despedida tierra (del bloque que pisas), como si corrieras en el lugar para cargarte. Los demás jugadores también lo ven.
- **Cámara Lenta:** mientras dura eres **intangible** (los ataques y los proyectiles te atraviesan: flechas, hechizos, golpes) y **regeneras vida** (1.5 de vida cada 8 ticks, unos 18 en total). Solo te afecta el vacío o `/kill`.
- **Grupos:** arreglado el daño entre aliados. La pertenencia al grupo se perdía al morir (se guarda en los datos del jugador y no se copiaba al reaparecer), así que los aliados volvían a hacerse daño; ahora se conserva y se vuelve a sincronizar. Además, los rayos reales de la ultimate con acido ya no hieren a los aliados (ahora son visuales y el daño solo va a enemigos) y la ceguera de esa ultimate ya no afecta al grupo.
- Confirmado: ningún mob de mazmorra suelta catalizadores. Sueltan ingredientes (esencias, núcleos, cristales, fragmentos, fichas) y el catalizador solo se craftea con ellos.

## Novedades de la v0.30.1

- Arreglo: el guardarropa de escobas se ve completo en pantallas pequeñas o con escala de interfaz grande (margen mínimo y descripciones más cortas). Comprobado en juego: los cosméticos se conservan al morir.

## Novedades de la v0.30.0 — guardarropa de escobas

Las escobas ahora se pueden personalizar con **escobas distintas y estelas**, y todo se consigue **solo en tienda** (nunca como drop de mobs, jefes ni cofres).

- **5 escobas completas** (modelos distintos, no solo recolores): **Algodón de Azúcar** (rosa, corazón giratorio en la punta, moño y nubes de azúcar), **Corcel de Maná** (escoba moto original: chasis, depósito, dos ruedas de maná que giran, manubrio, faro, tubos de escape con llamas que crecen con la velocidad), **Osario** (decorada con calaveras: mango de hueso, costillar, tiras negras rasgadas, gran calavera en la punta y calaveritas colgantes), **Escarcha de Cristal** (mango de zafiro facetado, racimo de cristales, abanico de carámbanos y esquirlas orbitando) y **Realeza Dorada** (mango de oro con gemas, corona con rubí, penacho de plumas y borlas).
- **6 estelas** que se suman a cualquier escoba: Corazones, Estrellas, Llama de almas, Arcoíris (cinta plana de siete franjas), Notas y Escarcha. Los Cuervos solo usan estelas (su escoba es una bandada).
- **Escobera:** nueva NPC con sombrero y ropa rosa que vive en el **Taller de Escobas**, la casita este de la Aldea Arcana (soportes con escobas de paja, telar, caldero). Vende los pergaminos a cambio de **páginas antiguas**: escobas 24-36, estelas 14-20. Nunca vende catalizadores, reliquias ni grimorios.
- **Pergaminos:** "Pergamino de Escoba" / "Pergamino de Estela". Se usan con clic derecho (se consumen) y desbloquean el cosmético de forma permanente, aunque cambies de libro o mueras.
- **Guardarropa:** el menú de la escoba (tecla **N**) tiene ahora tres pestañas: Mejoras, Escobas y Estelas. Equipa lo que quieras; si vas montado se aplica al instante.
- Huevo de generación de la Escobera en la pestaña creativa. Comando de pruebas (op): `/magiaclover cosmeticos todo | reiniciar | estilo <n> | estela <n>`.
- Texturas con `tools/gen_mage_textures.py` y `tools/gen_broom_cosmetics.py`.

## Novedades de la v0.29.0

- **Aldea Arcana:** una aldea mágica que aparece (rara) dentro del Bosque Arcano. Plaza circular de ladrillo con un círculo de amatista y una fuente de maná con cristales al centro, la **Torre del Mercader** al norte (dos pisos, tejado piramidal de escaleras arcanas con aguja de amatista, estantes, mesa de encantamiento arriba), tres casitas con cama, jardines de cristales de maná, dos estanques y farolas. El terreno se allana solo y los árboles no crecen encima. La aldea gira al azar. Es una estructura real: `/locate structure magiaclover:aldea_arcana`. Para probarla en cualquier sitio: `/place structure magiaclover:aldea_arcana`.
- **Mercader Arcano:** vive en la torre y no se aleja de su mostrador. Los monstruos no le hacen daño. Acepta **páginas antiguas** (las que sueltan los magos errantes) y vende solo ingredientes y decoración: Poción de Maná (3), retoños arcanos (2 por 4), madera, troncos y hojas arcanas (1 por 6-8), hongos lumínicos y flores de maná (2 por 4-6), cristales de maná (3 por 3) y **Tinta del Olvido** (16 páginas, 2 al día). Nunca vende catalizadores, reliquias ni grimorios. Repone existencias cada día.
- **Poción de Maná:** se bebe con un grimorio y devuelve el 45 % del maná máximo; devuelve el frasco. Receta sin forma: 3 Flores de Maná + 1 frasco de cristal.
- Huevo de generación del Mercader en la pestaña creativa. Texturas con `tools/gen_mage_textures.py`.

## Novedades de la v0.28.0

- **Bosque Arcano (bioma mágico):** un bosque de ensueño que sustituye a una parte de los bosques normales del mundo (vía TerraBlender). Árboles morados de tres formas (altos, curvos y bifurcados) con troncos de vetas luminosas, hojas que brillan y sueltan motas de luz, hierba y agua de otro color, niebla lila y esporas en el aire.
- **Flora propia:** Flor de Maná (brilla y suelta chispas), Hongo Lumínico (hongo azul que ilumina el suelo) y Cristal de Maná (racimo translúcido; al picarlo da 2-4 fragmentos de amatista, o él mismo con toque de seda: una fuente nueva de amatista para la brújula y la Tinta del Olvido).
- **Madera arcana:** tronco (se desbasta con hacha), tablones, escalera, losa, hojas y retoño (crece con el tiempo o con harina de hueso). Las hojas pueden soltar retoños, palos y, rara vez, amatista.
- **El maná fluye mejor aquí:** dentro del bosque recuperas maná un 50 % más rápido. Los magos errantes aparecen con más frecuencia en este bioma. Hay maldiciones, minas y portales rotos como en cualquier bosque.
- **Dependencia nueva:** hay que instalar **TerraBlender 1.20.1 (3.0.1.7 o superior)** en la carpeta mods junto al jar, tú y todos tus amigos. Los mundos que ya existen reciben el bioma solo en las zonas nuevas que generes.
- Probar: `/locate biome magiaclover:bosque_arcano`. Los assets se generan con `tools/gen_arcane_forest.py`.

## Novedades de la v0.27.0

- **Magos errantes:** un mago como tú, con túnica, sombrero de pico y capa en 3D, camina por cualquier bioma del mundo exterior (de forma rara) con un grimorio al azar. Hay un solo mob y en cada aparición se sortea el libro entre todos los que existan y el nivel: **Aprendiz** (64 %), **Mago** (26 %), **Mago Avanzado** (8 %) y **Archimago** (2 %). Cuanto más fuerte, más raro, más vida, más daño, ataques más seguidos y más probabilidad de volar en escoba (5 / 20 / 40 / 50 %).
- **Cómo te detectan:** sienten el maná. Te atacan si llevas el grimorio sacado, si te acercas a menos de 10 bloques o si los golpeas. No atacan a jugadores en creativo.
- **Ataques por libro:** cada libro trae 3 ataques firma (Plantas: Cañón de Flor, Látigo de Vides, Zarzas; Cuervos: Plumas Afiladas, Bandada, Peste Negra; Godspeed: Estampida, Rayo Cinético, Estela; Rey Maldito: Corte, Flecha de Fuego, Telaraña; Baraja: Dado, Lluvia de Cartas, Ruleta). Los avanzados y archimagos usan más de uno.
- **Archimago:** aviso en pantalla al detectarte, aura del color de su libro y, por debajo del 50 % de vida, **la ultimate de su libro** (más ligera que la tuya y sin destruir terreno). Suelta más páginas antiguas, experiencia y a veces Tinta del Olvido.
- **Libros nuevos sin trabajo extra:** si un libro nuevo no tiene texturas ni ataques propios, el mago usa una túnica, sombrero y capa teñidos con el color del libro (`BookType.color`) y ataques genéricos (proyectil, rayo, explosión con aviso y una ultimate genérica). Las texturas y ataques a medida son una mejora opcional (`textures/entity/mage/skin_<libro>_<nivel>.png`, `gear_...`, `glow_...`; script en `tools` del proyecto). Prueba del modo automático: `-Dmagiaclover.genericMage=baraja,rey_maldito`.
- **Huevo de generación** del Mago errante en la pestaña creativa. Para probar: `/summon magiaclover:mago ~ ~ ~ {Tier:3,Book:2,Broom:1b}` (Tier 0-3, Book 1-5).

## Novedades de la v0.26.0

- **Misión de ascenso arreglada:** el objetivo A de Rey Maldito (maldiciones exorcizadas, meta 25) y de Baraja del Bufón (Jackpots, meta 8) ahora cuenta de verdad. Antes no sumaba nada.
- **Ruinas de entrada propias:** Shinjuku (templo con torii rojos, tejado de pizarra, aguja maldita y dos maldiciones de guardia) y Casino Carmesí (marquesina dorada con cartel de rombo y pica, suelo de tablero, dados gigantes y cintas).
- **Brújula de Ruinas con menú:** clic derecho abre un menú para elegir qué ruina buscar (cualquiera o una de las 5 mazmorras, hasta ~3000 bloques). Shift + clic derecho busca la última elegida. La brújula se craftea sin forma con una brújula, un fragmento de amatista y una página antigua.
- **Nuevos nombres:** el grimorio de Plantas ahora es "Corona del Bosque Eterno" y el de Cuervos "Réquiem de Medianoche".

## Novedades de la v0.25.1

- **Santuario Malevolente (ultimate del Rey Maldito)** rebalanceado a un daño total parecido al del Torbellino de Godspeed (~477 por enemigo): Shrine ~430 (un Warden de 500 de vida queda con poca) y Calamity ~525 (un poco más que Godspeed). 75 % en cortes constantes durante 20 s y 25 % en un tajo final.

## Novedades de la v0.25.0

- **Tinta del Olvido** (`tinta_olvido`): receta sin forma con 2 páginas antiguas, 1 tinta luminosa, 1 perla de ender y 1 fragmento de amatista.
- Clic derecho con la tinta en el altar: tu libro actual **queda dormido** con todo su progreso (nivel, hojas, hechizos, evolución, escoba, misiones) y el altar sortea un libro **nuevo** que aún no tengas (siempre de 3 hojas).
- **Shift + clic derecho** con la tinta: recorre las opciones (libro nuevo al azar o cada libro dormido); luego clic derecho para despertar el elegido, con su progreso intacto.
- Espera de 10 minutos de juego entre cambios (en creativo no hay espera). Hacen falta las mismas estanterías que para el primer libro.
- Los libros dormidos se guardan con el jugador y sobreviven a la muerte. `/magiaclover reiniciar` los borra.

## Novedades de la v0.24.0 — catalizadores y armaduras de mazmorra

- **Drops raros por mazmorra:** Núcleo de Savia (Espora/Brote del bosque), Ojo del Cultista (Cultistas y Cuervos), Cristal de Trueno (Corredores y Chispas de Godspeed), Fragmento Maldito (maldiciones temidas y élite de Shinjuku) y Ficha Marcada (Mammón y el botín del Casino). Los mini-jefes de cada mazmorra los sueltan con mucha más probabilidad.
- **Catalizadores:** cada drop raro se combina en la mesa de crafteo con otros ingredientes (vanilla y del mod) para crear el catalizador de su mazmorra.
- **Forja en el altar:** clic derecho en el altar con una pieza de **armadura mágica** (v0.23) para que flote y absorba la magia (60 puntos de estanterías cerca). Después, clic derecho con un catalizador: la pieza se transforma en la de esa mazmorra, conservando los encantamientos. Shift + clic con la mano vacía recoge la pieza.
- **5 armaduras de mazmorra** (20 piezas), todas con los mismos números, los mejores del mod (armadura 28, dureza 5, durabilidad ×58): Savia Eterna (Plantas), Cuervo Nocturno (Cuervos), Relámpago (Godspeed), Rey Maldito (Shinjuku) y Bufón (Casino Carmesí). Cada una tiene **modelo 3D propio al llevarla puesta**, textura propia y sprite de inventario propio.
- **Bonus con el set completo:** Savia: Regeneración I + Resistencia I · Cuervo: Velocidad I + Caída lenta + Visión nocturna · Relámpago: Velocidad II + Prisa I · Rey Maldito: Fuerza I + Resistencia al fuego · Bufón: Suerte III + Salto mejorado.

## Novedades de la v0.23.0 — equipo mágico

- **Armadura y herramientas mágicas** (yelmo, peto, grebas, botas, espada, pico, hacha, pala y azada), mejores que la netherita: armadura total 24 (netherita 20), dureza 4, durabilidad ×46 (netherita ×37), herramientas con 2800 usos (2031), más velocidad y daño, y encantabilidad 25. Resisten el fuego y se reparan con páginas antiguas.
- **Cómo se fabrican:** mesa de herrería con la pieza de netherita (conserva sus encantamientos) + 2 páginas antiguas (una en la plantilla y otra como material).
- Texturas propias de inventario y de armadura puesta en tonos violeta y oro. Las piezas por mazmorra con modelo 3D propio llegan en la v0.24.

## Novedades de la v0.22.0 — evolución del grimorio y reliquias de Shinjuku y el Casino

- **Reliquias nuevas**: el **Ojo de Noxael** (jefe final de Shinjuku, libro del Rey Maldito: visión nocturna y resistencia mientras lo llevas) y la **Ficha de Mammón** (jefe del Casino Carmesí, Baraja del Bufón: suerte). Se entregan a todos los jugadores al vencer al jefe.
- **Ritual de evolución en el altar** (solo grimorios de 4 hojas): con **Shift + clic derecho** pones tu grimorio sobre el altar (hacen falta 60 puntos de estanterías cerca; la mágica vale el triple). El libro flota y absorbe la magia de las estanterías. Con **clic derecho** y la reliquia del jefe de la mazmorra de tu libro (Yggra, Morvath, Kairós, Noxael o Mammón) la reliquia gira hacia el libro: tiembla la pantalla, suena un estruendo y aparece "✦ DESPERTAR ✦". Con Shift + clic recoges el libro si te arrepientes.
- **La ultimate ahora exige haber evolucionado el grimorio.** Quien ya la tenía la pierde hasta evolucionarlo.

## Novedades de la v0.21.1 — palanca en Shinjuku, Jackpot más raro y escobas completas

- **Shinjuku: palanca para abrir la siguiente zona** (solo en esta mazmorra; las demás no cambian). Al completar cada fase (oleada de la calle, Soren, Magmor y Aurelio) la compuerta de entrada de la zona se abre y, en el sitio por donde hay que seguir, aparece una **palanca sobre una linterna marina con un letrero "⚡ PALANCA – Abre …"**. La compuerta de salida **solo se abre al accionarla**, y aparece un recordatorio si pasas un rato sin hacerlo. Si la oleada de la calle se atasca (quedan ≤ 3 maldiciones sin cambios por ~45 s), las maldiciones sobrantes se descartan para no bloquear la mazmorra.
- **La Casa Siempre Gana**: arreglado el brillo/disco gigante que cubría la pantalla cuando la cámara quedaba pegada a un dado iluminado por el foco (columna de luz, halo y títulos flotantes ahora se desvanecen al acercarse; cualquier destello grande hace lo mismo).
- **Jackpot de la Baraja mucho más raro**: ahora ~2,5 % por tirada (antes ~12 %), y las rachas lo suben mucho menos. El secreto **Forma Comodín** se desbloquea con **5 Jackpots** (antes 10).
- **Casino Carmesí: metas de fichas mucho más altas**: ahora son **3×, 5× y 8×** las fichas iniciales por zona (con 300 fichas: **900, 1500 y 2400**; antes 450, 750 y 1050). El bono de cortesía al cruzar cada meta no cambia.
- **Baraja del Bufón — daño sin Jackpot reducido** para quedar en proporción con Plantas y Godspeed (los Jackpots **no** cambian): *Dados Rebotadores* ~½ del daño (≈9 por tirada normal, antes ≈17), *Mano de Póker* soldados-naipe con ~45 % del daño por golpe, *Tragamonedas* 6 / 12 / 26 (antes 8 / 18 / 38), *Ruleta* ~55 % de daño y *Truco de Carta* 5 en vez de 8 al sacar buena tirada.
- **Escobas de Rey Maldito y Baraja del Bufón**, con visuales y vuelo propio (Plantas, Cuervos y Godspeed ya los tenían):
  - **Rey Maldito — "Zancada del Rey"**: madera ennegrecida con venas rojas que laten, **vendas con sellos atadas a la cuerda** (algunas manchadas de sangre), un **dedo momificado colgando** de la punta y un aura roja tras la paja; humo maldito rojo y negro y almas. Vuelo pesado: gira más despacio, acelera con calma y **se desliza lejos al soltar**; al pulsar el impulso (Ctrl) da un **Tajo**: empujón instantáneo, onda de maldición y **×2 de velocidad** dejando tajos rojos en la estela.
  - **Baraja del Bufón — "Vuelo del Bufón"**: mango con cinta en espiral carmesí y oro, **cartas clavadas en la paja**, **dados y cascabeles colgando** que se balancean con el viento, **ficha dorada giratoria** y confeti/notas/destellos. Vuelo ligero y juguetón (vaivén y bamboleo). El impulso es una **Tirada de impulso**: se lanza un dado y la cara decide la velocidad (×1,45 a ×2,3; el **6 = JACKPOT ×3** es muy raro), con campanita, confeti y mensaje en pantalla.

## Novedades de la v0.21.0 — Casino Carmesí y Mammón, Serafín de la Casa

La mazmorra del **Libro 5 (Baraja del Bufón)**: un casino infernal donde **casi nada se pelea: todo se apuesta**. Se entra por una ruina con portal (como las demás mazmorras) y se llega a un salón enorme rojo, negro y dorado (candelabros, cortinas de terciopelo, alfombra roja, filas de tragamonedas y mesas) donde **se ven todas las zonas desde la entrada**: están separadas solo por **cintas de casino** (postes dorados con cuerda de terciopelo rojo) que se abren al cumplir la meta.

- **Fichas compartidas**: el grupo entra con **300 fichas (+100 por cada jugador extra)**, todas en un mismo bolsillo que se ve en un panel arriba a la izquierda. Para abrir la siguiente cinta hay que llegar a la meta de la zona (**3×, 5× y 8× la cantidad inicial** desde la v0.21.1, antes 1.5×, 2.5× y 3.5×; al cruzar cada meta la casa regala un pequeño bono). Si se acaban las fichas (y no hay apuestas en juego) antes del jefe, **la mazmorra expulsa a todos como si hubieran muerto** ("No eres digno").
- **3 zonas + sala del trono**, cada una con **al menos 3 mesas** para que varios jugadores apuesten a la vez, y **NPC crupieres originales que no atacan** (clic derecho): **Monsieur Naipe**, **Señor Dado**, **Lord Calavera** y **Madame Ficha**, además de **La Tragaperras** (una máquina viviente) y **El Cajero** en la entrada.
- **Blackjack (21) estilo "Gamble With Your Friends"**: pantalla en primera persona con el crupier, sus guantes blancos, cartas grandes y botones PEDIR / PLANTARSE / DOBLAR. Paga 3:2, el crupier se planta en 17, se puede doblar y **cinco cartas sin pasarse (Charlie) ganan 2 a 1**. También hay **ruleta** (con *la partage* en el cero), **tragamonedas** y mesas **VIP** (apuesta mínima 50). Apuesta mínima 5; máximas 500 / 2000 / 1500 / 100 según el juego.
- **El jefe espera en su trono**, al fondo, y se ve desde la entrada. Cuando **todo el grupo** llega a la sala del trono, Mammón propone una **apuesta al azar** (cara o cruz, rojo o negro, par o impar, alto o bajo, carta roja o negra): hay que **pararse en una de las dos casillas del suelo** (quien no elige ninguna, pierde). **Si el grupo pierde**, Mammón se ríe, se levanta y salta a la arena diciendo que sus almas son suyas: los perdedores reciben **"Alma empeñada" (−3 corazones durante el combate)**. **Si gana**, se levanta furioso ("nadie le gana a la casa"), empieza con menos vida y los ganadores reciben Absorción.
- **Mammón, Serafín de la Casa**: jefe **colosal** (más grande que los demás), con máscara de porcelana, aureola-ruleta, alas de cartas y guantes enormes. Vida base 2600 (+55 % por jugador extra). A **66 % y 33 %** se detiene y ofrece un **Doble o Nada** (ruleta rojo/negro): si el grupo pierde, Mammón recupera 6 % de vida; si gana, recibe daño extra y queda aturdido. Ataques: **lluvia de cartas**, **golpe de puños con zona bloqueada**, **barrido**, **volea de fichas**, **la ruleta canta** (sectores del suelo que castigan: el verde y el color contrario al que sale), **lluvia de dados**, **casillas de ajedrez** y **jackpot** (pilares de luz). Cada fase es más rápida y la última ataca en furia.
- **Al vencerlo**: cofre de botín y portal de salida dorado y rojo. Nunca da un grimorio de 4 hojas, como el resto de jefes.
- **Muerte**: en el combate también se expulsa a quien muere ("No eres digno"), igual que en las otras mazmorras.
- Comandos de prueba: `/magiaclover mazmorra entrar casino`, `/magiaclover mazmorra ruina casino`, `/magiaclover mazmorra casino fichas <n>`, `casino etapa <0-7>` y `casino jefe <1-8 | 11-100>` (fuerza un ataque o fija la vida del jefe en %).
- Incluye además todo lo de la v0.20.1 (más abajo).

## Novedades de la v0.20.1 — arreglos de La Casa Siempre Gana

- **Música**: se cortaba justo al teletransportar a la carpa (el juego detiene el sonido al cambiar de dimensión), por eso no se oía. Ahora se relanza sola, el bucle ya no tiene cortes, suena a volumen completo y usa el volumen general (no depende del control de "Música").
- **Dado gigante pegado a la cara**: si morías dentro de la carpa (o volvías al mundo) el cliente conservaba el estado de la ultimate y seguía dibujando dados, guantes y marcador en el lugar equivocado. Ahora todo se descarta al cambiar de mundo, al reaparecer y por tiempo máximo; además los dados grandes se vuelven transparentes cuando la cámara está pegada a ellos.
- **Morir en la carpa es morir de verdad**: ya no te expulsa como una mazmorra ("No eres digno"). Tus objetos caen donde estabas antes de que la ultimate te llevara. Si la ultimate se usa dentro de una mazmorra (no hay teletransporte), la expulsión sigue igual.

## Novedades de la v0.20.0 — La Casa Siempre Gana, ahora en una carpa propia

La ultimate del Libro 5 se rehízo por completo: ya no dibuja un piso gigante sobre el terreno (se veía de baja calidad al ser tan grande) sino que ocurre en una **carpa de circo ya construida**.

- **Cómo empieza**: al lanzarla crece un círculo de luz de **60 bloques** en el suelo. A los **3.5 s** todo lo que siga dentro (aliados, enemigos, hasta 20 mobs hostiles; nunca jefes) es llevado a la carpa. Quien salga corriendo del círculo a tiempo se salva. Al terminar todos regresan **exactamente donde estaban**.
- **La carpa** (100 bloques de diámetro, en una dimensión propia `magiaclover:casino`, así que tu mundo nunca se toca): piso ajedrezado rojo/blanco con líneas negras y confeti, gradas rojas y blancas, escenario con cortinas moradas, lámpara de cadena, piezas de ajedrez gigantes, paredes y techo rayados de circo, y una **pared invisible** que no deja salir. Las gradas son solo decorado; los hechizos no rompen la construcción.
- **En mazmorras no hay teletransporte**: ocurre en el sitio, sin tocar el terreno (como las demás ultimates).
- **Mucho más caótica**: dos guantes blancos gigantes lanzan **dados enormes** que **rebotan por toda la pista** haciendo daño y dejando cráteres con forma de punto de dado. Cuando un dado se detiene, su cara decide un **evento**, y en cuanto los eventos terminan (o casi) se lanzan los siguientes dados. Son 5 rondas (2/3/3/3/4 dados) y al final el **777**, que barre toda la pista (los ataques llegan hasta los bordes: no hay dónde esconderse).
- **15 eventos distintos** según la cara del dado: lluvia de monedas que curan, lluvia de cartas afiladas, cañones de confeti explosivo, tragamonedas colosal con pilares, ruleta gigante (rojo/negro/verde), lluvia de dados, fichas rodantes, reflectores, casillas ajedrezadas que castigan un color, ejército de soldados-naipe aliados, racha de suerte, doble lanzamiento, torres de bloques temporales que se derrumban, bomba del bufón y el 777 final.
- **Show de luces antes de cada evento**: cuando un dado está por decidir el evento, la carpa se oscurece, cinco reflectores de colores barren la pista con un **redoble de tambor** y al final todos apuntan al dado, que queda iluminado con una columna de luz y el **nombre del evento flotando en grande** sobre él, con un golpe de platillo y metales al revelarlo.
- **Gradas de circo** (como las de un circo de verdad): seis filas escalonadas de butacas (rojas y negras) repartidas en diez cuñas, con pasillos de cuarzo, barandales de madera, una barda acolchada roja alrededor de la pista, banderines colgando de la pared de la carpa y algunos espectadores sentados con cabeza de mob. Son solo decoración: quedan detrás de la pared invisible y no se pueden alcanzar ni romper.
- **HUD**: marcador **RONDA n/5** arriba a la izquierda y un **mini título por evento** arriba al centro (con la cara del dado, el nombre y una descripción corta). No se encima con otros textos.
- **Música de fondo**: durante toda la ultimate suena en bucle y a volumen completo la parte final de *Butcher Vanity* (versión jazz de Matt Dusk), con fundido de entrada y de salida; se corta con el 777. Para uso privado: quita `casa_music.ogg` si algún día publicas el mod.
- **Sonido de casino** (17 sonidos nuevos): monedas, lluvia de fichas, tragamonedas girando y ganando, jackpot, ruleta, canica, traqueteo de dados, golpe seco de dos bloques gigantes al rebotar, cañones, campana, bomba, cartas, alarma, redoble de tambor y golpe de espectáculo.
- **Daño total proporcional a las demás ultimates** (≈330–350 por enemigo que no esquive nada).
- **Arreglo**: los círculos mágicos de suelo (por ejemplo, el que gira alrededor de la ruleta) salían cortados en cuestas, arena o nieve. Ahora son una malla que sigue el relieve, y se corrigió un lote de dibujo que dejaba sin vaciar los círculos de los libros 4 y 5.
- **Optimización**: menos partículas (se ajustan además a *Partículas* de las opciones del juego), menos segmentos en anillos, conos y ondas, sin el disco translúcido gigante del círculo de 60 bloques, reflectores secundarios reducidos cuando hay varios dados, y la carpa se construye en tiras pequeñas mientras crece el círculo (solo la primera vez que se usa; después queda guardada).
- Comandos de prueba: `/magiaclover lanzar casa_gana` y `/magiaclover casaevento <0-14>` (fuerza un evento durante la ultimate).

## Novedades de la v0.19.0 — Libro 5: Baraja del Bufón

Un grimorio de casino con aire de Pierrot/Arlequín (carmesí, crema, dorado y celeste, rombos, palos ♠♥♦♣, guantes blancos). Aparece en el altar junto a los demás libros.

- **La Tirada**: cada hechizo lanza un dado de 6 caras (se ve flotando sobre tu mano): **1 Pifia** (~70 % de potencia, efecto cómico, +1 ficha), **2-3 Normal**, **4-5 Buena** (~+25 % y efecto extra), **6 JACKPOT** (versión especial mejorada con fanfarria y +5 fichas). Hay **Racha** (varias tiradas altas seguidas inclinan la suerte a tu favor, un 1 la reinicia), una protección contra mala suerte (no sale un 1 justo después de otro) y **fichas**: una ficha repite automáticamente un 1, y agachado con 2 o más fichas haces una **Apuesta** (dos dados, te quedas con el mejor). El HUD muestra fichas, racha y el último dado.
- **Hechizos**: **Dados Rebotadores** (inicial), **Mano de Póker** (soldados-naipe con ojos, moños y guantes que caminan y atacan; en Jackpot, una *Escalera Real* dorada que explota), **Tragamonedas** (símbolos, 3 iguales pagan 2/6/12 y el 777 llueve monedas que curan), **Ruleta de Casino**, **Truco de Cartas** (teletransporte/intercambio con aliados), **Doble o Nada** (escudo que se duplica o cuesta maná).
- **Ruleta de Casino**: una ruleta europea de 37 casillas (rojo, negro y el **0 verde**) aparece sobre el terreno y gira con una canica que da vueltas, cae y rebota; 3 rondas. Apuestas **ROJO** (daño) o, **agachado**, **NEGRO** (control: lentitud y debilidad). Si la canica cae en tu color el efecto es completo, en el otro color solo 35 %, y en el **0 verde** x2,2 con aturdimiento y gran bono para tus aliados. Jackpot: la última ronda es un *Pleno al cero (35 por 1)*.
- **Secreto — Forma Comodín** (se desbloquea con 5 Jackpots; el Jackpot sale solo ~2,5 % de las tiradas, así que cada uno cuesta): sombrero de bufón con cuernos y cascabeles, guantes gigantes, el dado nunca baja de 3 y los Jackpots dan el doble de fichas.
- **Ultimate — La Casa Siempre Gana**: una carpa de circo de **60 bloques de radio** con un tablero numerado gigante en el suelo; la Casa tira un dado gigante cada 5 s (dado de daño a todos los enemigos, dados que caen del cielo) y premia a los aliados en casillas SAFE; la última tirada es siempre un **777**. En mazmorras **no se dibuja el piso** y todos tus aliados reciben el bono SAFE. Como el resto de ultimates, solo se puede lanzar con ≤50 % de vida y no modifica terreno dentro de mazmorras.
- **Visuales sin estirarse**: el piso de la ruleta y de la ultimate ahora se dibuja como un cuadro por bloque, pegado a la cara superior real de cada bloque (hielo, escalones, nieve, agua), así que ya no se deforma ni se "riega" la textura en terrenos irregulares. Es solo visual (no cambia ni un bloque) y se recorta a lo lejos para cuidar el rendimiento.
- Idiomas: inglés, español (México) y español (España).

## Novedades de la v0.18.7

- **Flecha del Infierno más destructiva con el terreno**: el cráter ahora es mucho mayor (radio 13, hasta 5 de profundidad y 9 de alto; en Calamity radio 20, 9 de profundidad y 15 de alto) con más magma y fuego alrededor. El daño y su radio siguen igual que antes (radio 9 / 45 de daño; Calamity 14 / 90).
- **Pilar de fuego de Calamity**: ahora se ve como un pilar de luz hecho de fuego (basado en la imagen de referencia: cortina de líneas verticales de luz, núcleo blanco, capas naranjas y rojas, base en forma de cuenco con ondas de choque y brasas que suben), 90 bloques de alto. Su daño y hitbox no cambian (radio 14, 8 de daño por segundo durante 6 s).

- **Noxael**: la escena de invocación y el combate no empiezan hasta que todos los jugadores estén a menos de 32 bloques del Invocador (se avisa cuántos faltan).

- **Parkour de azoteas (Shinjuku)**: si te caes en cualquier punto, vuelves al **inicio** del parkour **sin daño** (antes volvías a la última azotea con 2 de daño).
- Los saltos del parkour son exactamente 1 bloque más cortos que antes (siguen siendo un reto). Solo afecta a mazmorras nuevas; las ya construidas conservan sus huecos, pero la caída sin daño sí aplica.
- **Puertas tras los jefes**: además del aviso de muerte, Shinjuku ahora comprueba que el jefe (Soren, Magmor, Aurelio) ya no exista y abre la siguiente zona igualmente.
- **Magmor** ya no se queda flotando tras el meteorito: la gravedad se le restaura al terminar el ataque, o si pierde a su objetivo a mitad del ataque.

## Novedades de la v0.18.6

- **Umbra** (el espíritu de Soren) rediseñado: más alto y ancho, con cráneo colosal de sonrisa de colmillos, ojos fantasma, capucha y cuernos largos, costillar con núcleo maldito, garras largas y jirones de niebla. Hitbox 2.2 x 5.4.
- Corregido: si el mundo se cerraba y volvía a abrirse con un jefe de Shinjuku vivo, el jefe perdía sus datos (instancia, andén, espíritu). Soren ya no lanzaba el rayo y la entrada del metro no se abría al matarlo. Ahora los jefes guardan esos datos y se recuperan.
- **Meteorito de Magmor**: las bolas de fuego ya no caen sobre quien está dentro de un círculo azul activo (caen cerca, fuera de los círculos). Quien está fuera sí sigue siendo el objetivo.

## Novedades de la v0.18.5

- **Santuario Malevolente** ahora destruye una **media esfera**: el suelo ya no se toca, pero hacia los lados y hacia arriba corta igual (mismo radio). Durante la ultimate aparecen **surcos largos** en el suelo al azar (3 a 10 bloques de largo, 2 de profundidad, en direcciones aleatorias). No afecta a las mazmorras.

## Novedades de la v0.18.4

- Corregido: en el Rey de la Era Heian la cámara en primera persona se quedaba a la altura normal; ahora sube con el cuerpo de 4 bloques.

## Novedades de la v0.18.3

- Idiomas separados: **inglés**, **español (México)** y **español (España)** tienen cada uno su propia versión de nombres y descripciones. Los nombres en inglés son equivalentes épicos (por ejemplo Unseen Blade, Rain of a Thousand Cuts, Malevolent Sanctuary). Los mensajes y títulos escritos directamente en el código (avisos de jefes y barras de acción) siguen solo en español.

## Novedades de la v0.18.2

- El grimorio ahora se llama **Rey Maldito** y sus hechizos tienen nombres épicos en español: Filo Invisible, Lluvia de Mil Cortes, Telaraña del Verdugo, Flecha del Infierno, Renacer Maldito, Muralla de Cuchillas, Santuario Malevolente (ultimate) y Rey de la Era Heian (secreto).

## Novedades de la v0.18.1

- Corregido: el ícono de la ultimate **Malevolent Shrine** se veía como textura perdida (morado y negro). Ahora tiene su ícono de santuario.

## Novedades de la v0.18.0

- **Jefe final de Shinjuku: Noxael, Polilla del Fin** (calle final). Una polilla colosal (unos 12 bloques, de piernas largas) con cabeza de monstruo (colmillos, mandíbulas de insecto, ojos compuestos) cubierta por **vendas doradas cruzadas con ojos** y rodeada de un **halo de alas de polilla** estilo serafín, antenas de pluma, una **espada de quitina lunar** y una **Rueda Lunar** que flota detrás de su cabeza. Es un diseño original, inspirado en la idea de un guardián que se adapta.
- **Escena de invocación**: un Invocador hace los sellos, la pantalla se oscurece y salta una ráfaga de líneas, Noxael aparece vendado y del tamaño de un jugador, las vendas se tensan y se rompen mientras crece, ruge (título, nombre y barra de vida) y de un revés lanza al invocador contra un edificio. Los jugadores quedan quietos durante la escena (unos 15 s).
- **Adaptación (la Rueda Lunar)**: Noxael recuerda qué tipo de daño le haces (físico, proyectiles, magia, fuego/explosiones). Cuando acumulas demasiado de un mismo tipo, la rueda gira, él gana resistencia a ese tipo (hasta 70 %) y queda **expuesto 4 s** (+25 % de daño). La resistencia se va olvidando poco a poco: cambia de método. Además gira sola al 66 % y al 33 % de vida, con una onda de choque. La barra de vida muestra su resistencia actual.
- **Tajo del Horizonte**: lo usa seguro al bajar del 85 % y después cada cierto tiempo. Línea de aviso, 1 s para salir de ella y un corte vertical de 150 bloques que **atraviesa cualquier cobertura** (40 de daño) y deja una grieta que quema. En la fase 3 son dos cortes en cruz. Tras el corte Noxael queda agotado.
- Otros ataques: triple tajo, puño sísmico, embestida alada, ráfaga de alas, polvo lunar (orbes en abanico) y derrumbe de cascotes. Tres fases (100 %, 66 %, 33 %).
- **Mazmorra Shinjuku siempre de noche** (medianoche fija) y el **metro ahora está enterrado en roca** además de sellado con hormigón.
- **Magmor** pasa a tener el tamaño de un jugador y un modelo nuevo y mucho más detallado (armadura de obsidiana, horno en el pecho, martillo de fragua).
- **Meteorito de Magmor rediseñado**: ya no vale esconderse. Aparecen **círculos azules** en el suelo, hay que estar dentro cuando acaba cada pulso (dos veces, y los círculos cambian de sitio; el siguiente se ve en naranja) y dentro del último al impactar. Además caen bolas de fuego.
- Comandos de prueba: `/magiaclover mazmorra etapa 9` te lleva a la calle final (camina unos pasos y empieza la escena).

## Novedades de la v0.17.0

- **Nueva mazmorra: Shinjuku** (portal magenta, ruinas de pizarra). Ciudad en ruinas al anochecer: calle con una oleada de maldiciones, estación de metro larguísima, plaza en llamas, torre con parkour de azoteas y una calle final abierta (el jefe final llega en la próxima versión).
- **Soren, Filo del Andén** (metro): espadachín del tamaño de un jugador con su espíritu guardián **Umbra** (2×). Combos, tajos, ondas, sello de quietud. Al 33 % de vida Umbra carga un **rayo que cruza todo el andén**: sal de la línea o escóndete tras un pilar.
- **Magmor, Herrero de Ceniza** (plaza): bolas de fuego, erupciones de lava y enjambres de insectos que explotan en llamas. Al 33 % invoca un **meteorito** (en la v0.18.0 se cambió: ahora hay que pisar círculos, no esconderse).
- **Aurelio, Vigía del Alba** (azotea): orbes que atraen y repelen, campo **Infinito** que frena y detiene proyectiles. Al caer asciende en la luz del amanecer; después dos orbes giran, suben y se funden en una nova que ciega unos 2 s: **escóndete tras una estructura sólida**.
- Comandos de prueba: `/magiaclover mazmorra entrar shinjuku`, `mazmorra etapa <0-9>`.

## Novedades de la v0.16.0 (Libro 4: Rey Maldito, etapas 3 y 4)

- **Forma Calamity**: con la Forma Heian activa, todas las habilidades cambian a su versión Calamity (más daño, más alcance, cortes más gruesos con borde rojo): Desmantelar 12 de daño y corte cargado de 6 s que arrastra y cava, Tajo de 24 bloques con Wither al final, Fuga con pilar de fuego y cráter de radio 14, Rejilla de 64x64 con rayos, Técnica inversa de 3 corazones/s. El regenerado de maná baja al 50 %.
- **Corte del Mundo** (la Telaraña en Calamity): lánzalo 3 veces (con 2 s entre cada una y menos de 1 minuto); abre una zanja de 5 de ancho, 96 de alto y 80 de largo con 100 de daño. Si pasa el minuto falla y hay 10 s de recarga; si sale bien, 2 min.
- **Santuario Malevolente** (ultimate): un templo aparece detrás de ti 20 s; radio 45 (Shrine) o 55 (Calamity), 6 o 7 de daño por segundo, cortes constantes, lentitud y destrucción del terreno de dentro hacia fuera. Sin destrucción en mazmorras. Sigue la regla de las ultimates (4 hojas, mitad de vida, barra de carga).
- **Forma Heian**: ahora es tu mismo cuerpo a escala uniforme (sin estirar), de 4 bloques de alto, y con 4 brazos.
- **Marcas de la cara** en alta resolución (frente, mejillas, puente de la nariz, barbilla) según la referencia.
- El Libro 4 ya sale en el altar como los demás.

## Novedades de la v0.15.0 (Libro 4: Rey Maldito, etapa 2)

- **Hechizos de la forma Shrine**: Desmantelar (corte 6 de daño, segundo corte tras 2 s con otra orientación; mantén R para 7 cortes), Tajo (canal de 7 s sobre todos los enemigos a 12 bloques), Telaraña (agachado, 17x17, 25 de daño, quita 2 bloques de profundidad), Fuga (mantén R para apuntar la flecha de fuego, explosión de radio 9 con cráter y magma), Técnica inversa (cura 2 corazones/s durante 6 s + resistencias) y Rejilla de Desmantelar (pared 16x16 que arrasa).
- **Forma Heian** (hechizo secreto): transformación con invulnerabilidad, rayo visual, 30 corazones, hitbox de 1x4 bloques, cuatro brazos y marcas. Dura 1 minuto y la recarga de 1:30 empieza al terminar.
- **Maldiciones** con más detalle (dientes, garras, tentáculos de dos segmentos) y las de élite miden 1.9x (temida 1.3x).
- La destrucción de terreno del libro se apaga en mazmorras y se controla con la gamerule `magiaCloverDestruccion` (por defecto activa); se reparte en lotes por tick para no dar lag.
- El libro sigue sin salir en el altar hasta terminar las etapas siguientes (`/magiaclover dar <jugador> rey_maldito 3`).

## Novedades de la v0.14.0 (Libro 4: Rey Maldito, etapa 1)
- Nuevo libro **Rey Maldito** (solo con `/magiaclover dar <jugador> rey_maldito <3|4>` hasta terminar sus hechizos; después saldrá del altar como los demás): portada, modelo 3D, círculo mágico propio y hechizo secreto **Forma Heian** (aún sin efecto).
- **Dedo del Rey Maldito**: se come (Wither 5 s + mareo). Comer 20 en total desbloquea la Forma Heian.
- **Maldiciones** (3 especies originales × 3 rangos: común, temida, élite): Mutante Encorvado (salta sobre ti), Bestia Sonriente (golpe de área) y Pulpo Maldito (flota y lanza maldiciones). Común = zombi (20 de vida, 3 de daño); temida 45/6; élite 90/10. Solo las élite sueltan el dedo (15 %). Aparecen en el Overworld de noche/oscuridad.
- **Círculo de anuncio**: los hechizos de este libro muestran 1 s un círculo mágico detrás del jugador (a la altura de la espalda y la cabeza).

## Novedades de la v0.13.2
- **Mazmorra de Godspeed**: las zonas 2 y 3 de carrera (Galería del Trueno y Pista de Aceleración) ahora tienen obstáculos: paredes con hueco (slalom), vallas, fosos de agua que se cruzan con placas de impulso, emboscadas de enemigos y dispensadores. La primera zona sigue siendo recta.
- **Circuito de saltos** rediseñado: la primera parte es recta; tras el primer guardado hay parkour real (subidas, bajadas, izquierda/derecha) con placas de impulso. La puerta está sellada con barrotes: hay que llegar a la plataforma de la **palanca**, abrirla y hacer otro parkour hasta la salida. Puntos de guardado: si caes al agua vuelves al último.
- Vuelo de las placas guiado tick a tick, para que los saltos calculados siempre lleguen a su isla.
- Comandos de prueba: `/magiaclover mazmorra sala|jefe` ya no te devuelven (se salta la protección), `/magiaclover mazmorra libre <true|false>` y **`/magiaclover ultimate [jugador]`** (fuerza la ultimate del libro equipado).
- **Mazmorra de Plantas**: arreglada la escalera de la planta baja (la puerta borraba un peldaño y quedaba un hueco de 2 bloques) y se despeja 3 bloques de altura sobre todos los peldaños.
- Nota: las mazmorras ya construidas conservan su diseño anterior; las nuevas usan el nuevo.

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

## Novedades de la v0.34.0 — Libro 6: Agua (etapa 2, regla de 6 completa)
- **Templo Sumergido**: nueva mazmorra (ruina con estanque en el mundo; búscala con la brújula). Salas de prismarina con acuarios reales tras el cristal, cámara inundada, Tritón Centinela (minijefe) y el jefe **Leviatán del Abismo** (serpiente marina colosal con modelo propio; géiseres, remolino que te arrastra, gran marea).
- Enemigos nuevos: Cangrejo Coralino, Medusa Brillante y Tritón Centinela. Sueltan Escama Marina y Perla Negra (solo ingredientes).
- El Leviatán suelta la **Perla de Marea** (reliquia para despertar el Dragón de Tormenta Marina).
- **Catalizador de la Marea** (4 Páginas Antiguas + 4 Escamas Marinas + 1 Perla Negra) y armadura **Coraza Abisal** (respiras bajo el agua, gracia del delfín y regeneras con lluvia o Empapado).
- **Escoba de Agua**: una tabla de surf de agua con espuma y estela; planea con inercia suave.

## Novedades de la v0.33.1
- El Dragón de Tormenta Marina ahora es un dragón oriental de agua gigante (imagen generada con Tripo 3D) que vuela en espiral frente a ti, con estela de ecos, lluvia y olas. El servidor y el cliente siguen la misma trayectoria (`WaterFx`).
- Corrección: partículas que se veían como cuadros sólidos azules.

## Novedades de la v0.33.0 — Libro 6: Agua (etapa 1)
- Nuevo grimorio **Agua** (Grimorio de la Marea Profunda) con mecánica **Empapado**: tus hechizos mojan; los empapados reciben +60 % de daño de rayo, se apagan y se curan poco a poco si son aliados.
- 6 hechizos: Lanza de Agua, Esfera Acuática, Ola Rompiente, Escudo de Rocío, Remolino, Espejismo Líquido. Secreto: Respiración del Abismo (empapar 60 enemigos). Ultimate: Dragón de Tormenta Marina.
- Círculo mágico, iconos, portada y libro 3D propios; reliquia Perla de Marea (aún sin jefe). Misión de ascenso: empapar 40 enemigos.
- Pendiente: mazmorra, jefe Leviatán, drops y catalizador, armadura, ruina, escoba-tabla de surf, modelo 3D del dragón. Luego: Marea.

## Novedades de la v0.32.0 — Armaduras mejoradas
- Armadura mágica (netherita + páginas): daño de caída −90 % y daño de hechizos −40 % con las 4 piezas (escala por pieza).
- Sets de mazmorra: caída −95 %, hechizos −75 %, +10 de vida máxima, dureza 8 y más resistencia al empuje.
- Set completo: **último aliento** — un golpe mortal te deja a medio corazón (recarga 60 s, breve intangibilidad).
- Bonus propio por set: Bosque (inmune a veneno/descomposición/hambre/debilidad/ceguera), Cuervos (invisible agachado, 40 % de proyectiles pasan), Trueno (inmune a rayos, −80 % explosiones), Maldito (roba vida al herir), Baraja (15 % de anular golpes).
