# Registro de verificación de la entrega

## Main integrado

El 23 de noviembre de 2026 se verificó la integración de `main` a partir de
`123f09c`, que incorpora la interfaz de Cristóbal y los casos Kotest/MockK.
Pasaron 94 pruebas Android (414/415 líneas de lógica, 99,76 %), 17 de alertas
(94,74 %) y 13 de usuarios (100 %): **124 pruebas correctas**, sin omisiones.
Lint debug y compilación release finalizaron correctamente.

La release integrada se instaló y arrancó en el emulador API 37. Se comprobó
edición de descripción mediante el diálogo de la UI y PUT real al servidor,
así como cancelación y confirmación de borrado sobre una alerta ficticia propia.
Las capturas de la integración están en [capturas](capturas/README.md).
Las pruebas instrumentadas `HistorialScreenTest` no se incluyen en las 124.

La validación local usa el PC `192.168.1.9`. El equipo usará otro PC en la defensa
y todavía no conoce su IPv4: falta recompilar para ese destino y probar en el
teléfono físico. Ver [control de cierre](CIERRE_ENTREGA.md).
El commit, host, fecha, firma y SHA-256 exactos de la APK distribuida se conservan
en los archivos producidos por `Preparar-Entrega.ps1` en `dist/entrega/`.

## Registro histórico de la versión anterior

La ficha siguiente documenta la APK previa a la integración de la interfaz y
las nuevas pruebas. No corresponde a la APK integrada de `main`.

Fecha: 23 de noviembre de 2026. Rama: `feature/pruebas-release-documentacion`.
Código de la APK final: `1a85918` (los commits posteriores de documentación no
cambian su código). Este registro corresponde a la APK identificada por su hash;
una compilación posterior debe actualizarlo.

## Artefacto verificado

| Dato | Resultado |
|---|---|
| Archivo | `AlarmaComunitariaZaror-celular.apk` / `AlarmaComunitariaZaror-release.apk` (mismos bytes) |
| Tamaño | 14238288 bytes |
| Variante | Release, firmada, no depurable |
| Application ID | `com.example.alarmacomunitariazaror` |
| Versión | 1.0, versionCode 1 |
| Android mínimo / objetivo | API 24 / API 37 |
| JDK / Gradle empleados | JBR 21 / Gradle 9.6.0 |
| Host de los microservicios incorporado | `192.168.1.9`, puertos 8081 y 8082 |
| Comprobación de firma | `apksigner verify`: válida, esquema v2, un firmante |
| Clave pública del certificado | RSA 3072 bits |

SHA-256 de la APK:

```text
4f107e6718e4219ad9a86bc0693b29ff381352ab2af2c09e41b024abc56a853a
```

SHA-256 del certificado:

```text
2eb4ab3e1eae995a8b182941555e7930577ebfc9d8f0b9326ad9b461275116fc
```

Los artefactos locales, metadatos, reportes y salida de firma están en
`dist/entrega/`. La APK, su huella y la verificación de firma se versionan; la llave
y sus credenciales están en `.private/`, también versionada por exigencia de la pauta.

## Verificación automática

| Módulo | Pruebas correctas | Líneas de lógica cubiertas | Cobertura |
|---|---:|---:|---:|
| Android | 77 | 407 / 409 | 99,51 % |
| ms-alertas | 17 | 36 / 38 | 94,74 % |
| ms-usuarios | 13 | 26 / 26 | 100 % |

Las 107 pruebas terminaron sin fallos y se superó el umbral de líneas del 80 %
en cada módulo. El [alcance de la medición](PRUEBAS.md) detalla exclusiones;
no representa cobertura de toda la interfaz. Lint debug terminó sin errores.
La compilación final repitió las pruebas Android, cobertura, lint y release
después de corregir el selector; las pruebas backend no cambiaron.

## Verificación funcional en emulador

Entorno: AVD Pixel 10 Pro, Android 17/API 37. Servicios Spring Boot reales en
la computadora, H2 en archivo y datos ficticios. Se instaló la APK firmada con
`adb install -r`; el arranque en frío terminó con `Status: ok`.

