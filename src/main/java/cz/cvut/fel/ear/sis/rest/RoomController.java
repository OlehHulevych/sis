package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.model.Room;
import cz.cvut.fel.ear.sis.rest.dto.RoomDto;
import cz.cvut.fel.ear.sis.rest.dto.RoomRequest;
import cz.cvut.fel.ear.sis.service.RoomService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

/** Any logged-in user can read rooms; the service allows only the admin to change them. */
@Tag(name = "Rooms")
@RestController
@RequestMapping("/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @Operation(summary = "List rooms")
    @GetMapping
    public List<RoomDto> list() {
        return roomService.findAll().stream()
                .sorted(Comparator.comparing(Room::getName))
                .map(RoomDto::from)
                .toList();
    }

    @Operation(summary = "Get a room")
    @GetMapping("/{id}")
    public RoomDto get(@PathVariable Long id) {
        return RoomDto.from(roomService.find(id));
    }

    @Operation(summary = "Create a room (admin)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomDto create(@Valid @RequestBody RoomRequest request) {
        return RoomDto.from(roomService.create(request.name(), request.buildingId(), request.capacity()));
    }

    @Operation(summary = "Update a room (admin)")
    @PutMapping("/{id}")
    public RoomDto update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return RoomDto.from(roomService.update(id, request.name(), request.buildingId(), request.capacity()));
    }

    @Operation(summary = "Delete a room (admin)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        roomService.delete(id);
    }
}
