-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Servidor: 127.0.0.1
-- Tiempo de generación: 06-12-2026 a las 03:21:46
-- Versión del servidor: 10.4.32-MariaDB
-- Versión de PHP: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Base de datos: `cotizador_web`
--

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `clientes`
--

CREATE TABLE `clientes` (
  `id` int(11) NOT NULL,
  `nombre` varchar(100) NOT NULL,
  `correo` varchar(100) DEFAULT NULL,
  `telefono` varchar(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `clientes`
--

INSERT INTO `clientes` (`id`, `nombre`, `correo`, `telefono`) VALUES
(1, 'edgar', 'edgar.garcia@gmail.com', '9381278492'),
(2, 'bety', 'beatriz@gmail.com', '9381424495'),
(4, 'jannia shiray', 'ejemplo@gmail.com', '9381130148'),
(5, 'maria castro', 'maria@gmail.com', '93812300741'),
(6, 'yerick', 'yerick@gmail.com', '123'),
(7, 'Yazmin', 'Yazmin@gmail.com', '938456145'),
(8, 'Angel', 'angel03@hotmail.com', '9381130148');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `cotizaciones`
--

CREATE TABLE `cotizaciones` (
  `id` int(11) NOT NULL,
  `cliente_id` int(11) NOT NULL,
  `fecha` datetime DEFAULT current_timestamp(),
  `total` decimal(10,2) NOT NULL,
  `subtotal` decimal(10,2) NOT NULL DEFAULT 0.00,
  `descuento_porcentaje` decimal(5,2) NOT NULL DEFAULT 0.00,
  `descuento_monto` decimal(10,2) NOT NULL DEFAULT 0.00,
  `descripcion` text NOT NULL,
  `monto` decimal(10,2) NOT NULL,
  `medidas` varchar(100) DEFAULT NULL,
  `porcentaje` decimal(5,2) DEFAULT NULL,
  `precio_venta` decimal(10,2) DEFAULT NULL,
  `cantidad` int(11) DEFAULT NULL,
  `usuario_id` int(11) DEFAULT NULL,
  `m2` float DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `cotizaciones`
--

INSERT INTO `cotizaciones` (`id`, `cliente_id`, `fecha`, `total`, `subtotal`, `descuento_porcentaje`, `descuento_monto`, `descripcion`, `monto`, `medidas`, `porcentaje`, `precio_venta`, `cantidad`, `usuario_id`, `m2`) VALUES
(5, 1, '2025-06-13 09:39:29', 0.00, 0.00, 0.00, 0.00, 'ventana', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(6, 1, '2025-06-13 09:42:44', 0.00, 0.00, 0.00, 0.00, 'ventana', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(7, 1, '2025-06-13 09:44:58', 0.00, 0.00, 0.00, 0.00, 'ventana', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(8, 1, '2025-06-13 09:56:41', 0.00, 0.00, 0.00, 0.00, 'ventana', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(9, 1, '2025-06-13 10:11:34', 0.00, 0.00, 0.00, 0.00, 'ventana', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(10, 1, '2025-06-13 10:19:23', 0.00, 0.00, 0.00, 0.00, 'ventana', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(11, 1, '2025-06-13 10:20:03', 0.00, 0.00, 0.00, 0.00, 'puerta', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(12, 1, '2025-06-13 10:31:51', 0.00, 0.00, 0.00, 0.00, 'ventana', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(13, 1, '2025-06-13 10:52:50', 0.00, 0.00, 0.00, 0.00, 'ventana', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(14, 1, '2025-06-13 11:26:02', 0.00, 0.00, 0.00, 0.00, 'espejo', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(15, 1, '2025-06-13 12:01:04', 0.00, 0.00, 0.00, 0.00, 'espejo', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(16, 1, '2025-06-13 13:05:22', 0.00, 0.00, 0.00, 0.00, 'pelicula', 320.00, '1.60 x1.90', 60.00, 200.00, 1, NULL, NULL),
(17, 1, '2025-06-13 16:26:23', 0.00, 0.00, 0.00, 0.00, 'barandal', 320.00, '1.60 x1.90', 60.00, 200.00, 1, 7, NULL),
(23, 1, '2025-06-24 22:38:27', 0.00, 0.00, 0.00, 0.00, 'puerta doble corrediza', 9600.00, NULL, NULL, NULL, NULL, 6, 2.88),
(30, 1, '2025-06-24 16:19:56', 0.00, 0.00, 0.00, 0.00, 'cancel de baÃ±o', 19800.00, NULL, NULL, NULL, NULL, 6, 14),
(34, 1, '2025-07-02 10:22:53', 0.00, 0.00, 0.00, 0.00, 'SUMINISTRO E INSTALACION DE VENTANA DE PROYECCION CON ALUMINIO DE 2\" EN COLOR NEGRO CON MEDIDAS DE 38.5 DE ANCHO POR 1.285 DE ALTO, HERRAJE DE ACERO INOXIDABLE, TODO PARA SU PERFECTA INSTALACIÃ“N ', 2453.78, NULL, NULL, NULL, NULL, 8, 49),
(36, 4, '2026-08-11 13:12:29', 0.00, 0.00, 0.00, 0.00, 'aluminipo', 1113.60, NULL, NULL, NULL, NULL, 11, 20),
(37, 5, '2026-08-12 11:58:45', 0.00, 0.00, 0.00, 0.00, 'Tablaroca', 2784.00, NULL, NULL, NULL, NULL, 13, 50),
(38, 6, '2026-08-12 12:10:02', 0.00, 0.00, 0.00, 0.00, 'barra de acero', 1500.00, NULL, NULL, NULL, NULL, 13, 20),
(39, 7, '2026-08-12 12:42:31', 0.00, 0.00, 0.00, 0.00, 'tabla roca ', 1113.60, NULL, NULL, NULL, NULL, 10, 68),
(40, 5, '2026-08-12 12:50:48', 0.00, 0.00, 0.00, 0.00, 'alumino', 4751.36, NULL, NULL, NULL, NULL, 10, 70),
(41, 1, '2026-08-12 12:57:21', 0.00, 0.00, 0.00, 0.00, 'Tablaroca', 928.00, NULL, NULL, NULL, NULL, 10, 469),
(42, 5, '2026-08-17 12:36:30', 0.00, 0.00, 0.00, 0.00, 'aluminio con un cerco A\r\n', 2227.20, NULL, NULL, NULL, NULL, 11, 6),
(43, 2, '2026-08-17 12:57:38', 0.00, 0.00, 0.00, 0.00, 'puerta', 8658.24, NULL, NULL, NULL, NULL, 11, 45),
(44, 6, '2026-08-19 10:46:20', 0.00, 0.00, 0.00, 0.00, '1 puerta de madera', 928.00, NULL, NULL, NULL, NULL, 11, 1),
(45, 7, '2026-08-19 10:48:59', 0.00, 0.00, 0.00, 0.00, 'una ventaana', 2383.10, NULL, NULL, NULL, NULL, 11, 80),
(46, 2, '2026-08-19 10:52:15', 0.00, 0.00, 0.00, 0.00, 'escritorio gamers', 9280.00, NULL, NULL, NULL, NULL, 11, 4),
(48, 2, '2026-08-19 11:07:32', 0.00, 0.00, 0.00, 0.00, 'tubo de PVC', 1856.00, NULL, NULL, NULL, NULL, 11, 25),
(50, 4, '2026-08-19 12:16:23', 0.00, 0.00, 0.00, 0.00, 'PUERTA ', 1419.84, NULL, NULL, NULL, NULL, 11, 89),
(51, 1, '2026-08-19 13:05:31', 0.00, 0.00, 0.00, 0.00, 'Ventana', 848.19, NULL, NULL, NULL, NULL, 11, 45),
(52, 1, '2026-08-19 13:22:34', 0.00, 0.00, 0.00, 0.00, 'una ventana ', 1772.48, NULL, NULL, NULL, NULL, 11, 45),
(56, 1, '2026-12-02 17:52:14', 0.00, 0.00, 0.00, 0.00, 'laminas', 14.85, NULL, NULL, NULL, NULL, 11, 3),
(57, 8, '2026-12-05 02:10:49', 3060.00, 3400.00, 10.00, 340.00, 'Productos: Piso porcelatano, Varilla de hierro', 3060.00, NULL, NULL, NULL, NULL, 11, NULL),
(60, 8, '2026-12-05 12:42:19', 7360.00, 9200.00, 20.00, 1840.00, 'Productos: Varilla de hierro, Piso porcelatano', 7360.00, NULL, NULL, NULL, NULL, 11, NULL),
(61, 8, '2026-12-05 17:26:39', 176.40, 180.00, 2.00, 3.60, 'Productos: IMAN', 176.40, NULL, NULL, NULL, NULL, 11, NULL),
(62, 8, '2026-12-05 18:17:21', 1960.00, 1960.00, 0.00, 0.00, 'Productos: Piso porcelatano, Varilla de hierro', 1960.00, NULL, NULL, NULL, NULL, 11, NULL),
(63, 8, '2026-12-05 18:19:46', 7700.00, 7700.00, 0.00, 0.00, 'Productos: Piso porcelatano, tabla de madera', 7700.00, NULL, NULL, NULL, NULL, 11, NULL);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `cotizacion_detalles`
--

CREATE TABLE `cotizacion_detalles` (
  `id` int(11) NOT NULL,
  `cotizacion_id` int(11) NOT NULL,
  `producto_id` int(11) NOT NULL,
  `nombre_producto` varchar(150) NOT NULL DEFAULT '',
  `unidad_medida` varchar(20) NOT NULL DEFAULT 'pza',
  `precio_unitario` decimal(12,2) NOT NULL DEFAULT 0.00,
  `cantidad` decimal(12,3) NOT NULL,
  `subtotal` decimal(12,2) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `cotizacion_detalles`
--

INSERT INTO `cotizacion_detalles` (`id`, `cotizacion_id`, `producto_id`, `nombre_producto`, `unidad_medida`, `precio_unitario`, `cantidad`, `subtotal`) VALUES
(1, 57, 10, 'Piso porcelatano', 'cm', 200.00, 5.000, 1000.00),
(2, 57, 7, 'Varilla de hierro', 'pza', 240.00, 10.000, 2400.00),
(5, 60, 7, 'Varilla de hierro', 'pza', 240.00, 30.000, 7200.00),
(6, 60, 10, 'Piso porcelatano', 'cm', 200.00, 10.000, 2000.00),
(7, 61, 4, 'IMAN', 'pza', 90.00, 2.000, 180.00),
(8, 62, 10, 'Piso porcelatano', 'cm', 200.00, 5.000, 1000.00),
(9, 62, 7, 'Varilla de hierro', 'pza', 240.00, 4.000, 960.00),
(10, 63, 10, 'Piso porcelatano', 'cm', 200.00, 4.000, 800.00),
(11, 63, 6, 'tabla de madera', 'pza', 690.00, 10.000, 6900.00);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `productos`
--

CREATE TABLE `productos` (
  `id` int(11) NOT NULL,
  `nombre` varchar(100) NOT NULL,
  `descripcion` text DEFAULT NULL,
  `precio` decimal(10,2) NOT NULL,
  `medidas` varchar(100) DEFAULT NULL,
  `unidad_medida` varchar(20) NOT NULL DEFAULT 'pza',
  `porcentaje` decimal(5,2) DEFAULT NULL,
  `precio_venta` decimal(10,2) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `productos`
--

INSERT INTO `productos` (`id`, `nombre`, `descripcion`, `precio`, `medidas`, `unidad_medida`, `porcentaje`, `precio_venta`) VALUES
(4, 'IMAN', 'IMAN DE USO INDUSTRIAL', 50.00, '1 CMM X 1 CMM', 'pza', 80.00, 90.00),
(6, 'tabla de madera', 'tabla de madera de roble', 600.00, '1.80m*80m', 'pza', 15.00, 690.00),
(7, 'Varilla de hierro', 'Varilla de hierro corrugada', 200.00, '4*5m', 'pza', 20.00, 240.00),
(8, 'Laminas de aluminio', 'Laminas de aluminio Ternium', 207.00, '2.44 x 0.81m', 'pza', 20.00, 248.40),
(9, 'Arena', 'Arena', 250.00, '2M²', 'pza', 20.00, 300.00),
(10, 'Piso porcelatano', 'Piso porcelatano', 200.00, '60 x 60', 'cm', 0.00, 200.00);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `sesiones`
--

CREATE TABLE `sesiones` (
  `id` bigint(20) UNSIGNED NOT NULL,
  `usuario_id` int(11) NOT NULL,
  `token_hash` char(64) NOT NULL,
  `creado_en` datetime NOT NULL DEFAULT current_timestamp(),
  `expira_en` datetime NOT NULL,
  `revocado_en` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Volcado de datos para la tabla `sesiones`
--

INSERT INTO `sesiones` (`id`, `usuario_id`, `token_hash`, `creado_en`, `expira_en`, `revocado_en`) VALUES
(3, 11, 'ee05cee2e4281af03f598114afc82be69ef1c12cd6beaf70fc74a911864bc593', '2026-11-20 23:52:25', '2026-12-20 23:52:25', '2026-11-20 23:52:27'),
(4, 11, '8d8385aeb30df271a0a5a5fa41d000ded17fcf44cba1c88a2b218ea41fc7794e', '2026-11-20 23:52:38', '2026-12-20 23:52:38', '2026-11-20 23:52:40'),
(5, 11, '38a9a805e79c746777d0cadf5a134d3027423259854e326bce10a2aaa9270ab6', '2026-11-21 00:15:30', '2026-12-21 00:15:30', '2026-11-21 00:15:48'),
(6, 11, '765c369b05d6f3e0191f2d840bf0a1ccecc2faf3ce6b9531dd216c0a8b4c3793', '2026-11-21 00:16:31', '2026-12-21 00:16:31', '2026-11-21 00:16:37'),
(7, 11, 'efb70f4d56f64072911106b72bff51c9f9b5a520b09a9f6a31fd99fe4e5ef5ae', '2026-11-21 19:54:12', '2026-12-21 19:54:12', '2026-11-21 19:54:14'),
(8, 11, 'b72f6f0271aca6ea4af73c008e7dc4d9630d21d5d0637092e64a96825c730fea', '2026-11-21 19:56:00', '2026-12-21 19:56:00', '2026-11-21 19:56:33'),
(18, 11, 'fca6244ddd8af5750622603b909ab7783fbe2d2b0d39083b5e48de2f09da2537', '2026-12-01 10:09:03', '2026-12-31 10:09:03', '2026-12-01 10:09:06'),
(20, 11, 'c0ad8f169a195c691acf683bcddbd85c1499409a2bc86ddd680e39b26610d035', '2026-12-02 17:06:21', '2027-01-01 17:06:21', '2026-12-02 17:06:27'),
(23, 11, '17fdea4e27f67639c6ed942e68f984edc3a764884cde86bb1dcdc564b6c2d754', '2026-12-02 17:46:32', '2027-01-01 17:46:32', '2026-12-02 17:47:51'),
(27, 11, '6e8e61e3e52ae2f65cda0daccb47d70813574d526cf16e6744fe4f8a971ac611', '2026-12-02 18:55:02', '2027-01-01 18:55:02', '2026-12-02 18:55:14'),
(28, 11, '5692998c2c9bb443e6c54dde7100288a6cb5c843dee7e2dff4a49fccfa9c848b', '2026-12-02 18:55:22', '2027-01-01 18:55:22', '2026-12-02 18:55:31'),
(29, 11, '239bd3a26e263e81a18b98497f2c6098cebdd6c648c0178be9013e16ce436c03', '2026-12-02 18:55:59', '2027-01-01 18:55:59', '2026-12-02 19:00:53'),
(30, 11, '35cb30559d0ae130d958b7e360fdaa9b25531ddae7aa975acfd4dcdb4b27b31e', '2026-12-02 22:59:26', '2027-01-01 22:59:26', '2026-12-02 22:59:42'),
(31, 11, '8a12672620a3a4e47bf2d48eebc3f684399f7ac85491c0d6e89b14211b080e6f', '2026-12-02 22:59:54', '2027-01-01 22:59:54', '2026-12-02 23:00:57'),
(32, 11, '332af70e3bee1455e3c02d05ec47797df0ba69c6a77b356fb734a0d5d46750d6', '2026-12-02 23:01:11', '2027-01-01 23:01:11', '2026-12-02 23:01:53'),
(33, 11, '4c587d8fbcd0926a9747e4abde0484b8dbbc6807eb10e8cfd3a03a8db378f95e', '2026-12-02 23:05:25', '2027-01-01 23:05:25', '2026-12-02 23:09:16'),
(34, 11, '4f7e4c04a2a5d0fe1bfd708404fd46ed05a7500466e31949a9402f221e9ac2d5', '2026-12-02 23:16:44', '2027-01-01 23:16:44', '2026-12-02 23:16:50'),
(35, 11, '6c58476e921e19eecc329c263c30b6eed9f1c9be00348c36d640a20a4d8d9673', '2026-12-04 23:34:56', '2027-01-03 23:34:56', NULL),
(36, 11, 'd64bfe416a31cb6cee73b7f603c64783cc04fce8bb137f3f38609df0785611df', '2026-12-05 01:01:22', '2027-01-04 01:01:22', '2026-12-05 01:01:24'),
(37, 11, 'edda85312fa0e81a71b3607697e82ed841a3b20250c2409546b700d01ef5fe10', '2026-12-05 01:01:28', '2027-01-04 01:01:28', '2026-12-05 01:27:30'),
(38, 11, '249af2bb119d748ac6e4e13e1bd56c945cc36d7a3acdb514ca235e7b4b7298af', '2026-12-05 01:28:39', '2027-01-04 01:28:39', NULL),
(39, 11, 'fc7cc9564bbd283141ba7875eb16fe60076acdde463d2a538d7d2fbaaa898e89', '2026-12-05 01:29:59', '2027-01-04 01:29:59', '2026-12-05 01:30:04'),
(40, 11, '4576b3b54e2be89a44ee10f2260c6029612836b1605d20b1e1ee0c3449fb8b80', '2026-12-05 01:30:16', '2027-01-04 01:30:16', NULL),
(41, 11, '9f3e6bfaa5c0a071967a387ba2fb1d418fc0178015608e170bdc157b7c06b532', '2026-12-05 01:30:58', '2027-01-04 01:30:58', '2026-12-05 01:31:01'),
(42, 11, '2f3b2924e1c5ffb76e69346ab260f85e3404562837f61261033a142722df673a', '2026-12-05 01:32:08', '2027-01-04 01:32:08', NULL),
(43, 11, '3fa6278ca2f595b3de964c7597b30312b00027647c8a55cf3d211da32290cc68', '2026-12-05 01:32:22', '2027-01-04 01:32:22', '2026-12-05 01:32:49'),
(48, 11, '5cf0f8895923979087798790579972f6b0b12acacf361b4ccac4d1ce18f33d81', '2026-12-05 01:37:17', '2027-01-04 01:37:17', '2026-12-05 01:37:23'),
(49, 11, '2cf57a8f07d18b72c0cf64cd08c1944eb1aa651f8909559dd9f718e6d779f2bb', '2026-12-05 01:37:34', '2027-01-04 01:37:34', '2026-12-05 02:09:06'),
(50, 11, '320edb0939ed0b559d1af9292f48c5e4b9e42fbb566ed7040490b330a656574f', '2026-12-05 02:09:22', '2027-01-04 02:09:22', '2026-12-05 02:23:33'),
(52, 11, '694c64ecdc2a4e353c52fcaafa192dd837258ffb8ff5658707976c940c6e57e7', '2026-12-05 02:35:31', '2027-01-04 02:35:31', '2026-12-05 02:54:16'),
(53, 11, 'd1bc99269b0d2f238e9749a7b174f10121f4443618fa39be3892f29177082360', '2026-12-05 02:54:23', '2027-01-04 02:54:23', '2026-12-05 02:58:30'),
(54, 11, '4ed7c4f03fbbbc332c3e8985bc6b907d0da9e2b9c33f4c0f4f0a4366ead0237c', '2026-12-05 02:58:39', '2027-01-04 02:58:39', '2026-12-05 12:39:54'),
(55, 11, 'dcb3c62fcf73f89811d9633fc83105092c011ffb8be73209aa8b490197a7915c', '2026-12-05 12:41:11', '2027-01-04 12:41:11', '2026-12-05 17:18:34'),
(56, 11, 'aa5622430bdca9cce691c846c1a8b1aa6dd0e19182da329f7b2b122138c68e12', '2026-12-05 17:19:13', '2027-01-04 17:19:13', '2026-12-05 17:19:59'),
(57, 11, '06883dc624b0bf02988cf28e64cdd9d6a2af073cbaf492ede94198a2c0e99e2c', '2026-12-05 17:20:33', '2027-01-04 17:20:33', NULL);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `usuarios`
--

CREATE TABLE `usuarios` (
  `id` int(11) NOT NULL,
  `nombre_completo` varchar(100) NOT NULL,
  `usuario` varchar(50) NOT NULL,
  `contrasena` varchar(255) NOT NULL,
  `tipo_usuario` enum('admin','empleado') NOT NULL DEFAULT 'empleado'
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `usuarios`
--

INSERT INTO `usuarios` (`id`, `nombre_completo`, `usuario`, `contrasena`, `tipo_usuario`) VALUES
(6, 'Iris del Carmen Garcia Rodriguez', 'iris', '$2y$10$qEORSoJ.usWTDbkzIhviBuJlcOX/s4oeSC4u22fO8sjSQZdv8wDqy', ''),
(7, 'Consuelo Cruz may', 'consuelo', '$2y$10$KQcActAMVZEP6cmsMhzEOeYFH1JA7tvddFbHl2hqCdm39rhIAzgD6', ''),
(8, 'yuri potenciano', 'yuri', '$2y$10$to43fQKmXC8NbgX.MVklnuXYxvFXu5UuQQzyDJToDyws8FLMCJ68K', ''),
(9, 'mariloli hernandez', 'mariloli', '$2y$10$rFuYxebBX2LfsQwKU8vcf.fKaC34Jrp1boSjFZUci9pXQv.a0IDx.', ''),
(10, 'Emiliano', 'Emi', '$2y$10$hDH/L4eR.tV0iYSmMvWy0eCG1NWtUDkq02IAndzCJBIQ.a66G21S2', 'admin'),
(11, 'jannia shiray', 'jannia', '$2y$10$El7T2vusmyAgfaJvi.43MecL6rw/lv1WjMmVC5MW/Bc9M75/hqibW', ''),
(12, 'pancho francisco chucho pancracio', 'pepe', '$2y$10$/arE4tfZkV5tD7Imj1Zr8eEnr88RXiI3RO8V8YU9JUxGUSXKKW0im', 'admin'),
(13, 'maria', 'maria', '$2y$10$eE/1vBQNVVehmZEsJN/P6.5239zouz7WVOf6tJBlSyQiRrhnkIafS', ''),
(14, 'Jorge', 'Demem', '$2y$10$Yv/COoE0JYhBMMty.YJ3MOAnjHMAa3s8URAOc5hAX1m9bJMS9ZgOm', 'admin'),
(15, 'Murillo', 'Murillo', '$2y$10$AJ/GpExDVYfcvFFWyXJJwObckHiheYZ5Md9lC0lCyEjVo61Eak/K6', 'admin');

--
-- Índices para tablas volcadas
--

--
-- Indices de la tabla `clientes`
--
ALTER TABLE `clientes`
  ADD PRIMARY KEY (`id`);

--
-- Indices de la tabla `cotizaciones`
--
ALTER TABLE `cotizaciones`
  ADD PRIMARY KEY (`id`),
  ADD KEY `cliente_id` (`cliente_id`),
  ADD KEY `usuario_id` (`usuario_id`);

--
-- Indices de la tabla `cotizacion_detalles`
--
ALTER TABLE `cotizacion_detalles`
  ADD PRIMARY KEY (`id`),
  ADD KEY `cotizacion_id` (`cotizacion_id`),
  ADD KEY `producto_id` (`producto_id`);

--
-- Indices de la tabla `productos`
--
ALTER TABLE `productos`
  ADD PRIMARY KEY (`id`);

--
-- Indices de la tabla `sesiones`
--
ALTER TABLE `sesiones`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_token_hash` (`token_hash`),
  ADD KEY `idx_usuario_id` (`usuario_id`),
  ADD KEY `idx_expira_en` (`expira_en`);

--
-- Indices de la tabla `usuarios`
--
ALTER TABLE `usuarios`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `usuario` (`usuario`);

--
-- AUTO_INCREMENT de las tablas volcadas
--

--
-- AUTO_INCREMENT de la tabla `clientes`
--
ALTER TABLE `clientes`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=9;

--
-- AUTO_INCREMENT de la tabla `cotizaciones`
--
ALTER TABLE `cotizaciones`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=64;

--
-- AUTO_INCREMENT de la tabla `cotizacion_detalles`
--
ALTER TABLE `cotizacion_detalles`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=12;

--
-- AUTO_INCREMENT de la tabla `productos`
--
ALTER TABLE `productos`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=11;

--
-- AUTO_INCREMENT de la tabla `sesiones`
--
ALTER TABLE `sesiones`
  MODIFY `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=58;

--
-- AUTO_INCREMENT de la tabla `usuarios`
--
ALTER TABLE `usuarios`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=16;

--
-- Restricciones para tablas volcadas
--

--
-- Filtros para la tabla `cotizaciones`
--
ALTER TABLE `cotizaciones`
  ADD CONSTRAINT `cotizaciones_ibfk_1` FOREIGN KEY (`cliente_id`) REFERENCES `clientes` (`id`),
  ADD CONSTRAINT `cotizaciones_ibfk_2` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`);

--
-- Filtros para la tabla `cotizacion_detalles`
--
ALTER TABLE `cotizacion_detalles`
  ADD CONSTRAINT `cotizacion_detalles_ibfk_1` FOREIGN KEY (`cotizacion_id`) REFERENCES `cotizaciones` (`id`),
  ADD CONSTRAINT `cotizacion_detalles_ibfk_2` FOREIGN KEY (`producto_id`) REFERENCES `productos` (`id`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
