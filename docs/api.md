# API del backend

El backend de G-Lumine expone una API REST en `http://localhost:8080`. Todas las peticiones y respuestas usan JSON.

## Autenticación

La API usa tokens JWT. Al registrarse o iniciar sesión, el servidor devuelve un `token`. La app lo guarda en el dispositivo y lo envía en todas las demás peticiones con esta cabecera:

```
Authorization: Bearer <token>
```

- El token caduca a las 24 horas (`glumine.jwt.expiration`). Después hay que volver a iniciar sesión.
- Cerrar sesión (CU-18) no necesita ninguna petición: la app borra el token guardado.
- Sin token, o con un token caducado o falso, la API responde `401 Unauthorized`.

### Configuración de la clave

Cada integrante pone una clave propia de al menos 32 caracteres en `backend/src/main/resources/application-local.properties`, que no se sube a GitHub:

```properties
glumine.jwt.secret=una-clave-larga-y-aleatoria-de-al-menos-32-caracteres
```

Si no hay clave, el backend crea una aleatoria al arrancar y avisa en el log. Funciona, pero los tokens dejan de valer cada vez que se reinicia el backend.

## Errores

Los errores siguen el formato *problem details* (RFC 9457). El campo `detail` trae un mensaje en español que la app puede mostrar tal cual:

```json
{
  "status": 400,
  "title": "Bad Request",
  "detail": "Hay datos que no son válidos",
  "errores": {
    "email": "El correo no es válido",
    "password": "La contraseña debe tener entre 8 y 72 caracteres"
  }
}
```

El campo `errores` solo aparece en los errores de validación (400) e indica el mensaje de cada campo.

## Endpoints

### Cuenta de usuario (RF-11)

| Método | Ruta | Token | Qué hace | Caso de uso |
|--------|------|-------|----------|-------------|
| `POST` | `/api/auth/register` | No | Crea una cuenta y devuelve un token. | CU-01 |
| `POST` | `/api/auth/login` | No | Inicia sesión y devuelve un token. | CU-02 |
| `GET` | `/api/usuarios/me` | Sí | Devuelve los datos de la cuenta. | CU-15 |
| `DELETE` | `/api/usuarios/me` | Sí | Elimina la cuenta y todos sus datos. | CU-16 |

#### `POST /api/auth/register`

```json
{
  "email": "ana@mail.com",
  "password": "contrasena123",
  "nombre": "Ana"
}
```

- `email`: obligatorio y válido. No distingue mayúsculas: `Ana@Mail.com` y `ana@mail.com` son la misma cuenta.
- `password`: entre 8 y 72 caracteres. Se guarda cifrada con BCrypt.
- `nombre`: obligatorio, hasta 100 caracteres.

Respuestas:

- `201 Created`: cuenta creada. Devuelve el token y los datos del usuario (ver abajo).
- `400 Bad Request`: falta algún dato o no es válido.
- `409 Conflict`: ya existe una cuenta con ese correo.

#### `POST /api/auth/login`

```json
{
  "email": "ana@mail.com",
  "password": "contrasena123"
}
```

Respuestas:

- `200 OK`: sesión iniciada. Devuelve el token y los datos del usuario.
- `401 Unauthorized`: el correo o la contraseña no son correctos. El mensaje es el mismo en los dos casos, para no revelar qué cuentas existen.

