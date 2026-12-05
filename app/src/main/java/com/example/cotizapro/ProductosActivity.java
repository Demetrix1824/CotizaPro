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
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.widget.ArrayAdapter;
import android.widget.Spinner;



import android.graphics.Bitmap;
import android.view.Gravity;
import android.widget.ImageView;

import androidx.activity.result.ActivityResultLauncher;

import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

public class ProductosActivity extends AppCompatActivity {

    // DIRECCIÓN DE LA API PHP
    private static final String URL_PRODUCTOS =
            "http://192.168.1.107/cotizapro_api/productos.php";



    // UNIDADES DE MEDIDA DISPONIBLES
    private static final String[] UNIDADES_ETIQUETAS = {
            "Pieza (pza)",
            "Centímetro (cm)",
            "Metro (m)",
            "Metro cuadrado (m²)",
            "Metro lineal (ml)",
            "Metro cúbico (m³)",
            "Kilogramo (kg)",
            "Litro (L)"
    };

    private static final String[] UNIDADES_VALORES = {
            "pza",
            "cm",
            "m",
            "m²",
            "ml",
            "m³",
            "kg",
            "L"
    };

    // ELEMENTOS DE LA INTERFAZ
    private TextView btnVolverProductos;
    private TextView tvCantidadProductos;
    private TextView tvEstadoProductos;

    private Button btnAgregarProducto;

    private LinearLayout contenedorProductos;


    // BOTÓN PARA BUSCAR PRODUCTOS CON QR

    private Button btnBuscarProductoQR;

// LISTA DE PRODUCTOS CARGADOS DESDE EL SERVIDOR

    private final ArrayList<Producto> productosActuales =
            new ArrayList<>();

    // EJECUTOR PARA CONEXIONES
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    // =====================================
// LECTOR DE CÓDIGOS QR
// =====================================

    private final ActivityResultLauncher<ScanOptions> lectorQR =
            registerForActivityResult(
                    new ScanContract(),
                    resultado -> {

                        String contenido = resultado.getContents();

                        // SI SE CANCELÓ EL ESCANEO
                        if (contenido == null) {
                            return;
                        }

                        procesarCodigoQR(contenido);
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_productos);

        // AJUSTAR CONTENIDO A LA BARRA DE ESTADO
        View root = findViewById(R.id.rootProductos);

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
        btnVolverProductos =
                findViewById(R.id.btnVolverProductos);

        tvCantidadProductos =
                findViewById(R.id.tvCantidadProductos);

        tvEstadoProductos =
                findViewById(R.id.tvEstadoProductos);

        btnAgregarProducto =
                findViewById(R.id.btnAgregarProducto);

        contenedorProductos =
                findViewById(R.id.contenedorProductos);

        btnBuscarProductoQR =
                findViewById(R.id.btnBuscarProductoQR);

        // REGRESAR A HOME
        btnVolverProductos.setOnClickListener(v -> finish());

        // AGREGAR PRODUCTO
        btnAgregarProducto.setOnClickListener(v -> {
            mostrarDialogoProducto(null);
        });


        // BUSCAR PRODUCTO MEDIANTE QR

        btnBuscarProductoQR.setOnClickListener(v ->
                abrirEscanerQR()
        );

        // CONSULTAR PRODUCTOS
        cargarProductos();
    }

    // =========================================
    // CONSULTAR PRODUCTOS
    // =========================================

