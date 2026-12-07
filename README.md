# Ecosistema de comercio digital con Gestopago 

Una Web y una App móvil que comparten usuarios y consumen **un mismo backend REST**, desplegado en **Render** con base de datos **PostgreSQL en Supabase**.

> **Pagos reales con Gestopago:** cada compra se envía a la API real de Gestopago (sin simulación) y el cliente recibe por correo un ticket con la respuesta de cada intento (sección 2.3).
>


| Carpeta | Tecnología | Qué hace |
|---|---|---|
| `/` (raíz) | Java 21 · Spring Boot 4 · H2 (local) / PostgreSQL (nube) | API REST: sesión única, correo verificado al registrarse, catálogo, compras e historial. Único punto que habla con el procesador de pagos |
| `frontend-web/` | React 19 · Vite | SPA para navegador (plataforma `WEB`) |
| `app-movil-flutter/` | Flutter · Dart · Material 3 | App móvil (plataforma `MOVIL`) |

```
 App Flutter ─┐                       ┌─ POST /jwt-gp/authenticate/   (token 24 h)
              ├─► Backend Spring ─────┼─ GET  /getProductList.do      (1 vez al día → tabla productos)
 Web React  ──┘   (JWT propio,        ├─ POST /sendTx.do              (payload AES-256)
                   sesión única, 2FA) └─ POST /confirmTx.do           (pendientes, después de 62 s)
```

Las credenciales, el cifrado y los límites de Gestopago viven **solo en el backend**. La Web y la App nunca hablan directo con Gestopago (así lo pide su documentación) y no duplican lógica de negocio.

---

## 1. Reglas de Desarrollo Unidad 2

- **Sin `@PathVariable` ni `@RequestParam`**: todos los endpoints son `POST` con un DTO `@Valid @RequestBody` (filtros y paginación incluidos).
- Errores centralizados en `@RestControllerAdvice` (`ValidadorCampos`) con el formato `GenericResponse { codigo, mensaje, datos }`, sin trazas técnicas.
- Capas: `controller`, `service`, `repository`, `model.entity`, `model.request`, `model.response`, `model.enums`, `exception`, `config`.
- H2 en memoria inicializada con `import.sql`.

---

## 2. Integración con Gestopago (PuntoRed)

Documentación oficial: <https://documenter.getpostman.com/view/19876210/Uz5MFtdn>

### 2.1 Credenciales (protección de credenciales)
Las credenciales del sandbox se guardan en `gestopago.properties`, junto a `pom.xml`. Ese archivo **está en `.gitignore`**; la plantilla es `gestopago.properties.example`. También se pueden dar como variables de entorno (`GESTOPAGO_PASSWORD`, `GESTOPAGO_API_KEY`, etc.). Nunca se escriben en logs ni en la bitácora.

### 2.2 Endpoints de Gestopago consumidos

| Operación | Método y endpoint | Parámetros | Respuesta | Dónde se usa |
|---|---|---|---|---|
| Autenticación | `POST /sistema/app/jwt-gp/authenticate/` (form-urlencoded) + header `X-API-Key` | `idDistribuidor`, `codigoDispositivo`, `password` | JSON `{ "success": true, "token": "..." }`. Vigencia 24 h; un token por día | `GestopagoClient.token()` (se guarda en `.gestopago-cache/token.txt`) |
| Catálogo | `GET /sistema/service/getProductList.do` + `Authorization: Bearer` + `X-API-Key` | — | XML `<PRODUCTOS><producto servicio producto idServicio idProducto idCatTipoServicio tipoFront precio tipoReferencia><legend/></producto>` | `CatalogoGestopagoSync`: **máximo 1 vez al día** (límite de Gestopago: 3 o bloquea la IP). Se guarda en la tabla `productos` y en `.gestopago-cache/productos.xml` |
| Compra | `POST /sistema/service/sendTx.do` (form: `random`, `signed`) | JSON cifrado AES-256-CBC: `idProducto`, `idServicio`, `telefono`, `horaLocal` (yyyyMMddHHmmss), `upc` (3–15), `unidad`; en pagos también `referencia` y `montoPago` | XML `CODIGO`, `TEXTO`, `ID_TX`, `NUM_AUTORIZACION`, `MONTO`, `COMISION`, `PIN`, `legend` | `PagoService.procesarPagoServicio` |
| Confirmación | `POST /sistema/service/confirmTx.do` (mismo formato y **mismos datos** que sendTx) | — | XML `CODIGO 06` aplicada / `70` no aplicada | `ConfirmacionTxService` (cada 30 s, para pendientes de más de 62 s y menos de 24 h) |
| Logos | `GET /sistema/images/gestopago/servicios/{idServicio}.png` | — | PNG público | Imagen de cada producto en Web y App |

