package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.model.Building;
import cz.cvut.fel.ear.sis.rest.dto.BuildingDto;
import cz.cvut.fel.ear.sis.rest.dto.BuildingRequest;
import cz.cvut.fel.ear.sis.service.BuildingService;
import jakarta.validation.Valid;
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

/** Any logged-in user can read buildings; the service allows only the admin to change them. */
@RestController
@RequestMapping("/buildings")
public class BuildingController {

    private final BuildingService buildingService;

    public BuildingController(BuildingService buildingService) {
        this.buildingService = buildingService;
    }

    @GetMapping
    public List<BuildingDto> list() {
        return buildingService.findAll().stream()
                .sorted(Comparator.comparing(Building::getName))
                .map(BuildingDto::from)
                .toList();
    }

    @GetMapping("/{id}")
    public BuildingDto get(@PathVariable Long id) {
        return BuildingDto.from(buildingService.find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BuildingDto create(@Valid @RequestBody BuildingRequest request) {
        return BuildingDto.from(buildingService.create(request.name(), request.address()));
    }

    @PutMapping("/{id}")
    public BuildingDto update(@PathVariable Long id, @Valid @RequestBody BuildingRequest request) {
        return BuildingDto.from(buildingService.update(id, request.name(), request.address()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        buildingService.delete(id);
    }
}
