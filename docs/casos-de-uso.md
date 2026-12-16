# Casos de uso

En este apartado se describe cómo interactúan las personas usuarias con G-Lumine. Cada caso de uso parte de los requisitos funcionales (RF) y de algunos requisitos no funcionales (RNF) definidos en el apartado de requisitos, de modo que todos los requisitos quedan cubiertos por al menos un caso de uso.

> **Nota:** los casos de uso de registro e inicio de sesión (CU-01, CU-02 y CU-18) dependen de un nuevo requisito funcional, **RF-11. Gestionar la cuenta de usuario**, que debe añadirse al apartado de requisitos.

## Actores

| Actor | Tipo | Descripción |
|-------|------|-------------|
| Persona usuaria | Principal | Persona con diabetes, o con otra necesidad alimentaria, que usa la aplicación para registrar la insulina y consultar alimentos y recetas. Necesita una cuenta para guardar sus registros. |
| Sistema de notificaciones | Secundario | Servicio de notificaciones del sistema operativo del móvil. Entrega los recordatorios a la hora programada. |

## Diagrama de casos de uso

![Diagrama de casos de uso de G-Lumine](diagramas/casos-de-uso.svg)

Las relaciones «extend» indican funciones opcionales que se inician desde otro caso de uso. Por ejemplo, desde el historial (CU-06) se puede filtrar por fechas (CU-07), ver las gráficas (CU-08) o abrir un registro (CU-09), y desde un registro abierto se puede editar (CU-10) o eliminar (CU-11).

