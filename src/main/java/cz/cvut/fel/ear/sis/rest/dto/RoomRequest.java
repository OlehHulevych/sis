package cz.cvut.fel.ear.sis.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Body of both creating and updating a room. */
public record RoomRequest(@NotBlank String name, @NotNull Long buildingId, @NotNull @Positive Integer capacity) {
}
