# Diagrama Entidad-Relación

En este apartado se describe cómo se guardan los datos de G-Lumine en la base de datos PostgreSQL del servidor. El modelo parte de los requisitos funcionales (RF) y no funcionales (RNF) y de los casos de uso (CU), de modo que cada dato que la aplicación necesita tiene un lugar en una tabla.

## Diagrama

![Diagrama Entidad-Relación de G-Lumine](diagramas/diagrama-er.svg)

El diagrama usa la notación pata de gallo: el símbolo que hay junto a cada tabla indica cuántas filas de esa tabla pueden estar relacionadas con una fila de la otra. Por ejemplo, la línea entre `usuario` y `registro_insulina` se lee así: cada registro pertenece exactamente a un usuario, y cada usuario tiene cero o muchos registros.

El archivo editable del diagrama está en [diagramas/diagrama-er.drawio](diagramas/diagrama-er.drawio) y se abre con [draw.io](https://app.diagrams.net). También hay una versión en imagen en [diagramas/diagrama-er.png](diagramas/diagrama-er.png).

## Entidades

| Tabla | Qué guarda | Requisitos |
|-------|------------|------------|
| `usuario` | Cuenta de la persona usuaria, con sus ajustes y la fecha en que aceptó el consentimiento y el aviso informativo. | RF-09, RF-11, RNF-01, RNF-02, RNF-10 |
| `registro_insulina` | Cada dosis de insulina: tipo, cantidad, fecha y hora. | RF-01, RF-02, RF-03 |
| `registro_glucosa` | Cada medición de glucosa: valor, fecha y hora. | RF-02, RF-03, RF-12 |
| `recordatorio` | Avisos programados por la persona usuaria. Es opcional, igual que su requisito. | RF-10 |
| `necesidad_alimentaria` | Lista fija de necesidades: diabetes, celiaquía, intolerancia a la lactosa, vegetarianismo y veganismo. | RF-07 |
| `usuario_necesidad` | Preferencias alimentarias de cada persona usuaria. | RF-09 |
| `alimento` | Ficha de cada alimento, con los datos de Open Food Facts guardados en el servidor. | RF-05 |
| `alimento_necesidad` | Etiquetas de necesidad alimentaria de cada alimento. | RF-07, RF-08 |
| `receta` | Catálogo de recetas, con su dificultad y su tiempo de preparación. | RF-06, RF-08 |
| `receta_necesidad` | Etiquetas de necesidad alimentaria de cada receta. | RF-07, RF-08 |
| `ingrediente_receta` | Ingredientes de cada receta, con su cantidad y su unidad. | RF-06, RF-08 |
| `paso_receta` | Pasos de cada receta, en orden. | RF-06 |

## Relaciones

| Relación | Cardinalidad | Explicación |
|----------|--------------|-------------|
| `usuario` – `registro_insulina` | 1 : 0..N | Cada persona usuaria tiene sus propios registros de insulina. |
| `usuario` – `registro_glucosa` | 1 : 0..N | Cada persona usuaria tiene sus propios registros de glucosa. |
| `usuario` – `recordatorio` | 1 : 0..N | Cada persona usuaria programa sus propios avisos. |
| `usuario` – `necesidad_alimentaria` | N : M | Una persona puede tener varias necesidades, y cada necesidad la comparten muchas personas. Se resuelve con `usuario_necesidad`. |
| `alimento` – `necesidad_alimentaria` | N : M | Un alimento puede ser apto para varias necesidades. Se resuelve con `alimento_necesidad`. |
| `receta` – `necesidad_alimentaria` | N : M | Una receta puede ser apta para varias necesidades. Se resuelve con `receta_necesidad`. |
| `receta` – `ingrediente_receta` | 1 : 1..N | Toda receta tiene al menos un ingrediente. |
| `receta` – `paso_receta` | 1 : 1..N | Toda receta tiene al menos un paso. |
| `alimento` – `ingrediente_receta` | 0..1 : 0..N | Un ingrediente puede enlazar con la ficha de un alimento, pero no es obligatorio. |

## Decisiones de diseño

- **Los registros de salud usan UUID como clave primaria.** La aplicación puede guardar un registro sin conexión y enviarlo después al servidor (RNF-03). Si el móvil genera el identificador, el registro mantiene el mismo id en el dispositivo y en el servidor, y no se duplica al sincronizar.
- **Al eliminar la cuenta se borra todo.** Las claves foráneas que apuntan a `usuario` se definen con `ON DELETE CASCADE`, de modo que al borrar una cuenta desaparecen también sus registros, recordatorios y preferencias (RNF-01, CU-16).
- **El consentimiento queda registrado con su fecha.** Las columnas `consentimiento_en` y `aviso_aceptado_en` están vacías hasta que la persona usuaria acepta. Sin consentimiento no se guardan datos de salud (RNF-01, CU-03).
- **La contraseña nunca se guarda tal cual.** Solo se guarda su hash, en `password_hash` (RNF-02). El correo es único, de modo que no puede haber dos cuentas con el mismo (RF-11).
- **Los alimentos se guardan en el servidor.** Los datos de Open Food Facts se copian en `alimento` la primera vez que se consultan. Así las búsquedas son más rápidas (RNF-07), se pueden etiquetar con las necesidades alimentarias y se indica la fuente (RF-05). `codigo_off` es el código del producto en Open Food Facts y evita guardarlo dos veces.
- **Los valores nutricionales son por 100 g, o por 100 ml en las bebidas** (`por_100ml`), y pueden quedar vacíos, porque Open Food Facts no siempre los tiene todos.
- **La marca se guarda aparte del nombre** (`marca`), porque muchos productos se llaman igual, por ejemplo "Pan sin gluten", y solo la marca los distingue.
- **Los valores con opciones fijas se guardan como texto con una restricción `CHECK`:** `tipo` de insulina (por ejemplo, `RAPIDA`, `LENTA`, `MIXTA`), `dificultad` (`FACIL`, `MEDIA`, `DIFICIL`) y `unidad_glucosa` (`MG_DL` para mg/dL, `MMOL_L` para mmol/L). En Java se representan con un `enum`.
- **Las cantidades deben ser mayores que cero.** `cantidad` de insulina y `valor` de glucosa llevan una restricción `CHECK (> 0)`, igual que la validación de la aplicación (RF-01, RF-12).
- **Los recordatorios son opcionales.** La tabla `recordatorio` aparece con borde discontinuo porque solo se implementará si da tiempo (RF-10).

## Relación con el backend

El backend crea las tablas a partir de las entidades JPA (`spring.jpa.hibernate.ddl-auto=update`). Cada tabla de este diagrama corresponde a una clase `@Entity` en Spring Boot, y las tablas intermedias (`usuario_necesidad`, `alimento_necesidad` y `receta_necesidad`) se definen con `@ManyToMany` y `@JoinTable`.
