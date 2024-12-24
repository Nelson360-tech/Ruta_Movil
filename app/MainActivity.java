package com.example.rutamovil;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); // Esto conecta con el layout XML

        // Mensaje en LogCat
        Log.d(TAG, "onCreate: La aplicación ha iniciado correctamente.");
        Toast.makeText(this, "Bienvenido a RutaMovil", Toast.LENGTH_SHORT).show();
    }

    // Método para ser llamado cuando se presiona el botón
    public void startRoute(View view) {
        // Aquí puedes agregar la lógica para iniciar la ruta
        Log.d(TAG, "startRoute: El botón de iniciar ruta fue presionado.");
        Toast.makeText(this, "Ruta iniciada", Toast.LENGTH_SHORT).show();
    }
}