    private void cargarProductos() {

        tvEstadoProductos.setVisibility(View.VISIBLE);
        tvEstadoProductos.setText("Cargando productos...");

        contenedorProductos.removeAllViews();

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
                URL url = new URL(URL_PRODUCTOS);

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

                JSONObject resultado =
                        new JSONObject(respuesta);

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
                                    "No se pudieron consultar los productos."
                            )
                    );
                }

                // RECUPERAR LISTA JSON
                JSONArray arreglo =
                        resultado.getJSONArray("productos");

                ArrayList<Producto> lista = new ArrayList<>();

                for (int i = 0; i < arreglo.length(); i++) {

                    JSONObject objeto =
                            arreglo.getJSONObject(i);

                    Producto producto = new Producto(
                            objeto.optInt("id"),
                            objeto.optString("nombre", ""),
                            objeto.optString("descripcion", ""),
                            objeto.optString("precio", ""),
                            objeto.optString("medidas", ""),
                            objeto.optString("porcentaje", ""),
                            objeto.optString("precio_venta", ""),
                            objeto.optString("unidad_medida", "pza")
                    );

                    lista.add(producto);
                }

                // ACTUALIZAR INTERFAZ
                runOnUiThread(() -> mostrarProductos(lista));

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProProductos",
                        "Error al consultar productos",
                        e
                );

                runOnUiThread(() -> {

                    tvEstadoProductos.setVisibility(View.VISIBLE);

                    tvEstadoProductos.setText(
                            "No fue posible cargar los productos. " +
                                    "Verifica tu conexión con el servidor."
                    );

                    tvCantidadProductos.setText(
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
    // MOSTRAR PRODUCTOS
    // =========================================

    private void mostrarProductos(ArrayList<Producto> lista) {


        // ACTUALIZAR LISTA DE PRODUCTOS DISPONIBLES

        productosActuales.clear();
        productosActuales.addAll(lista);

        contenedorProductos.removeAllViews();

        tvCantidadProductos.setText(
                "Productos registrados: " + lista.size()
        );

        if (lista.isEmpty()) {

            tvEstadoProductos.setVisibility(View.VISIBLE);

            tvEstadoProductos.setText(
                    "Todavía no hay productos registrados.\n" +
                            "Presiona Agregar producto para comenzar."
            );

            return;
        }

        tvEstadoProductos.setVisibility(View.GONE);

        for (Producto producto : lista) {

            // CREAR TARJETA
            LinearLayout tarjeta = new LinearLayout(this);

            tarjeta.setOrientation(LinearLayout.VERTICAL);

            tarjeta.setPadding(
                    dp(17),
                    dp(15),
                    dp(17),
                    dp(15)
            );

            tarjeta.setBackgroundResource(R.drawable.bg_card);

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
            TextView nombre = crearTexto(
                    producto.getNombre(),
                    17,

                    getResources().getColor(
                            R.color.text_primary,
                            getTheme()
                    ),

                    true
            );

            tarjeta.addView(nombre);

            // DESCRIPCIÓN
            String descripcion = producto.getDescripcion();

            if (descripcion == null || descripcion.trim().isEmpty()) {
                descripcion = "Sin descripción";
            }

            tarjeta.addView(crearTexto(
                    descripcion,
                    13,
                    Color.parseColor("#718096"),
                    false
            ));

            // PRECIO BASE
            tarjeta.addView(crearTexto(
                    "Precio: $" + producto.getPrecio(),
                    14,
                    getResources().getColor(
                            R.color.text_primary,
                            getTheme()
                    ),
                    false
            ));

            // MEDIDAS
            String medidas = producto.getMedidas();

            if (medidas == null || medidas.trim().isEmpty()) {
                medidas = "Sin medidas registradas";
            }

            tarjeta.addView(crearTexto(
                    "Medidas: " + medidas,
                    13,
                    Color.parseColor("#718096"),
                    false
            ));


            // UNIDAD DE MEDIDA
            tarjeta.addView(crearTexto(
                    "Unidad de venta: " + producto.getUnidadMedida(),
                    13,
                    Color.parseColor("#718096"),
                    false
            ));

            // PORCENTAJE
            tarjeta.addView(crearTexto(
                    "Porcentaje: " + producto.getPorcentaje() + "%",
                    13,
                    Color.parseColor("#718096"),
                    false
            ));



            // PRECIO DE VENTA
            tarjeta.addView(crearTexto(
                    "Precio de venta: $" + producto.getPrecioVenta(),
                    15,
                    Color.parseColor("#1769AA"),
                    true
            ));





            // INDICACIÓN PARA MODIFICAR
            TextView indicacion = crearTexto(
                    "Toca este producto para modificarlo",
                    11,
                    Color.parseColor("#718096"),
                    false
            );

            LinearLayout.LayoutParams margenIndicacion =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            margenIndicacion.topMargin = dp(10);

            tarjeta.addView(indicacion, margenIndicacion);


            //
            // =====================================
            // BOTÓN PARA VISUALIZAR CÓDIGO QR
            // =====================================

            Button btnVerQR = new Button(this);

            btnVerQR.setText("Ver código QR");
            btnVerQR.setTextSize(13);
            btnVerQR.setAllCaps(false);
            btnVerQR.setTextColor(Color.WHITE);

            btnVerQR.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.parseColor("#1769AA")
                    )
            );

            LinearLayout.LayoutParams parametrosQR =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(45)
                    );

            parametrosQR.topMargin = dp(10);

            btnVerQR.setLayoutParams(parametrosQR);

            // GENERAR QR DEL PRODUCTO

            btnVerQR.setOnClickListener(v ->
                    mostrarCodigoQR(
                            producto.getId(),
                            producto.getNombre()
                    )
            );

            tarjeta.addView(btnVerQR);

            //

            // ABRIR FORMULARIO DE EDICIÓN
            tarjeta.setOnClickListener(v -> {
                mostrarDialogoProducto(producto);
            });

            contenedorProductos.addView(tarjeta);
        }

    }

    // =====================================