Respuesta de `register` y de `login`:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "expiraEn": "2026-12-17T09:00:00Z",
  "usuario": {
    "id": 1,
    "email": "ana@mail.com",
    "nombre": "Ana",
    "unidadGlucosa": "MG_DL",
    "consentimientoEn": null,
    "avisoAceptadoEn": null,
    "creadoEn": "2026-12-16T09:00:00Z"
  }
}
```

`consentimientoEn` y `avisoAceptadoEn` valen `null` hasta que la persona usuaria acepta el consentimiento y el aviso (CU-03). La app puede usarlos para saber si debe mostrarlos.

#### `GET /api/usuarios/me`

Devuelve el objeto `usuario` del ejemplo anterior. Responde `404 Not Found` si la cuenta ya no existe.

#### `DELETE /api/usuarios/me`

Elimina la cuenta. Responde `204 No Content`. Después, el token deja de servir para leer la cuenta y el login con esos datos falla.

### Recetas (RF-06, RF-07, RF-08)

| Método | Ruta | Token | Qué hace | Caso de uso |
|--------|------|-------|----------|-------------|
| `GET` | `/api/recetas` | Sí | Busca recetas con filtros. | CU-13, CU-14 |
| `GET` | `/api/recetas/{id}` | Sí | Devuelve una receta con sus ingredientes y pasos. | CU-13 |
| `GET` | `/api/necesidades` | Sí | Lista las necesidades alimentarias, para los filtros. | CU-14 |

#### `GET /api/recetas`

Todos los parámetros son opcionales. Los que se usan se combinan entre sí: una receta solo aparece si los cumple **todos**.

| Parámetro | Ejemplo | Qué filtra |
|-----------|---------|------------|
| `q` | `ensalada` | El título contiene el texto (sin distinguir mayúsculas). |
| `necesidad` | `VEGANA` | La receta tiene esa etiqueta. Se puede repetir (`necesidad=VEGANA&necesidad=CELIAQUIA`) o separar por comas (`necesidad=VEGANA,CELIAQUIA`): la receta debe tenerlas todas. |
| `categoria` | `Comida` | Categoría exacta (sin distinguir mayúsculas): `Desayuno`, `Comida`, `Merienda`, `Cena`... |
| `dificultad` | `FACIL` | `FACIL`, `MEDIA` o `DIFICIL`. |
| `tiempoMax` | `30` | Tiempo de preparación máximo, en minutos. |
| `ingrediente` | `garbanzo` | Algún ingrediente contiene el texto. |
| `pagina` | `0` | Número de página, empezando en 0. Por defecto, 0. |
| `tamano` | `20` | Recetas por página, entre 1 y 50. Por defecto, 20. |

Las recetas se devuelven ordenadas por título. Ejemplo: `GET /api/recetas?necesidad=VEGANA&tiempoMax=20`

```json
{
  "contenido": [
    {
      "id": 1,
      "titulo": "Ensalada de garbanzos con verduras",
      "categoria": "Comida",
      "dificultad": "FACIL",
      "tiempoMinutos": 15,
      "raciones": 2,
      "imagenUrl": null,
      "necesidades": [
        { "codigo": "DIABETES", "nombre": "Diabetes" },
        { "codigo": "VEGANA", "nombre": "Vegana" }
      ]
    }
  ],
  "pagina": 0,
  "tamano": 20,
  "totalElementos": 1,
  "totalPaginas": 1
}
```

- Si no hay resultados, `contenido` llega vacío y `totalElementos` vale 0. La app debe avisar de que no hay coincidencias (RF-08).
- Las etiquetas traen `nombre` para mostrarlas con texto y no solo con color (RF-07).
- Responde `400 Bad Request` si una necesidad no existe (`necesidad=PALEO`), la dificultad no es válida o `tiempoMax` no es mayor que cero. El campo `errores` indica qué parámetro falla.

#### `GET /api/recetas/{id}`

Devuelve los mismos datos que el resumen, más `descripcion`, `ingredientes` y `pasos` (en orden):

```json
{
  "id": 5,
  "titulo": "Lentejas estofadas con verduras",
  "descripcion": "Guiso de legumbres tradicional sin carne.",
  "categoria": "Comida",
  "dificultad": "MEDIA",
  "tiempoMinutos": 50,
  "raciones": 4,
  "imagenUrl": null,
  "necesidades": [ { "codigo": "VEGANA", "nombre": "Vegana" } ],
  "ingredientes": [
    { "nombre": "Lentejas pardinas", "cantidad": 300.00, "unidad": "g" },
    { "nombre": "Sal", "cantidad": null, "unidad": null }
  ],
  "pasos": [
    { "numero": 1, "descripcion": "Pica la cebolla, el pimiento y la zanahoria y sofríelos en el aceite." }
  ]
}
```

`cantidad` y `unidad` pueden ser `null` en ingredientes como la sal ("al gusto"). Responde `404 Not Found` si la receta no existe.

#### `GET /api/necesidades`

```json
[
  { "codigo": "DIABETES", "nombre": "Diabetes" },
  { "codigo": "CELIAQUIA", "nombre": "Sin gluten (celiaquía)" },
  { "codigo": "SIN_LACTOSA", "nombre": "Sin lactosa" },
  { "codigo": "VEGETARIANA", "nombre": "Vegetariana" },
  { "codigo": "VEGANA", "nombre": "Vegana" }
]
```

#### Datos iniciales

Al arrancar, el backend crea las 5 necesidades alimentarias si no existen. Si no hay ninguna receta, crea también 6 recetas de ejemplo para probar la app. **Son ejemplos:** antes de usar datos reales hay que revisar sus etiquetas, sobre todo la de diabetes, con fuentes fiables.

### Alimentos (RF-05, RF-07, RF-08)

Los datos vienen de [Open Food Facts](https://es.openfoodfacts.org), una base de datos abierta y colaborativa de productos de alimentación. El backend los copia en la tabla `alimento` la primera vez que alguien los busca (ver [diagrama-er.md](diagrama-er.md)).

| Método | Ruta | Token | Qué hace | Caso de uso |
|--------|------|-------|----------|-------------|
| `GET` | `/api/alimentos` | Sí | Busca alimentos por nombre y necesidades. | CU-12, CU-14 |
| `GET` | `/api/alimentos/{id}` | Sí | Devuelve la ficha de un alimento. | CU-12 |

#### `GET /api/alimentos`

| Parámetro | Ejemplo | Qué filtra |
|-----------|---------|------------|
| `q` | `leche sin lactosa` | Cada palabra está en el nombre o en la marca (sin distinguir mayúsculas). |
| `necesidad` | `CELIAQUIA` | Igual que en las recetas: se puede repetir y el alimento debe tenerlas todas. |
| `pagina` | `0` | Número de página, empezando en 0. |
| `tamano` | `20` | Alimentos por página, entre 1 y 50. |

Cómo funciona la búsqueda:

1. Si hay texto y es la primera página, el backend pregunta a Open Food Facts por los productos vendidos en España que coinciden (24 como máximo) y los guarda o los actualiza en `alimento`.
2. Después busca en la base de datos con los filtros, igual que en las recetas. Los resultados se ordenan por nombre.
3. El mismo texto no se vuelve a preguntar a Open Food Facts en 12 horas, así que repetir la búsqueda o pasar de página es rápido (RNF-07).
4. Si Open Food Facts no responde en 5 segundos, se devuelven los alimentos ya guardados. Si no hay ninguno, responde `503 Service Unavailable` con un mensaje para mostrar, porque decir "no hay resultados" no sería cierto.

Sin texto, devuelve los alimentos que ya se han guardado. Ejemplo: `GET /api/alimentos?q=pan&necesidad=CELIAQUIA`

```json
{
  "contenido": [
    {
      "id": 14,
      "nombre": "Pan sin gluten",
      "marca": "Schär",
      "categoria": "Panes sin gluten",
      "hidratos": 50.00,
      "por100ml": false,
      "necesidades": [ { "codigo": "CELIAQUIA", "nombre": "Sin gluten (celiaquía)" } ]
    }
  ],
  "pagina": 0,
  "tamano": 20,
  "totalElementos": 1,
  "totalPaginas": 1
}
```

`hidratos` son los hidratos de carbono por 100 g, o por 100 ml si `por100ml` es `true`. Puede ser `null` si Open Food Facts no tiene el dato. `categoria` es `null` hasta que alguien abre la ficha.

#### `GET /api/alimentos/{id}`

```json
{
  "id": 14,
  "codigoOff": "8436588541024",
  "nombre": "Pan sin gluten",
  "marca": "Schär",
  "categoria": "Panes sin gluten",
  "ingredientes": "Almidón de maíz, agua, harina de arroz...",
  "nutrientes": {
    "kcal": 245.00, "hidratos": 50.00, "azucares": 2.50, "grasas": 3.10,
    "proteinas": 2.00, "fibra": 5.40, "sal": 1.20, "por100ml": false
  },
  "necesidades": [ { "codigo": "CELIAQUIA", "nombre": "Sin gluten (celiaquía)" } ],
  "fuente": "Open Food Facts",
  "urlFuente": "https://es.openfoodfacts.org/producto/8436588541024",
  "actualizadoEn": "2026-12-16T11:36:03Z"
}
```

- La primera vez que se abre una ficha, el backend pide a Open Food Facts la categoría en español y la guarda.
- Cualquier valor nutricional puede ser `null`. Los valores imposibles (por ejemplo, más de 100 g de azúcar en 100 g) también se guardan como `null`.
- Responde `404 Not Found` si el alimento no existe.

#### Etiquetas de los alimentos

Las etiquetas salen solo de lo que dice Open Food Facts del producto:

| Etiqueta | Cuándo se pone |
|----------|----------------|
| Sin gluten (celiaquía) | El producto tiene la etiqueta "sin gluten" o está en la categoría de productos sin gluten. |
| Sin lactosa | El producto tiene la etiqueta "sin lactosa" o está en una categoría sin lactosa (por ejemplo, leche sin lactosa). |
| Vegetariana | El producto tiene la etiqueta "vegetariano" o el análisis de ingredientes de Open Food Facts dice que lo es. También si es vegano. |
| Vegana | El producto tiene la etiqueta "vegano" o el análisis de ingredientes dice que lo es. |
| Diabetes | **No se pone a los alimentos.** Para la insulina lo que importa es la cantidad de hidratos de carbono, que se muestra en la ficha. Una etiqueta "apto para diabetes" en un producto sería engañosa. |

Si Open Food Facts duda (por ejemplo, "quizá vegano"), no se pone la etiqueta. Open Food Facts es colaborativa y puede tener errores, así que la app recuerda comprobar la etiqueta del envase.

#### Uso de Open Food Facts

- Solo se envía el texto que se busca, nunca datos de la persona usuaria.
- Open Food Facts pide que cada aplicación se identifique con su nombre y un correo de contacto. El nombre se configura en `application.properties` con `glumine.off.user-agent`. Conviene añadir el correo del proyecto, por ejemplo `G-Lumine/0.1 (correo@ejemplo.com)`.
- Los datos tienen licencia [ODbL](https://opendatacommons.org/licenses/odbl/1-0/): hay que citar la fuente. La app lo hace en la lista y en la ficha.
- El buscador clásico de Open Food Facts (`/cgi/search.pl`) ya no admite aplicaciones sin cuenta. Por eso se usa su buscador nuevo, [search.openfoodfacts.org](https://search.openfoodfacts.org/docs).

## Pruebas

```
cd backend
./mvnw test
```

Las pruebas de `AuthIntegrationTest`, `RecetaIntegrationTest` y `AlimentoIntegrationTest` usan la base de datos local. Crean cuentas, recetas y alimentos con nombres aleatorios y los eliminan al terminar. Las pruebas no se conectan a Open Food Facts: usan un servidor falso con respuestas copiadas de las reales, así que funcionan sin Internet.

Si VS Code tiene abierto el backend, su extensión de Java también compila en `backend/target/` y a veces deja clases a medias. Si una prueba falla con `Unresolved compilation problems`, ejecuta `./mvnw clean test`.
