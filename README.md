# Alarma Comunitaria Zaror

Aplicación Android académica para registrar alertas vecinales de demostración, conservar un historial local y sincronizarlo con dos microservicios Spring Boot. Usa Kotlin, Jetpack Compose, Material 3, MVVM, Room, Retrofit y Open-Meteo.

La alarma sonora y las notificaciones son locales. No incluye push a otros teléfonos ni controla una sirena física. Usa datos ficticios para las pruebas.

## Datos del proyecto

| Dato | Detalle |
|---|---|
| Asignatura | DSY1105 Desarrollo de Aplicaciones Móviles, Evaluación Final Transversal (EFT) |
| Problema | Una junta de vecinos necesita avisar rápido una emergencia en su sector y dejar un historial de lo ocurrido |
| Solución | App Android que registra alertas, las guarda en el teléfono (Room) y las sincroniza con dos microservicios Spring Boot. Muestra el clima del sector desde una API externa |
| Tecnologías | Kotlin, Jetpack Compose (Material 3), MVVM, Room, Retrofit, Spring Boot, H2, Kotest, MockK |
| Repositorio | https://github.com/barbarazuar/AlarmaComunitariaZaror |
| Código fuente | App móvil en `app/` (Kotlin, Jetpack Compose). Microservicios en `backend/ms-usuarios` (puerto 8081) y `backend/ms-alertas` (puerto 8082). APK y llave de firma en `dist/entrega/` y `.private/` |

## Integrantes y roles

| Persona | Integrante | Responsabilidad | Dónde está su trabajo |
|---|---|---|---|
| 1 | Cristóbal Conejeros | Interfaz y navegación: validaciones, estados de carga y error, edición y eliminación de alertas, marca y logo, pantallas de perfil y recuperar clave, interfaz por rol, pruebas de validación | `app/.../ui`, `navigation`, `util` |
| 2 | José Valderrama | Microservicios Spring Boot: entidades, CRUD de alertas, gestión de usuarios, 4 roles, `recuperar-clave`, `PATCH /rol`, pruebas del backend | `backend/ms-alertas`, `backend/ms-usuarios` |
| 3 | Barbara Zuñiga | Integración: Retrofit, repositorio con Room, manejo sin conexión, API externa de clima, rol en Room (versión 3), perfil, recuperar clave y cambio de rol en repositorio y ViewModels, y sus pruebas | `app/.../data`, `viewmodel` |
| 4 | Rodrigo Vidal | Pruebas y cobertura, versión release firmada, documentación y evidencia de entrega | `docs/`, `scripts/`, `app/build.gradle.kts` |

Los aportes de cada integrante se ven en el historial de commits de GitHub y en las tareas de Trello (ver más abajo). Cada integrante defiende el proyecto de forma individual.

## Clonar y ejecutar en cualquier PC

El repositorio incluye la llave de firma de la entrega (`.private/alarma-zaror-release.jks`), creada solo para este trabajo académico, porque la pauta del EFT la exige. Para ejecutarlo en otro computador solo se necesita el JDK y el SDK de Android (ver requisitos). Los microservicios no dependen de Android ni de ninguna llave.

```powershell
git clone https://github.com/barbarazuar/AlarmaComunitariaZaror.git
cd AlarmaComunitariaZarorackend
.\gradlew.bat :ms-usuarios:bootRun     # terminal 1, puerto 8081
.\gradlew.bat :ms-alertas:bootRun      # terminal 2, puerto 8082
```

Para hacerlo todo en un paso, el script `scripts/Iniciar-Todo.ps1` detecta la IP del computador, levanta los dos microservicios, espera a que respondan y compila la APK apuntando a esa IP. Con `-Instalar` la instala en un teléfono conectado por USB y con `-Firewall` (PowerShell como administrador) abre los puertos 8081 y 8082. Al terminar de levantar los servicios abre Edge con sus endpoints (se desactiva con `-SinNavegador`):

```powershell
.\scripts\Iniciar-Todo.ps1 -Instalar
```

