package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.StudentDao;
import cz.cvut.fel.ear.sis.dao.TeacherDao;
import cz.cvut.fel.ear.sis.dao.UserDao;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.exception.SisException;
import cz.cvut.fel.ear.sis.model.Department;
import cz.cvut.fel.ear.sis.model.Student;
import cz.cvut.fel.ear.sis.model.Teacher;
import cz.cvut.fel.ear.sis.model.User;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class UserService {

    private UserDao userDao;
    private DepartmentDao departmentDao;
    private TeacherDao teacherDao;
    private StudentDao studentDao;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserDao userDao,
                       StudentDao studentDao,
                       TeacherDao teacherDao,
                       DepartmentDao departmentDao,
                       PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.studentDao = studentDao;
        this.teacherDao = teacherDao;
        this.departmentDao = departmentDao;
        this.passwordEncoder = passwordEncoder;
    }

    private void validateUsernameUnique(String username) {
        if (userDao.findByUsername(username) != null) {
            throw new SisException("Username '" +  username + "' is already taken");
        }
    }

    @Transactional
    public User createStudent(String username, String rawPassword, String firstName, String lastName,
                              String email, String studentNumber) {
        validateUsernameUnique(username);
        Student student = new Student(username, passwordEncoder.encode(rawPassword), firstName, lastName, studentNumber);
        student.setEmail(email);
        studentDao.persist(student);
        return student;
    }

    @Transactional
    public Teacher createTeacher(String username, String rawPassword, String firstName, String lastName,
                                 String email, Long departmentId, String office) {
        validateUsernameUnique(username);
        Department department = departmentDao.find(departmentId);
        if (department == null) {
            throw new NotFoundException("Department", departmentId);
        }
        Teacher teacher = new Teacher(username, passwordEncoder.encode(rawPassword), firstName, lastName, department);
        teacher.setEmail(email);
        teacher.setOffice(office);
        teacherDao.persist(teacher);
        return teacher;
    }

    @Transactional
    public User createAdmin(String username, String rawPassword, String firstName, String lastName, String email) {
        validateUsernameUnique(username);
        User admin = User.admin(username, passwordEncoder.encode(rawPassword), firstName, lastName);
        admin.setEmail(email);
        userDao.persist(admin);
        return admin;
    }

    @Transactional(readOnly = true)
    public User find(Long id) {
        User user = userDao.find(id);
        if (user == null) {
            throw new NotFoundException("User", id);
        }
        return user;
    }

    @Transactional(readOnly = true)
    public Student findStudent(Long id) {
        Student student = studentDao.find(id);
        if (student == null) {
            throw new NotFoundException("Student", id);
        }
        return student;
    }

    @Transactional(readOnly = true)
    public Teacher findTeacher(Long id) {
        Teacher teacher = teacherDao.find(id);
        if (teacher == null) {
            throw new NotFoundException("Teacher", id);
        }
        return teacher;
    }

    @Transactional(readOnly = true)
    public List<User> findAll() {
        return userDao.findAll();
    }

    @Transactional(readOnly = true)
    public List<Student> findAllStudents() {
        return studentDao.findAll();
    }

    @Transactional(readOnly = true)
    public List<Teacher> findAllTeachers() {
        return teacherDao.findAll();
    }

    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        User user = userDao.findByUsername(username);
        if (user == null) {
            throw new NotFoundException("User", null);
        }
        return user;
    }

    /** Updates a student's details. Username and password are not changed here. */
    @Transactional
    public Student updateStudent(Long id, String firstName, String lastName, String email, String studentNumber) {
        Student student = studentDao.find(id);
        if (student == null) {
            throw new NotFoundException("Student", id);
        }
        student.setFirstName(firstName);
        student.setLastName(lastName);
        student.setEmail(email);
        student.setStudentNumber(studentNumber);
        return student;
    }

    /** Updates a teacher's details. Username and password are not changed here. */
    @Transactional
    public Teacher updateTeacher(Long id, String firstName, String lastName, String email,
                                 Long departmentId, String office) {
        Teacher teacher = teacherDao.find(id);
        if (teacher == null) {
            throw new NotFoundException("Teacher", id);
        }
        Department department = departmentDao.find(departmentId);
        if (department == null) {
            throw new NotFoundException("Department", departmentId);
        }
        teacher.setFirstName(firstName);
        teacher.setLastName(lastName);
        teacher.setEmail(email);
        teacher.setDepartment(department);
        teacher.setOffice(office);
        return teacher;
    }

    @Transactional
    public void delete(Long id) {
        User user = find(id);
        if (user instanceof Teacher teacher && !teacher.getCourses().isEmpty()) {
            for (var course : teacher.getCourses()) {
                if (course.getTeachers().size() <= 1) {
                    throw new SisException("Cannot remove teacher " + teacher.getUsername()
                            + " because course " + course.getCode() + " would have no teachers");
                }
            }
            for (var course : List.copyOf(teacher.getCourses())) {
                course.getTeachers().remove(teacher);
            }
        }
        userDao.remove(user);
    }
}
