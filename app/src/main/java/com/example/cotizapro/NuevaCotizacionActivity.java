
package com.example.cotizapro;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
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
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NuevaCotizacionActivity extends AppCompatActivity {

    // =====================================
    // DIRECCIONES DE LAS API
    // =====================================

    // Se utiliza la misma IP configurada en ProductosActivity.

    private static final String URL_CLIENTES =
            "http://192.168.1.107/cotizapro_api/clientes.php";

    private static final String URL_PRODUCTOS =
            "http://192.168.1.107/cotizapro_api/productos.php";

    private static final String URL_COTIZACIONES =
            "http://192.168.1.107/cotizapro_api/cotizaciones.php";

    // =====================================
    // ELEMENTOS DE LA INTERFAZ
    // =====================================

    private TextView btnVolver;
    private TextView tvTotal;
    private TextView tvEstado;

    private Spinner spCliente;

    private Button btnAgregarProducto;
    private Button btnGuardar;

    private LinearLayout contenedorProductos;



    private EditText etDescuentoPorcentaje;

    private TextView tvSubtotal;
    private TextView tvMontoDescuento;

    // =====================================
    // INFORMACIÓN
    // =====================================

    private final ArrayList<ClienteCotizable> clientes =
            new ArrayList<>();

    private final ArrayList<ProductoCotizable> productos =
            new ArrayList<>();

    private final ArrayList<FilaProducto> filas =
            new ArrayList<>();

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private boolean cargandoDatos = true;

    // =====================================
    // INICIO DE LA ACTIVIDAD
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_nueva_cotizacion);

        // AJUSTAR CONTENIDO A LA BARRA DE ESTADO

        View root = findViewById(R.id.rootNuevaCotizacion);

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

        btnVolver = findViewById(
                R.id.btnVolverNuevaCotizacion
        );

        spCliente = findViewById(
                R.id.spClienteCotizacion
        );

        btnAgregarProducto = findViewById(
                R.id.btnAgregarProductoCotizacion
        );

        btnGuardar = findViewById(
                R.id.btnGuardarCotizacion
        );

        contenedorProductos = findViewById(
                R.id.contenedorProductosCotizacion
        );

        tvTotal = findViewById(
                R.id.tvTotalCotizacion
        );

        etDescuentoPorcentaje = findViewById(
                R.id.etDescuentoPorcentaje
        );

        tvSubtotal = findViewById(
                R.id.tvSubtotalCotizacion
        );

        tvMontoDescuento = findViewById(
                R.id.tvMontoDescuento
        );
        configurarDescuento();

        tvEstado = findViewById(
                R.id.tvEstadoNuevaCotizacion
        );

        // REGRESAR

        btnVolver.setOnClickListener(v -> finish());

        // AGREGAR PRODUCTO

        btnAgregarProducto.setOnClickListener(v ->
                agregarFilaProducto()
        );

        // GUARDAR COTIZACIÓN

        btnGuardar.setOnClickListener(v ->
                guardarCotizacion()
        );

        // CONSULTAR CLIENTES Y PRODUCTOS

        cargarDatos();
    }

    // =====================================
    // CONSULTAR CLIENTES Y PRODUCTOS
    // =====================================

    private void cargarDatos() {

        tvEstado.setVisibility(View.VISIBLE);
        tvEstado.setText("Cargando clientes y productos...");

        btnGuardar.setEnabled(false);
        btnAgregarProducto.setEnabled(false);

        executor.execute(() -> {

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

                // CONSULTAR CLIENTES

                JSONObject respuestaClientes = realizarGet(
                        URL_CLIENTES,
                        token
                );

                JSONArray arregloClientes =
                        respuestaClientes.getJSONArray("clientes");

                ArrayList<ClienteCotizable> nuevosClientes =
                        new ArrayList<>();

                for (int i = 0; i < arregloClientes.length(); i++) {

                    JSONObject objeto =
                            arregloClientes.getJSONObject(i);

                    nuevosClientes.add(
                            new ClienteCotizable(
                                    objeto.optInt("id"),
                                    objeto.optString("nombre", "")
                            )
                    );
                }

                // CONSULTAR PRODUCTOS

                JSONObject respuestaProductos = realizarGet(
                        URL_PRODUCTOS,
                        token
                );

                JSONArray arregloProductos =
                        respuestaProductos.getJSONArray("productos");

                ArrayList<ProductoCotizable> nuevosProductos =
                        new ArrayList<>();

                for (int i = 0; i < arregloProductos.length(); i++) {

                    JSONObject objeto =
                            arregloProductos.getJSONObject(i);

                    BigDecimal precio;

                    try {
                        precio = new BigDecimal(
                                objeto.optString("precio_venta", "0")
                        );
                    } catch (NumberFormatException e) {
                        precio = BigDecimal.ZERO;
                    }

                    nuevosProductos.add(
                            new ProductoCotizable(
                                    objeto.optInt("id"),
                                    objeto.optString("nombre", ""),
                                    objeto.optString("unidad_medida", "pza"),
                                    precio
                            )
                    );
                }

                // ACTUALIZAR INTERFAZ

                runOnUiThread(() -> {

                    clientes.clear();
                    clientes.addAll(nuevosClientes);

                    productos.clear();
                    productos.addAll(nuevosProductos);

                    configurarSpinnerClientes();

                    if (clientes.isEmpty()) {

                        tvEstado.setText(
                                "No hay clientes registrados. " +
                                        "Registra un cliente antes de continuar."
                        );

                    } else if (productos.isEmpty()) {

                        tvEstado.setText(
                                "No hay productos registrados. " +
                                        "Registra productos antes de cotizar."
                        );

                    } else {

                        tvEstado.setVisibility(View.GONE);

                        btnAgregarProducto.setEnabled(true);

                        // AGREGAR PRIMER PRODUCTO AUTOMÁTICAMENTE

                        agregarFilaProducto();
                    }

                    cargandoDatos = false;

                    actualizarEstadoFormulario();
                });

            } catch (SesionExpiradaException e) {

                runOnUiThread(this::irAlLogin);

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProCotizacion",
                        "Error al cargar información",
                        e
                );

                runOnUiThread(() -> {

                    tvEstado.setVisibility(View.VISIBLE);

                    tvEstado.setText(
                            "No fue posible cargar los clientes o productos."
                    );

                    Toast.makeText(
                            NuevaCotizacionActivity.this,
                            e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    btnAgregarProducto.setEnabled(false);
                    btnGuardar.setEnabled(false);

                    cargandoDatos = false;
                });
            }
        });
    }

    // =====================================
    // CONFIGURAR SELECTOR DE CLIENTES
    // =====================================

    private void configurarSpinnerClientes() {

        ArrayAdapter<ClienteCotizable> adaptador =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        clientes
                );

        adaptador.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spCliente.setAdapter(adaptador);
    }

    // =====================================
    // AGREGAR FILA DE PRODUCTO
    // =====================================

    private void agregarFilaProducto() {

        if (productos.isEmpty()) {
            Toast.makeText(
                    this,
                    "No hay productos disponibles.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        FilaProducto fila = new FilaProducto();

        // TARJETA PRINCIPAL

        LinearLayout tarjeta = new LinearLayout(this);

        tarjeta.setOrientation(LinearLayout.VERTICAL);

        tarjeta.setPadding(
                dp(16),
                dp(14),
                dp(16),
                dp(14)
        );

        tarjeta.setBackgroundResource(R.drawable.bg_card);

        LinearLayout.LayoutParams parametrosTarjeta =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        parametrosTarjeta.bottomMargin = dp(12);

        tarjeta.setLayoutParams(parametrosTarjeta);

        fila.tarjeta = tarjeta;

        // ENCABEZADO

        LinearLayout encabezado = new LinearLayout(this);

        encabezado.setOrientation(LinearLayout.HORIZONTAL);
        encabezado.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView titulo = crearTexto(
                "Producto " + (filas.size() + 1),
                15,
                colorTexto(),
                true
        );

        LinearLayout.LayoutParams parametrosTitulo =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        titulo.setLayoutParams(parametrosTitulo);

        encabezado.addView(titulo);

        TextView quitar = crearTexto(
                "Quitar",
                13,
                Color.RED,
                true
        );

        quitar.setPadding(
                dp(10),
                dp(5),
                dp(5),
                dp(5)
        );

        quitar.setOnClickListener(v -> quitarFilaProducto(fila));

        encabezado.addView(quitar);

        tarjeta.addView(encabezado);

        // SELECTOR DE PRODUCTOS

        TextView etiquetaProducto = crearTexto(
                "Producto",
                13,
                Color.GRAY,
                false
        );

        tarjeta.addView(etiquetaProducto);

        Spinner spProducto = new Spinner(this);

        ArrayAdapter<ProductoCotizable> adaptador =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        productos
                );

        adaptador.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spProducto.setAdapter(adaptador);

        tarjeta.addView(spProducto);

        fila.spProducto = spProducto;

        // CANTIDAD Y UNIDAD

        LinearLayout filaCantidad = new LinearLayout(this);

        filaCantidad.setOrientation(LinearLayout.HORIZONTAL);
        filaCantidad.setGravity(android.view.Gravity.CENTER_VERTICAL);

        EditText etCantidad = new EditText(this);

        etCantidad.setHint("Cantidad");
        etCantidad.setSingleLine(true);
        etCantidad.setText("1");
        etCantidad.setTextSize(15);

        etCantidad.setInputType(
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        LinearLayout.LayoutParams parametrosCantidad =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        etCantidad.setLayoutParams(parametrosCantidad);

        filaCantidad.addView(etCantidad);

        TextView tvUnidad = crearTexto(
                "Unidad: pza",
                13,
                Color.GRAY,
                false
        );

        LinearLayout.LayoutParams parametrosUnidad =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        parametrosUnidad.leftMargin = dp(10);

        tvUnidad.setLayoutParams(parametrosUnidad);

        filaCantidad.addView(tvUnidad);

        tarjeta.addView(filaCantidad);

        fila.etCantidad = etCantidad;
        fila.tvUnidad = tvUnidad;

        // PRECIO UNITARIO

        TextView tvPrecio = crearTexto(
                "Precio unitario: $0.00",
                14,
                colorTexto(),
                false
        );

        tarjeta.addView(tvPrecio);

        fila.tvPrecio = tvPrecio;

        // SUBTOTAL

        TextView tvSubtotal = crearTexto(
                "Subtotal: $0.00",
                15,
                Color.parseColor("#1769AA"),
                true
        );

        tarjeta.addView(tvSubtotal);

        fila.tvSubtotal = tvSubtotal;

        // AGREGAR A LA PANTALLA

        filas.add(fila);

        contenedorProductos.addView(tarjeta);

        // CAMBIAR PRODUCTO

        spProducto.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        actualizarFila(fila);
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent
                    ) {
                    }
                }
        );

        // CAMBIAR CANTIDAD

        etCantidad.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                actualizarSubtotal(fila);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        actualizarEstadoFormulario();
        actualizarFila(fila);
    }

    // =====================================
    // QUITAR PRODUCTO
    // =====================================

    private void quitarFilaProducto(FilaProducto fila) {

        filas.remove(fila);

        contenedorProductos.removeView(fila.tarjeta);

        // ACTUALIZAR NUMERACIÓN

        for (int i = 0; i < filas.size(); i++) {

            LinearLayout encabezado =
                    (LinearLayout) filas.get(i).tarjeta.getChildAt(0);

            TextView titulo = (TextView) encabezado.getChildAt(0);

            titulo.setText("Producto " + (i + 1));
        }

        calcularTotal();
        actualizarEstadoFormulario();
    }

    // =====================================
    // ACTUALIZAR INFORMACIÓN DE UNA FILA
    // =====================================

    private void actualizarFila(FilaProducto fila) {

        Object seleccionado = fila.spProducto.getSelectedItem();

        if (!(seleccionado instanceof ProductoCotizable)) {
            return;
        }

        ProductoCotizable producto =
                (ProductoCotizable) seleccionado;

        fila.productoSeleccionado = producto;

        fila.tvUnidad.setText(
                "Unidad: " + producto.unidadMedida
        );

        fila.tvPrecio.setText(
                "Precio unitario: " + formatoMoneda(producto.precio)
        );

        actualizarSubtotal(fila);
    }

    // =====================================
    // CALCULAR SUBTOTAL
    // =====================================

    private BigDecimal obtenerCantidad(FilaProducto fila) {

        String texto = fila.etCantidad.getText()
                .toString()
                .trim()
                .replace(',', '.');

        if (texto.isEmpty()) {
            return BigDecimal.ZERO;
        }

        try {

            return new BigDecimal(texto)
                    .setScale(3, RoundingMode.HALF_UP);

        } catch (NumberFormatException e) {

            return BigDecimal.ZERO;
        }
    }

    private BigDecimal calcularSubtotal(FilaProducto fila) {

        if (fila.productoSeleccionado == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal cantidad = obtenerCantidad(fila);

        if (cantidad.signum() <= 0) {
            return BigDecimal.ZERO;
        }

        return fila.productoSeleccionado.precio
                .multiply(cantidad)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private void actualizarSubtotal(FilaProducto fila) {

        BigDecimal subtotal = calcularSubtotal(fila);

        fila.tvSubtotal.setText(
                "Subtotal: " + formatoMoneda(subtotal)
        );

        calcularTotal();
    }


// =====================================
// CONFIGURAR CAMPO DE DESCUENTO
// =====================================

    private void configurarDescuento() {

        etDescuentoPorcentaje.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {
                        calcularTotal();
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );
    }



    // =====================================
// CALCULAR SUBTOTAL, DESCUENTO Y TOTAL
// =====================================

    private void calcularTotal() {

        // SUMAR TODOS LOS PRODUCTOS

        BigDecimal subtotal = BigDecimal.ZERO;

        for (FilaProducto fila : filas) {

            subtotal = subtotal.add(
                    calcularSubtotal(fila)
            );
        }

        subtotal = subtotal.setScale(
                2,
                RoundingMode.HALF_UP
        );

        tvSubtotal.setText(
                formatoMoneda(subtotal)
        );

        // RECUPERAR PORCENTAJE DE DESCUENTO

        String textoDescuento = etDescuentoPorcentaje
                .getText()
                .toString()
                .trim()
                .replace(',', '.');

        BigDecimal porcentaje = BigDecimal.ZERO;

        if (!textoDescuento.isEmpty()) {

            try {

                porcentaje = new BigDecimal(textoDescuento);

            } catch (NumberFormatException e) {

                tvMontoDescuento.setText(
                        "Descuento: porcentaje no válido."
                );

                tvTotal.setText(formatoMoneda(subtotal));

                return;
            }
        }

        // VALIDAR RANGO

        if (
                porcentaje.signum() < 0 ||
                        porcentaje.compareTo(new BigDecimal("100")) > 0
        ) {

            tvMontoDescuento.setText(
                    "El descuento debe estar entre 0 y 100 %."
            );

            tvTotal.setText(formatoMoneda(subtotal));

            return;
        }

        // CALCULAR IMPORTE DESCONTADO

        BigDecimal descuento = subtotal
                .multiply(porcentaje)
                .divide(
                        new BigDecimal("100"),
                        2,
                        RoundingMode.HALF_UP
                );

        // CALCULAR TOTAL FINAL

        BigDecimal total = subtotal.subtract(descuento);

        // ACTUALIZAR INTERFAZ

        tvMontoDescuento.setText(
                "Descuento (" +
                        porcentaje.stripTrailingZeros().toPlainString() +
                        "%): -" + formatoMoneda(descuento)
        );

        tvTotal.setText(
                formatoMoneda(total)
        );
    }

    // =====================================
    // VALIDAR Y GUARDAR COTIZACIÓN
    // =====================================

    private void guardarCotizacion() {

        if (cargandoDatos) {
            return;
        }

        // VALIDAR CLIENTE

        Object clienteSeleccionado = spCliente.getSelectedItem();

        if (!(clienteSeleccionado instanceof ClienteCotizable)) {

            Toast.makeText(
                    this,
                    "Selecciona un cliente.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        ClienteCotizable cliente =
                (ClienteCotizable) clienteSeleccionado;

        // VALIDAR PRODUCTOS

        if (filas.isEmpty()) {

            Toast.makeText(
                    this,
                    "Agrega al menos un producto.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        JSONArray arregloProductos = new JSONArray();

        for (FilaProducto fila : filas) {

            if (fila.productoSeleccionado == null) {

                Toast.makeText(
                        this,
                        "Selecciona todos los productos.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            BigDecimal cantidad;

            try {

                cantidad = new BigDecimal(
                        fila.etCantidad.getText()
                                .toString()
                                .trim()
                                .replace(',', '.')
                ).setScale(3, RoundingMode.HALF_UP);

            } catch (Exception e) {

                fila.etCantidad.setError(
                        "Ingresa una cantidad válida."
                );

                fila.etCantidad.requestFocus();

                return;
            }

            if (cantidad.signum() <= 0) {

                fila.etCantidad.setError(
                        "La cantidad debe ser mayor que cero."
                );

                fila.etCantidad.requestFocus();

                return;
            }

            try {

                JSONObject detalle = new JSONObject();

                detalle.put(
                        "producto_id",
                        fila.productoSeleccionado.id
                );

                detalle.put(
                        "cantidad",
                        cantidad.toPlainString()
                );

                arregloProductos.put(detalle);

            } catch (Exception e) {

                Toast.makeText(
                        this,
                        "No fue posible preparar los productos.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }
        }

        // PREPARAR JSON

        // VALIDAR PORCENTAJE DE DESCUENTO

        String textoDescuento = etDescuentoPorcentaje
                .getText()
                .toString()
                .trim()
                .replace(',', '.');

        if (textoDescuento.isEmpty()) {
            textoDescuento = "0";
        }

        BigDecimal descuentoPorcentaje;

        try {

            descuentoPorcentaje = new BigDecimal(textoDescuento);

        } catch (NumberFormatException e) {

            etDescuentoPorcentaje.setError(
                    "Ingresa un porcentaje válido."
            );

            etDescuentoPorcentaje.requestFocus();

            return;
        }

// COMPROBAR QUE ESTÉ ENTRE 0 Y 100

        if (
                descuentoPorcentaje.signum() < 0 ||
                        descuentoPorcentaje.compareTo(
                                new BigDecimal("100")
                        ) > 0
        ) {

            etDescuentoPorcentaje.setError(
                    "El descuento debe estar entre 0 y 100 %."
            );

            etDescuentoPorcentaje.requestFocus();

            return;
        }

// PREPARAR JSON

        JSONObject datos = new JSONObject();

        try {

            datos.put("cliente_id", cliente.id);

            datos.put("productos", arregloProductos);

            datos.put(
                    "descuento_porcentaje",
                    descuentoPorcentaje.toPlainString()
            );

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "No fue posible preparar la cotización.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        enviarCotizacion(datos.toString());
    }

    // =====================================
    // ENVIAR COTIZACIÓN A PHP
    // =====================================

    private void enviarCotizacion(String json) {

        btnGuardar.setEnabled(false);
        btnAgregarProducto.setEnabled(false);

        tvEstado.setVisibility(View.VISIBLE);
        tvEstado.setText("Guardando cotización...");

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

                // CONECTAR CON PHP

                URL url = new URL(URL_COTIZACIONES);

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

                // ENVIAR JSON

                try (OutputStream salida =
                             conexion.getOutputStream()) {

                    salida.write(
                            json.getBytes(StandardCharsets.UTF_8)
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
                                    "No se pudo guardar la cotización."
                            )
                    );
                }

                // REGISTRO EXITOSO

                String id = resultado.optString("id", "");
                String total = resultado.optString("total", "0.00");

                runOnUiThread(() -> {

                    Toast.makeText(
                            NuevaCotizacionActivity.this,
                            "Cotización #" + id +
                                    " registrada. Total: $" + total,
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                });

            } catch (SesionExpiradaException e) {

                runOnUiThread(this::irAlLogin);

            } catch (Exception e) {

                android.util.Log.e(
                        "CotizaProCotizacion",
                        "Error al guardar cotización",
                        e
                );

                runOnUiThread(() -> {

                    btnGuardar.setEnabled(true);
                    btnAgregarProducto.setEnabled(true);

                    tvEstado.setVisibility(View.VISIBLE);
                    tvEstado.setText(
                            "No se pudo guardar la cotización."
                    );

                    Toast.makeText(
                            NuevaCotizacionActivity.this,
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
    // REALIZAR CONSULTAS GET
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
                                "No se pudo consultar la información."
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
    // ACTUALIZAR ESTADO DEL FORMULARIO
    // =====================================

    private void actualizarEstadoFormulario() {

        boolean disponible =
                !cargandoDatos
                        && !clientes.isEmpty()
                        && !productos.isEmpty()
                        && !filas.isEmpty();

        btnGuardar.setEnabled(disponible);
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
                NuevaCotizacionActivity.this,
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
    // CLASE PARA CLIENTES
    // =====================================

    private static class ClienteCotizable {

        int id;
        String nombre;

        ClienteCotizable(int id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    // =====================================
    // CLASE PARA PRODUCTOS
    // =====================================

    private static class ProductoCotizable {

        int id;
        String nombre;
        String unidadMedida;
        BigDecimal precio;

        ProductoCotizable(
                int id,
                String nombre,
                String unidadMedida,
                BigDecimal precio
        ) {
            this.id = id;
            this.nombre = nombre;
            this.unidadMedida = unidadMedida;
            this.precio = precio;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    // =====================================
    // CLASE PARA CADA FILA DE PRODUCTO
    // =====================================

    private static class FilaProducto {

        LinearLayout tarjeta;
        Spinner spProducto;
        EditText etCantidad;

        TextView tvUnidad;
        TextView tvPrecio;
        TextView tvSubtotal;

        ProductoCotizable productoSeleccionado;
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