El teléfono debe estar en la misma red WiFi que el computador. La APK queda en `dist/entrega/`.

Para la aplicación, abrir la carpeta raíz en Android Studio (genera `local.properties` con el SDK) y ejecutar `app`, o compilar con `.\gradlew.bat :app:assembleDebug`. Los pasos completos están en las secciones siguientes.

## Requisitos

- Android Studio y un **JDK completo 21**, incluido el ejecutable `jlink`.
- Android SDK Platform **37.0**, Build Tools compatibles y Platform Tools para ADB.
- Emulador o teléfono con Android 7.0, **API 24**, o superior.
- Internet para descargar dependencias y consultar clima.
- Usar los wrappers incluidos: Gradle **9.6.0** en el repositorio. El backend tiene su propio build.

En PowerShell, desde la raíz:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
```

Android Studio genera `local.properties` con `sdk.dir`. Ese archivo depende de cada equipo y no se sube a Git. `gradle/gradle-daemon-jvm.properties` solicita JDK 21 para evitar que se use un JRE incompleto de un editor.

## Iniciar los microservicios y sus bases

Abrir dos terminales desde la raíz del repositorio, con `JAVA_HOME` configurado en cada una:

```powershell
# Terminal 1
cd backend
.\gradlew.bat :ms-usuarios:bootRun
```

```powershell
# Terminal 2
cd backend
.\gradlew.bat :ms-alertas:bootRun
```

Esperar `Started UsuariosApplication` y `Started AlertasApplication`. H2 crea sus bases en archivo dentro de `backend/data/`; no requiere instalar otro servidor. Mantener ambos procesos abiertos. Detener con Ctrl+C cuando terminen las pruebas.

| Servicio | Puerto | URL desde el PC | Base |
|---|---:|---|---|
| ms-usuarios | 8081 | http://localhost:8081/api/usuarios | H2 usuarios-db |
| ms-alertas | 8082 | http://localhost:8082/api/alertas | H2 alertas-db |

Comprobar desde otra terminal:

```powershell
Invoke-RestMethod http://localhost:8081/api/usuarios
Invoke-RestMethod http://localhost:8082/api/alertas
```

Consultar [endpoints, ejemplos JSON y consola H2](backend/README.md). Al ejecutar un jar directamente, usar la carpeta del microservicio como directorio de trabajo para conservar la ruta relativa de H2.

## Compilar y ejecutar Android

Desde la raíz:

```powershell
.\gradlew.bat :app:assembleDebug
& "$env:ANDROID_HOME\platform-tools\adb.exe" devices
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r app/build/outputs/apk/debug/app-debug.apk
```

También se puede abrir el proyecto raíz en Android Studio, seleccionar `app` y ejecutar sobre un dispositivo. Si ya está instalada una APK firmada con otra llave, Android rechazará reemplazarla; desinstalar borra datos locales y debe decidirse conscientemente.

### Conectar emulador o teléfono

El host predeterminado **10.0.2.2** corresponde al PC visto desde el emulador Android estándar. En un teléfono por WiFi, reemplazar la IP de ejemplo por la del PC y recompilar:

```powershell
.\gradlew.bat :app:assembleDebug '-PbackendHost=192.168.1.20'
```

`backendHost` se incorpora a `BuildConfig.BACKEND_HOST` y configura los dos clientes, en puertos 8081 y 8082. No contiene protocolo ni puerto. Revisar firewall y que la red permita comunicación entre dispositivos.

En **Android 17 o superior**, pulsa **Permitir red local** y concede el permiso antes de usar los servicios locales. Si se deniega, la app mantiene el respaldo local y muestra el aviso para poder solicitarlo de nuevo. El permiso no es necesario en versiones anteriores de Android.

Como alternativa por USB, con depuración autorizada:

```powershell
adb reverse tcp:8081 tcp:8081
adb reverse tcp:8082 tcp:8082
.\gradlew.bat :app:assembleRelease '-PbackendHost=127.0.0.1' --no-configuration-cache
```

La variante release requiere primero configurar la firma como se explica más abajo. No se debe usar `localhost` del teléfono como si fuera el PC sin un túnel ADB.

## Funcionalidades y arquitectura

```text
Pantallas Compose -> ViewModel -> RepositorioAlarma
                                  |
                            AlarmaRepository
                              /          \
                         Room SQLite    Retrofit
                                         |   |   |
                                  usuarios alertas Open-Meteo
                                     |       |
                                    H2      H2
