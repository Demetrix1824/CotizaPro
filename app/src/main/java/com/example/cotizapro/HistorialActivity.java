package com.example.cotizapro;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HistorialActivity extends AppCompatActivity {

    // =====================================
    // DIRECCIÓN DE LA API
    // =====================================

    private static final String URL_COTIZACIONES =
            "http://192.168.1.107/cotizapro_api/cotizaciones.php";

    // =====================================
    // ELEMENTOS DE LA INTERFAZ
    // =====================================

    private TextView btnVolver;
    private TextView tvEstado;

    private Button btnActualizar;

    private LinearLayout contenedorHistorial;

    // =====================================
    // EJECUTOR DE TAREAS
    // =====================================

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private boolean consultando = false;

    // =====================================
    // INICIO DE LA ACTIVIDAD
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_historial);

        // AJUSTAR CONTENIDO A LAS BARRAS DEL SISTEMA

        View root = findViewById(R.id.rootHistorial);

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
                R.id.btnVolverHistorial
        );

        btnActualizar = findViewById(
                R.id.btnActualizarHistorial
        );

        tvEstado = findViewById(
                R.id.tvEstadoHistorial
        );

        contenedorHistorial = findViewById(
                R.id.contenedorHistorial
        );

        // REGRESAR

        btnVolver.setOnClickListener(v -> finish());

        // ACTUALIZAR HISTORIAL

        btnActualizar.setOnClickListener(v ->
                cargarHistorial()
        );

        // CONSULTAR COTIZACIONES

        cargarHistorial();
    }

    // =====================================
    // CONSULTAR HISTORIAL
    // =====================================

    private void cargarHistorial() {

        if (consultando) {
            return;
        }

        consultando = true;

        tvEstado.setVisibility(View.VISIBLE);
        tvEstado.setText("Cargando cotizaciones...");

        contenedorHistorial.removeAllViews();

        btnActualizar.setEnabled(false);

        executor.execute(() -> {

            try {

                // RECUPERAR TOKEN

                String token = SessionStore.obtenerToken(
                        getApplicationContext()
                );

                if (token == null || token.isEmpty()) {
                    throw new SesionExpiradaException();
                }

                // CONSULTAR API

                JSONObject respuesta = realizarGet(
                        URL_COTIZACIONES,
                        token
                );

                JSONArray arreglo =
                        respuesta.getJSONArray("cotizaciones");

                ArrayList<CotizacionHistorial> cotizaciones =
                        new ArrayList<>();

                // RECORRER COTIZACIONES

                for (int i = 0; i < arreglo.length(); i++) {

                    JSONObject objeto =
                            arreglo.getJSONObject(i);

                    int id = objeto.optInt("id");

                    String cliente = objeto.optString(
                            "cliente",
                            "Cliente no disponible"
                    );

                    String fecha = objeto.optString(
                            "fecha",
                            "Fecha no disponible"
                    );

                    String descripcion = objeto.optString(
                            "descripcion",
                            ""
                    );

                    BigDecimal subtotal = decimalSeguro(
                            objeto.optString("subtotal", "0")
                    );

                    BigDecimal descuentoPorcentaje = decimalSeguro(
                            objeto.optString("descuento_porcentaje", "0")
                    );

                    BigDecimal descuentoMonto = decimalSeguro(
                            objeto.optString("descuento_monto", "0")
                    );

                    BigDecimal total = decimalSeguro(
                            objeto.optString("total", "0")
                    );

                    // RECUPERAR PRODUCTOS

                    ArrayList<DetalleHistorial> detalles =
                            new ArrayList<>();

                    JSONArray arregloProductos =
                            objeto.optJSONArray("productos");

                    if (arregloProductos != null) {

                        for (int j = 0;
                             j < arregloProductos.length();
                             j++) {

                            JSONObject producto =
                                    arregloProductos.getJSONObject(j);

                            detalles.add(
                                    new DetalleHistorial(
                                            producto.optString(
                                                    "nombre_producto",
                                                    "Producto"
                                            ),

                                            producto.optString(
                                                    "unidad_medida",
                                                    "pza"
                                            ),

                                            decimalSeguro(
                                                    producto.optString(
                                                            "precio_unitario",
                                                            "0"
                                                    )
                                            ),

                                            decimalSeguro(
                                                    producto.optString(
                                                            "cantidad",
                                                            "0"
                                                    )
                                            ),

                                            decimalSeguro(
                                                    producto.optString(
                                                            "subtotal",
                                                            "0"
                                                    )
                                            )
                                    )
                            );
                        }
                    }

                    cotizaciones.add(
                            new CotizacionHistorial(
                                    id,
                                    cliente,
                                    fecha,
                                    descripcion,
                                    subtotal,
                                    descuentoPorcentaje,
                                    descuentoMonto,
                                    total,
                                    detalles
                            )
                    );
                }

                // ACTUALIZAR INTERFAZ

                runOnUiThread(() -> {

                    consultando = false;

                    btnActualizar.setEnabled(true);

                    contenedorHistorial.removeAllViews();

                    if (cotizaciones.isEmpty()) {

                        tvEstado.setVisibility(View.VISIBLE);

                        tvEstado.setText(
                                "Todavía no hay cotizaciones registradas."
                        );

                    } else {

                        tvEstado.setVisibility(View.VISIBLE);

                        tvEstado.setText(
                                "Se encontraron " +
                                        cotizaciones.size() +
                                        " cotizaciones."
                        );

                        for (CotizacionHistorial cotizacion :
                                cotizaciones) {

                            contenedorHistorial.addView(
                                    crearTarjeta(cotizacion)
                            );
                        }
                    }
                });

            } catch (SesionExpiradaException e) {

                runOnUiThread(() -> {
                    consultando = false;
                    irAlLogin();
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProHistorial",
                        "Error al consultar historial",
                        e
                );

                runOnUiThread(() -> {

                    consultando = false;

                    btnActualizar.setEnabled(true);

                    tvEstado.setVisibility(View.VISIBLE);

                    tvEstado.setText(
                            "No fue posible cargar el historial."
                    );

                    Toast.makeText(
                            HistorialActivity.this,
                            "Error: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    // =====================================
    // CREAR TARJETA DE COTIZACIÓN
    // =====================================

    private LinearLayout crearTarjeta(
            CotizacionHistorial cotizacion
    ) {

        LinearLayout tarjeta = new LinearLayout(this);

        tarjeta.setOrientation(LinearLayout.VERTICAL);

        tarjeta.setPadding(
                dp(16),
                dp(15),
                dp(16),
                dp(15)
        );

        tarjeta.setBackgroundResource(R.drawable.bg_card);

        LinearLayout.LayoutParams parametros =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        parametros.bottomMargin = dp(14);

        tarjeta.setLayoutParams(parametros);

        // NÚMERO DE COTIZACIÓN

        tarjeta.addView(
                crearTexto(
                        "Cotización #" + cotizacion.id,
                        17,
                        Color.parseColor("#1769AA"),
                        true
                )
        );

        // CLIENTE

        tarjeta.addView(
                crearTexto(
                        "Cliente: " + cotizacion.cliente,
                        15,
                        colorTexto(),
                        true
                )
        );

        // FECHA

        tarjeta.addView(
                crearTexto(
                        "Fecha: " + cotizacion.fecha,
                        13,
                        Color.GRAY,
                        false
                )
        );

        // CANTIDAD DE PRODUCTOS

        tarjeta.addView(
                crearTexto(
                        "Productos incluidos: " +
                                cotizacion.detalles.size(),
                        13,
                        Color.GRAY,
                        false
                )
        );

        // SEPARADOR

        tarjeta.addView(crearSeparador());

        // SUBTOTAL

        tarjeta.addView(
                crearTexto(
                        "Subtotal: " +
                                formatoMoneda(cotizacion.subtotal),
                        14,
                        colorTexto(),
                        false
                )
        );

        // DESCUENTO

        tarjeta.addView(
                crearTexto(
                        "Descuento (" +
                                formatoPorcentaje(
                                        cotizacion.descuentoPorcentaje
                                ) +
                                "): -" +
                                formatoMoneda(
                                        cotizacion.descuentoMonto
                                ),
                        14,
                        Color.parseColor("#D9534F"),
                        false
                )
        );

        // TOTAL

        tarjeta.addView(
                crearTexto(
                        "Total: " +
                                formatoMoneda(cotizacion.total),
                        19,
                        Color.parseColor("#1769AA"),
                        true
                )
        );

        // BOTÓN PARA VER PRODUCTOS

        TextView btnDetalles = crearTexto(
                "Ver productos",
                14,
                Color.parseColor("#1769AA"),
                true
        );

        btnDetalles.setPadding(
                0,
                dp(12),
                0,
                dp(5)
        );

        btnDetalles.setClickable(true);
        btnDetalles.setFocusable(true);

        btnDetalles.setBackgroundResource(
                android.R.drawable.list_selector_background
        );

        tarjeta.addView(btnDetalles);

        // CONTENEDOR DE DETALLES

        LinearLayout contenedorDetalles = new LinearLayout(this);

        contenedorDetalles.setOrientation(
                LinearLayout.VERTICAL
        );

        contenedorDetalles.setVisibility(View.GONE);

        tarjeta.addView(contenedorDetalles);

        // AGREGAR PRODUCTOS A LOS DETALLES

        if (cotizacion.detalles.isEmpty()) {

            contenedorDetalles.addView(
                    crearTexto(
                            "No hay productos asociados a esta cotización.",
                            13,
                            Color.GRAY,
                            false
                    )
            );

        } else {

            for (int i = 0;
                 i < cotizacion.detalles.size();
                 i++) {

                DetalleHistorial detalle =
                        cotizacion.detalles.get(i);

                LinearLayout fila = new LinearLayout(this);

                fila.setOrientation(LinearLayout.VERTICAL);

                fila.setPadding(
                        dp(10),
                        dp(10),
                        dp(10),
                        dp(10)
                );

                fila.addView(
                        crearTexto(
                                detalle.nombre,
                                14,
                                colorTexto(),
                                true
                        )
                );

                fila.addView(
                        crearTexto(
                                formatoCantidad(detalle.cantidad) +
                                        " " + detalle.unidad +
                                        " × " +
                                        formatoMoneda(detalle.precioUnitario),
                                13,
                                Color.GRAY,
                                false
                        )
                );

                fila.addView(
                        crearTexto(
                                "Subtotal: " +
                                        formatoMoneda(detalle.subtotal),
                                14,
                                colorTexto(),
                                true
                        )
                );

                contenedorDetalles.addView(fila);

                if (i < cotizacion.detalles.size() - 1) {
                    contenedorDetalles.addView(crearSeparador());
                }
            }
        }

        // MOSTRAR U OCULTAR PRODUCTOS

        btnDetalles.setOnClickListener(v -> {

            if (contenedorDetalles.getVisibility() == View.VISIBLE) {

                contenedorDetalles.setVisibility(View.GONE);

                btnDetalles.setText("Ver productos");

            } else {

                contenedorDetalles.setVisibility(View.VISIBLE);

                btnDetalles.setText("Ocultar productos");
            }
        });

        // =====================================
        // BOTÓN ELIMINAR COTIZACIÓN
        // =====================================

        Button btnEliminar = new Button(this);

        btnEliminar.setText("Eliminar cotización");
        btnEliminar.setTextColor(Color.WHITE);
        btnEliminar.setTextSize(13);
        btnEliminar.setAllCaps(false);

        btnEliminar.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#D9534F")
                )
        );

        LinearLayout.LayoutParams parametrosEliminar =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(48)
                );

        parametrosEliminar.topMargin = dp(12);

        btnEliminar.setLayoutParams(parametrosEliminar);

        // CONFIRMAR ANTES DE ELIMINAR

        btnEliminar.setOnClickListener(v ->
                confirmarEliminar(cotizacion.id)
        );

        tarjeta.addView(btnEliminar);

        return tarjeta;
    }


// =====================================
// CONFIRMAR ELIMINACIÓN
// =====================================

    private void confirmarEliminar(int cotizacionId) {

        new androidx.appcompat.app.AlertDialog.Builder(this)

                .setTitle("Eliminar cotización")

                .setMessage(
                        "¿Estás seguro de que deseas eliminar la cotización #" +
                                cotizacionId +
                                "?\n\nTambién se eliminarán todos los productos asociados. Esta acción no se puede deshacer."
                )

                .setNegativeButton("Cancelar", (dialog, which) -> {
                    dialog.dismiss();
                })

                .setPositiveButton("Eliminar", (dialog, which) -> {
                    eliminarCotizacion(cotizacionId);
                })

                .show();
    }



    // =====================================
// ELIMINAR COTIZACIÓN EN EL SERVIDOR
// =====================================

    private void eliminarCotizacion(int cotizacionId) {

        if (consultando) {
            return;
        }

        consultando = true;

        btnActualizar.setEnabled(false);

        tvEstado.setVisibility(View.VISIBLE);

        tvEstado.setText(
                "Eliminando cotización #" + cotizacionId + "..."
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

                // PREPARAR DATOS

                JSONObject datos = new JSONObject();

                datos.put("id", cotizacionId);

                // CONECTAR CON PHP

                URL url = new URL(URL_COTIZACIONES);

                conexion = (HttpURLConnection)
                        url.openConnection();

                conexion.setRequestMethod("DELETE");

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

                // ENVIAR IDENTIFICADOR

                try (java.io.OutputStream salida =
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

                JSONObject resultado = new JSONObject(respuesta);

                if (codigo != 200 ||
                        !resultado.optBoolean("ok", false)) {

                    throw new Exception(
                            resultado.optString(
                                    "mensaje",
                                    "No se pudo eliminar la cotización."
                            )
                    );
                }

                // ELIMINACIÓN EXITOSA

                runOnUiThread(() -> {

                    consultando = false;

                    btnActualizar.setEnabled(true);

                    Toast.makeText(
                            HistorialActivity.this,
                            "Cotización #" + cotizacionId +
                                    " eliminada correctamente.",
                            Toast.LENGTH_LONG
                    ).show();

                    // ACTUALIZAR HISTORIAL

                    cargarHistorial();
                });

            } catch (SesionExpiradaException e) {

                runOnUiThread(() -> {

                    consultando = false;

                    irAlLogin();
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProHistorial",
                        "Error al eliminar cotización",
                        e
                );

                runOnUiThread(() -> {

                    consultando = false;

                    btnActualizar.setEnabled(true);

                    tvEstado.setVisibility(View.VISIBLE);

                    tvEstado.setText(
                            "No fue posible eliminar la cotización."
                    );

                    Toast.makeText(
                            HistorialActivity.this,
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
    // REALIZAR CONSULTA GET
    // =====================================

    private JSONObject realizarGet(
            String direccion,
            String token
    ) throws Exception {

        HttpURLConnection conexion = null;

        try {

            URL url = new URL(direccion);

            conexion = (HttpURLConnection)
                    url.openConnection();

            conexion.setRequestMethod("GET");

            conexion.setConnectTimeout(15000);
            conexion.setReadTimeout(15000);

            conexion.setRequestProperty(
                    "Authorization",
                    "Bearer " + token
            );

            conexion.setRequestProperty(
                    "Accept",
                    "application/json"
            );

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

            if (codigo != 200 ||
                    !resultado.optBoolean("ok", false)) {

                throw new Exception(
                        resultado.optString(
                                "mensaje",
                                "No se pudo consultar el historial."
                        )
                );
            }

            return resultado;

        } finally {

            if (conexion != null) {
                conexion.disconnect();
            }
        }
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
    // CONVERTIR TEXTO A BIGDECIMAL
    // =====================================

    private static BigDecimal decimalSeguro(String valor) {

        try {

            if (valor == null || valor.trim().isEmpty()) {
                return BigDecimal.ZERO;
            }

            return new BigDecimal(
                    valor.trim().replace(",", ".")
            );

        } catch (NumberFormatException e) {

            return BigDecimal.ZERO;
        }
    }

    // =====================================
    // CREAR TEXTOS
    // =====================================

    private TextView crearTexto(
            String contenido,
            int tamanio,
            int color,
            boolean negrita
    ) {

        TextView texto = new TextView(this);

        texto.setText(contenido);
        texto.setTextSize(tamanio);
        texto.setTextColor(color);

        if (negrita) {

            texto.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );
        }

        LinearLayout.LayoutParams parametros =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        parametros.topMargin = dp(5);

        texto.setLayoutParams(parametros);

        return texto;
    }

    // =====================================
    // CREAR SEPARADOR
    // =====================================

    private View crearSeparador() {

        View separador = new View(this);

        separador.setBackgroundColor(
                Color.parseColor("#D5DCE5")
        );

        LinearLayout.LayoutParams parametros =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(1)
                );

        parametros.topMargin = dp(10);
        parametros.bottomMargin = dp(10);

        separador.setLayoutParams(parametros);

        return separador;
    }

    // =====================================
    // FORMATO DE MONEDA
    // =====================================

    private String formatoMoneda(BigDecimal cantidad) {

        NumberFormat formato =
                NumberFormat.getCurrencyInstance(
                        new Locale("es", "MX")
                );

        return formato.format(cantidad);
    }

    // =====================================
    // FORMATO DE PORCENTAJE
    // =====================================

    private String formatoPorcentaje(BigDecimal porcentaje) {

        return porcentaje.stripTrailingZeros().toPlainString()
                + "%";
    }

    // =====================================
    // FORMATO DE CANTIDAD
    // =====================================

    private String formatoCantidad(BigDecimal cantidad) {

        return cantidad.stripTrailingZeros().toPlainString();
    }

    // =====================================
    // COLOR DE TEXTO
    // =====================================

    private int colorTexto() {

        return getResources().getColor(
                R.color.text_primary,
                getTheme()
        );
    }

    // =====================================
    // CONVERTIR DP
    // =====================================

    private int dp(int valor) {

        return (int) (
                valor * getResources()
                        .getDisplayMetrics().density
        );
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
                HistorialActivity.this,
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
    // CLASE PARA COTIZACIONES
    // =====================================

    private static class CotizacionHistorial {

        int id;

        String cliente;
        String fecha;
        String descripcion;

        BigDecimal subtotal;
        BigDecimal descuentoPorcentaje;
        BigDecimal descuentoMonto;
        BigDecimal total;

        ArrayList<DetalleHistorial> detalles;

        CotizacionHistorial(
                int id,
                String cliente,
                String fecha,
                String descripcion,
                BigDecimal subtotal,
                BigDecimal descuentoPorcentaje,
                BigDecimal descuentoMonto,
                BigDecimal total,
                ArrayList<DetalleHistorial> detalles
        ) {

            this.id = id;
            this.cliente = cliente;
            this.fecha = fecha;
            this.descripcion = descripcion;
            this.subtotal = subtotal;
            this.descuentoPorcentaje = descuentoPorcentaje;
            this.descuentoMonto = descuentoMonto;
            this.total = total;
            this.detalles = detalles;
        }
    }

    // =====================================
    // CLASE PARA DETALLES DE PRODUCTOS
    // =====================================

    private static class DetalleHistorial {

        String nombre;
        String unidad;

        BigDecimal precioUnitario;
        BigDecimal cantidad;
        BigDecimal subtotal;

        DetalleHistorial(
                String nombre,
                String unidad,
                BigDecimal precioUnitario,
                BigDecimal cantidad,
                BigDecimal subtotal
        ) {

            this.nombre = nombre;
            this.unidad = unidad;
            this.precioUnitario = precioUnitario;
            this.cantidad = cantidad;
            this.subtotal = subtotal;
        }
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