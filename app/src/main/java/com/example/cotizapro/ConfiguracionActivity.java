package com.example.cotizapro;

import android.os.Bundle;
import android.view.View;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ConfiguracionActivity extends AppCompatActivity {

    // =====================================
    // ELEMENTOS DE LA INTERFAZ
    // =====================================

    private TextView btnVolver;
    private TextView tvEstado;

    private RadioGroup rgApariencia;

    private RadioButton radioSistema;
    private RadioButton radioClaro;
    private RadioButton radioOscuro;

    // =====================================
    // INICIO DE LA ACTIVIDAD
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_configuracion);

        // AJUSTAR BARRAS DEL SISTEMA

        View root = findViewById(R.id.rootConfiguracion);

        final int paddingLeft = root.getPaddingLeft();
        final int paddingTop = root.getPaddingTop();
        final int paddingRight = root.getPaddingRight();
        final int paddingBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (view, windowInsets) -> {

                    Insets barras = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout()
                    );

                    root.setPadding(
                            paddingLeft,
                            paddingTop + barras.top,
                            paddingRight,
                            paddingBottom + barras.bottom
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(root);

        // RELACIONAR ELEMENTOS XML

        btnVolver = findViewById(
                R.id.btnVolverConfiguracion
        );

        tvEstado = findViewById(
                R.id.tvEstadoConfiguracion
        );

        rgApariencia = findViewById(
                R.id.rgApariencia
        );

        radioSistema = findViewById(
                R.id.radioTemaSistema
        );

        radioClaro = findViewById(
                R.id.radioTemaClaro
        );

        radioOscuro = findViewById(
                R.id.radioTemaOscuro
        );

        // REGRESAR

        btnVolver.setOnClickListener(v -> finish());

        // RECUPERAR APARIENCIA GUARDADA

        cargarApariencia();

        // ESCUCHAR CAMBIOS

        rgApariencia.setOnCheckedChangeListener(
                (grupo, idSeleccionado) -> {

                    int nuevoModo;

                    if (idSeleccionado == R.id.radioTemaClaro) {

                        nuevoModo =
                                AppCompatDelegate.MODE_NIGHT_NO;

                    } else if (
                            idSeleccionado == R.id.radioTemaOscuro
                    ) {

                        nuevoModo =
                                AppCompatDelegate.MODE_NIGHT_YES;

                    } else if (
                            idSeleccionado == R.id.radioTemaSistema
                    ) {

                        nuevoModo =
                                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;

                    } else {

                        return;
                    }

                    guardarApariencia(nuevoModo);
                }
        );
    }

    // =====================================
    // CARGAR APARIENCIA GUARDADA
    // =====================================

    private void cargarApariencia() {

        int modo = getSharedPreferences(
                CotizaProApp.PREFS_NAME,
                MODE_PRIVATE
        ).getInt(
                CotizaProApp.KEY_MODO_TEMA,
                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        );

        if (modo == AppCompatDelegate.MODE_NIGHT_NO) {

            radioClaro.setChecked(true);

        } else if (
                modo == AppCompatDelegate.MODE_NIGHT_YES
        ) {

            radioOscuro.setChecked(true);

        } else {

            radioSistema.setChecked(true);
        }
    }

    // =====================================
    // GUARDAR Y APLICAR APARIENCIA
    // =====================================

    private void guardarApariencia(int modo) {

        // GUARDAR PREFERENCIA

        getSharedPreferences(
                CotizaProApp.PREFS_NAME,
                MODE_PRIVATE
        ).edit()
                .putInt(
                        CotizaProApp.KEY_MODO_TEMA,
                        modo
                )
                .apply();

        // APLICAR A TODA LA APLICACIÓN

        AppCompatDelegate.setDefaultNightMode(modo);

        tvEstado.setText(
                "Apariencia actualizada correctamente."
        );

        Toast.makeText(
                this,
                "Apariencia actualizada.",
                Toast.LENGTH_SHORT
        ).show();
    }
}