```

- Login y registro validados; sesión del cliente en memoria. Al registrarse se elige el tipo de cuenta (Vecino u Observador).
- Cuatro roles con privilegios distintos (ver tabla más abajo); la interfaz muestra la insignia del rol y oculta las acciones que no corresponden.
- Edición del perfil (nombre y dirección) y recuperación de contraseña verificando la dirección registrada.
- Marca propia: nombre oficial en la barra superior, logo del equipo en la interfaz e ícono de la app.
- Panel con selector de emergencia, descripción opcional, confirmación y bloqueo de guardados repetidos.
- Cámara y ubicación opcionales; sonido y notificación local después de guardar correctamente.
- Historial reactivo, refresco, marcar atendida y eliminar.
- Vecinos del servicio de usuarios, con contactos ficticios si la consulta falla.
- Clima del sector mediante [Open-Meteo](https://open-meteo.com/), sin clave API.

`AuthViewModel` y `AlarmaViewModel` reciben el contrato `RepositorioAlarma`. Sus fábricas conectan la implementación real con Android; las pruebas sustituyen el repositorio sin abrir Room ni usar internet.

### Roles y privilegios

Los define `RolUsuario` (Android y ms-usuarios). El servidor es quien decide el rol; la app lo guarda en Room (versión 3 de la base) para usarlo sin conexión.

| Rol | Activa alarmas | Edita o elimina | Marca atendida | Gestiona roles |
|---|:---:|---|:---:|:---:|
| VECINO | Sí | Solo sus alertas | No | No |
| DELEGADO | Sí | Solo sus alertas | Sí | No |
| DIRECTIVA | Sí | Cualquier alerta | Sí | Sí |
| OBSERVADOR | No | No (solo lectura) | No | No |

Al registrarse solo se puede elegir VECINO u OBSERVADOR. DELEGADO y DIRECTIVA los asigna una DIRECTIVA con `PATCH /api/usuarios/{id}/rol`; el servidor rechaza con 403 a quien no lo sea y con 409 un cambio que deje al sector sin directiva. El backend precarga una cuenta de demostración por rol (clave `zaror123`): `vecino@`, `delegado@`, `directiva@` y `observador@zaror.cl`.

### Programación orientada a objetos (IE1.3.1)

| Concepto | Dónde se aplica |
|---|---|
| Clases y encapsulación | Entidad `Usuario` y `Alerta` (Room), `AuthViewModel` y `AlarmaViewModel` con estado privado `_estado` y público de solo lectura |
| Herencia | `Screen` (clase sellada con un objeto por pantalla); en el backend, las excepciones propias extienden `RuntimeException` |
| Polimorfismo | Cada constante de `RolUsuario` sobrescribe `resumenPrivilegios()`; `RepositorioAlarma` tiene la implementación real (`AlarmaRepository`) y un doble en las pruebas (`FakeRepositorio`) |
| Jerarquías selladas | `ResultadoRemoto` (Exito, ErrorHttp, SinConexion) y `ResultadoAuth`: `when` exhaustivo, sin casos olvidados |
| Manejo de errores | Backend: `ManejadorErrores` convierte cada excepción en su código HTTP (404, 409, 401, 403, 400). App: los errores de red se convierten en `ResultadoRemoto`, sin excepciones hacia la interfaz |

### Reglas de datos y alcance

- El historial siempre se lee de Room. Crear una alerta primero guarda localmente y luego intenta POST al servidor.
- Sin respuesta correcta del POST, queda pendiente con `remoteId = null`; se reintenta al abrir o refrescar el historial.
- Después de enviar pendientes se descarga la lista remota y se conserva la foto local de registros existentes. Si el servidor tiene la foto de una alerta que el teléfono no tiene, la descarga.
- Cambiar estado, editar o eliminar registros ya enviados requiere respuesta remota correcta. DELETE 404 permite limpiar una copia que el servidor ya no tiene.
- Editar el perfil de una cuenta ya sincronizada y recuperar la contraseña requieren conexión. Cambiar el rol de otro vecino también: lo valida el servidor.
- Registro y login usan ms-usuarios. Ante falta de conexión se usa el respaldo local; un error HTTP de credenciales no se convierte en login offline.
- Una cuenta creada offline no se registra automáticamente después en el servidor.
- La foto de una alerta se guarda en el teléfono y, cuando la alerta ya está en el servidor, se sube con `PUT /api/alertas/{id}/foto` (JPEG reducido a 1280 px). Si la subida falla, se reintenta al refrescar el historial. Otro teléfono la descarga con `GET /api/alertas/{id}/foto`. El servidor guarda la imagen en su base H2 (máximo 2 MB) y la elimina junto con la alerta.
- No hay JWT, autorización por propietario, idempotencia ni sincronización periódica con WorkManager. La lista remota actual es compartida.
- HTTP sin cifrar está permitido para los servicios de desarrollo. El backend de demostración usa H2 sin contraseña y consola habilitada. No es una configuración para publicar en internet.

## Endpoints principales

| Servicio | Operaciones |
|---|---|
| Usuarios | POST `/api/usuarios/registro`, POST `/api/usuarios/login`, POST `/api/usuarios/recuperar-clave`, GET lista e individual, PUT y DELETE por id, PATCH `/api/usuarios/{id}/rol` |
| Alertas | GET lista e individual, POST, PUT y DELETE por id, PATCH `/api/alertas/{id}/estado`, PUT y GET `/api/alertas/{id}/foto` |
| Externo | GET `https://api.open-meteo.com/v1/forecast` con latitude, longitude y current |

