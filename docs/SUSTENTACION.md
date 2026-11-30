# Guía de sustentación: Unidad II (para estudiar y pasar a la libreta)

---

## 0. El proyecto en 30 segundos (dilo de memoria)

> "Construí un ecosistema de comercio digital con **una Web en React** y **una App en Flutter**. Las dos consumen
> **el mismo backend REST en Spring Boot**, así que no se duplica la lógica de negocio. Un usuario entra con
> las mismas credenciales en ambas, pasa por **doble factor (OTP validado en el servidor)** y **solo puede tener
> una sesión activa a la vez**: si entra en la Web estando en el móvil, el sistema lo detecta y le pide cerrar la
> sesión anterior. Puede consultar el **catálogo por categorías**, **comprar** (con estados Exitosa, Rechazada,
> Pendiente o Error de comunicación) y ver su **historial de compras exitosas**. Está desplegado en
> **Render** con base de datos **PostgreSQL en Supabase**, con comunicación **HTTPS**."

---

## 1. Arquitectura (dibújala en el pizarrón)

```
  App Flutter (MOVIL) ──┐                        ┌── PostgreSQL (Supabase)  ← usuarios, cuentas, productos,
                        ├─ HTTPS + JSON ──► API REST Spring Boot             transacciones, sesiones, OTP
  Web React (WEB) ──────┘   JWT Bearer      (Render, Docker)
                                             └── Procesador de pagos: INTERNO (hoy) | GESTOPAGO (integración real)
```

**Capas del backend (regla del profe):**

| Capa | Para qué sirve | Ejemplos |
|---|---|---|
| `controller` | Recibe la petición HTTP y responde `GenericResponse` | `AuthController`, `PagoController`, `ProductoController` |
| `service` | Reglas de negocio | `AuthService` (2FA, sesión única), `PagoService` (compras), `CatalogoService` |
| `repository` | Acceso a datos con Spring Data JPA | `SesionRepository`, `TransaccionRepository` |
| `model.entity` | Tablas | `Usuario`, `Cuenta`, `Sesion`, `DesafioOtp`, `Producto`, `Transaccion` |
| `model.request` / `response` | DTOs: lo que entra y sale (nunca entidades) | `LoginRequest`, `PagoServicioResponse` |
| `exception` + `ValidadorCampos` | Errores centralizados con `@RestControllerAdvice` | `NegocioException`, `SesionActivaException` |
| `config` | Seguridad, JWT, CORS, carga inicial | `SecurityConfig`, `JwtAuthFilter`, `JwtService` |

**¿Por qué un solo backend?** La rúbrica pide "dos interfaces sobre una misma infraestructura sin duplicar la lógica". Las reglas (PIN, saldo, sesión única, OTP) viven **una sola vez** en el servidor. Web y App solo muestran datos y capturan lo que escribe el usuario.

---

## 2. Cumplimiento punto por punto

### Módulo 1: Autenticación y sesiones
| Requisito | Cómo se cumple |
|---|---|
| Usuario y contraseña | `POST /api/auth/login`. La contraseña se guarda con **BCrypt** (hash, nunca en texto plano) |
| Mismas credenciales en Web y móvil | Mismo endpoint. Solo cambia `plataforma: "WEB"` o `"MOVIL"` |
| 2FA | OTP de 6 dígitos → `POST /api/auth/verificar-2fa` |
| Administrar sesiones | Tabla `sesiones`: plataforma, inicio, expiración, activa, **motivo de cierre** |
| Cerrar sesión segura | `POST /api/auth/logout` marca la sesión inactiva en BD. El token deja de servir **aunque no haya expirado** |
| Una sola sesión | Login responde **409** si ya hay sesión activa. El usuario confirma en un modal → `forzar-cierre-sesion` → la anterior se cierra **solo después del 2FA** |

### Módulo 2: Catálogo
Nombre, descripción, precio, **imagen**, **detalle** (al abrir el producto), **categorías** (chips o filtros), búsqueda, botón *Comprar* (= disponible). Endpoint `POST /api/productos/catalogo` con filtros en el cuerpo.

### Módulo 3: Compra
Seleccionar → ver características y precio → **pantalla de confirmación con total** → `POST /api/pagos/sendTx` → se procesa la respuesta → pantalla de resultado con ícono y color por estado.

| Estado | Cuándo | ¿Cobra? |
|---|---|---|
| **Exitosa** (código 01) | Aprobada | Sí |
| **Rechazada** | PIN incorrecto, saldo insuficiente, referencia inválida… | No |
| **Pendiente** (código 82) | El procesador no respondió a tiempo. Se **verifica sola a los 62 s** (`ConfirmacionTxService`) | Solo si se confirma |
| **Error de comunicación** | No hubo conexión con el procesador | No |

