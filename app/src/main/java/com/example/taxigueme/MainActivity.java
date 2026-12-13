package com.example.taxigueme;

import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.FirebaseApp;
import com.google.firebase.analytics.FirebaseAnalytics;

/**
 * Pantalla provisional. En el commit 7 se sustituye por la pantalla de arranque
 * que decide, según el rol del usuario, si abrir la interfaz de pasajero o de taxista.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        mostrarEstadoFirebase();
    }

    /**
     * Comprueba que el plugin google-services ha leído google-services.json:
     * si es así, Firebase se inicializa solo al arrancar la app y conoce el ID
     * del proyecto. Analytics registra el evento como en la sesión 5.
     */
    private void mostrarEstadoFirebase() {
        TextView estado = findViewById(R.id.estadoFirebase);
        if (FirebaseApp.getApps(this).isEmpty()) {
            estado.setText(R.string.firebase_no_configurado);
            return;
        }
        String proyecto = FirebaseApp.getInstance().getOptions().getProjectId();
        estado.setText(getString(R.string.firebase_conectado, proyecto));
        FirebaseAnalytics.getInstance(this).logEvent("app_inicio_comprobacion", null);
    }
}
