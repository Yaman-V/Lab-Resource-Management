package com.lab.resources;

public class MeetingRoomResourceFactory extends ResourceFactory {
    @Override
    public MeetingRoom createResource() {
        return new MeetingRoom();
    }
}
