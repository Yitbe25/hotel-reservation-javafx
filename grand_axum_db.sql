-- phpMyAdmin SQL Dump
-- version 4.9.0.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 26, 2026 at 09:12 AM
-- Server version: 10.3.16-MariaDB
-- PHP Version: 7.3.6

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
SET AUTOCOMMIT = 0;
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `grand_axum_db`
--

-- --------------------------------------------------------

--
-- Table structure for table `activity_logs`
--

CREATE TABLE `activity_logs` (
  `id` int(11) NOT NULL,
  `actor` varchar(100) NOT NULL,
  `role` varchar(40) NOT NULL,
  `action` varchar(60) NOT NULL,
  `details` varchar(255) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

--
-- Dumping data for table `activity_logs`
--

INSERT INTO `activity_logs` (`id`, `actor`, `role`, `action`, `details`, `created_at`) VALUES
(33, 'reception', 'RECEPTION', 'LOGIN', 'Signed into RECEPTION portal.', '2026-12-24 08:22:18'),
(34, 'reception', 'RECEPTION', 'HOUSEKEEPING', 'Marked Room 202 as Clean', '2026-12-24 08:23:08'),
(35, 'reception', 'RECEPTION', 'LOGOUT', 'Signed out of portal.', '2026-12-24 08:23:33'),
(36, 'manager', 'MANAGER', 'LOGIN', 'Signed into MANAGER portal.', '2026-12-24 08:23:49'),
(37, 'manager', 'MANAGER', 'LOGOUT', 'Signed out of portal.', '2026-12-24 08:30:06'),
(38, 'admin', 'RECEPTION', 'LOGIN', 'Signed into RECEPTION portal.', '2026-12-24 08:30:17'),
(39, 'admin', 'RECEPTION', 'LOGIN', 'Signed into RECEPTION portal.', '2026-12-24 08:31:33'),
(40, 'manager', 'MANAGER', 'LOGIN', 'Signed into MANAGER portal.', '2026-12-24 11:49:38'),
(41, 'manager', 'MANAGER', 'BOOK_ROOM', 'Booked Room 303 for Delina brhane (10 nights, 35,000 ETB)', '2026-12-24 11:50:41'),
(42, 'manager', 'MANAGER', 'CHECK_OUT', 'Checked out Delina brhane from Room 303 (set to Dirty)', '2026-12-24 11:51:57'),
(43, 'manager', 'MANAGER', 'LOGOUT', 'Signed out of portal.', '2026-12-24 11:56:51'),
(44, 'admin', 'RECEPTION', 'LOGIN', 'Signed into RECEPTION portal.', '2026-12-24 13:37:50'),
(45, 'admin', 'RECEPTION', 'LOGOUT', 'Signed out of portal.', '2026-12-24 13:40:34'),
(46, 'manager', 'MANAGER', 'LOGIN', 'Signed into MANAGER portal.', '2026-12-24 13:40:50'),
(47, 'manager', 'MANAGER', 'LOGOUT', 'Signed out of portal.', '2026-12-24 13:42:04'),
(48, 'admin', 'RECEPTION', 'LOGIN', 'Signed into RECEPTION portal.', '2026-12-25 09:17:07'),
(49, 'admin', 'RECEPTION', 'BOOK_ROOM', 'Booked Room 201 for Mahlet Tesfay (2 nights, 4,000 ETB)', '2026-12-25 09:18:40'),
(50, 'admin', 'RECEPTION', 'LOGOUT', 'Signed out of portal.', '2026-12-25 09:20:20'),
(51, 'manager', 'MANAGER', 'LOGIN', 'Signed into MANAGER portal.', '2026-12-25 09:20:34'),
(52, 'manager', 'MANAGER', 'LOGOUT', 'Signed out of portal.', '2026-12-25 09:20:59');

-- --------------------------------------------------------

--
-- Table structure for table `reservations`
--

CREATE TABLE `reservations` (
  `id` int(11) NOT NULL,
  `guest_name` varchar(100) NOT NULL,
  `phone` varchar(30) NOT NULL,
  `room_number` int(11) NOT NULL,
  `check_in_date` varchar(20) NOT NULL,
  `nights` int(11) NOT NULL,
  `total_amount` double NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

--
-- Dumping data for table `reservations`
--

INSERT INTO `reservations` (`id`, `guest_name`, `phone`, `room_number`, `check_in_date`, `nights`, `total_amount`) VALUES
(6, 'Yitbarek Yibrah', '0973278635', 401, '2026-12-23', 2, 11000),
(7, 'Muluken Mekashaw', '0912345678', 102, '2026-12-23', 2, 2400),
(8, 'Tsgereda Tesfay', '09141300061', 304, '2026-12-23', 3, 10500),
(10, 'Mahlet Tesfay', '0987564321', 201, '2026-12-25', 2, 4000);

-- --------------------------------------------------------

--
-- Table structure for table `rooms`
--

CREATE TABLE `rooms` (
  `room_number` int(11) NOT NULL,
  `room_type` varchar(50) NOT NULL,
  `price_per_night` double NOT NULL,
  `availability_status` varchar(20) NOT NULL,
  `housekeeping_status` varchar(20) NOT NULL,
  `updated_at` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

--
-- Dumping data for table `rooms`
--

INSERT INTO `rooms` (`room_number`, `room_type`, `price_per_night`, `availability_status`, `housekeeping_status`, `updated_at`) VALUES
(101, 'Single', 1200, 'Available', 'Clean', '2026-12-23 08:27:23'),
(102, 'Single', 1200, 'Occupied', 'Clean', '2026-12-23 15:05:26'),
(103, 'Single', 1200, 'Available', 'Clean', '2026-12-22 13:12:44'),
(104, 'Single', 1200, 'Available', 'Clean', '2026-12-22 13:12:44'),
(105, 'Single', 1200, 'Available', 'Clean', '2026-12-22 13:12:44'),
(201, 'Double', 2000, 'Occupied', 'Clean', '2026-12-25 09:18:40'),
(202, 'Double', 2000, 'Available', 'Clean', '2026-12-24 08:31:06'),
(203, 'Double', 2000, 'Available', 'Dirty', '2026-12-23 16:46:16'),
(204, 'Double', 2000, 'Available', 'Clean', '2026-12-22 13:12:44'),
(205, 'Double', 2000, 'Available', 'Clean', '2026-12-22 13:12:44'),
(301, 'Suite', 3500, 'Available', 'Clean', '2026-12-22 13:12:44'),
(302, 'Suite', 3500, 'Available', 'Clean', '2026-12-23 08:27:14'),
(303, 'Suite', 3500, 'Available', 'Dirty', '2026-12-24 11:51:57'),
(304, 'Suite', 3500, 'Occupied', 'Clean', '2026-12-23 16:44:27'),
(401, 'VIP Penthouse', 5500, 'Occupied', 'Clean', '2026-12-23 08:47:10'),
(402, 'VIP Penthouse', 5500, 'Available', 'Cleaning', '2026-12-23 08:27:32');

-- --------------------------------------------------------

--
-- Table structure for table `users`
--

CREATE TABLE `users` (
  `id` int(11) NOT NULL,
  `username` varchar(50) NOT NULL,
  `password` varchar(100) NOT NULL,
  `role` varchar(20) NOT NULL DEFAULT 'RECEPTION'
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

--
-- Dumping data for table `users`
--

INSERT INTO `users` (`id`, `username`, `password`, `role`) VALUES
(1, 'admin', 'hotel123', 'RECEPTION'),
(2, 'reception', 'staff123', 'RECEPTION'),
(3, 'manager', 'boss123', 'MANAGER');

--
-- Indexes for dumped tables
--

--
-- Indexes for table `activity_logs`
--
ALTER TABLE `activity_logs`
  ADD PRIMARY KEY (`id`);

--
-- Indexes for table `reservations`
--
ALTER TABLE `reservations`
  ADD PRIMARY KEY (`id`),
  ADD KEY `room_number` (`room_number`);

--
-- Indexes for table `rooms`
--
ALTER TABLE `rooms`
  ADD PRIMARY KEY (`room_number`);

--
-- Indexes for table `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `username` (`username`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `activity_logs`
--
ALTER TABLE `activity_logs`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=53;

--
-- AUTO_INCREMENT for table `reservations`
--
ALTER TABLE `reservations`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=11;

--
-- AUTO_INCREMENT for table `users`
--
ALTER TABLE `users`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `reservations`
--
ALTER TABLE `reservations`
  ADD CONSTRAINT `reservations_ibfk_1` FOREIGN KEY (`room_number`) REFERENCES `rooms` (`room_number`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
