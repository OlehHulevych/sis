package cz.cvut.fel.ear.sis.rest.dto;

import jakarta.validation.constraints.NotNull;

public record AllocateRoomRequest(@NotNull Long roomId) {
}
