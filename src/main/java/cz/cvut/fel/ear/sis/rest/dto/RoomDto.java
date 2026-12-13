package cz.cvut.fel.ear.sis.rest.dto;

import cz.cvut.fel.ear.sis.model.Room;

public record RoomDto(Long id, String name, int capacity, Long buildingId, String buildingName) {

    public static RoomDto from(Room room) {
        return new RoomDto(
                room.getId(),
                room.getName(),
                room.getCapacity(),
                room.getBuilding().getId(),
                room.getBuilding().getName());
    }
}
