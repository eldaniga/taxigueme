# Taxígueme — Guía para la defensa

Preguntas técnicas que pueden surgir en la evaluación, agrupadas según los
criterios de la rúbrica, con la respuesta y dónde está el código.

---

## 1. Funcionalidad y robustez

**¿Qué pasa si el móvil se queda sin conexión?**
Firestore tiene una caché persistente en el móvil (`TaxiguemeApp`): sin red se
siguen viendo los últimos datos y las escrituras quedan en cola. Una solicitud de
viaje creada sin red se guarda en local y se envía sola al volver la conexión; la
pantalla del viaje lo indica porque el documento tiene `hasPendingWrites()`
(`DocumentoLiveData`). `ConexionLiveData` (ConnectivityManager) muestra el aviso
«Sin conexión» en todas las pantallas. Las acciones que solo tienen sentido con
servidor (entrar en servicio, aceptar una oferta con transacción) avisan en vez de
quedarse cargando.

**¿Cómo se gestionan los estados de carga, vacío y error?**
Con la clase `Recurso<T>` (`util/`), que tiene cuatro estados: CARGANDO, EXITO,
VACIO y ERROR. Los ViewModel publican un `Recurso` y la vista pinta el indicador
adecuado (barra de progreso, «No hay taxis libres cerca», mensaje de error…).
Los errores de Firebase se traducen a mensajes comprensibles en `ErroresFirebase`.

**¿Por qué no se cierra la app si se gira la pantalla durante una petición?**
Porque el estado vive en el ViewModel, que sobrevive a la recreación de la
actividad. La actividad nueva vuelve a observar el mismo LiveData.

**¿Qué hiciste para que funcione en Android 6 (API 23)?**
- Firebase BoM 34.x y Maps 19.x: las versiones siguientes exigen API 24.
- `Iterator.remove()` en lugar de `Collection.removeIf()` (API 24).
- `LocationListener` implementa los cuatro métodos: en Android 10 y anteriores
  no tienen implementación por defecto y la app fallaría.
- El permiso de notificaciones solo se pide en Android 13+.

---

## 2. Arquitectura del software

**¿Qué patrón usas?**
MVVM (una evolución de MVC): Modelo (`model/`), Vista (`view/` + XML), ViewModel
(`viewmodel/`) y Repositorios (`repository/`) como capa de datos. La vista nunca
llama a Firebase; el ViewModel no conoce las vistas.

**¿Qué ventaja tiene LiveData?**
Es observable y conoce el ciclo de vida: solo avisa a pantallas visibles y se
limpia sola. Además lo usamos para encender/apagar recursos: `GpsLiveData`
empieza a escuchar el GPS en `onActive()` y para en `onInactive()` (lo mismo que
hacía la sesión 7 en `onResume`/`onPause`), y `DocumentoLiveData` registra y
elimina el listener de Firestore igual.

**¿Dónde está la lógica de negocio?**
En el modelo, en Java puro y con tests: `EstadoViaje.puedePasarA()` (máquina de
estados), `Tarifa.estimar()`, `SelectorTaxis.ordenar()` (taxi que llega antes) y
`ValidadorFormulario`.

**¿Cómo combinas varias fuentes en tiempo real?**
`MediatorLiveData` en `PasajeroViewModel` (GPS + taxis libres → taxis cercanos) y
`Transformations.switchMap` en `ViajeViewModel` (viaje → documento del taxi
asignado).

---

## 3. Integración de servicios remotos (Auth / DB / Push)

**¿Cómo se guarda el rol y por qué no se puede cambiar?**
En `users/{uid}`. Las reglas (`firestore.rules`) solo dejan crear el perfil con
rol `PASAJERO` o `TAXISTA` y prohíben cambiarlo después: un pasajero no puede
convertirse en taxista modificando la app.

**¿Por qué el UID y no el correo como identificador?**
Es estable, no es un dato personal y las reglas lo comparan con
`request.auth.uid` (sesión 6).

**¿Qué pasa si se crea la cuenta pero falla el perfil?**
Se borra la cuenta recién creada (`AuthViewModel.guardarPerfil`) para no dejar
usuarios sin rol.

