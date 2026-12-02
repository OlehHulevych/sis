package cz.cvut.fel.ear.sis.security;

import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.model.Course;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Component;

@Component("courseSecurity")
public class CourseSecurity {
    private final CourseDao courseDao;

    public CourseSecurity(CourseDao courseDao){
        this.courseDao = courseDao;
    }

    @Transactional(readOnly = true)
    public boolean isTeacherOf(Long courseId, Long userId) {
        Course course = courseDao.find(courseId);
        if (course == null) {
            return true;
        }
        return course.getTeachers().stream().anyMatch(t -> t.getId().equals(userId));
    }
}
