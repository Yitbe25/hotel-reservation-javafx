/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package hoteldesk;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

public class RoomItem {
    private final SimpleIntegerProperty roomNumber;
    private final SimpleStringProperty roomType;
    private final SimpleDoubleProperty pricePerNight;
    private final SimpleStringProperty availability;
    private final SimpleStringProperty housekeeping;
    private final SimpleStringProperty lastUpdated;

    public RoomItem(int roomNumber, String roomType, double pricePerNight,
                    String availability, String housekeeping, String lastUpdated) {
        this.roomNumber = new SimpleIntegerProperty(roomNumber);
        this.roomType = new SimpleStringProperty(roomType);
        this.pricePerNight = new SimpleDoubleProperty(pricePerNight);
        this.availability = new SimpleStringProperty(availability);
        this.housekeeping = new SimpleStringProperty(housekeeping);
        this.lastUpdated = new SimpleStringProperty(lastUpdated == null ? "—" : lastUpdated);
    }

    public int getRoomNumber() { return roomNumber.get(); }
    public SimpleIntegerProperty roomNumberProperty() { return roomNumber; }

    public String getRoomType() { return roomType.get(); }
    public SimpleStringProperty roomTypeProperty() { return roomType; }

    public double getPricePerNight() { return pricePerNight.get(); }
    public SimpleDoubleProperty pricePerNightProperty() { return pricePerNight; }

    public String getAvailability() { return availability.get(); }
    public SimpleStringProperty availabilityProperty() { return availability; }

    public String getHousekeeping() { return housekeeping.get(); }
    public SimpleStringProperty housekeepingProperty() { return housekeeping; }

    public String getLastUpdated() { return lastUpdated.get(); }
    public SimpleStringProperty lastUpdatedProperty() { return lastUpdated; }

    @Override
    public String toString() {
        return "Room " + getRoomNumber() + " (" + getRoomType() + " - " + getPricePerNight() + " ETB)";
    }
}