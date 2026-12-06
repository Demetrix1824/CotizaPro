package com.example.cotizapro;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UsuariosActivity extends AppCompatActivity {

    // =====================================
    // DIRECCIÓN DE LA API
    // =====================================

    private static final String URL_USUARIOS =
            "http://192.168.1.107/cotizapro_api/usuarios.php";

    // =====================================
    // ELEMENTOS DE LA INTERFAZ
    // =====================================

    private TextView btnVolver;
    private TextView tvEstado;

    private EditText etNombreCompleto;
    private EditText etUsuario;
    private EditText etContrasena;
    private EditText etConfirmarContrasena;

    private Button btnRegistrar;

    // =====================================
    // EJECUTOR
    // =====================================

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    // =====================================
    // INICIO DE LA ACTIVIDAD
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_usuarios);

        // AJUSTAR BARRAS DEL SISTEMA

        View root = findViewById(R.id.rootUsuarios);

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

        // RELACIONAR ELEMENTOS

        btnVolver = findViewById(
                R.id.btnVolverUsuarios
        );

        tvEstado = findViewById(
                R.id.tvEstadoUsuarios
        );

        etNombreCompleto = findViewById(
                R.id.etNombreCompletoUsuario
        );

        etUsuario = findViewById(
                R.id.etNombreUsuario
        );

        etContrasena = findViewById(
                R.id.etContrasenaUsuario
        );

        etConfirmarContrasena = findViewById(
                R.id.etConfirmarContrasenaUsuario
        );

        btnRegistrar = findViewById(
                R.id.btnRegistrarUsuario
        );

        // REGRESAR

        btnVolver.setOnClickListener(v -> finish());

        // REGISTRAR USUARIO

        btnRegistrar.setOnClickListener(v ->
                validarYRegistrar()
        );
    }

    // =====================================
    // VALIDAR FORMULARIO
    // =====================================

    private void validarYRegistrar() {

        String nombreCompleto = etNombreCompleto
                .getText()
                .toString()
                .trim();

        String usuario = etUsuario
                .getText()
                .toString()
                .trim();

        String contrasena = etContrasena
                .getText()
                .toString();

        String confirmarContrasena = etConfirmarContrasena
                .getText()
                .toString();

        // VALIDAR NOMBRE

        if (nombreCompleto.isEmpty()) {

            etNombreCompleto.setError(
                    "Ingresa el nombre completo."
            );

            etNombreCompleto.requestFocus();

            return;
        }

        // VALIDAR USUARIO

        if (!usuario.matches("[a-zA-Z0-9._-]{3,40}")) {

            etUsuario.setError(
                    "Utiliza entre 3 y 40 letras, números, puntos, guiones o guiones bajos."
            );

            etUsuario.requestFocus();

            return;
        }

        // VALIDAR CONTRASEÑA

        if (contrasena.length() < 8) {

            etContrasena.setError(
                    "La contraseña debe tener al menos 8 caracteres."
            );

            etContrasena.requestFocus();

            return;
        }

        // VALIDAR CONFIRMACIÓN

        if (!contrasena.equals(confirmarContrasena)) {

            etConfirmarContrasena.setError(
                    "Las contraseñas no coinciden."
            );

            etConfirmarContrasena.requestFocus();

            return;
        }

        // REGISTRAR EN EL SERVIDOR

        registrarUsuario(
                nombreCompleto,
                usuario,
                contrasena
        );
    }

    // =====================================
    // REGISTRAR USUARIO EN PHP
    // =====================================

    private void registrarUsuario(
            String nombreCompleto,
            String usuario,
            String contrasena
    ) {

        btnRegistrar.setEnabled(false);

        tvEstado.setVisibility(View.VISIBLE);

        tvEstado.setText(
                "Registrando usuario..."
        );

        executor.execute(() -> {

            HttpURLConnection conexion = null;

            try {

                // RECUPERAR TOKEN

                String token = SessionStore.obtenerToken(
                        getApplicationContext()
                );

                if (token == null || token.isEmpty()) {
                    throw new SesionExpiradaException();
                }

                // PREPARAR JSON

                JSONObject datos = new JSONObject();

                datos.put(
                        "nombre_completo",
                        nombreCompleto
                );

                datos.put(
                        "usuario",
                        usuario
                );

                datos.put(
                        "contrasena",
                        contrasena
                );

                // CONECTAR CON PHP

                URL url = new URL(URL_USUARIOS);

                conexion = (HttpURLConnection)
                        url.openConnection();

                conexion.setRequestMethod("POST");

                conexion.setConnectTimeout(15000);
                conexion.setReadTimeout(15000);
                conexion.setDoOutput(true);

                conexion.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                conexion.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                conexion.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                // ENVIAR INFORMACIÓN

                try (OutputStream salida =
                             conexion.getOutputStream()) {

                    salida.write(
                            datos.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
                }

                // LEER RESPUESTA

                int codigo = conexion.getResponseCode();

                String respuesta = leerRespuesta(
                        conexion,
                        codigo
                );

                if (codigo == 401) {
                    throw new SesionExpiradaException();
                }

                JSONObject resultado =
                        new JSONObject(respuesta);

                if (codigo != 201 ||
                        !resultado.optBoolean("ok", false)) {

                    throw new Exception(
                            resultado.optString(
                                    "mensaje",
                                    "No fue posible registrar el usuario."
                            )
                    );
                }

                // REGISTRO EXITOSO

                runOnUiThread(() -> {

                    btnRegistrar.setEnabled(true);

                    tvEstado.setVisibility(View.VISIBLE);

                    tvEstado.setText(
                            "Usuario registrado correctamente."
                    );

                    Toast.makeText(
                            UsuariosActivity.this,
                            "La cuenta de " + nombreCompleto +
                                    " fue creada correctamente.",
                            Toast.LENGTH_LONG
                    ).show();

                    // LIMPIAR FORMULARIO

                    etNombreCompleto.setText("");
                    etUsuario.setText("");
                    etContrasena.setText("");
                    etConfirmarContrasena.setText("");

                    etNombreCompleto.requestFocus();
                });

            } catch (SesionExpiradaException e) {

                runOnUiThread(this::irAlLogin);

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProUsuarios",
                        "Error al registrar usuario",
                        e
                );

                runOnUiThread(() -> {

                    btnRegistrar.setEnabled(true);

                    tvEstado.setVisibility(View.VISIBLE);

                    tvEstado.setText(
                            "No se pudo registrar el usuario."
                    );

                    Toast.makeText(
                            UsuariosActivity.this,
                            "Error: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {

                if (conexion != null) {
                    conexion.disconnect();
                }
            }
        });
    }

    // =====================================
    // LEER RESPUESTA HTTP
    // =====================================

    private String leerRespuesta(
            HttpURLConnection conexion,
            int codigo
    ) throws Exception {

        InputStream stream;

        if (codigo >= 200 && codigo < 400) {
            stream = conexion.getInputStream();
        } else {
            stream = conexion.getErrorStream();
        }

        if (stream == null) {
            throw new Exception(
                    "El servidor no devolvió una respuesta."
            );
        }

        StringBuilder respuesta = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        stream,
                        StandardCharsets.UTF_8
                )
        )) {

            String linea;

            while ((linea = reader.readLine()) != null) {
                respuesta.append(linea);
            }
        }

        return respuesta.toString();
    }

    // =====================================
    // REGRESAR AL LOGIN
    // =====================================

    private void irAlLogin() {

        SessionStore.limpiarSesion(
                getApplicationContext()
        );

        Toast.makeText(
                this,
                "Tu sesión ha expirado. Inicia sesión nuevamente.",
                Toast.LENGTH_LONG
        ).show();

        Intent intent = new Intent(
                UsuariosActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }

    // =====================================
    // EXCEPCIÓN DE SESIÓN
    // =====================================

    private static class SesionExpiradaException
            extends Exception {
    }

    // =====================================
    // DESTRUIR ACTIVIDAD
    // =====================================

    @Override
    protected void onDestroy() {

        super.onDestroy();

        executor.shutdownNow();
    }
}