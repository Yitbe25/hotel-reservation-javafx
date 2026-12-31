# Grand Axum Hotel & Resort — Reservation & Housekeeping System

A desktop application built with **JavaFX** and **MySQL** to manage hotel room reservations, guest check-ins, and room housekeeping workflows.

##  Features
* **Staff & Manager Dashboards:** Separate role-based views for front-desk operations and management oversight.
* **Room Reservation Management:** Book rooms, track booking records (`BookingItem`), and update room availability (`RoomItem`).
* **Housekeeping Tracking:** Monitor room cleaning and readiness statuses in real time.
* **Guest Search & Filtering:** Quickly locate bookings and room records.
* **Activity Audit Logs:** Manager-only tracking of system actions.
* **Database Integration:** Connected to MySQL (via XAMPP) using JDBC.

## Used Tech 
* **Language:** Java
* **UI Framework:** JavaFX
* **Database:** MySQL (XAMPP)
* **IDE:** NetBeans

## Project Structure
```text
src/
└── hoteldesk/
    ├── images/           # UI assets and photos
    ├── BookingItem.java  # Booking data model
    ├── RoomItem.java     # Room data model
    └── MainApp.java      # Main JavaFX application entry point
