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


import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;


import android.graphics.Bitmap;
import android.widget.EditText;
import android.widget.ScrollView;



import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;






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



    // COTIZACIÓN SELECCIONADA PARA GENERAR PDF

    private CotizacionHistorial cotizacionPendientePDF;

// SELECTOR DE UBICACIÓN PARA GUARDAR EL PDF

    private ActivityResultLauncher<Intent> selectorGuardarPDF;


    // =====================================
    // BÚSQUEDA DE COTIZACIONES
    // =====================================

        private EditText etBuscarCotizacion;

        private Button btnBuscarNumero;
        private Button btnBuscarCotizacionQR;
        private Button btnMostrarTodasCotizaciones;

        private ScrollView scrollHistorial;

    // LISTA DE COTIZACIONES CONSULTADAS

        private final ArrayList<CotizacionHistorial> cotizacionesActuales =
                new ArrayList<>();


    // =====================================
    // LECTOR QR DE COTIZACIONES
    // =====================================

        private final ActivityResultLauncher<ScanOptions> lectorQR =
                registerForActivityResult(
                        new ScanContract(),
                        resultado -> {

                            String contenido = resultado.getContents();

                            if (contenido == null) {
                                return;
                            }

                            procesarCodigoQR(contenido);
                        }
                );




    // =====================================
    // INICIO DE LA ACTIVIDAD
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_historial);


        // =====================================
        // REGISTRAR SELECTOR PARA GUARDAR PDF
        // =====================================

                selectorGuardarPDF = registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        resultado -> {

                            if (resultado.getResultCode() != RESULT_OK ||
                                    resultado.getData() == null) {
                                return;
                            }

                            Uri destino = resultado.getData().getData();

                            if (destino == null || cotizacionPendientePDF == null) {
                                return;
                            }

                            guardarCotizacionPDF(
                                    destino,
                                    cotizacionPendientePDF
                            );
                        }
                );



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



        // CAMPOS DE BÚSQUEDA

        etBuscarCotizacion = findViewById(
                R.id.etBuscarCotizacion
        );

        btnBuscarNumero = findViewById(
                R.id.btnBuscarNumero
        );

        btnBuscarCotizacionQR = findViewById(
                R.id.btnBuscarCotizacionQR
        );

        btnMostrarTodasCotizaciones = findViewById(
                R.id.btnMostrarTodasCotizaciones
        );

        scrollHistorial = findViewById(
                R.id.scrollHistorial
        );

        // REGRESAR

        btnVolver.setOnClickListener(v -> finish());

        // ACTUALIZAR HISTORIAL

        btnActualizar.setOnClickListener(v ->
                cargarHistorial()
        );




        // BUSCAR POR NÚMERO

        btnBuscarNumero.setOnClickListener(v ->
                buscarPorNumero()
        );

// ABRIR ESCÁNER QR

        btnBuscarCotizacionQR.setOnClickListener(v ->
                abrirEscanerCotizacion()
        );

