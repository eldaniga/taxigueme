/**
 * Capa de DATOS: acceso a las fuentes de información.
 *
 * <p>Cada repositorio encapsula una fuente concreta: Firebase Authentication,
 * Cloud Firestore, el GPS del dispositivo o la base SQLite local. El resto de la
 * app no llama directamente a Firebase: pide los datos a un repositorio, de modo
 * que cambiar la fuente no obliga a tocar las pantallas.</p>
 */
package com.example.taxigueme.repository;
