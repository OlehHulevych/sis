package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.exception.SisException;
import cz.cvut.fel.ear.sis.model.Building;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BuildingService {
    private final BuildingDao buildingDao;
    private final RoomDao roomDao;

    public BuildingService(BuildingDao buildingDao, RoomDao roomDao) {
        this.buildingDao = buildingDao;
        this.roomDao = roomDao;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Building create(String name, String address) {
        Building building = new Building(name, address);
        buildingDao.persist(building);
        return building;
    }

    @Transactional(readOnly = true)
    public Building find(Long id) {
        Building building = buildingDao.find(id);
        if(building == null) {
            throw new NotFoundException("Building", id);
        }
        return building;
    }

    @Transactional(readOnly = true)
    public List<Building> findAll() {
        return buildingDao.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Building update(Long id, String name, String address) {
        Building building = find(id);
        building.setName(name);
        building.setAddress(address);
        return buildingDao.update(building);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(Long id) {
        Building building = find(id);
        if (roomDao.countByBuilding(id) > 0) {
            throw new SisException("Building " + building.getName() + " cannot be deleted because it has rooms");
        }
        buildingDao.remove(building);
    }
}
