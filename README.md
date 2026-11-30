# Firebase Android

App Android hecha con **Kotlin** y **Jetpack Compose** que integra los principales servicios de **Firebase**. Se desarrolló siguiendo la serie [Firebase en Android](https://youtube.com/playlist?list=PLrn69hTK5FBxNRlXPl9_vlcU2qEu_hCUI) de DevExpert, adaptada a versiones actuales de las librerías (2026).

## Servicios implementados

| Parte | Servicio | Qué hace en la app |
|---|---|---|
| 1 | Configuración | Proyecto conectado a Firebase con `google-services` |
| 2 | **Analytics** | Registra pantallas vistas y clics en botones |
| 3 | **Authentication: anónimo** | Entrar como invitado sin registrarse |
| 4 | **Authentication: correo y contraseña** | Registro, inicio de sesión y recuperación de contraseña |
| 5 | **Authentication: Google** | Inicio de sesión con cuenta de Google (Credential Manager) |
| 6 | **Realtime Database** | Pestaña *Contactos*: agregar, listar en tiempo real y eliminar |
| 7 | **Cloud Firestore** | Pestaña *Notas*: notas guardadas como documentos |
| 8 | **Cloud Storage** | Pestaña *Fotos*: subir fotos desde la cámara o la galería |
| 9 | **Crashlytics** | Reporte de cierres inesperados y errores no fatales |
| 10 | **Remote Config** | Mensaje de bienvenida y visibilidad de un botón controlados desde la consola |
| 11 | **Cloud Messaging** | Notificaciones push |

## Tecnologías

- Kotlin 2.4 · Jetpack Compose (Material 3) · Navigation Compose
- Firebase BOM 35.1 · Android Gradle Plugin 9.5 · Gradle 9.8
- Coil (carga de imágenes) · Credential Manager (Google Sign-In)
- `minSdk` 24 · `targetSdk` 37

## Estructura del proyecto

```
app/src/main/java/com/eduardomzm/android_firebase/
├── MainActivity.kt            # Permiso de notificaciones y token FCM
├── AndroidFirebaseApp.kt      # Canal de notificaciones
├── MyFirebaseService.kt       # Recepción de mensajes de Cloud Messaging
├── model/                     # Contact, Note
├── ui/
│   ├── navigation/            # Rutas y NavHost
│   ├── screens/auth/          # Login, registro, recuperar contraseña
│   ├── screens/db/            # Contactos (Realtime DB) y Notas (Firestore)
│   ├── screens/storage/       # Fotos (Cloud Storage)
│   └── screens/HomeScreen.kt  # Barra superior, navegación inferior
└── utils/                     # Un "Manager" por servicio de Firebase
    ├── AnalyticsManager.kt
    ├── AuthManager.kt
    ├── RealtimeManager.kt
    ├── FirestoreManager.kt
    ├── CloudStorageManager.kt
    └── RemoteConfigManager.kt
```

## Cómo ejecutarlo

1. Clonar el repositorio y abrirlo en Android Studio.
2. Crear un proyecto en la [consola de Firebase](https://console.firebase.google.com) y registrar una app Android con el paquete `com.eduardomzm.android_firebase`.
3. Descargar `google-services.json` y colocarlo en `app/`. Este archivo **no se incluye en el repositorio**.
4. En la consola, activar:
   - **Authentication:** Anónimo, Correo electrónico/contraseña y Google. Para Google se agrega la huella SHA-1 del keystore de depuración.
   - **Realtime Database**, **Firestore**, **Storage** (requiere el plan Blaze), **Crashlytics** y **Remote Config**.
5. Ejecutar la app con **Run ▶**.

### Remote Config
Parámetros que usa la app:

| Parámetro | Tipo | Valor por defecto |
|---|---|---|
| `welcome_message` | String | `Bienvenidx` |
| `is_button_visible` | Boolean | `true` |

### Reglas de seguridad
En la raíz del repositorio están las reglas para que cada usuario solo acceda a sus propios datos:
- [`database.rules.json`](database.rules.json) para Realtime Database
- [`firestore.rules`](firestore.rules) para Cloud Firestore
- [`storage.rules`](storage.rules) para Cloud Storage

## Créditos

- Serie original: [DevExpert – Firebase en Android](https://github.com/devexpert-io/android-firebase-serie)
- Base del proyecto con versiones actuales: [franlop24/firebase_android](https://github.com/franlop24/firebase_android)
