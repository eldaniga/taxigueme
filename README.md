# Taxígueme

Aplicación Android educativa para solicitar taxis y gestionar su disponibilidad
en tiempo real. El proyecto combina una interfaz nativa en Java con Firebase,
Google Maps y Cloud Functions.

## Qué se verá en la app

Al abrir Taxígueme se comprueba si existe una sesión activa:

- Sin sesión: pantalla de registro o inicio de sesión.
- Con sesión: se lee el rol guardado en Firestore y se abre el panel correspondiente.

### Acceso

- Crear cuenta como pasajero o taxista.
- Iniciar sesión y recuperar la contraseña.
- Validación de nombre, correo, contraseña, matrícula y rol.
- Perfil guardado en `users/{uid}`.
- Sesión persistente y navegación según el rol.

### Panel del pasajero

- Mapa con la ubicación actual del usuario.
- Marcadores de los taxis libres que están a menos de 5 km.
- Selección de origen y destino tocando el mapa.
- Uso de la ubicación actual como origen.
- Distancia aproximada y precio orientativo.
- Creación de una solicitud de viaje.
- Seguimiento del viaje en tiempo real.
- Cancelación mientras el viaje está solicitado o aceptado.
- Recuperación de un viaje activo al volver a abrir la app.

### Panel del taxista

- Mapa con la posición actual del taxi.
- Activación y desactivación del servicio.
- Publicación de posición en Firestore con frecuencia limitada.
- Estado visible: libre, ofrecido, ocupado o fuera de servicio.
- Señal periódica de conexión para evitar que el taxi parezca desconectado.
- El taxi se pone fuera de servicio al cerrar sesión si estaba libre.

- Oferta de viaje con cuenta atrás de 20 s para aceptar o rechazar.
- Al aceptar, se abre la pantalla del viaje automáticamente.

### Pantalla de viaje

Muestra el origen, destino, ruta recta, distancia, precio estimado y estado del
documento `viajes/{id}`, con una barra de pasos (solicitado → aceptado → en curso
→ finalizado). Es la misma pantalla para los dos roles:

- Pasajero: búsqueda de taxi, taxi asignado (nombre y matrícula), seguimiento
  en vivo con distancia y minutos estimados, cancelación y resumen final.
- Taxista: «He recogido al pasajero» (EN_CURSO) y «Finalizar viaje»
  (FINALIZADO). Mientras atiende el viaje sigue publicando su posición.

### Historial

- Viajes terminados (finalizados, cancelados o sin taxis) desde Firestore.
- Resumen de viajes, kilómetros e importe estimado.
- Copia local en SQLite para consultarlo sin conexión.
- Al tocar un viaje se abre su recorrido en el mapa.

### Notificaciones push

- Al taxista, cuando se le ofrece un viaje.
- Al pasajero, cuando un taxista acepta, o si no hay taxis disponibles.
- Al taxista, si el pasajero cancela un viaje ya aceptado.

Llegan aunque la app esté en segundo plano; al tocarlas se abre la pantalla
correspondiente.

### Sin conexión

- Aviso «Sin conexión» en todas las pantallas principales.
- Caché local de Firestore: se siguen viendo los últimos datos.
- Una solicitud hecha sin red queda «pendiente de enviar» y se envía sola al
  recuperar la conexión.
- Las acciones que necesitan al servidor (entrar en servicio, aceptar una
  oferta) avisan en lugar de quedarse cargando.

### Diseño y accesibilidad

- Material 3 con tema claro y oscuro (también el mapa).
- Diseño adaptativo: en horizontal o tablet, mapa a la izquierda y panel a la
  derecha (`layout-land`).
- Elementos táctiles de al menos 48 dp, descripciones para TalkBack y avisos
  que se anuncian solos (`accessibilityLiveRegion`).
- Animaciones de transición, marcadores que se desplazan suavemente y barra
  de pasos animada.

## Arquitectura

Patrón **MVVM** (Modelo – Vista – ViewModel) con separación en paquetes:

