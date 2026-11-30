package com.lab.resources;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("MEETING_ROOM")
public class MeetingRoom extends Resource {
    @Column(name = "room_number", length = 30)
    private String roomNumber;

    @Column(name = "seating_capacity")
    private Integer seatingCapacity;

    @Column(name = "available_facilities", columnDefinition = "text")
    private String availableFacilities;

    protected MeetingRoom() {
    }

    @Override
    public ResourceType getType() {
        return ResourceType.MEETING_ROOM;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public Integer getSeatingCapacity() {
        return seatingCapacity;
    }

    void setSeatingCapacity(Integer seatingCapacity) {
        this.seatingCapacity = seatingCapacity;
    }

    public String getAvailableFacilities() {
        return availableFacilities;
    }

    void setAvailableFacilities(String availableFacilities) {
        this.availableFacilities = availableFacilities;
    }
}