> "**Solo** lo confirmado como exitoso es compra realizada": el saldo se descuenta únicamente en EXITOSA, y el historial filtra `estado = EXITOSA`.

**Para demostrar cada estado** (motor interno), según el final del teléfono o la referencia: `0000` → Rechazada, `9999` → Pendiente, `5555` → Error de comunicación, cualquier otro → Exitosa.

### Módulo 4: Historial
`POST /api/pagos/historial` (paginado en el cuerpo): solo las compras **del usuario de la sesión** y **solo EXITOSAS**. Muestra fecha y hora, producto, importe, referencia, UPC, autorización y canal (Web/Móvil). El detalle se abre con *Ver detalle* (Web) o al expandir la tarjeta (App).

### Módulo 5: Seguridad
| Requisito | Implementación |
|---|---|
| HTTPS | Render sirve el backend y la web con certificado TLS. La App apunta a `https://…onrender.com` |
| JWT | HS256 firmado. Claims: `sub` = id de usuario, `sid` = id de sesión, `plataforma`. Expira en 2 h |
| Control de acceso | `SecurityConfig`: solo login, 2FA y registro son públicos. Lo demás exige `Authorization: Bearer` |
| 2FA en servidor | El código se valida en `AuthService.verificar2fa`, **nunca** en el cliente |
| Sesiones centralizadas | Tabla `sesiones` + `JwtAuthFilter`, que revisa en cada petición que la sesión siga activa |
| Expiración automática | JWT 2 h + `fecha_expiracion` en BD + OTP de 5 min. Los clientes consultan la sesión cada 10 s |
| Protección de credenciales | BCrypt para contraseñas y OTP. Secretos en **variables de entorno** (Render), no en Git |
| Validación | Bean Validation en los DTO (`@NotBlank`, `@Pattern`, `@Size`, `@DecimalMin`) + validación en los formularios |
| Errores sin info sensible | `@RestControllerAdvice` responde siempre `{codigo, mensaje, datos}`, sin *stack traces* |

### UX/UI
Material 3 en Flutter y diseño consistente en Web (un color primario, tarjetas, íconos), catálogo en tarjetas por categoría, **3 pasos para comprar** (producto → datos → confirmar), mensajes en español claro, **confirmación antes de pagar**, resultado visual por estado, Web **responsiva** (media queries) y App adaptable (`SliverGrid` con `maxCrossAxisExtent`, `ConstrainedBox`).

### Integración (documentación)
Está en `README.md`: endpoint, método, parámetros, estructura de solicitud y respuesta, códigos HTTP, validaciones y tratamiento de errores. Además se documentó la integración con la API real de Gestopago (sección 6).

---

## 3. Conceptos para memorizar (fichas)

**REST:** estilo de API sobre HTTP. Recursos + verbos + JSON, **sin estado** en el servidor (cada petición trae su token).

**DTO:** objeto que define qué entra o sale de la API. Protege a las entidades: no se expone `password` ni relaciones internas.

**¿Por qué todo es POST con @RequestBody?** Regla del profe: nada de `@PathVariable` ni `@RequestParam`. Ventajas: los datos (filtros, paginación) no quedan en la URL ni en los logs del servidor, y se validan con `@Valid` igual que todo lo demás.

**JWT = header.payload.firma.** El servidor lo firma con una clave secreta (HS256). Si alguien altera el payload, la firma ya no coincide. *Pregunta trampa:* "el JWT es *stateless*, ¿cómo lo invalidas?" → **Guardando la sesión en BD (`sid`)**. El filtro revisa que siga activa, y así logout y "cerrar en el otro dispositivo" funcionan al instante.

**2FA:** algo que **sabes** (contraseña) + algo que **recibes o tienes** (código temporal). Nuestro OTP: 6 dígitos aleatorios (`SecureRandom`), guardado con **hash BCrypt**, vence en **5 min**, **3 intentos**, de un solo uso, ligado a un `idDesafio`.

**BCrypt:** función de hash lenta con *salt*. El mismo texto da hashes distintos, así que no sirven tablas precalculadas. Se compara con `matches()`.

**Sesión única (algoritmo):**
1. Login válido → ¿hay sesión activa no expirada? → sí → **409** con plataforma y hora.
2. El usuario confirma → se crea un desafío OTP con `forzarCierre = true`.
3. OTP correcto → se cierran las sesiones previas con el motivo "Se inició sesión desde la Web…" → se crea la nueva sesión y su JWT.
4. El dispositivo viejo recibe **401** en su siguiente petición (o en el chequeo cada 10 s) y regresa al login mostrando el motivo.

**CORS:** el navegador bloquea peticiones a otro dominio salvo que el servidor lo permita. Se configura en `SecurityConfig` con `CORS_ORIGINS`. Las apps nativas no aplican CORS.