```text
 Vista (Activity + XML)  ──observa──▶  ViewModel (LiveData)  ──pide──▶  Repositorio  ──▶  Firebase / GPS / SQLite
        │                                     │                                │
        └── solo pinta y recoge eventos       └── lógica de la pantalla        └── una fuente de datos cada uno
                                              Modelo: Usuario, Taxi, Viaje, EstadoViaje, Tarifa, SelectorTaxis…
```

- **Modelo** (`model/`): datos y reglas de negocio puras, probadas con JUnit
  (máquina de estados del viaje, tarifa, criterio de asignación).
- **Vista** (`view/`): actividades que observan LiveData; no acceden a Firebase.
- **ViewModel** (`viewmodel/`): sobrevive a los giros de pantalla y combina
  fuentes en tiempo real (`MediatorLiveData`, `switchMap`).
- **Repositorios** (`repository/`): Firebase Auth, Firestore (con listeners en
  tiempo real envueltos en `DocumentoLiveData` / `ConsultaLiveData`), GPS,
  conexión de red y SQLite.

### Relación con las sesiones de la asignatura

| Sesión | Qué se reutiliza |
| --- | --- |
| 1. Actividades | `Intent` con extras (`viajeId`), recursos en `strings.xml` |
| 2. Interfaces | `RadioGroup` (rol), `ListView` + `ArrayAdapter` (historial) |
| 3. Menús | Menú de opciones: historial, ayuda y cerrar sesión |
| 4. SQLite | `HistorialDb` con la misma estructura que `Db` |
| 5. Firebase Auth | Registro, acceso, recuperación, sesión persistente, Analytics |
| 6. Firestore | `users/{uid}` por UID, `set/get/update`, reglas de seguridad |
| 7. GPS | `LocationManager`, `GPS_PROVIDER`, permisos fino y aproximado |
| 8. Mapas | `SupportMapFragment`, marcadores, `PolylineOptions`, Secrets Gradle Plugin |

## Configuración técnica

| Elemento | Configuración |
| --- | --- |
| Plataforma | Android nativo |
| Lenguaje | Java 11 |
| SDK mínimo | API 23 (Android 6.0) |
| SDK objetivo/compilación | API 36 |
| Versión de app | 1.0 (`versionCode` 1) |
| Arquitectura | MVVM con ViewModel y LiveData |
| Backend | Firebase Auth, Cloud Firestore y Cloud Functions |
| Servicios | Google Maps, GPS, Firebase Analytics y FCM |
| Build | Gradle 8.13 y Android Gradle Plugin 8.13.2 |
| Functions | Node.js 22 |

El proyecto usa una BoM de Firebase para mantener compatibles las versiones de
Auth, Firestore, Analytics y Messaging.

## Estructura

```text
app/
  src/main/java/com/example/taxigueme/
    model/          Modelos, estados, tarifa y selección de taxis
    repository/     Acceso a Firebase y GPS
    util/           Constantes, formato, navegación y validación
    view/           Actividades y componentes de mapa
    viewmodel/      Estado y lógica de cada pantalla
  src/main/res/     Layouts (y layout-land), textos, estilos, iconos, animaciones y mapa oscuro
functions/
  index.js          Disparadores y asignación automática
  asignacion.js     Criterio de selección de taxi
  test/             Pruebas del criterio de asignación
firestore.rules     Reglas de seguridad de Firestore
firestore.indexes.json
firebase.json       Configuración de Firebase
docs/
  guia-defensa.md   Preguntas técnicas frecuentes y sus respuestas
```

## Datos y flujo de Firestore

### Colecciones

- `users/{uid}`: nombre, correo, rol, matrícula, token FCM y fecha de creación.
- `taxis/{uid}`: nombre, matrícula, estado, ubicación, última actualización,
  hora desde la que está libre y viaje asociado.
- `viajes/{id}`: pasajero, origen, destino, distancia, precio, estado,
  taxista ofrecido/asignado y fechas del ciclo.

En el móvil, `historial.db` (SQLite) guarda una copia del historial de cada usuario.

### Estados

```text
Taxi:
LIBRE -> OFRECIDO -> OCUPADO -> LIBRE
LIBRE -> FUERA_DE_SERVICIO

Viaje:
SOLICITADO -> ACEPTADO -> EN_CURSO -> FINALIZADO
SOLICITADO -> SIN_TAXIS
SOLICITADO/ACEPTADO -> CANCELADO
```

