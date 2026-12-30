package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.CourseDao;
import com.trinadh.quizapp.dao.Quizdao;
import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.dto.CourseRequest;
import com.trinadh.quizapp.dto.CourseResponse;
import com.trinadh.quizapp.dto.UserSummary;
import com.trinadh.quizapp.model.Course;
import com.trinadh.quizapp.model.Role;
import com.trinadh.quizapp.model.User;
import com.trinadh.quizapp.security.AuthenticatedUser;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Courses / classes of one organization and the teachers and students assigned to them. */
@Service
public class CourseService {

    @Autowired private CourseDao courseDao;
    @Autowired private UserDao userDao;
    @Autowired private Quizdao quizdao;
    @Autowired private AuditService auditService;

    /** Administrator: all courses. Teacher: only assigned courses. Student: only enrolled courses. */
    @Transactional(readOnly = true)
    public List<CourseResponse> list() {
        AuthenticatedUser user = CurrentUser.get();
        Long organizationId = CurrentUser.organizationId();

        List<Course> courses;
        if (user.isAdmin()) {
            courses = courseDao.findByOrganizationIdOrderByNameAsc(organizationId);
        } else if (user.isTeacher()) {
            courses = courseDao.findByTeacher(user.getId(), organizationId);
        } else {
            courses = courseDao.findByStudent(user.getId(), organizationId);
        }

        List<CourseResponse> result = new ArrayList<>();
        for (Course course : courses) {
            // Students only see the course itself, not their classmates
            result.add(toResponse(course, !user.isStudent()));
        }
        return result;
    }

    @Transactional
    public CourseResponse create(CourseRequest request) {
        Long organizationId = CurrentUser.organizationId();
        String name = request.name().trim();
        if (courseDao.existsByOrganizationIdAndNameIgnoreCase(organizationId, name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A course with this name already exists");
        }

        Course course = new Course();
        course.setOrganizationId(organizationId);
        apply(course, request, organizationId);
        courseDao.save(course);

        auditService.log("COURSE_CREATED", "Course", course.getId(), course.getName());
        return toResponse(course, true);
    }

    @Transactional
    public CourseResponse update(Long id, CourseRequest request) {
        Long organizationId = CurrentUser.organizationId();
        Course course = findCourse(id, organizationId);

        String name = request.name().trim();
        if (!name.equalsIgnoreCase(course.getName())
                && courseDao.existsByOrganizationIdAndNameIgnoreCase(organizationId, name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A course with this name already exists");
        }

        apply(course, request, organizationId);
        courseDao.save(course);

        auditService.log("COURSE_UPDATED", "Course", course.getId(), course.getName());
        return toResponse(course, true);
    }

    @Transactional
    public void delete(Long id) {
        Long organizationId = CurrentUser.organizationId();
        Course course = findCourse(id, organizationId);

        if (quizdao.countByOrganizationIdAndCourseId(organizationId, id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This course still has quizzes. Delete them or move them to another course first.");
        }
        courseDao.delete(course);
        auditService.log("COURSE_DELETED", "Course", id, course.getName());
    }

    // ---------- helpers ----------

    private Course findCourse(Long id, Long organizationId) {
        return courseDao.findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));
    }

    /** Copies the request into the course. Teachers and students must belong to the same organization. */
    private void apply(Course course, CourseRequest request, Long organizationId) {
        course.setName(request.name().trim());
        course.setCode(blankToNull(request.code()));
        course.setDescription(blankToNull(request.description()));
        course.setTeachers(loadUsers(request.teacherIds(), Role.TEACHER, organizationId));
        course.setStudents(loadUsers(request.studentIds(), Role.STUDENT, organizationId));
    }

    private Set<User> loadUsers(List<Long> ids, Role role, Long organizationId) {
        Set<User> result = new HashSet<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        Set<Long> wanted = new HashSet<>(ids);
        List<User> found = userDao.findByOrganizationIdAndRoleAndIdIn(organizationId, role, wanted);
        if (found.size() != wanted.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Some selected " + role.name().toLowerCase() + "s do not belong to your organization");
        }
        result.addAll(found);
        return result;
    }

    private CourseResponse toResponse(Course course, boolean includePeople) {
        List<UserSummary> teachers = new ArrayList<>();
        List<UserSummary> students = new ArrayList<>();
        // Teachers are listed for everyone (students need to know who teaches); students only for staff
        course.getTeachers().stream().sorted(byName()).forEach(u -> teachers.add(toSummary(u)));
        if (includePeople) {
            course.getStudents().stream().sorted(byName()).forEach(u -> students.add(toSummary(u)));
        }
        return new CourseResponse(course.getId(), course.getName(), course.getCode(), course.getDescription(),
                teachers, students);
    }

    private Comparator<User> byName() {
        return Comparator.comparing(u -> label(u).toLowerCase());
    }

    private UserSummary toSummary(User user) {
        return new UserSummary(user.getId(), user.getUsername(), user.getFullName());
    }

    private String label(User user) {
        return user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName() : user.getUsername();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
