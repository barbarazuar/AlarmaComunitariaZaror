# Control de cierre de la entrega

Actualizado el 23 de noviembre de 2026. La base integrada es `main`, commit
`123f09c`: incluye la interfaz de Cristóbal, los cambios de datos/backend y los
casos nuevos de Kotest/MockK. El commit exacto de cada APK se conserva en
`dist/entrega/compilacion.txt`, junto a su host y fecha; su hash está en
`SHA256SUMS.txt`. No reutilizar la APK de la rama anterior como entrega integrada.

| Tarea | Estado comprobado | Qué falta |
|---|---|---|
| Trello | Tablero creado: https://trello.com/b/amQh4xii | Guardar las capturas del tablero en `docs/capturas/` y mantener las tarjetas al día |
| APK desde main | Pruebas, cobertura, lint y compilación release de la base integrada correctos | Conservar la salida completa de Preparar-Entrega.ps1 y verificar la APK distribuida |
| IP de la defensa | La validación local usa 192.168.1.9 | Se usará otro PC; obtener su IPv4 y recompilar antes de la defensa |
| Teléfono físico | No había un dispositivo físico conectado por ADB | Instalar, ejecutar el recorrido y registrar modelo, Android y evidencia |
| Docente | Llave JKS creada el 16-dic para la entrega y versionada en `.private/`, como pide la pauta | Acordar el canal y recibir confirmación expresa para equipo de cuatro |
| AVA individual | Código y APK pueden reunirse en paquetes locales | Cada integrante activa y realiza su propia entrega antes del plazo |

## Cierre de la evaluación final (EFT)

Actualizado el 16 de diciembre de 2026.

| Requisito de la pauta | Estado comprobado | Qué falta |
|---|---|---|
| 4 roles con privilegios distintos | Backend (`feature/backend-roles-recuperacion`), Room y interfaz implementados; ver tabla de roles del README | Integrar la rama del backend a `main` |
| Recuperación de contraseña | Endpoint, repositorio, ViewModel y pantalla implementados y probados | Probar el flujo completo contra el backend real en el teléfono |
| Modificación de perfil | Pantalla, ViewModel, repositorio y `PUT /api/usuarios/{id}` conectados | Igual que arriba |
| Personalización visual | Nombre, logo e ícono en `main` | Capturas actualizadas en `docs/capturas/` |
| POO y excepciones | Documentado en el README con los archivos donde se aplica | Nada |
| Cobertura de 80 % o más | Android 99,64 %, ms-alertas 96,15 %, ms-usuarios 100 % (148 + 27 + 35 pruebas, sin fallos) | Repetir la medición con todo integrado en `main` |
| APK release | Firmada con la llave de la entrega (`CN=Alarma Comunitaria Zaror`), lint sin errores y firma verificada con apksigner; compilada con host 10.0.2.2 | Recompilar con la IP del PC de la defensa (`Preparar-Entrega.ps1 -BackendHost IP`) y probarla en un teléfono físico |
| Trello y AVA | Sin cambios desde la entrega anterior | Nuevas tarjetas del EFT y subida grupal más el formulario individual de cada integrante |

## Tablero real de cierre

Crear tres listas: **Por hacer**, **En curso** y **Finalizado**. Usar las personas
y responsabilidades del README. Cada tarjeta debe incluir responsable, criterio
de aceptación y enlace al commit o evidencia. Solo marcar Finalizado si el
resultado se comprobó. La creación actual de un tablero de cierre no demuestra
que se haya usado Trello durante las semanas anteriores.

Las capturas de Trello se añadirán a `docs/capturas/` después de crearlo. No usar
imágenes inventadas, una URL de ejemplo ni capturas de un tablero ajeno. El
porcentaje aplicable debe ser el de la pauta vigente del curso.

## Prueba de teléfono

Conectar por USB, habilitar depuración USB y autorizar el PC. Comprobar `adb devices`.
Instalar la release firmada. Si hay una instalación con firma distinta, evaluar
sus datos antes de desinstalarla. Usar cuentas y alertas ficticias.

1. Abrir sin cierre; comprobar validaciones, registro y login remoto.
2. Mostrar clima real, tipo de emergencia y confirmación antes de crear.
3. Comprobar el nuevo registro en el historial y en GET del backend.
4. Editar la descripción y comprobar PUT; marcar atendida y comprobar PATCH.
5. Cancelar una eliminación, luego confirmar sobre un registro ficticio y comprobar DELETE.
6. Probar cámara y foto, ubicación y sus permisos, notificación y audio.
7. Crear sin red, recuperar conexión y refrescar para enviar la pendiente.
8. Cerrar sesión, comprobar navegación y registrar resultado, modelo y versión Android.

## IP del PC de defensa

En el PC que ejecutará los servicios, consultar `ipconfig` y usar la IPv4 de la
interfaz que comparte red con el teléfono. Ejecutar desde `main`, con su JKS:

```powershell
.\scripts\Preparar-Entrega.ps1 -BackendHost DIRECCION_IPV4_REAL
```

Sustituir el marcador por la IP real. Mantener ambos microservicios activos en
8081 y 8082, comprobar conectividad desde el teléfono y repetir la prueba con
esa APK. No declarar 192.168.1.9 como IP de la defensa si se utilizará otro PC.

## Consulta al docente y entrega personal

Solicitar confirmación escrita de si se admite un equipo de cuatro (la pauta
adjunta describe parejas) y del canal privado para JKS, alias y credenciales.
La llave de esta entrega está en `.private/` dentro del repositorio, por exigencia de la pauta. No mostrar sus contraseñas en capturas ni en Trello.
Conservar respaldo y confirmar recepción por el canal acordado.

Cada integrante debe ingresar a su propia cuenta AVA, usar la referencia final
de GitHub, completar nombre/apellido, número de equipo y aplicación/contexto,
subir los archivos que exija su enlace y comprobar el comprobante. Un ZIP
preparado localmente no constituye una entrega realizada.

El equipo indicó que el plazo continúa abierto. Confirmar la hora concreta en
AVA y no modificar la referencia entregada una vez vencido el plazo.
