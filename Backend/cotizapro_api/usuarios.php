<?php

header("Content-Type: application/json; charset=UTF-8");

require_once "db.php";

// =====================================
// RESPONDER JSON
// =====================================

function responder($codigo, $datos) {

    http_response_code($codigo);

    echo json_encode(
        $datos,
        JSON_UNESCAPED_UNICODE
    );

    exit;
}

// =====================================
// RECUPERAR TOKEN
// =====================================

$autorizacion =
    $_SERVER["HTTP_AUTHORIZATION"]
    ?? $_SERVER["REDIRECT_HTTP_AUTHORIZATION"]
    ?? "";

if (
    empty($autorizacion) &&
    function_exists("getallheaders")
) {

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

if (
    !preg_match(
        '/Bearer\s+([a-f0-9]{64})/i',
        $autorizacion,
        $coincidencias
    )
) {

    responder(401, [
        "ok" => false,
        "mensaje" => "No se proporcionó un token válido."
    ]);
}

$tokenHash = hash(
    "sha256",
    $coincidencias[1]
);

try {

    // =====================================
    // COMPROBAR SESIÓN Y TIPO DE USUARIO
    // =====================================

    $consultaSesion = $pdo->prepare("
        SELECT
            u.id,
            u.tipo_usuario

        FROM sesiones s

        INNER JOIN usuarios u
            ON u.id = s.usuario_id

        WHERE s.token_hash = :token_hash
        AND s.revocado_en IS NULL
        AND s.expira_en > NOW()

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

    // =====================================
    // COMPROBAR PERMISOS DE ADMINISTRADOR
    // =====================================

    if (
        strtolower(trim($sesion["tipo_usuario"])) !== "admin"
    ) {

        responder(403, [
            "ok" => false,
            "mensaje" => "No tienes permiso para registrar usuarios."
        ]);
    }

    // =====================================
    // VALIDAR MÉTODO
    // =====================================

    if ($_SERVER["REQUEST_METHOD"] !== "POST") {

        responder(405, [
            "ok" => false,
            "mensaje" => "Método no permitido."
        ]);
    }

    // =====================================
    // RECUPERAR DATOS
    // =====================================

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

    $nombreCompleto = trim(
        $datos["nombre_completo"] ?? ""
    );

    $usuario = trim(
        $datos["usuario"] ?? ""
    );

    $contrasena = $datos["contrasena"] ?? "";

    // =====================================
    // VALIDAR NOMBRE
    // =====================================

    if ($nombreCompleto === "") {

        responder(422, [
            "ok" => false,
            "mensaje" => "El nombre completo es obligatorio."
        ]);
    }

    // =====================================
    // VALIDAR NOMBRE DE USUARIO
    // =====================================

    if (
        !preg_match(
            '/^[a-zA-Z0-9._-]{3,40}$/',
            $usuario
        )
    ) {

        responder(422, [
            "ok" => false,
            "mensaje" => "El nombre de usuario debe tener entre 3 y 40 caracteres. Utiliza letras, números, puntos, guiones o guiones bajos."
        ]);
    }

    // =====================================
    // VALIDAR CONTRASEÑA
    // =====================================

    if (
        !is_string($contrasena) ||
        strlen($contrasena) < 8
    ) {

        responder(422, [
            "ok" => false,
            "mensaje" => "La contraseña debe tener al menos 8 caracteres."
        ]);
    }

    if (strlen($contrasena) > 4096) {

        responder(422, [
            "ok" => false,
            "mensaje" => "La contraseña es demasiado larga."
        ]);
    }

    // =====================================
    // COMPROBAR USUARIO REPETIDO
    // =====================================

    $comprobar = $pdo->prepare("
        SELECT id
        FROM usuarios
        WHERE usuario = :usuario
        LIMIT 1
    ");

    $comprobar->execute([
        ":usuario" => $usuario
    ]);

    if ($comprobar->fetch()) {

        responder(409, [
            "ok" => false,
            "mensaje" => "Ese nombre de usuario ya está registrado."
        ]);
    }

    // =====================================
    // PROTEGER CONTRASEÑA
    // =====================================

    $hashContrasena = password_hash(
        $contrasena,
        PASSWORD_DEFAULT
    );

    if ($hashContrasena === false) {

        responder(500, [
            "ok" => false,
            "mensaje" => "No fue posible proteger la contraseña."
        ]);
    }

    // =====================================
    // REGISTRAR NUEVO USUARIO
    // =====================================

    $insertar = $pdo->prepare("
    INSERT INTO usuarios (
        nombre_completo,
        usuario,
        contrasena,
        tipo_usuario
    )
    VALUES (
        :nombre_completo,
        :usuario,
        :contrasena,
        'empleado'
    )
");

    $insertar->execute([
        ":nombre_completo" => $nombreCompleto,
        ":usuario" => $usuario,
        ":contrasena" => $hashContrasena
    ]);

    responder(201, [
        "ok" => true,
        "mensaje" => "Usuario registrado correctamente.",
        "id" => $pdo->lastInsertId(),
        "tipo_usuario" => "empleado"
    ]);

} catch (PDOException $e) {

    error_log($e->getMessage());

    // ERROR POR DUPLICIDAD

    if ($e->getCode() === "23000") {

        responder(409, [
            "ok" => false,
            "mensaje" => "El nombre de usuario ya existe o hay un conflicto con los datos."
        ]);
    }

    responder(500, [
        "ok" => false,
        "mensaje" => "Error al registrar el usuario."
    ]);
}