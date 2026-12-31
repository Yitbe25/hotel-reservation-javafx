/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package hoteldesk;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

public class BookingItem {
    private final int id;
    private final SimpleStringProperty guestName;
    private final SimpleStringProperty phone;
    private final SimpleIntegerProperty roomNumber;
    private final SimpleStringProperty checkIn;
    private final SimpleIntegerProperty nights;
    private final SimpleDoubleProperty total;

    public BookingItem(int id, String guestName, String phone, int roomNumber,
                       String checkIn, int nights, double total) {
        this.id = id;
        this.guestName = new SimpleStringProperty(guestName);
        this.phone = new SimpleStringProperty(phone);
        this.roomNumber = new SimpleIntegerProperty(roomNumber);
        this.checkIn = new SimpleStringProperty(checkIn);
        this.nights = new SimpleIntegerProperty(nights);
        this.total = new SimpleDoubleProperty(total);
    }

    public int getId() { return id; }
    public String getGuestName() { return guestName.get(); }
    public SimpleStringProperty guestNameProperty() { return guestName; }
    public String getPhone() { return phone.get(); }
    public SimpleStringProperty phoneProperty() { return phone; }
    public int getRoomNumber() { return roomNumber.get(); }
    public SimpleIntegerProperty roomNumberProperty() { return roomNumber; }
    public String getCheckIn() { return checkIn.get(); }
    public SimpleStringProperty checkInProperty() { return checkIn; }
    public int getNights() { return nights.get(); }
    public SimpleIntegerProperty nightsProperty() { return nights; }
    public double getTotal() { return total.get(); }
    public SimpleDoubleProperty totalProperty() { return total; }
}
