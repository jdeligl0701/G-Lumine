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

## Pruebas

```
cd backend
./mvnw test
```

Las pruebas de `AuthIntegrationTest` usan la base de datos local. Crean una cuenta con un correo aleatorio y la eliminan al terminar.
