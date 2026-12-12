package cz.cvut.fel.ear.sis.model;

import jakarta.persistence.*;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@NamedQueries({
        @NamedQuery(name = "Course.findByTeacher",
                query = "SELECT c FROM Course c JOIN c.teachers t WHERE t.id = :teacherId ORDER BY c.name"),
        @NamedQuery(name = "Course.findByRoomAndDay",
                query = "SELECT c FROM Course c WHERE c.room.id = :roomId AND c.dayOfWeek = :day"),
        @NamedQuery(name = "Course.findByRoom",
                query = "SELECT c FROM Course c WHERE c.room.id = :roomId"),
        @NamedQuery(name = "Course.countByRoom",
                query = "SELECT COUNT(c) FROM Course c WHERE c.room.id = :roomId"),
        @NamedQuery(name = "Course.countByBuilding",
                query = "SELECT COUNT(c) FROM Course c WHERE c.room.building.id = :buildingId")
})
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    private DayOfWeek dayOfWeek;

    private LocalTime startTime;

    private LocalTime endTime;

    @Version
    private Long version;

    @ManyToOne
    private Room room;

    @ManyToMany
    @JoinTable(name = "course_teacher",
            joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "teacher_id"))
    private Set<Teacher> teachers = new HashSet<>();

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("enrolledAt ASC")
    private List<Enrollment> enrollments = new ArrayList<>();

    protected Course() {
    }

    public Course(String code, String name, Teacher teacher) {
        this.code = code;
        this.name = name;
        addTeacher(teacher);
    }

    public void addTeacher(Teacher teacher) {
        teachers.add(teacher);
        teacher.getCourses().add(this);
    }

    public void removeTeacher(Teacher teacher) {
        teachers.remove(teacher);
        teacher.getCourses().remove(this);
    }

    public boolean overlaps(Course other) {
        if (dayOfWeek == null || other.dayOfWeek != dayOfWeek
                || startTime == null || endTime == null
                || other.startTime == null || other.endTime == null) {
            return false;
        }
        return startTime.isBefore(other.endTime) && other.startTime.isBefore(endTime);
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setSchedule(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public Set<Teacher> getTeachers() {
        return teachers;
    }

    public List<Enrollment> getEnrollments() {
        return enrollments;
    }
}
