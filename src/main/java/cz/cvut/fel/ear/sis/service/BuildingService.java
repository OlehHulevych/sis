package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.exception.SisException;
import cz.cvut.fel.ear.sis.model.Building;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BuildingService {
    private final BuildingDao buildingDao;
    private final CourseDao courseDao;

    public BuildingService(BuildingDao buildingDao, CourseDao courseDao) {
        this.buildingDao = buildingDao;
        this.courseDao = courseDao;
    }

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

    @Transactional
    public Building update(Long id, String name, String address) {
        Building building = find(id);
        building.setName(name);
        building.setAddress(address);
        return buildingDao.update(building);
    }

    @Transactional
    public void delete(Long id) {
        Building building = find(id);
        if (courseDao.countByBuilding(id) > 0) {
            throw new SisException("Building " + building.getName() + " cannot be deleted because it has courses");
        }
        buildingDao.remove(building);
    }
}