### Asignación automática

Cuando se crea `viajes/{id}`, Cloud Functions busca el taxi libre más cercano:

1. Solo considera taxis libres con ubicación reciente.
2. Descarta taxis que ya rechazaron o dejaron caducar la oferta.
3. Ordena por distancia, agrupando diferencias menores de 50 metros.
4. En caso de empate, elige el que lleva más tiempo libre.
5. Ofrece el viaje durante 20 segundos.
6. Si caduca o se rechaza, pasa al siguiente candidato.
7. Si no queda ninguno, el viaje pasa a `SIN_TAXIS`.

Las transacciones de Firestore evitan que dos solicitudes se queden el mismo
taxi. Una tarea programada revisa cada minuto las ofertas caducadas y solicitudes
pendientes.

## Seguridad

Las reglas de `firestore.rules` hacen que:

- Solo el propietario pueda crear o modificar su perfil.
- El rol no pueda cambiarse desde el cliente.
- Cada taxista solo pueda modificar su propio documento de taxi.
- Los estados críticos de taxi sean gestionados por el servidor.
- Los pasajeros solo puedan crear solicitudes para sí mismos.
- El pasajero solo pueda cancelar antes de iniciar el trayecto.
- Un viaje solo sea leído por el pasajero, el taxista asignado o el taxista al
  que se le ofrece.

Los cambios de estado que requieren coordinación se realizan con credenciales
de administrador desde Cloud Functions.

## Preparación del entorno

### Requisitos

- Android Studio con SDK Android 36.
- JDK compatible con Java 11.
- Cuenta de Firebase y proyecto creado.
- Clave de Google Maps.
- Firebase CLI para desplegar reglas y Functions.
- Node.js 22 para Cloud Functions.

### Configuración local

El repositorio no incluye credenciales. Cada equipo debe crear:

1. `local.properties` con la ruta del SDK Android.

   ```properties
   sdk.dir=C:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk
   ```

2. `secrets.properties` en la raíz, con la clave de Maps:

   ```properties
   MAPS_API_KEY=TU_CLAVE_DE_GOOGLE_MAPS
   ```

   `local.defaults.properties` contiene solo `DEFAULT_API_KEY` para permitir
   compilar sin secretos, pero el mapa necesitará una clave válida.

3. `app/google-services.json`, descargado desde Firebase para la aplicación
   `com.example.taxigueme`.

Los tres archivos están ignorados por Git. No se deben subir claves ni archivos
de configuración de Firebase.

### Configuración de Firebase

En el proyecto Firebase debe estar habilitado:

- Authentication con correo/contraseña.
- Cloud Firestore.
- Firebase Analytics.
- Firebase Cloud Messaging.
- Cloud Functions y una cuenta de facturación compatible.

La región usada por las funciones es `europe-southwest1`.

Instalar dependencias y probar Functions:

```powershell
cd functions
npm install
npm test
```

Desplegar reglas, índices y funciones:

```powershell
firebase login
firebase use TU_ID_DE_PROYECTO
firebase deploy --only firestore:rules,firestore:indexes,functions
```

## Compilar y ejecutar

Desde la raíz del proyecto:

```powershell
.\gradlew.bat clean
.\gradlew.bat assembleDebug
```

Para ejecutar las pruebas unitarias:

```powershell
.\gradlew.bat test
```

Después se puede abrir el proyecto en Android Studio, seleccionar un emulador o
dispositivo con Android 6.0 o superior, y ejecutar la configuración `app`.

La ubicación real requiere permiso de ubicación y GPS activo. Para probar el
mapa también hace falta una clave válida de Google Maps.

## Pruebas

- Pruebas JVM de Android en `app/src/test` (38): estados del viaje, distancias,
  tarifa, criterio de asignación, validación de formularios e historial.
- Pruebas instrumentadas en `app/src/androidTest`.
- Pruebas de criterio de asignación en `functions/test` (5).

Ejecutar todas las pruebas de Android:

```powershell
.\gradlew.bat test connectedAndroidTest
```

Ejecutar las pruebas de Functions:

```powershell
cd functions
npm test
```

