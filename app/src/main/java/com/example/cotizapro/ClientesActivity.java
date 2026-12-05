package com.example.cotizapro;

import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ClientesActivity extends AppCompatActivity {

    // DIRECCIÓN DE LA API PHP
    private static final String URL_CLIENTES =
            "http://192.168.1.107/cotizapro_api/clientes.php";

    // ELEMENTOS DE LA INTERFAZ
    private TextView btnVolver;
    private TextView tvCantidadClientes;
    private TextView tvEstadoClientes;

    private Button btnAgregarCliente;

    private LinearLayout contenedorClientes;

    // EJECUTOR PARA CONEXIONES
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_clientes);

        // AJUSTAR CONTENIDO A LA BARRA DE ESTADO
        View root = findViewById(R.id.rootClientes);

        final int paddingTop = root.getPaddingTop();

        ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (view, windowInsets) -> {

                    Insets barras = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout()
                    );

                    root.setPadding(
                            root.getPaddingLeft(),
                            paddingTop + barras.top,
                            root.getPaddingRight(),
                            root.getPaddingBottom()
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(root);

        // RELACIONAR ELEMENTOS XML
        btnVolver = findViewById(R.id.btnVolver);

        tvCantidadClientes =
                findViewById(R.id.tvCantidadClientes);

        tvEstadoClientes =
                findViewById(R.id.tvEstadoClientes);

        btnAgregarCliente =
                findViewById(R.id.btnAgregarCliente);

        contenedorClientes =
                findViewById(R.id.contenedorClientes);

        // REGRESAR A HOME
        btnVolver.setOnClickListener(v -> finish());

        // ABRIR FORMULARIO
        btnAgregarCliente.setOnClickListener(v -> {
            mostrarDialogoAgregarCliente();
        });

        // CONSULTAR CLIENTES
        cargarClientes();
    }

    // =========================================
    // CONSULTAR CLIENTES
    // =========================================

    private void cargarClientes() {

        tvEstadoClientes.setVisibility(View.VISIBLE);
        tvEstadoClientes.setText("Cargando clientes...");

        contenedorClientes.removeAllViews();

        executor.execute(() -> {

            HttpURLConnection conexion = null;

            try {

                // RECUPERAR TOKEN
                String token = SessionStore.obtenerToken(
                        getApplicationContext()
                );

                if (token == null || token.isEmpty()) {
                    throw new Exception(
                            "No se encontró una sesión activa."
                    );
                }

                // CONECTAR CON PHP
                URL url = new URL(URL_CLIENTES);

                conexion = (HttpURLConnection)
                        url.openConnection();

                conexion.setRequestMethod("GET");

                conexion.setConnectTimeout(10000);
                conexion.setReadTimeout(10000);

                conexion.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                conexion.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                // OBTENER RESPUESTA
                int codigo = conexion.getResponseCode();

                String respuesta = leerRespuesta(
                        conexion,
                        codigo
                );

                JSONObject resultado = new JSONObject(respuesta);

                // COMPROBAR SESIÓN
                if (codigo == 401) {

                    SessionStore.limpiarSesion(
                            getApplicationContext()
                    );

                    runOnUiThread(this::irAlLogin);

                    return;
                }

                if (codigo != 200 ||
                        !resultado.optBoolean("ok", false)) {

                    throw new Exception(
                            resultado.optString(
                                    "mensaje",
                                    "No se pudieron consultar los clientes."
                            )
                    );
                }

                // RECUPERAR LISTA JSON
                JSONArray arreglo =
                        resultado.getJSONArray("clientes");

                ArrayList<Cliente> lista = new ArrayList<>();

                for (int i = 0; i < arreglo.length(); i++) {

                    JSONObject objeto =
                            arreglo.getJSONObject(i);

                    Cliente cliente = new Cliente(
                            objeto.optInt("id"),
                            objeto.optString("nombre", ""),
                            objeto.optString("correo", ""),
                            objeto.optString("telefono", "")
                    );

                    lista.add(cliente);
                }

                // ACTUALIZAR INTERFAZ
                runOnUiThread(() -> {
                    mostrarClientes(lista);
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProClientes",
                        "Error al consultar clientes",
                        e
                );

                runOnUiThread(() -> {

                    tvEstadoClientes.setVisibility(View.VISIBLE);

                    tvEstadoClientes.setText(
                            "No fue posible cargar los clientes. " +
                                    "Verifica tu conexión con el servidor."
                    );

                    tvCantidadClientes.setText(
                            "No se pudo consultar la información."
                    );

                });

            } finally {

                if (conexion != null) {
                    conexion.disconnect();
                }

            }

        });

    }

    // =========================================
    // MOSTRAR CLIENTES EN PANTALLA
    // =========================================

    private void mostrarClientes(ArrayList<Cliente> lista) {

        contenedorClientes.removeAllViews();

        int cantidad = lista.size();

        tvCantidadClientes.setText(
                "Clientes registrados: " + cantidad
        );

        // COMPROBAR SI HAY CLIENTES
        if (cantidad == 0) {

            tvEstadoClientes.setVisibility(View.VISIBLE);

            tvEstadoClientes.setText(
                    "Todavía no hay clientes registrados.\n" +
                            "Presiona Agregar cliente para comenzar."
            );

            return;
        }

        tvEstadoClientes.setVisibility(View.GONE);

        // CREAR TARJETAS
        for (Cliente cliente : lista) {

            LinearLayout tarjeta = new LinearLayout(this);

            tarjeta.setOrientation(LinearLayout.VERTICAL);

            tarjeta.setPadding(
                    dp(17),
                    dp(15),
                    dp(17),
                    dp(15)
            );

            tarjeta.setBackgroundResource(
                    R.drawable.bg_card
            );

            LinearLayout.LayoutParams parametros =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            parametros.setMargins(
                    0,
                    0,
                    0,
                    dp(13)
            );

            tarjeta.setLayoutParams(parametros);

            // NOMBRE
            TextView nombre = new TextView(this);

            nombre.setText(cliente.getNombre());

            nombre.setTextColor(
                    getResources().getColor(
                            R.color.text_primary,
                            getTheme()
                    )
            );

            nombre.setTextSize(17);

            nombre.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );

            tarjeta.addView(nombre);

            // CORREO
            TextView correo = new TextView(this);

            String textoCorreo = cliente.getCorreo();

            if (textoCorreo == null || textoCorreo.isEmpty()) {
                textoCorreo = "Sin correo registrado";
            }

            correo.setText("Correo: " + textoCorreo);

            correo.setTextColor(Color.parseColor("#718096"));

            correo.setTextSize(13);

            LinearLayout.LayoutParams parametrosCorreo =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            parametrosCorreo.topMargin = dp(8);

            tarjeta.addView(correo, parametrosCorreo);

            // TELEFONO
            TextView telefono = new TextView(this);

            String textoTelefono = cliente.getTelefono();

            if (textoTelefono == null || textoTelefono.isEmpty()) {
                textoTelefono = "Sin teléfono registrado";
            }

            telefono.setText("Teléfono: " + textoTelefono);

            telefono.setTextColor(Color.parseColor("#718096"));

            telefono.setTextSize(13);

            LinearLayout.LayoutParams parametrosTelefono =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            parametrosTelefono.topMargin = dp(5);

            tarjeta.addView(telefono, parametrosTelefono);

            contenedorClientes.addView(tarjeta);
        }

    }

    // =========================================
    // FORMULARIO PARA AGREGAR CLIENTE
    // =========================================

    private void mostrarDialogoAgregarCliente() {

        LinearLayout formulario = new LinearLayout(this);

        formulario.setOrientation(LinearLayout.VERTICAL);

        formulario.setPadding(
                dp(22),
                dp(8),
                dp(22),
                dp(5)
        );

        // CAMPO NOMBRE
        EditText etNombre = crearCampo(
                "Nombre del cliente",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS
        );

        formulario.addView(etNombre);

        // CAMPO CORREO
        EditText etCorreo = crearCampo(
                "Correo electrónico",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        formulario.addView(etCorreo);

        // CAMPO TELEFONO
        EditText etTelefono = crearCampo(
                "Teléfono",
                InputType.TYPE_CLASS_PHONE
        );

        formulario.addView(etTelefono);

        // CREAR DIALOGO
        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Nuevo cliente")
                .setView(formulario)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();

        dialogo.setOnShowListener(d -> {

            Button botonGuardar = dialogo.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );

            botonGuardar.setOnClickListener(v -> {

                String nombre = etNombre.getText()
                        .toString().trim();

                String correo = etCorreo.getText()
                        .toString().trim();

                String telefono = etTelefono.getText()
                        .toString().trim();

                // VALIDAR NOMBRE
                if (nombre.isEmpty()) {

                    etNombre.setError(
                            "Ingresa el nombre del cliente."
                    );

                    etNombre.requestFocus();

                    return;
                }

                // CERRAR DIALOGO Y REGISTRAR
                dialogo.dismiss();

                registrarCliente(
                        nombre,
                        correo,
                        telefono
                );

            });

        });

        dialogo.show();

    }

    // CREAR CAMPOS DEL FORMULARIO
    private EditText crearCampo(String hint, int tipo) {

        EditText campo = new EditText(this);

        campo.setLayoutParams(
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        campo.setHint(hint);

        campo.setInputType(tipo);

        campo.setSingleLine(true);

        campo.setTextSize(15);

        return campo;

    }

    // =========================================
    // REGISTRAR CLIENTE EN MYSQL
    // =========================================

    private void registrarCliente(
            String nombre,
            String correo,
            String telefono
    ) {

        btnAgregarCliente.setEnabled(false);

        tvEstadoClientes.setVisibility(View.VISIBLE);

        tvEstadoClientes.setText("Registrando cliente...");

        executor.execute(() -> {

            HttpURLConnection conexion = null;

            try {

                // RECUPERAR TOKEN
                String token = SessionStore.obtenerToken(
                        getApplicationContext()
                );

                if (token == null || token.isEmpty()) {
                    throw new Exception(
                            "No existe una sesión activa."
                    );
                }

                // PREPARAR DATOS
                JSONObject datos = new JSONObject();

                datos.put("nombre", nombre);
                datos.put("correo", correo);
                datos.put("telefono", telefono);

                // CONECTAR CON PHP
                URL url = new URL(URL_CLIENTES);

                conexion = (HttpURLConnection)
                        url.openConnection();

                conexion.setRequestMethod("POST");

                conexion.setConnectTimeout(10000);
                conexion.setReadTimeout(10000);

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

                // ENVIAR JSON
                try (OutputStream salida =
                             conexion.getOutputStream()) {

                    salida.write(
                            datos.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

                }

                // RESPUESTA DEL SERVIDOR
                int codigo = conexion.getResponseCode();

                String respuesta = leerRespuesta(
                        conexion,
                        codigo
                );

                JSONObject resultado =
                        new JSONObject(respuesta);

                // SESIÓN EXPIRADA
                if (codigo == 401) {

                    SessionStore.limpiarSesion(
                            getApplicationContext()
                    );

                    runOnUiThread(this::irAlLogin);

                    return;
                }

                if (codigo != 201 ||
                        !resultado.optBoolean("ok", false)) {

                    throw new Exception(
                            resultado.optString(
                                    "mensaje",
                                    "No se pudo registrar el cliente."
                            )
                    );
                }

                // REGISTRO CORRECTO
                runOnUiThread(() -> {

                    btnAgregarCliente.setEnabled(true);

                    Toast.makeText(
                            ClientesActivity.this,
                            "Cliente registrado correctamente.",
                            Toast.LENGTH_SHORT
                    ).show();

                    // ACTUALIZAR LISTA
                    cargarClientes();

                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProClientes",
                        "Error al registrar cliente",
                        e
                );

                runOnUiThread(() -> {

                    btnAgregarCliente.setEnabled(true);

                    tvEstadoClientes.setVisibility(View.GONE);

                    Toast.makeText(
                            ClientesActivity.this,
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

    // =========================================
    // LEER RESPUESTA HTTP
    // =========================================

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

    // =========================================
    // REGRESAR AL LOGIN SI EXPIRA LA SESIÓN
    // =========================================

    private void irAlLogin() {

        Toast.makeText(
                this,
                "Tu sesión ha expirado. Inicia sesión nuevamente.",
                Toast.LENGTH_LONG
        ).show();

        Intent intent = new Intent(
                ClientesActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();

    }

    // CONVERTIR DP
    private int dp(int valor) {

        return (int) (
                valor * getResources()
                        .getDisplayMetrics().density
        );

    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        executor.shutdownNow();

    }

}