// MOSTRAR TODOS LOS REGISTROS

        btnMostrarTodasCotizaciones.setOnClickListener(v ->
                mostrarTodasCotizaciones()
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


                    String telefono = objeto.optString(
                            "telefono",
                            ""
                    );

                    String correo = objeto.optString(
                            "correo",
                            ""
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
                                    telefono,
                                    correo,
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





                    // ACTUALIZAR LISTA EN MEMORIA

                    cotizacionesActuales.clear();
                    cotizacionesActuales.addAll(cotizaciones);

                    // MOSTRAR TODAS LAS COTIZACIONES

                    mostrarTodasCotizaciones();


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
// BUSCAR COTIZACIÓN POR NÚMERO
// =====================================

    private void buscarPorNumero() {

        String texto = etBuscarCotizacion.getText()
                .toString()
                .trim();

        if (texto.isEmpty()) {

            etBuscarCotizacion.setError(
                    "Ingresa el número de cotización."
            );

            etBuscarCotizacion.requestFocus();

            return;
        }

        int id;

        try {

            id = Integer.parseInt(texto);

        } catch (NumberFormatException e) {

            etBuscarCotizacion.setError(
                    "Ingresa un número válido."
            );

            return;
        }

        buscarCotizacionPorId(id);
    }

    // =====================================
// BUSCAR COTIZACIÓN POR ID
// =====================================

    private void buscarCotizacionPorId(int id) {

        if (id <= 0) {

            Toast.makeText(
                    this,
                    "El número de cotización no es válido.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        CotizacionHistorial encontrada = null;

        for (CotizacionHistorial cotizacion :
                cotizacionesActuales) {

            if (cotizacion.id == id) {

                encontrada = cotizacion;

                break;
            }
        }

        contenedorHistorial.removeAllViews();

        if (encontrada == null) {

            tvEstado.setVisibility(View.VISIBLE);

            tvEstado.setText(
                    "No se encontró la cotización #" + id +
                            " en el historial."
            );

            scrollHistorial.post(() ->
                    scrollHistorial.smoothScrollTo(0, 0)
            );

            return;
        }

        // MOSTRAR RESULTADO

        tvEstado.setVisibility(View.VISIBLE);

        tvEstado.setText(
                "Cotización #" + id + " encontrada."
        );

        contenedorHistorial.addView(
                crearTarjeta(encontrada)
        );

        // LIMPIAR CAMPO DE BÚSQUEDA

        etBuscarCotizacion.setText("");

        // DESPLAZAR HACIA EL RESULTADO

        scrollHistorial.post(() ->
                scrollHistorial.smoothScrollTo(0, 0)
        );
    }

    // =====================================
// ABRIR ESCÁNER DE COTIZACIONES
// =====================================

    private void abrirEscanerCotizacion() {

        ScanOptions opciones = new ScanOptions();

        opciones.setDesiredBarcodeFormats(
                ScanOptions.QR_CODE
        );

        opciones.setPrompt(
                "Escanea el código QR de una cotización"
        );

        opciones.setCameraId(0);

        opciones.setBeepEnabled(true);

        opciones.setBarcodeImageEnabled(false);

        opciones.setOrientationLocked(false);

        lectorQR.launch(opciones);
    }



    // =====================================
// PROCESAR QR DE COTIZACIÓN
// =====================================

    private void procesarCodigoQR(String contenido) {

        String[] partes = contenido.trim().split("\\|");

        // VALIDAR ESTRUCTURA

        if (partes.length != 3 ||
                !partes[0].equalsIgnoreCase("COTIZAPRO") ||
                !partes[1].equalsIgnoreCase("COTIZACION")) {

            Toast.makeText(
                    this,
                    "El código QR no corresponde a una cotización de CotizaPro.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // RECUPERAR IDENTIFICADOR

        int id;

        try {

            id = Integer.parseInt(partes[2]);

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "El identificador de la cotización no es válido.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        buscarCotizacionPorId(id);
    }

    // =====================================
// MOSTRAR TODAS LAS COTIZACIONES
// =====================================

    private void mostrarTodasCotizaciones() {

        contenedorHistorial.removeAllViews();

        if (cotizacionesActuales.isEmpty()) {

            tvEstado.setVisibility(View.VISIBLE);

            tvEstado.setText(
                    "Todavía no hay cotizaciones registradas."
            );

            return;
        }

        tvEstado.setVisibility(View.VISIBLE);

        tvEstado.setText(
                "Se encontraron " +
                        cotizacionesActuales.size() +
                        " cotizaciones."
        );

        for (CotizacionHistorial cotizacion :
                cotizacionesActuales) {

            contenedorHistorial.addView(
                    crearTarjeta(cotizacion)
            );
        }

        etBuscarCotizacion.setText("");

        scrollHistorial.post(() ->
                scrollHistorial.smoothScrollTo(0, 0)
        );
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
// BOTÓN DESCARGAR PDF
// =====================================

        Button btnPDF = new Button(this);

        btnPDF.setText("Descargar PDF");
        btnPDF.setTextColor(Color.WHITE);
        btnPDF.setTextSize(13);
        btnPDF.setAllCaps(false);

        btnPDF.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#1769AA")
                )
        );

        LinearLayout.LayoutParams parametrosPDF =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(48)
                );

        parametrosPDF.topMargin = dp(12);

        btnPDF.setLayoutParams(parametrosPDF);

        btnPDF.setOnClickListener(v ->
                solicitarDescargaPDF(cotizacion)
        );

        tarjeta.addView(btnPDF);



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
// SOLICITAR UBICACIÓN PARA GUARDAR PDF
// =====================================

    private void solicitarDescargaPDF(
            CotizacionHistorial cotizacion
    ) {

        cotizacionPendientePDF = cotizacion;

        Intent intent = new Intent(
                Intent.ACTION_CREATE_DOCUMENT
        );

        intent.addCategory(Intent.CATEGORY_OPENABLE);

        intent.setType("application/pdf");

        intent.putExtra(
                Intent.EXTRA_TITLE,
                "Cotizacion_" + cotizacion.id + ".pdf"
        );

        selectorGuardarPDF.launch(intent);
    }


    // =====================================
// GUARDAR COTIZACIÓN COMO PDF
// =====================================

    private void guardarCotizacionPDF(
            Uri destino,
            CotizacionHistorial cotizacion
    ) {

        executor.execute(() -> {

            PdfDocument documento = new PdfDocument();

            try {

                // CONSTRUIR DOCUMENTO

                generarContenidoPDF(
                        documento,
                        cotizacion
                );

                // GUARDAR EN LA UBICACIÓN ELEGIDA

                try (OutputStream salida =
                             getContentResolver().openOutputStream(destino)) {

                    if (salida == null) {
                        throw new Exception(
                                "No se pudo abrir el archivo de destino."
                        );
                    }

                    documento.writeTo(salida);
                }

                // CONFIRMAR RESULTADO

                runOnUiThread(() -> {

                    Toast.makeText(
                            HistorialActivity.this,
                            "Cotización #" + cotizacion.id +
                                    " guardada correctamente en PDF.",
                            Toast.LENGTH_LONG
                    ).show();
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProPDF",
                        "Error al generar PDF",
                        e
                );

                runOnUiThread(() -> {

                    Toast.makeText(
                            HistorialActivity.this,
                            "No fue posible generar el PDF: " +
                                    e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {

                documento.close();
            }
        });
    }


    // =====================================
// CONSTRUIR CONTENIDO DEL PDF
// =====================================

    private void generarContenidoPDF(
            PdfDocument documento,
            CotizacionHistorial cotizacion
    ) throws Exception {

        EscritorPDF pdf = new EscritorPDF(
                documento,
                cotizacion.id
        );

        // ENCABEZADO

        pdf.escribir(
                "COTIZAPRO",
                pdf.titulo,
                30
        );

        pdf.escribir(
                "COTIZACIÓN #" + cotizacion.id,
                pdf.subtitulo,
                25
        );

        pdf.escribir(
                "Fecha y hora: " +
                        formatearFechaHoraPDF(cotizacion.fecha),
                pdf.normal,
                19
        );

        pdf.separador();

        // DATOS DEL CLIENTE

        pdf.escribir(
                "DATOS DEL CLIENTE",
                pdf.seccion,
                23
        );

        pdf.escribir(
                "Nombre: " + cotizacion.cliente,
                pdf.normal,
                20
        );

        String telefono =
                cotizacion.telefono == null ||
                        cotizacion.telefono.trim().isEmpty()
                        ? "No registrado"
                        : cotizacion.telefono;

        String correo =
                cotizacion.correo == null ||
                        cotizacion.correo.trim().isEmpty()
                        ? "No registrado"
                        : cotizacion.correo;

        pdf.escribir(
                "Teléfono: " + telefono,
                pdf.normal,
                20
        );

        pdf.escribir(
                "Correo electrónico: " + correo,
                pdf.normal,
                20
        );

        // DESCRIPCIÓN GENERAL

        if (cotizacion.descripcion != null &&
                !cotizacion.descripcion.trim().isEmpty()) {

            pdf.escribir(
                    "Descripción: " + cotizacion.descripcion,
                    pdf.normal,
                    20
            );
        }

        pdf.separador();

        // PRODUCTOS

        pdf.escribir(
                "PRODUCTOS Y CONCEPTOS",
                pdf.seccion,
                24
        );

        if (cotizacion.detalles.isEmpty()) {

            pdf.escribir(
                    "No hay productos asociados a esta cotización.",
                    pdf.normal,
                    20
            );

        } else {

            for (int i = 0;
                 i < cotizacion.detalles.size();
                 i++) {

                DetalleHistorial detalle =
                        cotizacion.detalles.get(i);

                pdf.escribir(
                        (i + 1) + ". " + detalle.nombre,
                        pdf.negrita,
                        21
                );

                pdf.escribir(
                        "Cantidad: " +
                                formatoCantidad(detalle.cantidad) +
                                " " + detalle.unidad,
                        pdf.normal,
                        19
                );

                pdf.escribir(
                        "Precio unitario: " +
                                formatoMoneda(detalle.precioUnitario),
                        pdf.normal,
                        19
                );

                pdf.escribir(
                        "Importe: " +
                                formatoMoneda(detalle.subtotal),
                        pdf.negrita,
                        21
                );

                pdf.espacio(9);
            }
        }

        pdf.separador();

        // RESUMEN ECONÓMICO

        pdf.escribir(
                "RESUMEN DE COTIZACIÓN",
                pdf.seccion,
                24
        );

        pdf.escribir(
                "Subtotal: " +
                        formatoMoneda(cotizacion.subtotal),
                pdf.normal,
                22
        );

        pdf.escribir(
                "Descuento (" +
                        formatoPorcentaje(
                                cotizacion.descuentoPorcentaje
                        ) +
                        "): -" +
                        formatoMoneda(cotizacion.descuentoMonto),
                pdf.normal,
                22
        );

        pdf.separador();

        pdf.escribir(
                "TOTAL: " +
                        formatoMoneda(cotizacion.total),
                pdf.total,
                27
        );

        pdf.espacio(25);




        pdf.escribir(
                "Documento generado por CotizaPro.",
                pdf.pequeno,
                17
        );

// AGREGAR QR PARA LOCALIZAR LA COTIZACIÓN

        pdf.agregarCodigoQR(
                "COTIZAPRO|COTIZACION|" + cotizacion.id
        );

// FINALIZAR PDF

        pdf.finalizar();



    }


    // =====================================
// FORMATEAR FECHA Y HORA PARA EL PDF
// =====================================

    private String formatearFechaHoraPDF(String fecha) {

        if (fecha == null || fecha.trim().isEmpty()) {
            return "No disponible";
        }

        String valor = fecha.trim().replace("T", " ");

        String[] formatos = {
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd HH:mm",
                "yyyy-MM-dd"
        };

        for (String patron : formatos) {

            try {

                SimpleDateFormat entrada =
                        new SimpleDateFormat(
                                patron,
                                Locale.US
                        );

                entrada.setLenient(false);

                Date fechaConvertida = entrada.parse(valor);

                if (fechaConvertida != null) {

                    SimpleDateFormat salida =
                            new SimpleDateFormat(
                                    "dd/MM/yyyy HH:mm",
                                    new Locale("es", "MX")
                            );

                    String resultado = salida.format(fechaConvertida);

                    if (patron.equals("yyyy-MM-dd")) {
                        resultado += " (hora no registrada)";
                    }

                    return resultado;
                }

            } catch (Exception ignored) {
            }
        }

        return fecha;
    }



    // =====================================
// ESCRITOR DE DOCUMENTOS PDF
// =====================================

    private static class EscritorPDF {

        private static final int ANCHO = 595;
        private static final int ALTO = 842;

        private static final float MARGEN = 42;

        private final PdfDocument documento;

        private final int idCotizacion;

        private PdfDocument.Page pagina;
        private Canvas canvas;

        private float posicionY;

        private int numeroPagina = 0;

        final Paint titulo = crearPaint(
                "#1769AA",
                25,
                true
        );

        final Paint subtitulo = crearPaint(
                "#263238",
                18,
                true
        );

        final Paint seccion = crearPaint(
                "#1769AA",
                14,
                true
        );

        final Paint negrita = crearPaint(
                "#263238",
                12,
                true
        );

        final Paint normal = crearPaint(
                "#263238",
                11,
                false
        );

        final Paint pequeno = crearPaint(
                "#718096",
                9,
                false
        );

        final Paint total = crearPaint(
                "#1769AA",
                18,
                true
        );

        private final Paint linea = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        EscritorPDF(
                PdfDocument documento,
                int idCotizacion
        ) {

            this.documento = documento;
            this.idCotizacion = idCotizacion;

            linea.setColor(
                    Color.parseColor("#D5DCE5")
            );

            linea.setStrokeWidth(1);

            nuevaPagina();
        }

        // CREAR PÁGINA

        private void nuevaPagina() {

            if (pagina != null) {
                documento.finishPage(pagina);
            }

            numeroPagina++;

            PdfDocument.PageInfo informacion =
                    new PdfDocument.PageInfo.Builder(
                            ANCHO,
                            ALTO,
                            numeroPagina
                    ).create();

            pagina = documento.startPage(informacion);

            canvas = pagina.getCanvas();

            canvas.drawColor(Color.WHITE);

            posicionY = 55;

            // ENCABEZADO DE LAS PÁGINAS SIGUIENTES

            if (numeroPagina > 1) {

                canvas.drawText(
                        "Cotización #" + idCotizacion +
                                " (continuación)",
                        MARGEN,
                        posicionY,
                        subtitulo
                );

                posicionY += 30;
            }
        }

        // VERIFICAR ESPACIO DISPONIBLE

        void espacio(float altura) {

            if (posicionY + altura > ALTO - 55) {
                nuevaPagina();
            }
        }

        // ESCRIBIR TEXTO CON SALTOS AUTOMÁTICOS

        void escribir(
                String contenido,
                Paint pintura,
                float alturaLinea
        ) {

            if (contenido == null || contenido.trim().isEmpty()) {
                return;
            }

            String restante = contenido
                    .replace("\n", " ")
                    .trim();

            float anchoDisponible = ANCHO - (MARGEN * 2);

            while (!restante.isEmpty()) {

                int cantidad = pintura.breakText(
                        restante,
                        true,
                        anchoDisponible,
                        null
                );

                if (cantidad <= 0) {
                    cantidad = 1;
                }

                String renglon = restante
                        .substring(0, cantidad)
                        .trim();

                espacio(alturaLinea);

                canvas.drawText(
                        renglon,
                        MARGEN,
                        posicionY,
                        pintura
                );

                posicionY += alturaLinea;

                restante = restante
                        .substring(cantidad)
                        .trim();
            }
        }

        // SEPARADOR

        void separador() {

            espacio(22);

            posicionY += 5;

            canvas.drawLine(
                    MARGEN,
                    posicionY,
                    ANCHO - MARGEN,
                    posicionY,
                    linea
            );

            posicionY += 18;
        }


        // =====================================
// AGREGAR QR AL PIE DEL PDF
// =====================================

        void agregarCodigoQR(String contenido) throws Exception {

            // RESERVAR ESPACIO PARA EL QR

            espacio(220);

            // GENERAR IMAGEN QR

            BarcodeEncoder generador = new BarcodeEncoder();

            Bitmap codigoQR = generador.encodeBitmap(
                    contenido,
                    BarcodeFormat.QR_CODE,
                    120,
                    120
            );

            // POSICIÓN DEL QR EN LA PARTE INFERIOR

            float posicionQR =
                    ALTO - MARGEN - 120;

            // SEPARADOR SUPERIOR

            canvas.drawLine(
                    MARGEN,
                    posicionQR - 15,
                    ANCHO - MARGEN,
                    posicionQR - 15,
                    linea
            );

            // DIBUJAR QR

            canvas.drawBitmap(
                    codigoQR,
                    MARGEN,
                    posicionQR,
                    null
            );

            // TEXTO EXPLICATIVO

            Paint textoQR = crearPaint(
                    "#1769AA",
                    12,
                    true
            );

            Paint textoSecundario = crearPaint(
                    "#263238",
                    10,
                    false
            );

            float posicionTexto = MARGEN + 140;

            canvas.drawText(
                    "Escanea este código",
                    posicionTexto,
                    posicionQR + 30,
                    textoQR
            );

            canvas.drawText(
                    "para localizar tu",
                    posicionTexto,
                    posicionQR + 53,
                    textoSecundario
            );

            canvas.drawText(
                    "cotización en CotizaPro",
                    posicionTexto,
                    posicionQR + 72,
                    textoSecundario
            );

            canvas.drawText(
                    "Cotización #" + idCotizacion,
                    posicionTexto,
                    posicionQR + 96,
                    textoSecundario
            );

            // LIBERAR IMAGEN

            codigoQR.recycle();
        }









        // FINALIZAR DOCUMENTO

        void finalizar() {

            if (pagina != null) {

                documento.finishPage(pagina);

                pagina = null;
            }
        }

        // CREAR ESTILO DE TEXTO

        private static Paint crearPaint(
                String color,
                float tamanio,
                boolean negrita
        ) {

            Paint pintura = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            pintura.setColor(
                    Color.parseColor(color)
            );

            pintura.setTextSize(tamanio);

            pintura.setTypeface(
                    Typeface.create(
                            Typeface.DEFAULT,
                            negrita
                                    ? Typeface.BOLD
                                    : Typeface.NORMAL
                    )
            );

            return pintura;
        }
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
            String telefono;
            String correo;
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
                    String telefono,
                    String correo,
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
                this.telefono = telefono;
                this.correo = correo;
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