El contrato completo y códigos de respuesta están en [backend/README.md](backend/README.md).

## Pruebas y cobertura

```powershell
# Desde la raíz
.\gradlew.bat :app:verificarCoberturaDebug :app:lintDebug --no-configuration-cache

# Desde backend
.\gradlew.bat test jacocoTestReport jacocoTestCoverageVerification
```

| Módulo | Pruebas correctas | Cobertura de líneas de lógica |
|---|---:|---:|
| Android | 148 | 99,64 % |
| ms-alertas | 27 | 96,15 % |
| ms-usuarios | 35 | 100 % |

Los tres módulos superan el umbral del 80 %. El alcance, las exclusiones y las rutas de reportes están en [docs/PRUEBAS.md](docs/PRUEBAS.md). Los porcentajes no incluyen toda la UI ni reemplazan la prueba en un dispositivo.

### Estrategia de pruebas (guía 15)

| Tipo | Herramientas | Qué prueba | Qué se simula |
|---|---|---|---|
| ViewModel | Kotest + MockK + `kotlinx-coroutines-test` | `AlarmaViewModelKotestTest`: validación, guardado, marcar atendida, editar y eliminar | El repositorio (`RepositorioAlarma`) con MockK |
| Repositorio | Kotest + MockK | `AlarmaRepositoryKotestTest`: con respuesta del servidor queda sincronizada; sin conexión queda pendiente | `AlertaDao` y `AlertasApi` con MockK |
| Repositorio y red | JUnit + MockWebServer | `AlarmaRepositoryTest`: códigos HTTP, errores del servidor y clima | El servidor HTTP |
| Lógica y validaciones | JUnit | Validadores, navegación, conversión de códigos del clima | Nada |
| Interfaz | Compose UI Test (`androidTest`) | `HistorialScreenTest`: lista vacía, tarjetas, marcar atendida y confirmación al eliminar | Los callbacks de la pantalla |
| Backend | JUnit, Mockito, `@WebMvcTest`, `@DataJpaTest` | Servicios, controladores y repositorios | Repositorio JPA en los tests de servicio |
| Perfil, clave y roles | JUnit + MockWebServer, `FakeRepositorio` | `AlarmaRepositoryRolesTest`, `AuthViewModelPerfilClaveTest`, `AlarmaViewModelRolesTest`, `RolUsuarioTest` y las pruebas de `UsuarioService`/`UsuarioController` | El servidor HTTP y el repositorio |

