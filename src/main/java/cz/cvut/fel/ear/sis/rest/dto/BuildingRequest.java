package cz.cvut.fel.ear.sis.rest.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of both creating and updating a building. */
public record BuildingRequest(@NotBlank String name, String address) {
}
