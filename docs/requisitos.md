# 8. Requisitos

En este apartado se define qué debe hacer G-Lumine (requisitos funcionales) y en qué condiciones debe hacerlo (requisitos no funcionales). Los requisitos desarrollan los objetivos del apartado 2.3 y mantienen los identificadores RF-01 a RF-10 utilizados en la planificación del apartado 4.3.

## 8.1. Criterios de priorización

La prioridad se asigna con el método MoSCoW, el mismo que se utiliza para ordenar el backlog:

- **Imprescindible:** sin este requisito no hay producto mínimo viable (MVP).
- **Importante:** aporta mucho valor, pero la aplicación podría funcionar sin él.
- **Opcional:** se incorpora solo si el tiempo o las condiciones lo permiten.

## 8.2. Requisitos funcionales

Cada requisito incluye un criterio de aceptación, que servirá de base para sus casos de prueba.

| ID | Requisito | Criterio de aceptación | Prioridad | Sprint |
|----|-----------|------------------------|-----------|--------|
| RF-01 | **Registrar insulina.** Guardar el tipo, la cantidad, la fecha y la hora de cada dosis. | El registro aparece en el historial. No se puede guardar si falta un campo o la cantidad no es mayor que cero. | Imprescindible | 1 |
| RF-02 | **Consultar, editar y borrar registros.** Abrir un registro guardado, corregirlo o eliminarlo. | Los cambios se ven al momento en el historial. Antes de borrar, la aplicación pide confirmación. | Imprescindible | 2 |
| RF-03 | **Ver historial y gráficas.** Mostrar los registros ordenados, con filtro por fecha y gráficas sencillas. | Al elegir un periodo, la lista y la gráfica muestran solo los registros de esas fechas. | Importante | 2 |
| RF-04 | **Ofrecer una ayuda orientativa sobre la dosis.** Función condicionada a una revisión regulatoria, a partir de los datos que introduce la persona usuaria. | La decisión queda documentada. Si no se garantiza el cumplimiento de la normativa, se muestra información nutricional o de raciones, sin recomendar una dosis. | Opcional | 2 (revisión) |
| RF-05 | **Consultar alimentos e ingredientes.** Mostrar un catálogo con la ficha de cada alimento. | Cada ficha muestra el nombre, la categoría y la información nutricional disponible. | Imprescindible | 3 |
| RF-06 | **Consultar recetas.** Mostrar un catálogo de recetas con su detalle. | Cada receta muestra los ingredientes, los pasos, la dificultad y el tiempo de preparación. | Imprescindible | 3 |
| RF-07 | **Etiquetar por necesidad alimentaria.** Clasificar alimentos y recetas: diabetes, celiaquía, intolerancia a la lactosa, vegetarianismo y veganismo. | Las etiquetas se ven en la lista y en el detalle, con texto y no solo con color. | Imprescindible | 3 |
| RF-08 | **Buscar y filtrar.** Buscar por nombre y combinar filtros de necesidad alimentaria, categoría, ingredientes, dificultad o tiempo. | Al combinar varios filtros, solo aparecen los resultados que los cumplen todos. Si no hay ninguno, se avisa. | Imprescindible | 4 |
| RF-09 | **Gestionar el perfil y los ajustes.** Guardar las preferencias alimentarias, la privacidad y la configuración. | Las preferencias se conservan al cerrar la aplicación y pueden modificarse en cualquier momento. | Imprescindible | 5 |
| RF-10 | **Programar recordatorios.** Crear, editar y desactivar avisos. | El aviso llega a la hora elegida y deja de llegar cuando se desactiva. | Opcional | 5 |

## 8.3. Requisitos no funcionales

Estos requisitos afectan a toda la aplicación y se revisan en todos los sprints.

| ID | Categoría | Requisito | Cómo se comprueba |
|----|-----------|-----------|-------------------|
| RNF-01 | Privacidad | Cumplir el RGPD y la LOPDGDD: pedir consentimiento explícito, recoger solo los datos necesarios y permitir borrarlos. | No se guardan datos de salud sin aceptar el consentimiento. Al borrar los datos, no queda ningún registro. |
| RNF-02 | Seguridad | Proteger los datos de salud guardados en el dispositivo mediante cifrado y validar todas las entradas. | La base de datos no puede leerse fuera de la aplicación. Revisión con OWASP Mobile Top 10. |
| RNF-03 | Disponibilidad | Permitir el uso de las funciones principales sin conexión a Internet. | En modo avión se puede registrar insulina, ver el historial y consultar el catálogo. |
| RNF-04 | Fiabilidad | Conservar los registros guardados aunque la aplicación se cierre de forma inesperada. | Se fuerza el cierre después de guardar y el registro sigue en el historial. |
| RNF-05 | Usabilidad | Permitir que una persona nueva registre una dosis sin ayuda y en un máximo de 3 pasos desde Inicio. | Prueba con un grupo reducido de personas voluntarias. |
| RNF-06 | Accesibilidad | Tomar como objetivo las pautas WCAG 2.2, nivel AA, con un contraste mínimo de 4,5:1 en el texto normal. | Medición del contraste, texto ampliado al 200 % y revisión de etiquetas accesibles. |
| RNF-07 | Rendimiento | Mostrar los resultados de búsquedas y filtros en menos de 2 segundos. | Medición con el catálogo completo en un dispositivo Android real. |
| RNF-08 | Compatibilidad | Funcionar en Android, la plataforma prioritaria. La versión para iOS dependerá del tiempo y de los medios. | Pruebas en emuladores con distintos tamaños de pantalla y, si es posible, en un móvil real. |
| RNF-09 | Mantenibilidad | Separar el código en tres capas: presentación, lógica de negocio y datos. | Revisión de cada cambio por la otra integrante antes de integrarlo. |
| RNF-10 | Carácter informativo | Indicar de forma visible que G-Lumine no diagnostica, no modifica tratamientos y no sustituye la atención sanitaria. | El aviso aparece en el primer uso y puede consultarse después desde Perfil. |

## 8.4. Fuera del alcance del MVP

Para mantener un alcance realista, estas funciones no forman parte de los requisitos actuales:

- Cuentas de usuario y sincronización en la nube.
- Escaneo de códigos de barras, que sigue como función por valorar.
- Conexión con sensores de glucosa o bombas de insulina.
- Estimación de nutrientes a partir de fotografías con inteligencia artificial.
- Publicación en tiendas de aplicaciones.

> **Validación de los requisitos**
> Esta lista se revisará con la tutora antes de empezar a implementarla. Los cambios posteriores se anotarán en el tablero Kanban para mantener la relación entre requisito, sprint y prueba.

El documento original en PDF está en [PI_DAM2_G-Lumine_Requisitos.pdf](PI_DAM2_G-Lumine_Requisitos.pdf).