**Reglas de `tipoFront` aplicadas** (documentación de Gestopago):
- `tipoFront 1` (recargas y PIN): `precio` es el precio final; se envía el teléfono capturado.
- `tipoFront 2` (pago de servicios): `precio` es la **comisión**. Se envía `telefono = "1111111111"` más `referencia` y `montoPago`.
- `idCatTipoServicio 10/11` (tarjetas de prepago y entretenimiento): `telefono = "#1111111111"`. La respuesta trae el `PIN` de canje, que se muestra al usuario.
- Otros `tipoFront` (4, 5, 30, 31, 40: consultas, cash-in/out, transferencias) no se ofrecen en el catálogo.

**Interpretación de códigos de `sendTx` → estado mostrado al usuario:**

| Respuesta de Gestopago | Estado | ¿Se cobra? |
|---|---|---|
| `CODIGO 01` | **EXITOSA** | Sí (importe + comisión) |
| `CODIGO 82` (timeout del proveedor) o sin respuesta tras enviar | **PENDIENTE**. Se resuelve con `confirmTx` | Solo si `confirmTx` responde `06` |
| Cualquier otro código (`02` saldo insuficiente, `06` duplicada, `13`, …) | **RECHAZADA** | No |
| No se pudo conectar (DNS, conexión, credenciales) | **ERROR DE COMUNICACIÓN** | No |

**Bitácora obligatoria:** cada solicitud y respuesta con Gestopago se guarda en la tabla `bitacora_gestopago`: operación, UPC, payload en claro **sin credenciales**, HTTP, XML y duración.

### 2.3 Pagos reales y ticket por correo
**No hay simulación:** cada compra se envía a la API real de Gestopago (`sendTx.do` cifrado). Se eliminó el procesador interno (`PAGOS_PROVEEDOR` ya no existe). El estado que ve el usuario es la respuesta real de Gestopago y en pantalla se muestran su código y su mensaje.

Después de **cada intento**, sea exitoso, rechazado, pendiente o con error de comunicación, el cliente recibe por correo un **ticket virtual** con:
- producto, referencia, importe, comisión, total cargado y saldo;
- folio (UPC), hora local enviada, fecha y canal;
- la **respuesta de Gestopago**: código y mensaje, o la descripción del error si no respondió.

Si una operación quedó pendiente, al resolverse con `confirmTx` se envía un segundo ticket con el resultado final.

**Catálogo:** se muestra el de `getProductList.do` cuando Gestopago entrega productos; si no, el catálogo base de `import.sql`. En ambos casos la compra va a Gestopago.

**Estado del sandbox (07/12/2026, probado):**
- La autenticación funciona.
- `getProductList` responde `CODIGO 05` con `isValid=false`, porque Gestopago solo acepta las IP de su lista blanca (`validIPS`).
- Una recarga Telcel $50 respondió `CODIGO 44 "Servicio no asignado"`, se marcó como **RECHAZADA**, no se cobró y se generó el ticket.