Las pruebas unitarias se ejecutan con JUnit Platform; el motor vintage mantiene las pruebas escritas en JUnit 4. Para correr las de interfaz hay que tener un emulador o teléfono:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Las pruebas evitan errores como duplicar una alerta al pulsar dos veces, perder una alerta sin conexión o aceptar una descripción inválida, y permiten cambiar el código con seguridad.

## APK release firmada

Generar una llave nueva solo si el proyecto no tiene una llave de entrega existente:

```powershell
.\scripts\Nueva-Llave.ps1
.\scripts\Preparar-Entrega.ps1 -BackendHost 10.0.2.2
```

La llave y sus credenciales están en `.private/` y, a petición de la pauta del EFT, **se versionan en este repositorio**. Es una llave creada solo para este trabajo: no usarla para publicar otras aplicaciones. También se admiten variables de entorno `ZAROR_STORE_FILE`, `ZAROR_STORE_PASSWORD`, `ZAROR_KEY_ALIAS` y `ZAROR_KEY_PASSWORD`. Sin llave configurada, la compilación release no falla: se firma con la llave de depuración de Android y muestra un aviso, de modo que cualquiera pueda generar una APK instalable. Esa APK sirve para pruebas; la entrega oficial se genera con la llave privada. La tarea `validarFirmaRelease` exige la llave de forma explícita.

`Preparar-Entrega.ps1` ejecuta pruebas y cobertura, lint, build release, verificación con apksigner y exporta a `dist/entrega/` la APK, huella SHA-256 y reportes. Release desactiva el registro HTTP de OkHttp. Leer [firma y entrega](docs/FIRMA_Y_ENTREGA.md) para el detalle.

### APK firmado y ubicación del .jks (entrega EFT)

| Qué | Dónde |
|---|---|
| APK firmado | `dist/entrega/AlarmaComunitariaZaror-release.apk` |
| Huella SHA-256 de la APK | `dist/entrega/SHA256SUMS.txt` |
| Verificación de la firma (`apksigner`) | `dist/entrega/firma-apk.txt` |
| Llave de firma (.jks) | `.private/alarma-zaror-release.jks` (alias `zaror-release`) |
| Credenciales de la llave | `.private/signing.properties` |
| Configuración de firma en el build | `app/build.gradle.kts` (bloque `signingConfigs`, que lee `.private/signing.properties`) |
| IP del servidor incrustada en la APK | `10.155.41.5` (puertos 8081 y 8082); se registra en `dist/entrega/compilacion.txt` |

La APK de `dist/entrega/` está compilada para el computador de la defensa, con la IP **`10.155.41.5`** (ms-usuarios en el puerto 8081 y ms-alertas en el 8082). La IP queda incrustada en la APK (`BuildConfig.BACKEND_HOST`), por lo que:

- El computador que ejecute los microservicios debe tener exactamente esa IP. Se comprueba con `ipconfig` (dirección IPv4 del adaptador Wi-Fi).
- El teléfono debe estar en la misma red y aceptar el permiso de red local que pide Android 17.
- Si la IP cambia, hay que recompilar con `.\scripts\Preparar-Entrega.ps1 -BackendHost NUEVA_IP` e instalar la APK nueva.

## Recorrido para la demostración