// ABRIR ESCÁNER QR
// =====================================

    private void abrirEscanerQR() {

        ScanOptions opciones = new ScanOptions();

        // SOLO ACEPTAR CÓDIGOS QR

        opciones.setDesiredBarcodeFormats(
                ScanOptions.QR_CODE
        );

        opciones.setPrompt(
                "Escanea el código QR del producto"
        );

        opciones.setCameraId(0);

        opciones.setBeepEnabled(true);

        opciones.setBarcodeImageEnabled(false);

        opciones.setOrientationLocked(false);

        lectorQR.launch(opciones);
    }



    // =====================================
// GENERAR Y MOSTRAR CÓDIGO QR
// =====================================

    private void mostrarCodigoQR(
            int idProducto,
            String nombreProducto
    ) {

        try {

            // CONTENIDO DEL CÓDIGO QR

            String contenido =
                    "COTIZAPRO|PRODUCTO|" + idProducto;

            // GENERAR IMAGEN

            BarcodeEncoder generador = new BarcodeEncoder();

            Bitmap codigoQR = generador.encodeBitmap(
                    contenido,
                    BarcodeFormat.QR_CODE,
                    750,
                    750
            );

            // CONTENEDOR DEL DIÁLOGO

            LinearLayout contenidoDialogo =
                    new LinearLayout(this);

            contenidoDialogo.setOrientation(
                    LinearLayout.VERTICAL
            );

            contenidoDialogo.setGravity(
                    Gravity.CENTER_HORIZONTAL
            );

            contenidoDialogo.setPadding(
                    dp(20),
                    dp(10),
                    dp(20),
                    dp(10)
            );

            // IMAGEN QR

            ImageView imagenQR = new ImageView(this);

            imagenQR.setImageBitmap(codigoQR);

            imagenQR.setScaleType(
                    ImageView.ScaleType.FIT_CENTER
            );

            imagenQR.setContentDescription(
                    "Código QR de " + nombreProducto
            );

            LinearLayout.LayoutParams parametrosImagen =
                    new LinearLayout.LayoutParams(
                            dp(240),
                            dp(240)
                    );

            imagenQR.setLayoutParams(parametrosImagen);

            contenidoDialogo.addView(imagenQR);

            // NOMBRE DEL PRODUCTO

            TextView nombre = crearTexto(
                    nombreProducto,
                    17,
                    getResources().getColor(
                            R.color.text_primary,
                            getTheme()
                    ),
                    true
            );

            nombre.setGravity(Gravity.CENTER);

            contenidoDialogo.addView(nombre);

            // IDENTIFICADOR

            TextView identificador = crearTexto(
                    "Identificador: " + idProducto,
                    13,
                    Color.GRAY,
                    false
            );

            identificador.setGravity(Gravity.CENTER);

            contenidoDialogo.addView(identificador);

            // MOSTRAR DIÁLOGO

            new AlertDialog.Builder(this)
                    .setTitle("Código QR del producto")
                    .setView(contenidoDialogo)
                    .setPositiveButton("Cerrar", null)
                    .show();

        } catch (Exception e) {

            android.util.Log.e(
                    "CotizaProQR",
                    "Error al generar código QR",
                    e
            );

            Toast.makeText(
                    this,
                    "No fue posible generar el código QR.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }



    // =====================================
// PROCESAR CÓDIGO QR ESCANEADO
// =====================================

    private void procesarCodigoQR(String contenido) {

        // SEPARAR INFORMACIÓN

        String[] partes = contenido.trim().split("\\|");

        // COMPROBAR FORMATO

        if (partes.length != 3 ||
                !partes[0].equalsIgnoreCase("COTIZAPRO") ||
                !partes[1].equalsIgnoreCase("PRODUCTO")) {

            Toast.makeText(
                    this,
                    "El código QR no pertenece a un producto de CotizaPro.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // RECUPERAR ID

        int idProducto;

        try {

            idProducto = Integer.parseInt(partes[2]);

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "El identificador del producto no es válido.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // BUSCAR PRODUCTO EN EL CATÁLOGO

        Producto encontrado = null;

        for (Producto producto : productosActuales) {

            if (producto.getId() == idProducto) {

                encontrado = producto;

                break;
            }
        }

        // COMPROBAR RESULTADO

        if (encontrado == null) {

            Toast.makeText(
                    this,
                    "No se encontró el producto. Actualiza el catálogo e inténtalo nuevamente.",
                    Toast.LENGTH_LONG
            ).show();

            cargarProductos();

            return;
        }

        // MOSTRAR INFORMACIÓN

        mostrarProductoEncontrado(encontrado);
    }




    // =====================================
// MOSTRAR PRODUCTO ENCONTRADO
// =====================================

    private void mostrarProductoEncontrado(Producto producto) {

        String descripcion = producto.getDescripcion();

        if (descripcion == null || descripcion.trim().isEmpty()) {
            descripcion = "Sin descripción";
        }

        String medidas = producto.getMedidas();

        if (medidas == null || medidas.trim().isEmpty()) {
            medidas = "Sin medidas registradas";
        }

        String informacion =
                "Identificador: " + producto.getId() +
                        "\n\nNombre: " + producto.getNombre() +
                        "\n\nDescripción: " + descripcion +
                        "\n\nPrecio base: $" + producto.getPrecio() +
                        "\n\nMedidas: " + medidas +
                        "\n\nUnidad de venta: " + producto.getUnidadMedida() +
                        "\n\nPorcentaje: " + producto.getPorcentaje() + "%" +
                        "\n\nPrecio de venta: $" + producto.getPrecioVenta();

        new AlertDialog.Builder(this)

                .setTitle("Producto encontrado")

                .setMessage(informacion)

                .setPositiveButton(
                        "Ver código QR",
                        (dialog, which) -> {

                            mostrarCodigoQR(
                                    producto.getId(),
                                    producto.getNombre()
                            );
                        }
                )

                .setNeutralButton(
                        "Editar",
                        (dialog, which) -> {

                            mostrarDialogoProducto(producto);
                        }
                )

                .setNegativeButton("Cerrar", null)

                .show();
    }








    // CREAR TEXTOS DE LAS TARJETAS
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

    // =========================================
    // FORMULARIO PARA AGREGAR O EDITAR
    // =========================================

    private void mostrarDialogoProducto(Producto producto) {

        boolean esEdicion = producto != null;

        LinearLayout formulario = new LinearLayout(this);

        formulario.setOrientation(LinearLayout.VERTICAL);

        formulario.setPadding(
                dp(22),
                dp(8),
                dp(22),
                dp(5)
        );

        // NOMBRE
        EditText etNombre = crearCampo(
                "Nombre del producto",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                esEdicion ? producto.getNombre() : ""
        );

        formulario.addView(etNombre);

        // DESCRIPCIÓN
        EditText etDescripcion = crearCampo(
                "Descripción",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                esEdicion ? producto.getDescripcion() : ""
        );

        formulario.addView(etDescripcion);

        // PRECIO BASE
        EditText etPrecio = crearCampo(
                "Precio base",
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL,
                esEdicion ? producto.getPrecio() : ""
        );

        formulario.addView(etPrecio);

        // MEDIDAS
        EditText etMedidas = crearCampo(
                "Medidas",
                InputType.TYPE_CLASS_TEXT,
                esEdicion ? producto.getMedidas() : ""
        );

        formulario.addView(etMedidas);


        // =====================================
// UNIDAD DE MEDIDA
// =====================================

        TextView tvUnidadMedida = crearTexto(
                "Unidad de venta",
                14,
                getResources().getColor(
                        R.color.text_primary,
                        getTheme()
                ),
                true
        );

        formulario.addView(tvUnidadMedida);

// CREAR SELECTOR
        Spinner spUnidadMedida = new Spinner(this);

        ArrayAdapter<String> adaptadorUnidades =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        UNIDADES_ETIQUETAS
                );

        adaptadorUnidades.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spUnidadMedida.setAdapter(adaptadorUnidades);

// SELECCIONAR UNIDAD ACTUAL AL EDITAR
        String unidadActual = esEdicion
                ? producto.getUnidadMedida()
                : "pza";

        spUnidadMedida.setSelection(
                obtenerPosicionUnidad(unidadActual)
        );

        LinearLayout.LayoutParams parametrosSpinner =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        parametrosSpinner.topMargin = dp(5);

        spUnidadMedida.setLayoutParams(parametrosSpinner);

        formulario.addView(spUnidadMedida);

        // PORCENTAJE
        EditText etPorcentaje = crearCampo(
                "Porcentaje",
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL,
                esEdicion ? producto.getPorcentaje() : "20"
        );

        formulario.addView(etPorcentaje);


        /*
        // PRECIO DE VENTA
        EditText etPrecioVenta = crearCampo(
                "Precio de venta",
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL,
                esEdicion ? producto.getPrecioVenta() : ""
        );

        formulario.addView(etPrecioVenta);  */



        // CREAR DIALOGO
        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle(
                        esEdicion
                                ? "Modificar producto"
                                : "Nuevo producto"
                )
                .setView(formulario)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(
                        esEdicion ? "Guardar cambios" : "Guardar",
                        null
                )
                .create();

        dialogo.setOnShowListener(d -> {

            Button botonGuardar = dialogo.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );

            botonGuardar.setOnClickListener(v -> {

                String nombre = etNombre.getText()
                        .toString().trim();

                String descripcion = etDescripcion.getText()
                        .toString().trim();

                String medidas = etMedidas.getText()
                        .toString().trim();

                // VALIDAR NOMBRE
                if (nombre.isEmpty()) {

                    etNombre.setError(
                            "Ingresa el nombre del producto."
                    );

                    etNombre.requestFocus();

                    return;
                }

                // VALIDAR PRECIO BASE
                String precio = normalizarNumero(
                        etPrecio,
                        "Ingresa un precio válido."
                );

                if (precio == null) {
                    return;
                }

                // VALIDAR PORCENTAJE
                String porcentaje = normalizarNumero(
                        etPorcentaje,
                        "Ingresa un porcentaje válido."
                );

                if (porcentaje == null) {
                    return;
                }

                // OBTENER UNIDAD DE MEDIDA
                int posicionUnidad = spUnidadMedida.getSelectedItemPosition();

                String unidadMedida = UNIDADES_VALORES[posicionUnidad];



                /*
                // VALIDAR PRECIO DE VENTA
                String precioVenta = normalizarNumero(
                        etPrecioVenta,
                        "Ingresa un precio de venta válido."
                );

                if (precioVenta == null) {
                    return;
                }*/




                // CERRAR FORMULARIO
                dialogo.dismiss();

                // GUARDAR O ACTUALIZAR
                Integer idProducto = esEdicion
                        ? producto.getId()
                        : null;

                guardarProducto(
                        idProducto,
                        nombre,
                        descripcion,
                        precio,
                        medidas,
                        porcentaje,
                        unidadMedida
                );

            });

        });

        dialogo.show();

    }


    // =========================================
// OBTENER POSICIÓN DE LA UNIDAD
// =========================================

    private int obtenerPosicionUnidad(String unidadMedida) {

        if (unidadMedida == null) {
            return 0;
        }

        for (int i = 0; i < UNIDADES_VALORES.length; i++) {

            if (UNIDADES_VALORES[i].equals(unidadMedida)) {
                return i;
            }
        }

        return 0;
    }

    // CREAR CAMPOS DEL FORMULARIO
    private EditText crearCampo(
            String hint,
            int tipo,
            String valor
    ) {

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
        campo.setText(valor);

        return campo;
    }

    // VALIDAR Y NORMALIZAR VALORES NUMÉRICOS
    private String normalizarNumero(
            EditText campo,
            String mensaje
    ) {

        String valor = campo.getText()
                .toString()
                .trim()
                .replace(',', '.');

        if (valor.isEmpty()) {

            campo.setError(mensaje);
            campo.requestFocus();

            return null;
        }

        try {

            BigDecimal numero = new BigDecimal(valor);

            if (numero.signum() < 0) {
                throw new NumberFormatException();
            }

            return numero.toPlainString();

        } catch (NumberFormatException e) {

            campo.setError(mensaje);
            campo.requestFocus();

            return null;
        }
    }

    // =========================================
    // REGISTRAR O ACTUALIZAR PRODUCTO
    // =========================================

    private void guardarProducto(
            Integer id,
            String nombre,
            String descripcion,
            String precio,
            String medidas,
            String porcentaje,
            String unidadMedida
    ) {

        btnAgregarProducto.setEnabled(false);

        tvEstadoProductos.setVisibility(View.VISIBLE);

        tvEstadoProductos.setText(
                id == null
                        ? "Registrando producto..."
                        : "Actualizando producto..."
        );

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

                // PREPARAR JSON
                JSONObject datos = new JSONObject();

                if (id != null) {
                    datos.put("id", id);
                }

                datos.put("nombre", nombre);
                datos.put("descripcion", descripcion);
                datos.put("precio", precio);
                datos.put("medidas", medidas);
                datos.put("unidad_medida", unidadMedida);
                datos.put("porcentaje", porcentaje);


                // CONECTAR CON PHP
                URL url = new URL(URL_PRODUCTOS);

                conexion = (HttpURLConnection)
                        url.openConnection();

                conexion.setRequestMethod(
                        id == null ? "POST" : "PUT"
                );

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

                // RESPUESTA PHP
                int codigo = conexion.getResponseCode();

                String respuesta = leerRespuesta(
                        conexion,
                        codigo
                );

                JSONObject resultado =
                        new JSONObject(respuesta);


                // RECUPERAR ID DEL PRODUCTO REGISTRADO

                int idGuardado = resultado.optInt(
                        "id",
                        id != null ? id : -1
                );





                // SESIÓN EXPIRADA
                if (codigo == 401) {

                    SessionStore.limpiarSesion(
                            getApplicationContext()
                    );

                    runOnUiThread(this::irAlLogin);

                    return;
                }

                boolean correcto = id == null
                        ? codigo == 201
                        : codigo == 200;

                if (!correcto ||
                        !resultado.optBoolean("ok", false)) {

                    throw new Exception(
                            resultado.optString(
                                    "mensaje",
                                    "No se pudo guardar el producto."
                            )
                    );
                }






                // ACTUALIZAR INTERFAZ

                runOnUiThread(() -> {

                    btnAgregarProducto.setEnabled(true);

                    Toast.makeText(
                            ProductosActivity.this,
                            resultadoMensaje(id),
                            Toast.LENGTH_SHORT
                    ).show();

                    // ACTUALIZAR CATÁLOGO

                    cargarProductos();

                    // MOSTRAR QR AUTOMÁTICAMENTE
                    // SOLO CUANDO SE REGISTRA UN PRODUCTO NUEVO

                    if (id == null && idGuardado > 0) {

                        mostrarCodigoQR(
                                idGuardado,
                                nombre
                        );
                    }

                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProProductos",
                        "Error al guardar producto",
                        e
                );

                runOnUiThread(() -> {

                    btnAgregarProducto.setEnabled(true);

                    tvEstadoProductos.setVisibility(View.GONE);

                    Toast.makeText(
                            ProductosActivity.this,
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

    private String resultadoMensaje(Integer id) {

        return id == null
                ? "Producto registrado correctamente."
                : "Producto actualizado correctamente.";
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
                ProductosActivity.this,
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