---|---|
| `0000` | Rechazada |
| `9999` | Pendiente → se confirma sola a los 62 s |
| `5555` | Error de comunicación |
| otro | Exitosa |

Al iniciar en modo `INTERNO` **no se hace ninguna llamada a Gestopago**.

Estado de la API de Gestopago al 24/11/2026: autenticación y `validateMe` correctos, pero `getProductList` y `getBalance` responden `CODIGO 05 "Origen Valido"`.

---

## 3. Endpoints de nuestro backend

| Endpoint | Auth | Cuerpo |
|---|---|---|
| `POST /api/auth/login` | — | `{ "usuario", "password", "plataforma": "WEB" \| "MOVIL", "forzarCierre": false }` |
| `POST /api/auth/forzar-cierre-sesion` | — | `{ "usuario", "password", "plataforma" }` |
| `POST /api/auth/verificar-2fa` | — | `{ "idDesafio", "codigo": "123456" }` → JWT |
| `POST /api/auth/sesion` | Bearer | perfil y saldo; los clientes lo consultan cada 10 s para detectar el cierre de sesión |
| `POST /api/auth/logout` | Bearer | — |
| `POST /api/productos/catalogo` | Bearer | `{ "categoria": "", "busqueda": "" }` |
| `POST /api/pagos/sendTx` | Bearer | `{ "numeroCuenta", "pin", "idProducto", "idServicio", "telefono", "referencia", "montoPago", "unidad" }` |
| `POST /api/pagos/historial` | Bearer | `{ "pagina": 0, "tamanoPagina": 10 }`. Solo compras **EXITOSAS** del usuario |
| `POST /api/usuarios/crear` | — | `{ "nombre", "email", "telefono", "password", "pin" }` |
| `POST /api/usuarios/buscar` | — | `{ "nombre", "email", "estatus", "id" }` |

### Códigos HTTP y `GenericResponse.codigo`

| codigo | HTTP | Significado |
|---|---|---|
| 0 | 200/201 | Éxito |
| 1 | 400/404/405/500 | Validación (`datos` = errores por campo) o regla de negocio |
| 2 | 409 | Sesión activa en otro dispositivo |
| 3 | 401 | Token inválido o expirado, o sesión cerrada desde otro dispositivo |
| 4 | 200 | Compra **PENDIENTE** |
| 5 | 200 | Compra **RECHAZADA** por Gestopago |
| 6 | 200 | **ERROR DE COMUNICACIÓN** con Gestopago (sin cargo) |
| 7 | 503 | Gestopago no disponible (catálogo no sincronizado o sin conexión) |

### Seguridad
- **JWT HS256** propio (2 h) + tabla `sesiones`. Cada petición valida la firma **y** que la sesión siga activa: si inicias sesión en otro dispositivo, el token anterior deja de servir de inmediato.
- **Sesión única:** el login detecta la sesión activa (409); si el usuario confirma, se cierra la anterior y se abre la nueva.
- **Sin código en cada inicio de sesión:** el correo se comprueba con un código al registrarse, así que el login abre la sesión directamente (`requiere2fa=false` y `sesion` con el JWT). Para volver a pedir código en cada login: `AUTH_DOBLE_FACTOR=true`.
- **2FA opcional (`AUTH_DOBLE_FACTOR=true`):** OTP de 6 dígitos guardado con BCrypt, vence en 5 min y admite 3 intentos. Se envía al correo del usuario. Solo si no hay servicio de correo configurado (desarrollo local) se imprime en la consola del backend. `app.otp.mostrar-en-respuesta` (`OTP_MOSTRAR_EN_RESPUESTA`) ahora es `false` por defecto: el código ya no aparece en pantalla.
- Contraseñas con BCrypt, PIN de cuenta para cada compra, CORS limitado a `localhost`, XML de Gestopago leído con protección XXE.
- **HTTPS:** toda la comunicación con Gestopago es HTTPS. Para servir nuestro backend en HTTPS ver la sección 6.

