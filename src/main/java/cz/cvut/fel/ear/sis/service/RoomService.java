package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.exception.RoomAllocationException;
import cz.cvut.fel.ear.sis.exception.SisException;
import cz.cvut.fel.ear.sis.model.Building;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Room;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.List;

@Service
public class RoomService {
    private RoomDao roomDao;
    private CourseDao courseDao;
    private BuildingDao buildingDao;

    public RoomService(RoomDao roomDao,  CourseDao courseDao, BuildingDao buildingDao) {
        this.roomDao = roomDao;
        this.courseDao = courseDao;
        this.buildingDao = buildingDao;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Room create(String name, Long buildingId, int capacity) {
        Building building = buildingDao.find(buildingId);
        if (building == null) {
            throw new NotFoundException("Building", buildingId);
        }
        Room room = new Room(name, building, capacity);
        roomDao.persist(room);
        return room;
    }

    @Transactional(readOnly = true)
    public Room find(Long id) {
        Room room = roomDao.find(id);
        if (room == null) {
            throw new NotFoundException("Room", id);
        }
        return room;
    }

    @Transactional(readOnly = true)
    public List<Room> findAll() {
        return roomDao.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Room update(Long id, String name, Long buildingId, int capacity) {
        Room room = find(id);
        Building building = buildingDao.find(buildingId);
        if (building == null) {
            throw new NotFoundException("Building", buildingId);
        }

        for(Course course : courseDao.findByRoom(id)) {
            if (capacity < course.getEnrollments().size()) {
                throw new RoomAllocationException("Capacity " + capacity + " is smaller than enrollments on course "
                        + course.getCode() + " (" + course.getEnrollments().size() + ")");
            }
        }
        room.setName(name);
        room.setBuilding(building);
        room.setCapacity(capacity);
        return roomDao.update(room);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(Long id) {
        Room room = find(id);
        if (courseDao.countByRoom(id) > 0) {
            throw new SisException("Room " + room.getName() + " has assigned courses and cannot be deleted");
        }
        roomDao.remove(room);
    }
}

