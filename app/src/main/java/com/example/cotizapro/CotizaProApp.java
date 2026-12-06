package com.example.cotizapro;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public class CotizaProApp extends Application {

    // =====================================
    // PREFERENCIAS DE LA APLICACIÓN
    // =====================================

    public static final String PREFS_NAME =
            "cotizapro_configuracion";

    public static final String KEY_MODO_TEMA =
            "modo_tema";

    @Override
    public void onCreate() {

        super.onCreate();

        // RECUPERAR APARIENCIA GUARDADA

        SharedPreferences preferencias =
                getSharedPreferences(
                        PREFS_NAME,
                        MODE_PRIVATE
                );

        int modo = preferencias.getInt(
                KEY_MODO_TEMA,
                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        );

        // APLICAR APARIENCIA ANTES DE MOSTRAR LAS PANTALLAS

        AppCompatDelegate.setDefaultNightMode(modo);
    }
}