---

## 4. Datos de prueba

Contraseña de todos los usuarios: **`Demo1234`**

| Usuario | Cuenta | PIN | Saldo |
|---|---|---|---|
| juan.perez@example.com | 1234567890 | 1234 | $1,500 |
| ana.lopez@example.com | 0987654321 | 4321 | $50 (para probar saldo insuficiente) |
| carlos.ruiz@example.com | 1122334455 | 1111 | $2,000 (**inactiva**) |

---

## 5. Cómo levantar los 3 proyectos (PowerShell, 3 terminales)

**Backend** (http://localhost:8080). Al arrancar sincroniza el catálogo de Gestopago (o usa la caché del día):

```powershell
cd onboarding
.\mvnw.cmd spring-boot:run
```

**Frontend Web** (http://localhost:5173):

```powershell
cd onboarding\frontend-web; npm install; npm run dev
```

**App Flutter:**

```powershell
cd onboarding\app-movil-flutter; flutter pub get; flutter run
```

- En el emulador Android usa `http://10.0.2.2:8080` automáticamente.
- En un celular físico: `flutter run --dart-define=API_URL=http://<IP-de-tu-PC>:8080` y permite el puerto 8080 en el Firewall de Windows.

> **Límite de Gestopago:** `getProductList` solo admite 3 llamadas al día por IP. El backend guarda el catálogo en `.gestopago-cache/` y solo lo vuelve a descargar después de 24 h (máximo 2 veces al día). No borres esa carpeta antes de la presentación.

---

## 6. HTTPS (opcional, para despliegue)

```powershell
keytool -genkeypair -alias onboarding -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore onboarding.p12 -validity 365 -storepass cambiaEsto -dname "CN=localhost"
```

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8443 --server.ssl.key-store=onboarding.p12 --server.ssl.key-store-password=cambiaEsto --server.ssl.key-store-type=PKCS12"
```

Después apunta la Web (`VITE_API_URL=https://localhost:8443`) y la App (`--dart-define=API_URL=https://...`) a esa URL. Con un certificado autofirmado, el navegador y el celular pedirán confiar en él.

---

## 7. Escenario de evaluación

1. **Móvil → Login** `juan.perez@example.com` / `Demo1234`.
2. **Móvil → 2FA:** código de la tarjeta "Modo demostración" o de la consola del backend.
3. **Móvil → Catálogo:** productos reales de Gestopago con su logo oficial, agrupados por categoría.
4. **Móvil → Compra:** producto → datos → **confirmación con total** → resultado (Exitosa, Rechazada, Pendiente o Error de comunicación) con `ID Gestopago`, autorización y UPC.
5. **Móvil → Historial:** aparece la compra exitosa con su detalle.
6. **Web → Login** con las mismas credenciales → modal **"Ya tienes una sesión abierta"**.
7. **Web → "Cerrar sesión en el móvil"** → nuevo código 2FA → entra. La App regresa sola al login en menos de 10 s, con el motivo.
8. **Web → Catálogo e Historial:** se ve la misma compra hecha desde el móvil (columna *Canal*, botón *Ver detalle*).

---

## 8. Pruebas

```powershell
.\mvnw.cmd test
```

`GestopagoIntegracionTest` comprueba con los ejemplos oficiales de la documentación:
- El cifrado AES produce **exactamente** el texto cifrado publicado por Gestopago.
- Se leen correctamente el XML de `getProductList` y las respuestas de `sendTx` (01, 82, PIN de canje) y `confirmTx` (70).

---


## 9. Onboarding de clientes personas físicas

| Especificación | Endpoint real (datos en el cuerpo, sin @PathVariable) |
|---|---|
| POST /clientes | `POST /api/clientes` (público: registro con cuenta ACTIVA y usuario BCrypt) |
| GET /clientes | `GET /api/clientes`, `GET /api/clientes/activos`, `POST /api/clientes/buscar` (texto, activo, rango de fechas, paginación) |
| GET /clientes/{id} | `POST /api/clientes/consultar` `{id}` o `{curp}` / `{rfc}` / `{correo}` / `{numeroCuenta}` |
| PUT /clientes/{id} | `PUT /api/clientes` (CURP, RFC y número de cuenta no se modifican; usa `version`) |
| DELETE /clientes/{id} | `DELETE /api/clientes` `{id, motivo}` (baja lógica: cuentas INACTIVA, usuario inactivo, sesiones cerradas) |
| GET /cuentas/{n} | `POST /api/cuentas/consultar`, `POST /api/cuentas/saldo`, `GET /api/cuentas/activas` |
| GET /usuarios/{id} | `POST /api/usuarios/consultar` |
| PUT /usuarios/{id}/password | `PUT /api/usuarios/password` |
| Catálogos | `GET /api/catalogos` (incluye `sectoresLaborales` con sus puestos), `GET /api/catalogos/paises`, `POST /api/catalogos/codigo-postal`, `POST /api/catalogos/curp`, `GET /api/catalogos/legales` (términos y aviso de privacidad) |
| Verificación del correo (registro) | `POST /api/clientes/verificar-correo` `{correo, nombre}` → envía un código de 6 dígitos · `POST /api/clientes/confirmar-correo` `{idVerificacion, codigo}` → el registro exige `idVerificacionCorreo` |

**Códigos de error (`GenericResponse.codigo`):** 1 validación (400) · 8 duplicado CURP/RFC/correo (409) · 9 acceso denegado (403) · 10 credenciales (401) · 11 usuario inactivo (403) · 12 no se pudo enviar el correo (503) · 13 demasiadas solicitudes de código (429). Bloqueo de 15 min tras 5 intentos fallidos.

**Correo real y no registrado:** antes de crear la cuenta se valida el formato, errores de dedo comunes (`gmial.com` → sugiere `gmail.com`), dominios de ejemplo y correos temporales, que el dominio exista y reciba correo (registro MX en DNS) y que no esté registrado. Después se envía un código de 6 dígitos (vence en 10 min, 5 intentos, reenvío cada 60 s, máximo 5 por hora) y el registro solo procede con el comprobante confirmado (válido 30 min, un solo uso).

**Información laboral:** sector (17 sectores basados en SINCO/INEGI) y puesto del catálogo de ese sector; el servidor rechaza un puesto que no pertenezca al sector.

**Términos y aviso de privacidad:** el texto completo se lee en una ventana y se aceptan por separado (casillas obligatorias). Se guarda en el cliente la versión aceptada y la fecha (`version_terminos`, `fecha_acepta_terminos`, `version_privacidad`, `fecha_acepta_privacidad`).

**Inicio de sesión:** la Web recuerda solo los correos usados en ese navegador (se pueden olvidar con ✕); la contraseña nunca se guarda y el campo no se autollena al abrir la página.

**Datos de prueba (contraseña `Demo1234!`):** juan.perez, ana.lopez (clientes activos), carlos.ruiz (inactivo) y `ejecutivo@pagofacil.mx` (rol EJECUTIVO: panel de clientes en la Web).

**Correos (Render):** `BREVO_API_KEY`, `MAIL_FROM`, `URL_WEB` (o SMTP con `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`). Son necesarias para que los códigos lleguen al correo; sin ellas los códigos solo se imprimen en la consola del backend. Para probar en tu computadora puedes ponerlas en `local.properties` (ignorado por git), por ejemplo `app.correo.brevo-api-key=...` y `app.correo.remitente=...`.

**Supabase:** con `ddl-auto=update`, Hibernate agrega solo las columnas nuevas de `clientes` (sector y consentimientos) y la tabla `verificaciones_correo`; no hace falta borrar nada. Los clientes creados antes quedan sin sector: se les pide al editar su información.
