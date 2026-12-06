
<?php

header("Content-Type: application/json; charset=UTF-8");

require_once "db.php";

// =====================================
// RESPONDER JSON
// =====================================

function responder($codigo, $datos) {
    http_response_code($codigo);
    echo json_encode($datos, JSON_UNESCAPED_UNICODE);
    exit;
}

// =====================================
// OBTENER TOKEN DE AUTORIZACIÓN
// =====================================

$autorizacion = $_SERVER["HTTP_AUTHORIZATION"]
    ?? $_SERVER["REDIRECT_HTTP_AUTHORIZATION"]
    ?? "";

if (empty($autorizacion) && function_exists("getallheaders")) {

    foreach (getallheaders() as $nombre => $valor) {

        if (strtolower($nombre) === "authorization") {
            $autorizacion = $valor;
            break;
        }
    }
}

// =====================================
// VALIDAR TOKEN
// =====================================

if (!preg_match('/Bearer\s+([a-f0-9]{64})/i', $autorizacion, $coincidencias)) {

    responder(401, [
        "ok" => false,
        "mensaje" => "No se proporcionó un token válido."
    ]);
}

$tokenHash = hash("sha256", $coincidencias[1]);

try {

    // =====================================
    // COMPROBAR SESIÓN ACTIVA
    // =====================================

    $consultaSesion = $pdo->prepare("
        SELECT usuario_id
        FROM sesiones
        WHERE token_hash = :token_hash
        AND revocado_en IS NULL
        AND expira_en > NOW()
        LIMIT 1
    ");

    $consultaSesion->execute([
        ":token_hash" => $tokenHash
    ]);

    $sesion = $consultaSesion->fetch();

    if (!$sesion) {

        responder(401, [
            "ok" => false,
            "mensaje" => "La sesión ha expirado o no es válida."
        ]);
    }

    $usuarioId = (int)$sesion["usuario_id"];

    $metodo = $_SERVER["REQUEST_METHOD"];

    // =====================================
    // CONSULTAR COTIZACIONES
    // =====================================

    if ($metodo === "GET") {

        $consulta = $pdo->query("
            SELECT
                c.id,
                c.cliente_id,

                COALESCE(cl.nombre, 'Cliente no disponible') AS cliente,
                COALESCE(cl.telefono, '') AS telefono,
                COALESCE(cl.correo, '') AS correo,

                c.fecha,
                c.total,
                c.subtotal,
                c.descuento_porcentaje,
                c.descuento_monto,
                c.descripcion,
                c.usuario_id

            FROM cotizaciones c

            LEFT JOIN clientes cl
                ON cl.id = c.cliente_id

            ORDER BY c.fecha DESC, c.id DESC
        ");

        $cotizaciones = $consulta->fetchAll();

        // RECUPERAR LOS DETALLES DE CADA COTIZACIÓN

        if (!empty($cotizaciones)) {

            $ids = [];

            foreach ($cotizaciones as $cotizacion) {
                $ids[] = (int)$cotizacion["id"];
            }

            $marcadores = implode(
                ",",
                array_fill(0, count($ids), "?")
            );

            $consultaDetalles = $pdo->prepare("
                SELECT
                    cotizacion_id,
                    producto_id,
                    nombre_producto,
                    unidad_medida,
                    precio_unitario,
                    cantidad,
                    subtotal
                FROM cotizacion_detalles
                WHERE cotizacion_id IN ($marcadores)
                ORDER BY id ASC
            ");

            $consultaDetalles->execute($ids);

            $detalles = $consultaDetalles->fetchAll();

            $detallesPorCotizacion = [];

            foreach ($detalles as $detalle) {

                $idCotizacion = $detalle["cotizacion_id"];

                if (!isset($detallesPorCotizacion[$idCotizacion])) {
                    $detallesPorCotizacion[$idCotizacion] = [];
                }

                $detallesPorCotizacion[$idCotizacion][] = $detalle;
            }

            // ASIGNAR LOS PRODUCTOS A CADA COTIZACIÓN

            foreach ($cotizaciones as &$cotizacion) {

                $idCotizacion = $cotizacion["id"];

                $cotizacion["productos"] =
                    $detallesPorCotizacion[$idCotizacion] ?? [];
            }

            unset($cotizacion);
        }

        responder(200, [
            "ok" => true,
            "mensaje" => "Cotizaciones consultadas correctamente.",
            "cotizaciones" => $cotizaciones
        ]);
    }

    // =====================================
    // REGISTRAR NUEVA COTIZACIÓN
    // =====================================

    if ($metodo === "POST") {

        $datos = json_decode(
            file_get_contents("php://input"),
            true
        );

        if (!is_array($datos)) {

            responder(400, [
                "ok" => false,
                "mensaje" => "Los datos enviados no son válidos."
            ]);
        }

        // =====================================
        // VALIDAR CLIENTE
        // =====================================

        $clienteId = filter_var(
            $datos["cliente_id"] ?? null,
            FILTER_VALIDATE_INT
        );

        if (!$clienteId || $clienteId <= 0) {

            responder(422, [
                "ok" => false,
                "mensaje" => "Selecciona un cliente válido."
            ]);
        }

        // =====================================
        // VALIDAR LISTA DE PRODUCTOS
        // =====================================

        $productos = $datos["productos"] ?? null;

        if (!is_array($productos) || count($productos) === 0) {

            responder(422, [
                "ok" => false,
                "mensaje" => "Agrega al menos un producto a la cotización."
            ]);
        }

        if (count($productos) > 100) {

            responder(422, [
                "ok" => false,
                "mensaje" => "La cotización supera el límite de productos permitido."
            ]);
        }

        // =====================================
        // COMPROBAR QUE EL CLIENTE EXISTA
        // =====================================

        $consultaCliente = $pdo->prepare("
            SELECT id
            FROM clientes
            WHERE id = :id
            LIMIT 1
        ");

        $consultaCliente->execute([
            ":id" => $clienteId
        ]);

        if (!$consultaCliente->fetch()) {

            responder(404, [
                "ok" => false,
                "mensaje" => "El cliente seleccionado no existe."
            ]);
        }

        // =====================================
        // VALIDAR Y CALCULAR LOS PRODUCTOS
        // =====================================

        $detallesCotizacion = [];
        $subtotalGeneral = 0;
        $nombresProductos = [];

        $consultaProducto = $pdo->prepare("
            SELECT
                id,
                nombre,
                unidad_medida,
                precio_venta
            FROM productos
            WHERE id = :id
            LIMIT 1
        ");

        foreach ($productos as $elemento) {

            if (!is_array($elemento)) {

                responder(422, [
                    "ok" => false,
                    "mensaje" => "Uno de los productos enviados no es válido."
                ]);
            }

            $productoId = filter_var(
                $elemento["producto_id"] ?? null,
                FILTER_VALIDATE_INT
            );

            if (!$productoId || $productoId <= 0) {

                responder(422, [
                    "ok" => false,
                    "mensaje" => "Hay un identificador de producto no válido."
                ]);
            }

            // VALIDAR CANTIDAD

            $cantidadTexto = trim(
                str_replace(
                    ",",
                    ".",
                    (string)($elemento["cantidad"] ?? "")
                )
            );

            if (!is_numeric($cantidadTexto)) {

                responder(422, [
                    "ok" => false,
                    "mensaje" => "La cantidad de un producto no es válida."
                ]);
            }

            $cantidad = (float)$cantidadTexto;

            if (
                !is_finite($cantidad) ||
                $cantidad <= 0 ||
                $cantidad > 999999999.999
            ) {

                responder(422, [
                    "ok" => false,
                    "mensaje" => "Las cantidades deben ser mayores que cero."
                ]);
            }

            // LA BASE DE DATOS ADMITE TRES DECIMALES

            $cantidad = round($cantidad, 3);

            if ($cantidad <= 0) {

                responder(422, [
                    "ok" => false,
                    "mensaje" => "La cantidad indicada es demasiado pequeña."
                ]);
            }

            // CONSULTAR PRECIO Y UNIDAD ACTUAL DEL PRODUCTO

            $consultaProducto->execute([
                ":id" => $productoId
            ]);

            $producto = $consultaProducto->fetch();

            if (!$producto) {

                responder(404, [
                    "ok" => false,
                    "mensaje" => "Uno de los productos seleccionados no existe."
                ]);
            }

            // OBTENER PRECIO DESDE MYSQL
            // NO SE UTILIZA EL PRECIO ENVIADO POR ANDROID

            if (!is_numeric($producto["precio_venta"])) {

                responder(422, [
                    "ok" => false,
                    "mensaje" => "Uno de los productos no tiene un precio de venta válido."
                ]);
            }

            $precioUnitario = round(
                (float)$producto["precio_venta"],
                2
            );

            if ($precioUnitario < 0) {

                responder(422, [
                    "ok" => false,
                    "mensaje" => "El precio de un producto no es válido."
                ]);
            }

            // CALCULAR SUBTOTAL

            $subtotal = round(
                $precioUnitario * $cantidad,
                2
            );

            $subtotalGeneral = round(
                $subtotalGeneral + $subtotal,
                2
            );

            // GUARDAR INFORMACIÓN DEL DETALLE

            $detallesCotizacion[] = [
                "producto_id" => $productoId,
                "nombre_producto" => $producto["nombre"],
                "unidad_medida" => $producto["unidad_medida"],
                "precio_unitario" => number_format(
                    $precioUnitario,
                    2,
                    ".",
                    ""
                ),
                "cantidad" => number_format(
                    $cantidad,
                    3,
                    ".",
                    ""
                ),
                "subtotal" => number_format(
                    $subtotal,
                    2,
                    ".",
                    ""
                )
            ];

            $nombresProductos[] = $producto["nombre"];
        }

        // =====================================
        // VALIDAR SUBTOTAL
        // =====================================

        if (
            $subtotalGeneral < 0 ||
            $subtotalGeneral > 99999999.99
        ) {
            responder(422, [
                "ok" => false,
                "mensaje" => "El subtotal de la cotización no es válido."
            ]);
        }

        // =====================================
        // OBTENER PORCENTAJE DE DESCUENTO
        // =====================================

        $descuentoTexto = trim(
            str_replace(
                ",",
                ".",
                (string)($datos["descuento_porcentaje"] ?? "0")
            )
        );

        if (
            !is_numeric($descuentoTexto) ||
            !is_finite((float)$descuentoTexto)
        ) {
            responder(422, [
                "ok" => false,
                "mensaje" => "El porcentaje de descuento no es válido."
            ]);
        }

        $descuentoPorcentaje = round(
            (float)$descuentoTexto,
            2
        );

        if (
            $descuentoPorcentaje < 0 ||
            $descuentoPorcentaje > 100
        ) {
            responder(422, [
                "ok" => false,
                "mensaje" => "El descuento debe estar entre 0 y 100 por ciento."
            ]);
        }

        // =====================================
        // CALCULAR IMPORTE DEL DESCUENTO
        // =====================================

        $descuentoMonto = round(
            $subtotalGeneral * ($descuentoPorcentaje / 100),
            2
        );

        // =====================================
        // CALCULAR TOTAL FINAL
        // =====================================

        $total = round(
            $subtotalGeneral - $descuentoMonto,
            2
        );

        // =====================================
        // VALIDAR IMPORTES
        // =====================================

        if (
            $total < 0 ||
            $total > 99999999.99 ||
            $descuentoMonto > 99999999.99
        ) {
            responder(422, [
                "ok" => false,
                "mensaje" => "Los importes de la cotización no son válidos."
            ]);
        }

        // =====================================
        // PREPARAR IMPORTES PARA MYSQL
        // =====================================

        $subtotalBD = number_format(
            $subtotalGeneral,
            2,
            ".",
            ""
        );

        $descuentoPorcentajeBD = number_format(
            $descuentoPorcentaje,
            2,
            ".",
            ""
        );

        $descuentoMontoBD = number_format(
            $descuentoMonto,
            2,
            ".",
            ""
        );

        $totalBD = number_format(
            $total,
            2,
            ".",
            ""
        );

        // =====================================
        // DESCRIPCIÓN DE LA COTIZACIÓN
        // =====================================

        $descripcion = trim(
            $datos["descripcion"] ?? ""
        );

        if ($descripcion === "") {

            $descripcion = "Productos: " .
                implode(", ", $nombresProductos);
        }

        // =====================================
        // GUARDAR COTIZACIÓN Y DETALLES
        // =====================================

        $pdo->beginTransaction();

        // INSERTAR COTIZACIÓN PRINCIPAL

        $insertarCotizacion = $pdo->prepare("
            INSERT INTO cotizaciones (
                cliente_id,
                total,
                subtotal,
                descuento_porcentaje,
                descuento_monto,
                descripcion,
                monto,
                usuario_id
            )
            VALUES (
                :cliente_id,
                :total,
                :subtotal,
                :descuento_porcentaje,
                :descuento_monto,
                :descripcion,
                :monto,
                :usuario_id
            )
        ");

        $insertarCotizacion->execute([
            ":cliente_id" => $clienteId,
            ":total" => $totalBD,
            ":subtotal" => $subtotalBD,
            ":descuento_porcentaje" => $descuentoPorcentajeBD,
            ":descuento_monto" => $descuentoMontoBD,
            ":descripcion" => $descripcion,
            ":monto" => $totalBD,
            ":usuario_id" => $usuarioId
        ]);

        $cotizacionId = $pdo->lastInsertId();

        // PREPARAR INSERTADO DE PRODUCTOS

        $insertarDetalle = $pdo->prepare("
            INSERT INTO cotizacion_detalles (
                cotizacion_id,
                producto_id,
                nombre_producto,
                unidad_medida,
                precio_unitario,
                cantidad,
                subtotal
            )
            VALUES (
                :cotizacion_id,
                :producto_id,
                :nombre_producto,
                :unidad_medida,
                :precio_unitario,
                :cantidad,
                :subtotal
            )
        ");

        // INSERTAR CADA PRODUCTO

        foreach ($detallesCotizacion as $detalle) {

            $insertarDetalle->execute([
                ":cotizacion_id" => $cotizacionId,
                ":producto_id" => $detalle["producto_id"],
                ":nombre_producto" => $detalle["nombre_producto"],
                ":unidad_medida" => $detalle["unidad_medida"],
                ":precio_unitario" => $detalle["precio_unitario"],
                ":cantidad" => $detalle["cantidad"],
                ":subtotal" => $detalle["subtotal"]
            ]);
        }

        // CONFIRMAR TRANSACCIÓN

        $pdo->commit();

        responder(201, [
            "ok" => true,
            "mensaje" => "Cotización registrada correctamente.",
            "id" => $cotizacionId,
            "total" => $totalBD,
            "cantidad_productos" => count($detallesCotizacion)
        ]);
    }

    // =====================================
// ELIMINAR COTIZACIÓN
// =====================================

if ($metodo === "DELETE") {

    // RECUPERAR DATOS ENVIADOS POR ANDROID

    $datos = json_decode(file_get_contents("php://input"), true);

    $cotizacionId = filter_var(
        $datos["id"] ?? null,
        FILTER_VALIDATE_INT
    );

    if (!$cotizacionId || $cotizacionId <= 0) {

        responder(422, [
            "ok" => false,
            "mensaje" => "El identificador de la cotización no es válido."
        ]);
    }

    // INICIAR TRANSACCIÓN

    $pdo->beginTransaction();

    // COMPROBAR QUE LA COTIZACIÓN PERTENEZCA AL USUARIO

    $consulta = $pdo->prepare("
        SELECT id
        FROM cotizaciones
        WHERE id = :id
        AND usuario_id = :usuario_id
        LIMIT 1
        FOR UPDATE
    ");

    $consulta->execute([
        ":id" => $cotizacionId,
        ":usuario_id" => $usuarioId
    ]);

    $cotizacion = $consulta->fetch();

    if (!$cotizacion) {

        $pdo->rollBack();

        responder(404, [
            "ok" => false,
            "mensaje" => "La cotización no existe o no tienes permiso para eliminarla."
        ]);
    }

    // ELIMINAR PRODUCTOS ASOCIADOS

    $eliminarDetalles = $pdo->prepare("
        DELETE FROM cotizacion_detalles
        WHERE cotizacion_id = :cotizacion_id
    ");

    $eliminarDetalles->execute([
        ":cotizacion_id" => $cotizacionId
    ]);

    // ELIMINAR COTIZACIÓN

    $eliminarCotizacion = $pdo->prepare("
        DELETE FROM cotizaciones
        WHERE id = :id
        AND usuario_id = :usuario_id
    ");

    $eliminarCotizacion->execute([
        ":id" => $cotizacionId,
        ":usuario_id" => $usuarioId
    ]);

    // CONFIRMAR ELIMINACIÓN

    $pdo->commit();

    responder(200, [
        "ok" => true,
        "mensaje" => "La cotización fue eliminada correctamente.",
        "id" => $cotizacionId
    ]);
}



    // =====================================
    // MÉTODO NO PERMITIDO
    // =====================================

    responder(405, [
        "ok" => false,
        "mensaje" => "Método no permitido."
    ]);

} catch (PDOException $e) {

    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }

    error_log($e->getMessage());

    responder(500, [
        "ok" => false,
        "mensaje" => "Error al procesar la cotización."
    ]);
}
