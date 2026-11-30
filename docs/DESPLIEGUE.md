# Despliegue: Supabase (base de datos) + Render (backend y web) + APK

```
 [App Flutter (APK)] ──HTTPS──┐
                              ├──► Render: pagofacil-api (Docker, Spring Boot, perfil prod) ──► Supabase (PostgreSQL)
 [Web React] ◄─ Render static ┘
```

> El código ya está listo: `Dockerfile`, `render.yaml`, `application-prod.properties` y `CargaInicialBaseDatos`.
> Se probó con PostgreSQL 17 en Docker: arranque, carga inicial, flujo completo y reinicio sin pérdida de datos.

---

## 1. Supabase (base de datos en la nube)

1. Entra a <https://supabase.com> → **New project**.
   - Nombre: `pagofacil`. Región: la más cercana (por ejemplo *East US*).
   - **Database Password**: créala y **guárdala**.
2. Cuando el proyecto esté listo, pulsa **Connect** (arriba) → pestaña **Connection string** → elige **Session pooler**.
   - Usa *Session pooler* y **no** *Direct connection*: la conexión directa es solo IPv6 y Render no la soporta.
   - Verás algo como: `postgresql://postgres.abcdefghijkl:[YOUR-PASSWORD]@aws-0-us-east-1.pooler.supabase.com:5432/postgres`
3. De esa cadena salen las 3 variables para Render:

| Variable | Valor (ejemplo) |
|---|---|
| `DATABASE_URL` | `jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require` |
| `DATABASE_USERNAME` | `postgres.abcdefghijkl` |
| `DATABASE_PASSWORD` | la contraseña del paso 1 |

No hay que crear tablas a mano. Al primer arranque Hibernate las crea (`ddl-auto=update`) y `CargaInicialBaseDatos` inserta los usuarios, las cuentas y el catálogo de `import.sql`.

**Evidencia para el profe:** Supabase → **Table Editor**. Ahí se ven las tablas `usuarios`, `cuentas`, `productos`, `transacciones`, `sesiones` y `desafios_otp` llenándose en vivo mientras haces la demo.

---

## 2. Render: backend (API)

**Opción A: Blueprint (automático).** Render → **New** → **Blueprint** → conecta el repo `proyecto-integrador-onboarding` → Render lee `render.yaml` y propone 2 servicios. Llena las variables marcadas como `sync: false`.

**Opción B: manual.**
1. Render → **New** → **Web Service** → conecta el repositorio de GitHub.
2. **Runtime: Docker** (detecta el `Dockerfile` de la raíz). Plan **Free**.
3. **Environment** → agrega:

| Variable | Valor |
|---|---|
| `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | los de Supabase |
| `JWT_SECRET` | una cadena aleatoria de 32+ caracteres |
| `PAGOS_PROVEEDOR` | `INTERNO` |
| `CORS_ORIGINS` | `https://pagofacil-web.onrender.com` (la URL de tu web, del paso 3) |

4. **Health Check Path:** `/img/datos.svg`.
5. *Create Web Service*. El primer build tarda unos 5 min. En **Logs** debes ver:
   - `The following 1 profile is active: "prod"`
   - `[CARGA INICIAL] Se insertaron 24 registros de import.sql`
   - `Started OnboardingApplication`
6. Prueba: abre `https://pagofacil-api.onrender.com/img/datos.svg` y debe verse el ícono.

> **Plan gratuito:** el servicio "se duerme" tras 15 min sin uso y el primer acceso tarda unos 50 s.
> **Abre esa URL 2 minutos antes de la revisión** para despertarlo.

---

## 3. Render: frontend web (sitio estático)

1. Render → **New** → **Static Site** → mismo repositorio.
2. **Root Directory:** `frontend-web`
3. **Build Command:** `npm ci && npm run build`
4. **Publish Directory:** `dist`
5. **Environment:** `VITE_API_URL` = `https://pagofacil-api.onrender.com`
6. Cuando quede publicado (por ejemplo `https://pagofacil-web.onrender.com`), regresa al backend → *Environment* → `CORS_ORIGINS` con esa URL → **Save** (se redespliega solo).

---

## 4. APK apuntando a la nube (HTTPS)

Una sola vez, para preparar Android: Android Studio → *SDK Manager* → *SDK Tools* → **Android SDK Command-line Tools** → *Apply*. Después acepta las licencias:

```powershell
flutter doctor --android-licenses
```

Generar el APK:

```powershell
cd app-movil-flutter
flutter build apk --release --dart-define=API_URL=https://pagofacil-api.onrender.com
```

El APK queda en `app-movil-flutter\build\app\outputs\flutter-apk\app-release.apk`. Mándalo al celular e instálalo (permitir "orígenes desconocidos"), o instálalo por cable:

```powershell
flutter install --release
```

Al usar la URL de Render la app ya viaja por **HTTPS** (certificado administrado por Render), uno de los puntos de seguridad de la rúbrica.

---

## 5. Evidencias de despliegue (llénalo y pégalo en tu entrega)

| Evidencia | Dato / captura |
|---|---|
| URL del backend | `https://__________.onrender.com` |
| URL del frontend web | `https://__________.onrender.com` |
| Proyecto Supabase | `__________` (región `__________`) |
| Captura: Logs de Render con `profile is active: "prod"` y `CARGA INICIAL` | ☐ |
| Captura: Supabase Table Editor → `transacciones` con la compra de la demo | ☐ |
| Captura: Supabase → `sesiones` mostrando `motivo_cierre` "Se inició sesión desde la Web…" | ☐ |
| Captura: APK instalado mostrando la compra exitosa | ☐ |
| Captura: Web con modal "Ya tienes una sesión abierta" | ☐ |
| Repositorio y Pull Request | `https://github.com/danonino25/proyecto-integrador-onboarding/pull/__` |

---

## 6. Problemas comunes

| Síntoma | Causa y solución |
|---|---|
| Logs: `Connection refused` / `UnknownHost` hacia Supabase | Usaste *Direct connection*. Cambia a la cadena del **Session pooler** |
| Logs: `password authentication failed` | El usuario debe ser `postgres.<id-proyecto>` (con el punto), no solo `postgres` |
| La web dice "No fue posible comunicarse con el servidor" | `VITE_API_URL` mal escrita (se aplica en el build: corrige y redepliega) o el backend está dormido |
| Error de CORS en la consola del navegador | `CORS_ORIGINS` del backend no tiene la URL exacta del frontend (con `https://` y sin `/` final) |
| La app no conecta | El APK se generó con otra `API_URL`; vuelve a generarlo |
| Quiero reiniciar los datos de prueba | Supabase → SQL Editor: `truncate usuarios, cuentas, productos, transacciones, sesiones, desafios_otp, bitacora_gestopago restart identity cascade;` y reinicia el servicio en Render (*Manual Deploy → Restart*) |
