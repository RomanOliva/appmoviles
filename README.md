# MTickets 

App móvil Android para registrar y dar seguimiento a las solicitudes de mantención de la **Escuela Escritora Marcela Paz**  

## 1. Integrantes

 Roman Oliva | Gerardo Silva 

**Repositorios**
- App móvil: `https://github.com/RomanOliva/appmoviles/tree/Rom`
- Microservicios (Spring Boot): `https://github.com/RomanOliva/appmoviles-spring`
- Tablero de Trello: `https://trello.com/b/ZRJYEbsT/roman-oliva-gerardo-silva`

## 2. Arquitectura

- Cada microservicio tiene su propia base de datos y están desplegados en Render.
- La app sigue el patrón ViewModel + Repositorio
- Los datos de prueba son ficticios, como pide el caso.

## 3. Funcionalidades

**Todos los perfiles**
- Inicio de sesión con validación y JWT.
- Consulta del detalle de un ticket: estado, prioridad, responsable, fechas, comentarios, fotos e historial de estados.
- Pantalla de **clima de Santiago** (API externa Open-Meteo).

**Solicitante (funcionario)**
- Crear un ticket con título, descripción, categoría, ubicación, detalle del lugar y fotos opcionales con la cámara o galería.
- Ver sus solicitudes y el estado de cada una.
- Cancelar mientras no esté asignado; confirmar o rechazar la solución.

**Administrador (encargado de TI)**
- Bandeja con todos los tickets y filtros por estado, prioridad, categoría, ubicación, responsable y fecha.
- Confirmar categoría, definir prioridad, asignar y reasignar responsable, cambiar estado, cancelar y cerrar tickets solucionados.
- CRUD de categorías y ubicaciones.

**Responsable de la solución (TI o personal auxiliar)**
- Ve solo los tickets que le asignaron.
- Pasa el ticket a "En proceso", informa que necesita materiales, adjunta fotos de la reparación, lo marca como solucionado o lo devuelve al administrador.

**Estados:** Pendiente → Revisado → Asignado → En proceso → Solucionado → Cerrado (o Cancelado). El código del ticket se genera automáticamente (`MP-0001`).

## 4. Pasos para ejecutar

### Requisitos
- Android Studio con Android SDK 37 y JDK 11 o superior.
- Emulador o teléfono con **Android 13 (API 33) o superior**.
- Conexión a internet.

### Ejecutar la app
1. Clonar el repositorio y abrir la carpeta con Android Studio.
2. Esperar que Gradle termine de sincronizar.
3. **Despertar los servicios**: están en un plan gratuito de Render y se duermen por inactividad. Abrir en el navegador `https://appmoviles.onrender.com` y `https://appmoviles-spring.onrender.com` y esperar hasta un minuto.
4. Elegir un emulador o un teléfono y presionar **Run**.

No hay que configurar nada más: las direcciones de los servicios están en `app/src/main/java/com/example/mtickets/network/ApiConfig.kt`.

### Usuarios de prueba (ficticios, clave `123456`)

| Perfil | Correo |
|---|---|
| Administrador (TI) | `ti@mpaz.test` |
| Responsable | `luis@mpaz.test`, `marta@mpaz.test` |
| Solicitante | `andrea@mpaz.test`, `jorge@mpaz.test`, `paula@mpaz.test` |


### Pruebas unitarias y cobertura
```
./gradlew testDebugUnitTest
./gradlew createDebugUnitTestCoverageReport
```
El informe queda en `app/build/reports/coverage/test/debug/index.html`.

| Paquete | Líneas | Instrucciones | Ramas |
|---|---|---|---|
| `viewmodel` | 94% | 92% | 75% |
| `data` (repositorios) | 98% | 94% | 82% |
| `network` | 95% | 93% | 83% |

Se usan JUnit 4, MockK y kotlinx-coroutines-test. Las pantallas de Compose (`Activity`, `ui.*`) no tienen tests unitarios, por eso el total del informe es menor (28%): la lógica de ViewModel, repositorios y red supera el 80%.

![Informe de cobertura](docs/cobertura.png)

## 5. APK firmado y llave (.jks)

- Archivo `.jks`: `keystore/mtickets.jks`
- APK firmado: `release/mtickets-release.apk` (generado desde `app/build/outputs/apk/release/app-release.apk`)
- Configuración de firma: `app/build.gradle.kts` (`signingConfigs` y `buildTypes.release`)

![alt text](image-1.png)
