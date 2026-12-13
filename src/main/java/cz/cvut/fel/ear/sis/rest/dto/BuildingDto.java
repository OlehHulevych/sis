package cz.cvut.fel.ear.sis.rest.dto;

import cz.cvut.fel.ear.sis.model.Building;

public record BuildingDto(Long id, String name, String address) {

    public static BuildingDto from(Building building) {
        return new BuildingDto(building.getId(), building.getName(), building.getAddress());
    }
}