**HTTPS/TLS:** cifra el canal; evita que alguien lea el token o la contraseña en la red.

**`@Transactional`:** todo o nada. Si algo falla a la mitad de la compra, no queda saldo descontado sin transacción registrada.

**UPC:** identificador único de cada pago (12 caracteres). Evita duplicados si el usuario reintenta.

**Estado PENDIENTE:** el procesador no confirmó a tiempo. Un *job* programado (`@Scheduled`) lo verifica a los 62 s, como pide el protocolo de Gestopago (`confirmTx`).

**Perfiles de Spring:** `default` = H2 en memoria (desarrollo, `import.sql`). `prod` = PostgreSQL de Supabase (`application-prod.properties`). Se cambia con `SPRING_PROFILES_ACTIVE=prod`.

**Docker multi-etapa:** la etapa 1 compila con Maven y JDK 21; la etapa 2 solo copia el `.jar` a una imagen con JRE, así la imagen es más ligera y segura. Render construye esta imagen.

**Supabase:** PostgreSQL administrado en la nube. Se usa el *Session pooler* (IPv4) porque Render no soporta IPv6.

**Flutter:** todo es *widget*. `StatefulWidget` + `setState` para estado local. `ChangeNotifier` (`SesionController`) para el estado global de la sesión. `ListenableBuilder` decide entre Login y Home.

**React:** componentes + *hooks* (`useState` para estado, `useEffect` para efectos como cargar datos o el chequeo de sesión). La Web es una SPA construida con Vite.

---

## 4. Guion de la demo (qué hacer y qué decir)

| # | Acción | Qué decir |
|---|---|---|
| 0 | Abrir la URL del backend 2 min antes | "Render duerme los servicios gratis; lo despierto." |
| 1 | Abrir la App → login `juan.perez@example.com` / `Demo1234` | "Mismas credenciales que en la Web; la contraseña se valida contra BCrypt." |
| 2 | Pantalla 2FA → escribir el código | "El OTP lo genera y lo valida el **servidor**; vence en 5 min y admite 3 intentos. Sin servicio de correo, el código se muestra en modo demostración y también se imprime en los logs." |
| 3 | Catálogo → filtrar por categoría | "Los productos vienen de PostgreSQL en Supabase, agrupados por categoría." |
| 4 | Comprar *Telcel $100* → teléfono → PIN `1234` → **Confirmar** | "Antes de cobrar se pide confirmación con el total; el backend valida dueño de la cuenta, PIN, producto, monto y saldo." |
| 5 | Ver resultado *Compra exitosa* con UPC y autorización | "Solo la EXITOSA descuenta saldo." (Opcional: teléfono con `0000` → Rechazada.) |
| 6 | Historial | "Aparece porque es exitosa; solo veo las mías." |
| 7 | Abrir la Web → login | "Detecta la sesión del móvil y **pide cerrarla** (HTTP 409)." |
| 8 | "Cerrar sesión en el móvil" → OTP → entrar | "La sesión anterior se cierra **después** del 2FA. Miren la App: en segundos regresa al login con el motivo." |
| 9 | Web → Catálogo e Historial → *Ver detalle* | "Misma información; la compra muestra canal *Móvil*." |
| 10 | (Opcional) Supabase Table Editor → `transacciones` y `sesiones` | "Aquí está persistido en la nube." |

---

## 5. Preguntas probables del profesor y respuestas cortas