1. Levantar ambos servicios y comprobar sus endpoints.
2. Instalar y abrir la APK firmada en el dispositivo de la defensa.
3. Mostrar validaciones de registro, crear una cuenta ficticia e iniciar sesión.
4. Consultar el clima; elegir emergencia, describir y confirmar una alerta.
5. Mostrar sonido y notificación; detener el sonido.
6. Abrir historial y comprobar también la alerta en GET del backend.
7. Marcar atendida y verificar el cambio; eliminar una alerta de prueba.
8. Probar cámara y ubicación con permisos concedidos y denegados.
9. Probar una alerta sin conexión y su sincronización al recuperarla.
10. Mostrar pruebas, cobertura y verificación de firma; cerrar sesión.

Registrar la ejecución en el teléfono real: la comprobación en emulador no certifica ese dispositivo. Consultar el [registro de verificación de la entrega](docs/EVIDENCIA_ENTREGA.md).

## Colaboración: GitHub y Trello

### GitHub

- Rama principal `main`; cada persona trabajó en su propia rama (`feature/backend-microservicios`, `feature/integracion-retrofit-api-externa`, `feature/ui-operaciones-alertas-cristobal`, `feature/pruebas-release-documentacion`) y se integró con Pull Request.
- Los commits usan el formato `tipo(ámbito): descripción` (por ejemplo `feat(api): integrar API externa`) y están a nombre de quien hizo el trabajo.
- La rama `integracion-final` reúne las cuatro ramas y resuelve los conflictos entre la interfaz y la capa de datos.

### Trello

Tablero con las listas **Por hacer**, **En curso** y **Finalizado**. Tarjetas por persona:

| Persona | Tarjetas |
|---|---|
| 1 | Revisar navegación y formularios, estados de carga y error, integrar operaciones de alertas, pruebas de interfaz |
| 2 | Proyecto Spring Boot, entidades y persistencia, CRUD de alertas, gestión de usuarios, pruebas del backend |
| 3 | Configurar Retrofit, conectar repositorio con microservicios, errores y datos locales, API externa, pruebas del repositorio |
| 4 | Medición de cobertura, pruebas de ViewModel y repositorio, versión release, README, firma y entrega |

Trabajo de la evaluación final (EFT), con sus commits en GitHub:

| Persona | Entrega EFT | Commits EFT | Commits totales | Rama |
|---|---|---:|---:|---|
| 1 Cristóbal Conejeros | Marca y logo, pantalla de perfil, recuperación de clave, interfaz por rol | 5 | 13 | `feature/eft-ui-cristobal` |
| 2 José Valderrama | 4 roles, `recuperar-clave`, `PATCH /rol`, pruebas del backend | 4 | 19 | `feature/backend-roles-recuperacion` |
| 3 Barbara Zuñiga | Rol en Room, perfil, clave y roles en repositorio y ViewModels | 6 | 34 | `feature/eft-integracion-persona3` |
| 4 Rodrigo Vidal | Verificación de POO, cobertura, documentación, APK firmada y entrega | 7 | 20 | `feature/eft-calidad-cierre-persona4` |

Los conteos excluyen los commits de merge, corresponden a la rama `main` al 16 de diciembre de 2026 y se obtienen con el archivo `.mailmap`, que agrupa bajo un solo nombre a quien usó más de una cuenta de GitHub. «Commits EFT» cuenta los realizados desde el 15 de diciembre. Para verificarlos:

```bash
git shortlog -sn --no-merges main
git log --no-merges --since=2026-12-15 --format='%aN' main | sort | uniq -c
```

Enlace del tablero: https://trello.com/b/amQh4xii

Las listas y tarjetas anteriores son el plan de cierre de la entrega. Las capturas
reales del tablero y de la consola de pruebas se guardan en `docs/capturas/`; no se
utilizan capturas simuladas.

El [control de cierre de entrega](docs/CIERRE_ENTREGA.md) distingue las tareas
completadas de las que requieren al equipo, el teléfono o el docente.

## Ramas

`main` contiene el código integrado. Los cambios entran mediante Pull Request con revisión de otro integrante, sin reescribir la autoría de los commits.