| Caso | Resultado observado |
|---|---|
| Validación de login vacío | Muestra errores de formulario |
| Registro y login | Cuenta ficticia creada en ms-usuarios; login remoto HTTP 200 y panel visible |
| Permiso de red local denegado | Se conserva el aviso y funciona el respaldo local |
| Permiso de red local concedido | Registro/login llegan a ms-usuarios |
| API externa | Tarjeta con temperatura, viento y descripción de Open-Meteo |
| Selector de emergencia | Lista de seis opciones; selección de Incendio y Otro comprobada |
| Confirmación y creación | Alerta guardada desde la app y comprobada en GET de ms-alertas |
| Notificación | Permiso concedido y llamada de publicación tras guardar; falta comprobar recepción visual y sonido en el teléfono físico |
| Detención | Botón cambia a detener y vuelve al formulario al pulsarlo |
| Historial | Alerta visible con estado ACTIVA y enviada al servidor |
| Marcar atendida | UI y GET del recurso muestran ATENDIDA |
| Eliminar | Alerta ficticia desaparece del historial y del backend |
| Sin conexión | Wi-Fi y datos del emulador desactivados; alerta guardada como pendiente en Room |
| Recuperar conexión | Al refrescar el historial pasa a enviada; GET confirma la alerta en el servidor |

Las capturas locales del recorrido están en `dist/qa/`, y no contienen
credenciales de firma. Los reportes y pruebas no sustituyen la defensa individual.

## Correcciones detectadas al instalar

- Se desactivó la optimización parcial R8 que causaba un `IllegalAccessError`
  de `kotlin.sequences` al arrancar una release anterior.
- Se añadió declaración y solicitud de `ACCESS_LOCAL_NETWORK` para SDK 37;
  sin autorización de LAN, el registro podía resolverse solo en Room.
- Se reemplazó la capa táctil transparente del selector por
  `ExposedDropdownMenuBox` y `menuAnchor` de Material 3; el selector anterior
  no abría la lista durante el recorrido instalado.

## Prueba en teléfonos físicos (16 de diciembre de 2026)

| Teléfono | Android | Resultado registrado |
|---|---|---|
| motorola edge 60 | 17 (API 37) | La app se instala y abre con la APK firmada. Se ve la sesión iniciada, el panel con el clima de Open-Meteo, el historial con una alerta con foto y la pantalla de vecinos. Capturas: [panel](capturas/telefono-panel.jpg), [historial](capturas/telefono-historial.jpg) y [vecinos](capturas/telefono-vecinos.jpg). En esa prueba la alerta quedó «pendiente de envío»: el teléfono compartía su propia red y no llegaba al computador con los servicios. |
| vivo Y53 | Por registrar | El equipo informa que la app conectó con los microservicios usando la APK compilada con la IP `10.134.35.253`. El detalle del recorrido está por completar. |

Con la red de esa prueba, el teléfono llegó a los puertos 8081 y 8082 del
computador (comprobado por USB con `adb`), pero la app no sincronizó. En SDK 37
la app necesita el permiso de red local (`ACCESS_LOCAL_NETWORK`, ver arriba);
si no se concede, la alerta queda solo en Room hasta recuperar la conexión.

## Pendiente en el teléfono de demostración

Falta registrar el recorrido completo en el teléfono de la defensa: instalar
esta misma APK y repetirlo con la red de la sala.
Comprobar especialmente cámara/foto, ubicación aproximada y precisa,
notificaciones concedidas y denegadas, audio/volumen, permisos, tamaño de texto
y conectividad con ambos servicios desde la red de la sala.

La IP incorporada debe seguir siendo la de la computadora del backend. Si cambia,
recompilar con el host correcto siguiendo [firma y entrega](FIRMA_Y_ENTREGA.md).
Sin servicios accesibles se conserva el respaldo local con las limitaciones
descritas en el README. El canal privado de entrega de la JKS y sus credenciales
queda en el repositorio, como pide la pauta del EFT.