**¿Cómo funciona la asignación automática?**
Cloud Function `alCrearViaje` (`functions/index.js`):
1. Lee los taxis LIBRES y los ordena con `asignacion.js` (mismo criterio que
   `SelectorTaxis.java`): distancia en tramos de 50 m y, a igualdad, el que lleva
   más tiempo libre (`libreDesde`, con hora del servidor).
2. En una **transacción** comprueba que el viaje sigue esperando y el taxi sigue
   libre, y entonces escribe la oferta (`taxistaOfrecidoId`, `ofertaExpira`) y
   pone el taxi en OFRECIDO.
3. Si el taxista rechaza o no responde en 20 s, se apunta en
   `taxistasDescartados` y `alActualizarViaje` pasa al siguiente.
4. `revisarOfertas` (cada minuto) caduca ofertas sin respuesta.
5. Sin candidatos → `SIN_TAXIS`.

**¿Por qué en el servidor y no en el móvil?**
Para que la decisión sea única: con transacciones en el servidor ningún taxi
puede quedarse dos viajes a la vez, y ningún cliente modificado puede
asignarse viajes. Por eso las reglas no permiten al móvil poner su taxi en
OFRECIDO u OCUPADO.

**¿Cómo se ve el taxi acercarse en tiempo real?**
El taxista publica su posición (`PublicadorPosicion`, cada 10 m o 15 s) en
`taxis/{uid}`; el pasajero escucha ese documento con `addSnapshotListener` y
mueve el marcador con una animación (`MarcadorAnimado`).

**¿Cómo funcionan las notificaciones?**
El token FCM de cada móvil se guarda en `users/{uid}.fcmToken` al iniciar sesión.
Las Cloud Functions envían el aviso con `getMessaging().send()`. Con la app en
segundo plano lo muestra Android; en primer plano lo recibe
`TaxiguemeMessagingService.onMessageReceived()` y lo mostramos nosotros. Al cerrar
sesión el token se invalida, y la función borra los tokens que ya no son válidos.

**¿Qué impide saltarse estados del viaje?**
Doble control: en el cliente, `EstadoViaje.puedePasarA()`; en el servidor, las
reglas solo permiten al taxista asignado ACEPTADO → EN_CURSO → FINALIZADO, al
pasajero cancelar antes de empezar, y al taxista ofrecido aceptar o rechazar.

---

## 4. Innovación y complejidad

- Problema real: conectar oferta y demanda de transporte según la posición.
- Sensores: GPS con `LocationManager` (y proveedor de red como apoyo en interiores).
- Servicios complejos: Firestore en tiempo real, Cloud Functions con
  transacciones y tareas programadas, FCM, Google Maps.
- Asignación con reintentos, caducidad de ofertas y desempate justo.

---

## 5. Diseño e interfaz

- Material 3 con paleta propia, modo claro/oscuro y mapa oscuro.
- Diseño adaptativo: `layout-land` con mapa y panel lado a lado; formularios con
  ancho máximo en tablets.
- Accesibilidad: objetivos táctiles de 48 dp o más, `contentDescription`,
  avisos con `accessibilityLiveRegion` para TalkBack, contraste AA.
- Animaciones: transiciones entre pantallas, marcadores que se desplazan, barra
  de pasos animada, campos que aparecen con `animateLayoutChanges`.

---

## Cómo hacer la demostración

1. Dos emuladores con Google Play (uno pasajero, otro taxista), con posiciones de
   Linares cercanas (`⋮ → Location`).
2. Taxista: «En servicio». Pasajero: aparece el taxi en el mapa.
3. Pasajero: tocar destino → «Pedir taxi».
4. Taxista: notificación + diálogo con cuenta atrás → «Aceptar».
5. Pasajero: «Tu taxi está en camino», con minutos y el taxi moviéndose
   (cambiar la posición del emulador del taxista).
6. Taxista: «He recogido al pasajero» → «Finalizar viaje».
7. Ambos: «Historial de viajes» en el menú.
8. Extra: modo avión en el pasajero para enseñar el modo sin conexión; dejar
   caducar una oferta para ver la reasignación.
