<?php

header("Content-Type: application/json; charset=UTF-8");

require_once "db.php";

function responder($codigo, $datos) {
    http_response_code($codigo);
    echo json_encode($datos, JSON_UNESCAPED_UNICODE);
    exit;
}

// OBTENER TOKEN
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

// VALIDAR TOKEN
if (!preg_match('/Bearer\s+([a-f0-9]{64})/i', $autorizacion, $coincidencias)) {
    responder(401, [
        "ok" => false,
        "mensaje" => "No se proporcionó un token válido."
    ]);
}

$tokenHash = hash("sha256", $coincidencias[1]);

try {

    // COMPROBAR SESIÓN ACTIVA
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

    // CONSULTAR CLIENTES
    if ($metodo === "GET") {

        $consulta = $pdo->query("
            SELECT id, nombre, correo, telefono
            FROM clientes
            ORDER BY nombre ASC
        ");

        responder(200, [
            "ok" => true,
            "mensaje" => "Clientes consultados correctamente.",
            "clientes" => $consulta->fetchAll()
        ]);
    }

    // REGISTRAR CLIENTE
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

        $nombre = trim($datos["nombre"] ?? "");
        $correo = trim($datos["correo"] ?? "");
        $telefono = trim($datos["telefono"] ?? "");

        if ($nombre === "") {
            responder(422, [
                "ok" => false,
                "mensaje" => "El nombre del cliente es obligatorio."
            ]);
        }

        if ($correo !== "" &&
            !filter_var($correo, FILTER_VALIDATE_EMAIL)) {

            responder(422, [
                "ok" => false,
                "mensaje" => "El correo electrónico no es válido."
            ]);
        }

        $insertar = $pdo->prepare("
            INSERT INTO clientes (nombre, correo, telefono)
            VALUES (:nombre, :correo, :telefono)
        ");

        $insertar->execute([
            ":nombre" => $nombre,
            ":correo" => $correo,
            ":telefono" => $telefono
        ]);

        $id = $pdo->lastInsertId();

        responder(201, [
            "ok" => true,
            "mensaje" => "Cliente registrado correctamente.",
            "cliente" => [
                "id" => $id,
                "nombre" => $nombre,
                "correo" => $correo,
                "telefono" => $telefono
            ]
        ]);
    }

    responder(405, [
        "ok" => false,
        "mensaje" => "Método no permitido."
    ]);

} catch (PDOException $e) {

    error_log($e->getMessage());

    responder(500, [
        "ok" => false,
        "mensaje" => "Error al procesar la información de los clientes."
    ]);

}