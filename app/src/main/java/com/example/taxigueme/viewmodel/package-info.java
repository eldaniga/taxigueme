/**
 * Capa de LÓGICA de presentación (ViewModel).
 *
 * <p>Cada pantalla tiene su ViewModel, que pide datos a los repositorios, aplica
 * la lógica de la aplicación y expone el resultado mediante LiveData. Sobrevive a
 * los giros de pantalla y, como la vista observa sus LiveData, la interfaz se
 * actualiza sola cuando cambian los datos (por ejemplo, la posición del taxi).</p>
 */
package com.example.taxigueme.viewmodel;
