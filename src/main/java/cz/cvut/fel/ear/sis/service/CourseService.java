package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.dao.TeacherDao;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.exception.RoomAllocationException;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Room;
import cz.cvut.fel.ear.sis.model.Teacher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;


@Service
public class CourseService {

    private final CourseDao courseDao;
    private final RoomDao roomDao;
    private final TeacherDao teacherDao;

    public CourseService(CourseDao courseDao, RoomDao roomDao, TeacherDao teacherDao) {
        this.courseDao = courseDao;
        this.roomDao = roomDao;
        this.teacherDao = teacherDao;
    }

    @PreAuthorize("hasRole('ADMIN') or (hasRole('TEACHER') and #teacherId == principal.id)")
    @Transactional
    public Course create(Long teacherId, String code, String name) {
        Teacher teacher = teacherDao.find(teacherId);
        if (teacher == null) {
            throw new NotFoundException("Teacher", teacherId);
        }
        Course course = new Course(code, name, teacher);
        courseDao.persist(course);
        return course;
    }

    @PreAuthorize("hasRole('ADMIN') or (hasRole('TEACHER') and #teacherId == principal.id)")
    @Transactional
    public Course create(Long teacherId, String code, String name, String description,
                         DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
        Course course = create(teacherId, code, name);
        course.setDescription(description);
        course.setSchedule(dayOfWeek, startTime, endTime);
        return course;
    }

    @Transactional(readOnly = true)
    public Course find(Long id) {
        Course course = courseDao.find(id);
        if (course == null) {
            throw new NotFoundException("Course", id);
        }
        return course;
    }

    @Transactional(readOnly = true)
    public List<Course> findAll() {
        return courseDao.findAll().stream()
                .sorted(Comparator.comparing(Course::getName))
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN') or (hasRole('TEACHER') and @courseSecurity.isTeacherOf(#courseId, principal.id))")
    @Transactional
    public void allocateRoom(Long courseId, Long roomId) {
        Course course = courseDao.find(courseId);
        if (course == null) {
            throw new NotFoundException("Course", courseId);
        }
        Room room = roomDao.find(roomId);
        if (room == null) {
            throw new NotFoundException("Room", roomId);
        }
        if (room.getCapacity() < course.getEnrollments().size()) {
            throw new RoomAllocationException("Room " + room.getName() + " is too small for "
                    + course.getEnrollments().size() + " enrolled students");
        }
        if (course.getDayOfWeek() != null) {
            boolean conflict = courseDao.findByRoomAndDay(roomId, course.getDayOfWeek()).stream()
                    .filter(other -> !other.getId().equals(courseId))
                    .anyMatch(course::overlaps);
            if (conflict) {
                throw new RoomAllocationException("Room " + room.getName() + " is occupied at that time");
            }
        }
        course.setRoom(room);
    }

    @Transactional(readOnly = true)
    public List<Course> findByTeacher(Long teacherId) {
        return courseDao.findByTeacher(teacherId);
    }


    @PreAuthorize("hasRole('ADMIN') or (hasRole('TEACHER') and @courseSecurity.isTeacherOf(#courseId, principal.id))")
    @Transactional
    public Course update(Long courseId, String code, String name, String description,
                         DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
        Course course = find(courseId);
        course.setCode(code);
        course.setName(name);
        course.setDescription(description);
        course.setSchedule(dayOfWeek, startTime, endTime);

        if (course.getRoom() != null && dayOfWeek != null) {
            boolean conflict = courseDao.findByRoomAndDay(course.getRoom().getId(), dayOfWeek).stream()
                    .filter(other -> !other.getId().equals(courseId))
                    .anyMatch(course::overlaps);
            if (conflict) {
                throw new RoomAllocationException("Room " + course.getRoom().getName() + " is occupied at that time");
            }
        }
        return courseDao.update(course);
    }

    @PreAuthorize("hasRole('ADMIN') or (hasRole('TEACHER') and @courseSecurity.isTeacherOf(#courseId, principal.id))")
    @Transactional
    public void delete(Long courseId) {
        Course course = find(courseId);
        courseDao.remove(course);
    }

    @PreAuthorize("hasRole('ADMIN') or (hasRole('TEACHER') and @courseSecurity.isTeacherOf(#courseId, principal.id))")
    @Transactional
    public void addTeacher(Long courseId, Long teacherId) {
        Course course = find(courseId);
        Teacher teacher = teacherDao.find(teacherId);
        if (teacher == null) {
            throw new NotFoundException("Teacher", teacherId);
        }
        course.addTeacher(teacher);
    }

    @PreAuthorize("hasRole('ADMIN') or (hasRole('TEACHER') and @courseSecurity.isTeacherOf(#courseId, principal.id))")
    @Transactional
    public void removeTeacher(Long courseId, Long teacherId) {
        Course course = find(courseId);
        Teacher teacher = teacherDao.find(teacherId);
        if (teacher == null) {
            throw new NotFoundException("Teacher", teacherId);
        }
        if (course.getTeachers().size() <= 1 && course.getTeachers().contains(teacher)) {
            throw new cz.cvut.fel.ear.sis.exception.SisException("Course must have at least one teacher");
        }
        course.removeTeacher(teacher);
    }

    @Transactional(readOnly = true)
    public List<Course> search(String name, String code, Long teacherId, Boolean hasFreeCapacity,
                               String sortBy, boolean ascending, int offset, int limit) {
        return courseDao.search(name, code, teacherId, hasFreeCapacity, sortBy, ascending, offset, limit);
    }
}