El archivo editable del diagrama está en [diagramas/casos-de-uso.drawio](diagramas/casos-de-uso.drawio) y se abre con [draw.io](https://app.diagrams.net).

## Lista de casos de uso

| ID | Caso de uso | Actor | Requisitos | Descripción breve |
|----|-------------|-------|------------|-------------------|
| CU-01 | Registrarse | Persona usuaria | RF-11, RNF-01 | Crea una cuenta con correo electrónico y contraseña. |
| CU-02 | Iniciar sesión | Persona usuaria | RF-11, RNF-02 | Accede a la cuenta con correo electrónico y contraseña. |
| CU-03 | Aceptar aviso y consentimiento | Persona usuaria | RNF-01, RNF-10 | En el primer uso, la aplicación muestra el aviso de carácter informativo y pide el consentimiento para tratar datos de salud. |
| CU-04 | Registrar dosis de insulina | Persona usuaria | RF-01 | Guarda el tipo, la cantidad, la fecha y la hora de una dosis. |
| CU-05 | Consultar ayuda orientativa (opcional) | Persona usuaria | RF-04 | Muestra información nutricional o de raciones. Solo recomendará una dosis si se supera la revisión regulatoria. |
| CU-06 | Consultar historial | Persona usuaria | RF-03 | Muestra los registros de insulina ordenados por fecha. |
| CU-07 | Filtrar historial por fechas | Persona usuaria | RF-03 | Limita el historial y las gráficas al periodo elegido. Extiende CU-06. |
| CU-08 | Ver gráficas | Persona usuaria | RF-03 | Muestra la evolución de las dosis en gráficas sencillas. Extiende CU-06. |
| CU-09 | Consultar registro | Persona usuaria | RF-02 | Abre el detalle de un registro del historial. Extiende CU-06. |
| CU-10 | Editar registro | Persona usuaria | RF-02 | Corrige los datos de un registro guardado. Extiende CU-09. |
| CU-11 | Eliminar registro | Persona usuaria | RF-02 | Borra un registro después de pedir confirmación. Extiende CU-09. |
| CU-12 | Consultar alimentos | Persona usuaria | RF-05, RF-07 | Muestra el catálogo de alimentos y la ficha de cada uno con sus etiquetas de necesidad alimentaria. |
| CU-13 | Consultar recetas | Persona usuaria | RF-06, RF-07 | Muestra el catálogo de recetas y el detalle de cada una con sus etiquetas. |
| CU-14 | Buscar y filtrar | Persona usuaria | RF-08 | Busca por nombre y combina filtros en alimentos o recetas. Extiende CU-12 y CU-13. |
| CU-15 | Gestionar perfil y preferencias | Persona usuaria | RF-09 | Guarda y modifica las preferencias alimentarias, la privacidad y la configuración. |
| CU-16 | Eliminar mi cuenta y mis datos | Persona usuaria | RF-11, RNF-01 | Borra la cuenta y todos los datos personales y de salud asociados. Extiende CU-15. |
| CU-17 | Consultar aviso informativo | Persona usuaria | RNF-10 | Vuelve a mostrar el aviso de que la aplicación no sustituye la atención sanitaria. Extiende CU-15. |
| CU-18 | Cerrar sesión | Persona usuaria | RF-11 | Sale de la cuenta en el dispositivo. Extiende CU-15. |
| CU-19 | Gestionar recordatorios (opcional) | Persona usuaria, Sistema de notificaciones | RF-10 | Crea, edita y desactiva avisos que llegan a la hora elegida. |

## Descripción detallada de los casos de uso principales

### CU-02. Iniciar sesión

| Campo | Descripción |
|-------|-------------|
| Actor | Persona usuaria |
| Requisitos | RF-11, RNF-02 |
| Precondición | La persona usuaria tiene una cuenta (CU-01). |
| Postcondición | La sesión queda iniciada y la aplicación muestra la pantalla de Inicio con los datos de la cuenta. |

**Flujo principal**

1. La persona usuaria abre la aplicación y elige «Iniciar sesión».
2. La persona usuaria introduce su correo electrónico y su contraseña.
3. La persona usuaria pulsa «Entrar».
4. El sistema comprueba los datos y abre la pantalla de Inicio.

**Flujos alternativos**

- **4a. El correo o la contraseña no son correctos.** La aplicación muestra un mensaje de error sin indicar cuál de los dos datos ha fallado.
- **4b. No hay conexión a Internet.** La aplicación avisa de que necesita conexión para iniciar sesión por primera vez.

### CU-04. Registrar dosis de insulina

| Campo | Descripción |
|-------|-------------|
| Actor | Persona usuaria |
| Requisitos | RF-01, RNF-03, RNF-04, RNF-05 |
| Precondición | La persona usuaria ha iniciado sesión (CU-02) y ha aceptado el aviso y el consentimiento (CU-03). |
| Postcondición | El registro queda guardado en la cuenta y aparece en el historial. |

**Flujo principal**

1. La persona usuaria pulsa «Registrar dosis» en la pantalla de Inicio.
2. La aplicación muestra el formulario con la fecha y la hora actuales ya rellenadas.
3. La persona usuaria elige el tipo de insulina e introduce la cantidad.
4. La persona usuaria pulsa «Guardar».
5. La aplicación valida los datos, guarda el registro y muestra un mensaje de confirmación.

**Flujos alternativos**

- **4a. Falta un campo obligatorio.** La aplicación no guarda el registro y marca el campo que falta.
- **4b. La cantidad no es mayor que cero.** La aplicación no guarda el registro y muestra un mensaje de error junto al campo.
- **5a. No hay conexión a Internet.** El registro se guarda en el dispositivo y se envía al servidor cuando vuelve la conexión (RNF-03).

### CU-11. Eliminar registro

| Campo | Descripción |
|-------|-------------|
| Actor | Persona usuaria |
| Requisitos | RF-02 |
| Precondición | Existe al menos un registro y la persona usuaria lo ha abierto desde el historial (CU-09). |
| Postcondición | El registro desaparece del historial y de las gráficas. |

**Flujo principal**

1. La persona usuaria pulsa «Eliminar» en el detalle del registro.
2. La aplicación pide confirmación.
3. La persona usuaria confirma.
4. La aplicación borra el registro y vuelve al historial actualizado.

**Flujos alternativos**

- **3a. La persona usuaria cancela.** El registro no se borra y la aplicación sigue mostrando su detalle.

### CU-14. Buscar y filtrar

| Campo | Descripción |
|-------|-------------|
| Actor | Persona usuaria |
| Requisitos | RF-07, RF-08, RNF-07 |
| Precondición | La persona usuaria está en el catálogo de alimentos (CU-12) o de recetas (CU-13). |
| Postcondición | La lista muestra solo los resultados que cumplen la búsqueda y todos los filtros elegidos. |

**Flujo principal**

1. La persona usuaria escribe un nombre en el buscador o abre los filtros.
2. La persona usuaria elige uno o varios filtros: necesidad alimentaria, categoría, ingredientes, dificultad o tiempo.
3. La aplicación muestra, en menos de 2 segundos, los resultados que cumplen todos los filtros, con sus etiquetas en texto.

**Flujos alternativos**

- **3a. No hay resultados.** La aplicación avisa de que no hay coincidencias y propone quitar algún filtro.
- **3b. La persona usuaria borra los filtros.** La aplicación vuelve a mostrar el catálogo completo.