1. **¿Dónde se valida el 2FA?** En el servidor (`AuthService.verificar2fa`). El cliente solo envía `idDesafio` y `codigo`. El OTP está hasheado con BCrypt.
2. **¿Qué pasa si alguien roba el JWT?** Expira en 2 h, viaja solo por HTTPS y puede revocarse: al cerrar sesión o iniciar en otro dispositivo, la sesión `sid` queda inactiva y el filtro rechaza el token.
3. **¿Por qué guardas sesiones si JWT es stateless?** Porque la regla de sesión única y el logout requieren **revocar** tokens. JWT solo no puede.
4. **¿Cómo detecta la App que la cerraron desde la Web?** Cada petición valida la sesión. Además, la App consulta `POST /api/auth/sesion` cada 10 s; un 401 la regresa al login con el motivo.
5. **¿Por qué no se cierra la sesión anterior al dar la contraseña?** Para que alguien con solo la contraseña no pueda expulsar al usuario. Se exige también el segundo factor.
6. **¿Cómo evitas duplicar lógica entre Web y App?** Todas las reglas viven en el backend; los clientes son "delgados".
7. **¿Por qué no usas `@PathVariable`?** Regla del curso. Los parámetros viajan en el cuerpo, se validan con `@Valid` y no quedan expuestos en URLs ni logs.
8. **¿Cómo manejas los errores?** `@RestControllerAdvice` (`ValidadorCampos`) convierte excepciones en `GenericResponse` con códigos: 400 validación, 401 sesión, 409 sesión activa, 503 procesador no disponible, 500 genérico sin trazas.
9. **¿Qué significan tus códigos internos?** 0 éxito, 1 validación/negocio, 2 sesión activa, 3 sesión inválida, 4 pendiente, 5 rechazada, 6 error de comunicación, 7 servicio no disponible.
10. **¿Cuándo se descuenta el saldo?** Solo en EXITOSA (o cuando una PENDIENTE se confirma). Rechazada o error: cargo 0.
11. **¿Qué hace el estado PENDIENTE?** Indica que el resultado es incierto. Un proceso programado lo verifica a los 62 s y lo pasa a Exitosa (y cobra) o a Rechazada.
12. **¿Cómo protegiste credenciales y secretos?** BCrypt para contraseñas; secretos (JWT, BD, Gestopago) en variables de entorno de Render o en un archivo ignorado por Git; nunca en logs.
13. **¿Qué es CORS y por qué lo configuraste?** Política del navegador; solo permitimos el dominio de nuestra Web. Flutter nativo no lo necesita.
14. **¿Por qué H2 y PostgreSQL?** H2 en memoria para desarrollo rápido con `import.sql` (regla del curso); PostgreSQL (Supabase) en producción para persistir. Se cambia con perfiles de Spring, sin tocar código.
15. **¿Cómo se crean las tablas en Supabase?** Hibernate `ddl-auto=update`. Los datos iniciales los inserta `CargaInicialBaseDatos` solo si la BD está vacía.
16. **¿Cómo desplegaste?** Backend: Dockerfile multi-etapa en Render (PaaS). Web: Static Site de Render. BD: Supabase. App: APK con `--dart-define=API_URL` apuntando a Render (HTTPS).
17. **¿Qué es `--dart-define`?** Una constante en tiempo de compilación; así el mismo código apunta a local o a la nube sin cambiarlo.
18. **¿Cómo es responsiva la App?** `SliverGrid` con `maxCrossAxisExtent`, `ConstrainedBox` con ancho máximo y `SafeArea`. La Web usa CSS Grid `auto-fill` y media queries.
19. **¿Qué pasó con Gestopago?** Se implementó la integración real: token, `getProductList` en XML, `sendTx` con AES-256-CBC, `confirmTx` y bitácora, con pruebas unitarias que reproducen los ejemplos oficiales. El sandbox respondió `CODIGO 05` y usted indicó que las pruebas no dependieran de él, así que el backend tiene un **procesador intercambiable** (`PAGOS_PROVEEDOR=INTERNO|GESTOPAGO`) con el **mismo contrato de códigos** (01, 82…).
20. **¿Por qué el OTP aparece en pantalla?** No hay servicio de correo o SMS contratado; es un modo demostración configurable (`OTP_MOSTRAR_EN_RESPUESTA=false` lo apaga). La validación sigue siendo 100 % en servidor.
21. **¿Qué validaciones hace la compra?** La cuenta existe y es del usuario, está activa, el PIN es correcto, el producto existe, el monto es el correcto (fijo o dentro de rango) y el saldo alcanza para importe + comisión.
22. **¿Qué es `@Transactional` y dónde lo usas?** En `PagoService` y `AuthService`: todo o nada, para no dejar datos a medias.
23. **¿Cómo pruebas?** JUnit (`mvnw test`): contexto y cifrado/XML de Gestopago. `flutter analyze`. Escenario completo probado contra PostgreSQL en Docker.
24. **¿Qué mejorarías?** Envío del OTP por correo (SMTP), *refresh tokens*, límite de intentos de login por IP, pruebas E2E, notificaciones push en lugar del chequeo cada 10 s, y despliegue en plan sin suspensión.

---

## 6. Limitaciones (dilas tú antes de que te las pregunten)

- **Gestopago:** integración completa en código, pero su sandbox devolvió `CODIGO 05`. Por indicación del profesor, la demo usa el procesador interno sobre la BD en la nube. Con `PAGOS_PROVEEDOR=GESTOPAGO` se activa la integración real.
- **OTP en modo demostración** (sin correo).
- **Render gratis se suspende**: el primer acceso tarda unos 50 s.
- **Datos de prueba** cargados de `import.sql` (3 usuarios, 18 productos).

---

## 7. Glosario exprés
API · REST · JSON · DTO · JPA/Hibernate · JWT · BCrypt · OTP/2FA · CORS · HTTPS/TLS · PaaS (Render) · DBaaS (Supabase) · Docker · perfil Spring · variable de entorno · SPA · widget · `ChangeNotifier` · *hook* · `@RestControllerAdvice` · `@Transactional` · `@Scheduled` · Pull Request.
