<?php

header("Content-Type: application/json; charset=UTF-8");

require_once "db.php";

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
// VALIDAR FORMATO DEL TOKEN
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
    // COMPROBAR QUE LA SESIÓN ESTÉ ACTIVA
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

    if (!$consultaSesion->fetch()) {
        responder(401, [
            "ok" => false,
            "mensaje" => "La sesión ha expirado o no es válida."
        ]);
    }

    $metodo = $_SERVER["REQUEST_METHOD"];

    // =====================================
    // UNIDADES DE MEDIDA PERMITIDAS
    // =====================================

    $unidadesPermitidas = [
        "pza",
        "cm",
        "m",
        "m²",
        "ml",
        "m³",
        "kg",
        "L"
    ];

    // =====================================
    // CONSULTAR PRODUCTOS
    // =====================================

    if ($metodo === "GET") {

        $consulta = $pdo->query("
            SELECT
                id,
                nombre,
                descripcion,
                precio,
                medidas,
                unidad_medida,
                porcentaje,
                precio_venta
            FROM productos
            ORDER BY nombre ASC
        ");

        responder(200, [
            "ok" => true,
            "mensaje" => "Productos consultados correctamente.",
            "productos" => $consulta->fetchAll()
        ]);
    }

    // =====================================
    // RECIBIR DATOS PARA REGISTRAR O EDITAR
    // =====================================

    if ($metodo === "POST" || $metodo === "PUT") {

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

        $nombre = trim($datos["nombre"] ?? "");
        $descripcion = trim($datos["descripcion"] ?? "");
        $precio = trim((string)($datos["precio"] ?? ""));
        $medidas = trim($datos["medidas"] ?? "");
        $porcentaje = trim((string)($datos["porcentaje"] ?? ""));

        // =====================================
        // VALIDAR IDENTIFICADOR EN ACTUALIZACIÓN
        // =====================================

        $id = null;

        if ($metodo === "PUT") {

            $id = filter_var(
                $datos["id"] ?? null,
                FILTER_VALIDATE_INT
            );

            if (!$id || $id <= 0) {
                responder(422, [
                    "ok" => false,
                    "mensaje" => "El identificador del producto no es válido."
                ]);
            }
        }

        // =====================================
        // OBTENER Y VALIDAR UNIDAD DE MEDIDA
        // =====================================

        $unidadMedida = null;

        if (array_key_exists("unidad_medida", $datos)) {
            $unidadMedida = trim((string)$datos["unidad_medida"]);
        }

        // Si es un producto nuevo y no se envía
        // la unidad, se utilizará pieza por defecto.

        if ($metodo === "POST" && $unidadMedida === null) {
            $unidadMedida = "pza";
        }

        if (
            $unidadMedida !== null &&
            !in_array($unidadMedida, $unidadesPermitidas, true)
        ) {
            responder(422, [
                "ok" => false,
                "mensaje" => "La unidad de medida seleccionada no es válida."
            ]);
        }

        // =====================================
        // VALIDAR NOMBRE
        // =====================================

        if ($nombre === "") {
            responder(422, [
                "ok" => false,
                "mensaje" => "El nombre del producto es obligatorio."
            ]);
        }

        // =====================================
        // VALIDAR PRECIO
        // =====================================

        if (!is_numeric($precio) || (float)$precio < 0) {
            responder(422, [
                "ok" => false,
                "mensaje" => "El precio debe ser un número válido."
            ]);
        }

        // =====================================
        // VALIDAR PORCENTAJE
        // =====================================

        if (!is_numeric($porcentaje) || (float)$porcentaje < 0) {
            responder(422, [
                "ok" => false,
                "mensaje" => "El porcentaje debe ser un número válido."
            ]);
        }

        // =====================================
        // CALCULAR AUTOMÁTICAMENTE EL PRECIO DE VENTA
        // =====================================

        $precioVenta = number_format(
            (float)$precio * (1 + ((float)$porcentaje / 100)),
            2,
            '.',
            ''
        );

        // =====================================
        // REGISTRAR PRODUCTO
        // =====================================

        if ($metodo === "POST") {

            $consulta = $pdo->prepare("
                INSERT INTO productos (
                    nombre,
                    descripcion,
                    precio,
                    medidas,
                    unidad_medida,
                    porcentaje,
                    precio_venta
                )
                VALUES (
                    :nombre,
                    :descripcion,
                    :precio,
                    :medidas,
                    :unidad_medida,
                    :porcentaje,
                    :precio_venta
                )
            ");

            $consulta->execute([
                ":nombre" => $nombre,
                ":descripcion" => $descripcion,
                ":precio" => $precio,
                ":medidas" => $medidas,
                ":unidad_medida" => $unidadMedida,
                ":porcentaje" => $porcentaje,
                ":precio_venta" => $precioVenta
            ]);

            responder(201, [
                "ok" => true,
                "mensaje" => "Producto registrado correctamente.",
                "id" => $pdo->lastInsertId()
            ]);
        }

        // =====================================
        // ACTUALIZAR PRODUCTO
        // =====================================

        if ($metodo === "PUT") {

            $consulta = $pdo->prepare("
                UPDATE productos
                SET
                    nombre = :nombre,
                    descripcion = :descripcion,
                    precio = :precio,
                    medidas = :medidas,
                    unidad_medida = COALESCE(:unidad_medida, unidad_medida),
                    porcentaje = :porcentaje,
                    precio_venta = :precio_venta
                WHERE id = :id
            ");

            $consulta->execute([
                ":nombre" => $nombre,
                ":descripcion" => $descripcion,
                ":precio" => $precio,
                ":medidas" => $medidas,
                ":unidad_medida" => $unidadMedida,
                ":porcentaje" => $porcentaje,
                ":precio_venta" => $precioVenta,
                ":id" => $id
            ]);

            // COMPROBAR QUE EL PRODUCTO EXISTA

            if ($consulta->rowCount() === 0) {

                $comprobar = $pdo->prepare("
                    SELECT id
                    FROM productos
                    WHERE id = :id
                    LIMIT 1
                ");

                $comprobar->execute([
                    ":id" => $id
                ]);

                if (!$comprobar->fetch()) {
                    responder(404, [
                        "ok" => false,
                        "mensaje" => "El producto no existe."
                    ]);
                }
            }

            responder(200, [
                "ok" => true,
                "mensaje" => "Producto actualizado correctamente."
            ]);
        }
    }

    // =====================================
    // MÉTODO NO PERMITIDO
    // =====================================

    responder(405, [
        "ok" => false,
        "mensaje" => "Método no permitido."
    ]);

} catch (PDOException $e) {

    error_log($e->getMessage());

    responder(500, [
        "ok" => false,
        "mensaje" => "Error al procesar la información de los productos."
    ]);
}