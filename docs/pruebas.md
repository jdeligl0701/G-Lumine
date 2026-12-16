# Pruebas

En este apartado se explica cómo se ha comprobado que G-Lumine cumple sus requisitos: qué pruebas hay, cómo se ejecutan, qué resultados dieron y qué errores se encontraron y corrigieron. Cubre la parte ya desarrollada (cuenta de usuario, recetas y alimentos). Las pruebas de insulina, glucosa y gráficas (#8, #12 y #13) se añadirán cuando esas partes estén hechas.

## Tipos de prueba

| Tipo | Qué comprueba | Herramienta | Cuántas |
|------|---------------|-------------|---------|
| Unitarias del backend | Una clase sola, sin base de datos: el registro y el login, la lectura de los datos de Open Food Facts y sus etiquetas. | JUnit 5, Mockito, AssertJ | 22 |
| Integración del backend | La API completa contra la base de datos PostgreSQL local: arranque de la aplicación, peticiones HTTP, seguridad con token, filtros y errores. | Spring Boot Test, MockMvc | 25 |
| Widgets de la app | Las pantallas de Flutter con un backend falso: lo que se ve, lo que se envía al servidor y los mensajes de error. | flutter_test | 37 |
| Manuales en emulador | La app real contra el backend real y Open Food Facts, como la usaría una persona. | Emulador Pixel 7 (Android), adb | 14 casos |

Las pruebas automáticas no necesitan Internet: Open Food Facts se sustituye por un servidor falso con respuestas copiadas de las reales.

## Cómo ejecutarlas

```
cd backend
./mvnw clean test

cd app
flutter analyze
flutter test
```

Las pruebas de integración del backend usan la base de datos local configurada en `application-local.properties`. Crean sus datos con nombres aleatorios y los borran al terminar.

## Resultados (16/12/2026)

| Parte | Resultado |
|-------|-----------|
| Backend | 47 pruebas, todas correctas. |
| App | 37 pruebas, todas correctas. `flutter analyze` no encuentra ningún problema. |
| Emulador | 14 casos, todos correctos tras corregir los 5 errores de la tabla de [errores encontrados](#errores-encontrados-y-corregidos). |

## Requisitos cubiertos

| Requisito | Pruebas automáticas | Prueba manual |
|-----------|---------------------|---------------|
| RF-05 Consultar alimentos | `AlimentoIntegrationTest` (ficha con nutrientes, fuente y categoría en español), `OpenFoodFactsClientTest`, `ConversorProductoOffTest`, `alimentos_test.dart` | CP-09, CP-10 |
| RF-06 Consultar recetas | `RecetaIntegrationTest` (detalle con ingredientes y pasos en orden), `recetas_test.dart` | CP-08 |
| RF-07 Etiquetar por necesidad | Etiquetas en texto en las listas y fichas; reglas de etiquetado de Open Food Facts (`ConversorProductoOffTest`) | CP-05, CP-09 |
| RF-08 Buscar y filtrar | Combinación de filtros con Y, aviso sin resultados y "Quitar filtros", en recetas y alimentos | CP-05, CP-06, CP-07 |
| RF-11 Cuenta de usuario | `AuthServiceTest`, `AuthIntegrationTest` (registro → login → perfil → borrar cuenta), `widget_test.dart` | CP-01 a CP-04, CP-12, CP-14 |
| RNF-02 Seguridad | Contraseñas con BCrypt, rutas protegidas con token (401 sin token), validación de datos, mismo mensaje si falla el correo o la contraseña | CP-03 |
| RNF-03 Disponibilidad | Sin conexión se mantiene la sesión guardada; si Open Food Facts falla, se usan los alimentos guardados | CP-11, CP-12 |
| RNF-06 Accesibilidad | Etiquetas de lector de pantalla en pasos, nutrientes y botones | CP-13 y [medición del contraste](#medición-del-contraste-rnf-06) |
| RNF-07 Rendimiento | — | Búsquedas medidas en el backend real: 0,2 s con datos guardados y 1,3 s la primera vez que se consulta Open Food Facts. Por debajo de los 2 s pedidos. |
| RNF-08 Compatibilidad | — | Todas las pruebas manuales, en un emulador Pixel 7 con Android. |
| RNF-09 Mantenibilidad | — | La app separa `data`, `logic` y `ui`; el backend separa `controller`, `service` y `repository`. |

## Pruebas manuales en el emulador

Se hicieron con la app compilada en modo depuración, el backend arrancado en el ordenador y una cuenta de prueba creada para la ocasión y borrada al final.

| Caso | Pasos | Resultado esperado | Resultado |
|------|-------|--------------------|-----------|
| CP-01 | Crear cuenta con el formulario vacío. | Cada campo indica qué falta y no se envía nada. | Correcto |
| CP-02 | Crear cuenta con un correo sin dominio y contraseñas distintas. | "El correo no es válido" y "Las contraseñas no coinciden". | Correcto |
| CP-03 | Crear cuenta con datos correctos. | Entra en Inicio y saluda con el nombre. | Correcto |
| CP-04 | Cerrar sesión y entrar con la contraseña mal y luego bien, con el correo en mayúsculas. | Primero "El correo o la contraseña no son correctos"; después entra. | Correcto |
| CP-05 | En Recetas, buscar "lentejas" y después marcar Diabetes y Sin lactosa. | 1 receta; después, solo las 4 que tienen las dos etiquetas. | Correcto |
| CP-06 | Abrir Filtros, elegir Cena y "Hasta 30 min" y aplicar. | 2 recetas y el botón de filtros indica cuántos hay en uso. | Correcto tras corregir E-02 |
| CP-07 | Comprobar el aspecto de la lista de recetas. | Todas las tarjetas con el mismo ancho. | Correcto tras corregir E-01 |
| CP-08 | Abrir una receta. | Descripción, tiempo, dificultad, raciones, etiquetas, ingredientes con cantidades ("0,5 unidad") y pasos numerados. | Correcto |
| CP-09 | En Alimentos, buscar "galletas" y "leche sin lactosa". | Productos de Open Food Facts con hidratos por 100 g y etiquetas. | Correcto tras corregir E-05 |
| CP-10 | Abrir la ficha de un alimento. | Tabla nutricional con los hidratos primero, "Sin dato" donde falta, ingredientes y fuente. | Correcto |
| CP-11 | Parar el backend y abrir Recetas; arrancarlo y pulsar Reintentar. | Aviso de que no hay conexión; al reintentar vuelven las recetas y los filtros. | Correcto tras corregir E-03 |
| CP-12 | Cerrar la app del todo y volver a abrirla. | Sigue la sesión iniciada. | Correcto |
| CP-13 | Poner la letra del sistema al 150 % y recorrer Recetas y una ficha de alimento. | El texto crece y se reparte en varias líneas sin cortarse. | Correcto |
| CP-14 | Borrar la cuenta y volver a abrir la app. | Vuelve al login. | Correcto |

## Errores encontrados y corregidos

Las pruebas automáticas no detectaban estos errores porque comprueban textos y datos, no el aspecto ni lo que lee el lector de pantalla. Todos se encontraron en el emulador. Para cada uno se añadió una prueba automática que falla sin la corrección, y se comprobó que, en efecto, fallaba.

| Error | Dónde | Qué pasaba | Corrección | Prueba añadida |
|-------|-------|------------|------------|----------------|
| E-01 | Lista de recetas | Las tarjetas tenían anchos distintos según la longitud del título y quedaban centradas. | Cada tarjeta ocupa todo el ancho de la lista. | "todas las tarjetas ocupan el mismo ancho" |
| E-02 | Botón de filtros | Con filtros en uso, el lector de pantalla leía solo el número ("2") en vez de "Filtros (2 en uso)". | El número de la insignia ya no se lee por separado. | Comprobación en "los filtros de la hoja se aplican" |
| E-03 | Recetas y alimentos sin conexión | Al pulsar Reintentar volvían los resultados, pero no los filtros de necesidad alimentaria. | Cada búsqueda vuelve a pedir las necesidades si faltan. | Comprobación en "sin conexión muestra el aviso" |
| E-04 | Crear cuenta | La pista "Al menos 8 caracteres." se veía debajo del error, con otra sangría. | La pista pasa a ser el texto de ayuda del campo, que se oculta cuando hay un error. | Comprobación en "comprueba la longitud" |
| E-05 | Alimentos (backend) | Algunos nombres de Open Food Facts llegaban con espacios dobles ("Leche  sin lactosa"). | Se quitan los espacios repetidos al guardar el producto. | "los espacios repetidos se quitan" |

## Medición del contraste (RNF-06)

Se midió el contraste entre el texto y el fondo en las capturas del emulador, con la fórmula de las WCAG 2.2. En cada zona, el fondo es el color más frecuente y el texto es el color que más contrasta con él. Se eligieron los textos más claros o más pequeños de la app.

| Texto | Colores | Contraste | Resultado |
|-------|---------|-----------|-----------|
| Mensaje de error en rojo | #BA1A1A sobre #F5FBF4 | 6,15:1 | Cumple |
| Etiqueta de necesidad (Diabetes) | #364B3F sobre #D0E8D8 | 7,26:1 | Cumple |
| Datos de la tarjeta (50 min, Media) | #404943 sobre #F0F5EF | 8,44:1 | Cumple |
| Textos secundarios: pista, "Sin dato", "Por 100 g", aviso de la fuente | #404943 sobre #F5FBF4 | 8,88:1 | Cumple |
| Enlace "Crear cuenta" | #1C4532 sobre #F5FBF4 | 10,27:1 | Cumple |
| Botón "Entrar" | #FFFFFF sobre #1C4532 | 10,79:1 | Cumple |
| Texto principal | #171D19 sobre #F5FBF4 | 16,30:1 | Cumple |

Todos superan el mínimo de 4,5:1 del nivel AA.

## Capturas

Capturas del emulador Pixel 7 tomadas durante las pruebas manuales, en la carpeta [capturas](capturas/). Los datos que aparecen son de la cuenta de prueba.

| Captura | Pantalla | Caso |
|---------|----------|------|
| [login.png](capturas/login.png) | Iniciar sesión | CP-04 |
| [login-error.png](capturas/login-error.png) | Iniciar sesión con la contraseña mal | CP-04 |
| [registro.png](capturas/registro.png) | Crear cuenta, con la pista de la contraseña | CP-01 |
| [inicio.png](capturas/inicio.png) | Inicio, tras volver a abrir la app | CP-12 |
| [recetas.png](capturas/recetas.png) | Lista de recetas con un filtro en uso | CP-06, CP-07 |
| [recetas-filtros.png](capturas/recetas-filtros.png) | Hoja de filtros | CP-06 |
| [receta-detalle.png](capturas/receta-detalle.png) | Detalle de una receta | CP-08 |
| [alimentos.png](capturas/alimentos.png) | Búsqueda "pan sin gluten" | CP-09 |
| [alimento-ficha.png](capturas/alimento-ficha.png) | Ficha de un alimento | CP-10 |
| [sin-conexion.png](capturas/sin-conexion.png) | Aviso sin conexión con Reintentar | CP-11 |
| [antes-e01-tarjetas.png](capturas/antes-e01-tarjetas.png) | Recetas antes de corregir E-01: tarjetas de anchos distintos | E-01 |
| [antes-e04-registro.png](capturas/antes-e04-registro.png) | Crear cuenta antes de corregir E-04: pista debajo del error | E-04 |

## Pendiente

- Pruebas de insulina, glucosa e historial (RF-01, RF-02, RF-03, RF-12, RNF-03 sin conexión y RNF-04), cuando estén hechas #8, #12 y #13.
- Prueba de usabilidad con personas voluntarias (RNF-05) y prueba con TalkBack de principio a fin (RNF-06).
- Prueba en un móvil Android real y en otras versiones de Android (RNF-07 y RNF-08).
- Aviso informativo y consentimiento (RNF-01 y RNF-10), que todavía no tienen pantalla.
