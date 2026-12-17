# Gestión de Oportunidades — App Android

Aplicación Android nativa para que el equipo comercial de una agencia de marketing registre,
priorice y haga seguimiento de oportunidades de activación en eventos corporativos.
Desarrollada para el caso DSY1105 *Gestión móvil de oportunidades y activaciones corporativas*.

Repositorio del backend: https://github.com/bycode02/Backend_Mobile

## Integrantes

- Francisco Arce
- Bayron Mena

## Funcionalidades

- **Inicio de sesión y registro** con cuentas ficticias, validados por el backend.
  La sesión queda guardada: al volver a abrir la app se entra directo al menú.
- **Perfil** del usuario en sesión (nombre, correo, rol) y cierre de sesión.
- **Organizaciones:** registrar, editar y eliminar empresas, municipalidades e instituciones
  ficticias, y ver sus contactos y eventos.
- **Contactos:** registrar contactos ficticios de cada organización, con cargo, área, correo,
  teléfono, medio preferente y estado.
- **Eventos:** registrar ferias y actividades de una organización, con tipo, fecha, horario,
  comuna, región, público esperado y condiciones de participación.
- **Oportunidades:** crear, editar y eliminar oportunidades asociadas a un evento, con tipo,
  fuente, prioridad, potencial, estado, observaciones y referencia geográfica ficticia.
  Al crearla queda a cargo del usuario en sesión, y se guarda la fecha de detección.
- **Encargado:** al crear o editar una oportunidad se puede elegir o cambiar su encargado
  (responsable) desde el desplegable *Encargado*, que muestra los usuarios activos.
- **Búsqueda y filtros:** por nombre de la oportunidad o del evento, estado, tipo, prioridad,
  organización, comuna, región, responsable, fecha del evento (próximos 7 o 30 días, pasados)
  y seguimiento (pendientes o atrasados).
- **Seguimiento e historial:** registrar acciones (llamada, reunión, envío de propuesta, etc.)
  con resultado, contacto, próxima acción y su fecha. Una acción puede cambiar el estado de la
  oportunidad, y cada oportunidad muestra su historial completo.
- **Avisos en la lista:** cada oportunidad muestra su próxima acción, o
  *"Seguimiento atrasado"* en rojo si la fecha ya pasó.
- **Lector QR (cámara):** escanear un código `OPORTUNIDAD:<id>` abre esa oportunidad.
- **Funcionamiento sin conexión parcial:** los datos se guardan en el teléfono (Room). Si el
  servidor no responde, la app muestra lo último guardado con un aviso.
- **Validaciones** en todos los formularios, con el error junto a cada campo y protección
  contra envíos repetidos.

## Endpoints utilizados

La app consume el backend propio (monolito Spring Boot) mediante Retrofit.
URL base: `http://10.0.2.2:8080/`, definida en
`app/src/main/java/com/example/opportunitymanagement/data/remote/RetrofitClient.kt`.

**API externa:** no se utiliza ninguna.

| Módulo | Método | Endpoint |
|---|---|---|
| Autenticación | POST | `api/auth/registro` |
| | POST | `api/auth/login` |
| Usuarios | GET | `api/usuarios` |
| Organizaciones | GET · POST | `api/organizaciones` |
| | PUT · DELETE | `api/organizaciones/{id}` |
| Contactos | GET · POST | `api/contactos` |
| | PUT · DELETE | `api/contactos/{id}` |
| Eventos | GET · POST | `api/eventos` |
| | PUT · DELETE | `api/eventos/{id}` |
| Oportunidades | GET · POST | `api/oportunidades` |
| | GET · PUT · DELETE | `api/oportunidades/{id}` (el PUT envía el header `X-Usuario-Id`) |
| Seguimiento | GET | `api/seguimientos` |
| | GET · POST | `api/oportunidades/{oportunidadId}/seguimientos` |

El detalle de cada endpoint (parámetros, respuestas y errores) está en el README del backend.

## Configuración y ejecución

### Requisitos

- Android Studio (con JDK 17 o superior).
- Un emulador Android (API 24 o superior).
- El backend en ejecución, con XAMPP/MySQL encendido. Ver el README del backend.

### Pasos

1. **Inicia el backend:** en el XAMPP Control Panel enciende **MySQL** y luego ejecuta el
   backend. Debe quedar en `http://localhost:8080`.
2. **Abre este proyecto** en Android Studio y espera a que termine la sincronización de Gradle.
3. **Inicia un emulador** desde el Device Manager.
4. Presiona **Run ▶** con la configuración `app`.
5. En la app, toca **Crear cuenta**, regístrate con datos ficticios e inicia sesión.

### Usar un teléfono físico

`10.0.2.2` solo funciona desde el emulador. Con un teléfono conectado a la misma red Wi-Fi:

1. Cambia `BASE_URL` en `RetrofitClient.kt` por la IP del computador, por ejemplo `http://192.168.1.20:8080/`.
2. Agrega esa IP en `app/src/main/res/xml/network_security_config.xml`, para permitir HTTP sin cifrar.

### Probar el lector QR

1. Crea una oportunidad. En su formulario aparece su código, por ejemplo `OPORTUNIDAD:3`.
2. Genera un QR con ese texto en cualquier generador de códigos QR.
3. En el menú, toca **Consultar oportunidad por QR**, acepta el permiso de cámara y escanéalo.

Un texto ajeno o un identificador inexistente muestra un mensaje: nunca abre enlaces ni crea registros.

### Pruebas

```bash
./gradlew.bat testDebugUnitTest
```

Las pruebas unitarias usan datos falsos, así que no necesitan emulador, backend ni XAMPP.
El informe queda en `app/build/reports/tests/testDebugUnitTest/index.html`.

Las pruebas instrumentadas necesitan un emulador encendido, y `EntregaTest` además el backend:

```bash
./gradlew.bat connectedDebugAndroidTest
```

## Tecnologías

Kotlin, Jetpack Compose, Material Design 3, arquitectura MVVM, Navigation Compose,
Room (base local), Retrofit + Gson + OkHttp (API REST), CameraX + ML Kit (QR),
JUnit y kotlinx-coroutines-test (pruebas).

Versiones: AGP 8.11.2, Kotlin 2.0.21, compileSdk/targetSdk 35, minSdk 24.

## Arquitectura

```
app/src/main/java/com/example/opportunitymanagement/
├── data/local/       Room: entidades, DAO y AppDatabase (copia local)
├── data/remote/      Retrofit: interfaces *Api, DTO y RetrofitClient
├── data/repository/  Repositorios: escriben en la API y guardan la respuesta en Room
├── domain/usecase/   Casos de uso de sesión (login, observar y cerrar sesión)
├── di/               AppContainer: crea y comparte las dependencias
├── viewmodel/        ViewModel, UiState (uno por archivo), validadores y opciones
├── ui/               Pantallas Compose por módulo, cada una con su @Preview
└── utils/            Cámara, lector QR y formato de fechas
```

Flujo de datos: **Pantalla → ViewModel → Repositorio → Retrofit (backend) y Room (local)**.
Las pantallas observan Room, así que se actualizan solas cuando cambian los datos.

## Datos

Todos los datos usados en las pruebas y demostraciones son ficticios: nombres, correos,
teléfonos, organizaciones y costos. La ubicación se registra como comuna, región o una
referencia geográfica ficticia; la app no usa el GPS ni registra recorridos.
