package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.CourseDao;
import com.trinadh.quizapp.dao.Questiondao;
import com.trinadh.quizapp.dao.QuizAttemptDao;
import com.trinadh.quizapp.dao.Quizdao;
import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.dto.QuizUpdateRequest;
import com.trinadh.quizapp.model.Course;
import com.trinadh.quizapp.model.Question;
import com.trinadh.quizapp.model.QuestionWrapper;
import com.trinadh.quizapp.model.Quiz;
import com.trinadh.quizapp.model.QuizAttempt;
import com.trinadh.quizapp.model.QuizSummary;
import com.trinadh.quizapp.model.ResponseWrapper;
import com.trinadh.quizapp.model.User;
import com.trinadh.quizapp.security.AuthenticatedUser;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Quizzes of one organization. Visibility depends on the role:
 * ADMIN sees all quizzes of the organization, TEACHER the quizzes they created or that belong to their courses,
 * STUDENT only active quizzes of their courses (or organization-wide quizzes).
 */
@Service
public class QuizService {

    /** JPQL "in" needs a non-empty list; no real id is ever -1. */
    private static final Long NO_ID = -1L;

    @Autowired Quizdao quizdao;
    @Autowired Questiondao questiondao;
    @Autowired QuizAttemptDao quizAttemptDao;
    @Autowired CourseDao courseDao;
    @Autowired UserDao userDao;
    @Autowired AuditService auditService;

    @Transactional
    public ResponseEntity<String> createQuiz(String category, int numQ, String title, Long courseId) {
        AuthenticatedUser user = CurrentUser.get();
        Long organizationId = CurrentUser.organizationId();

        if (title == null || title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quiz title is required");
        }
        if (numQ < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Number of questions must be at least 1");
        }
        validateCourseForManager(courseId, user, organizationId);

        List<Question> questions = questiondao.findRandomQuestionsByCategory(organizationId, category, numQ);
        if (questions.size() < numQ) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Category '" + category + "' has only " + questions.size() + " question(s)");
        }

        Quiz quiz = new Quiz();
        quiz.setTitle(title.trim());
        quiz.setQuestions(questions);
        quiz.setOrganizationId(organizationId);
        quiz.setCourseId(courseId);
        quiz.setCreatedBy(user.getUsername());
        quiz.setActive(true);
        quizdao.save(quiz);

        auditService.log("QUIZ_CREATED", "Quiz", quiz.getId(), quiz.getTitle());
        return new ResponseEntity<>("quiz created", HttpStatus.CREATED);
    }

    @Transactional
    public ResponseEntity<String> updateQuiz(Integer id, QuizUpdateRequest request) {
        AuthenticatedUser user = CurrentUser.get();
        Long organizationId = CurrentUser.organizationId();
        Quiz quiz = findManageable(id);

        validateCourseForManager(request.courseId(), user, organizationId);
        quiz.setTitle(request.title().trim());
        quiz.setCourseId(request.courseId());
        if (request.active() != null) {
            quiz.setActive(request.active());
        }
        quizdao.save(quiz);

        auditService.log("QUIZ_UPDATED", "Quiz", quiz.getId(), quiz.getTitle());
        return new ResponseEntity<>("Quiz updated", HttpStatus.OK);
    }

    /** Questions of a quiz for a student who may take it. Correct answers are never sent. */
    @Transactional(readOnly = true)
    public ResponseEntity<List<QuestionWrapper>> getQuiz(Integer id) {
        Quiz quiz = findTakeable(id);

        List<QuestionWrapper> questionWrappers = new ArrayList<>();
        for (Question qw : quiz.getQuestions()) {
            questionWrappers.add(new QuestionWrapper(qw.getId(), qw.getOption1(), qw.getOption2(),
                    qw.getOption3(), qw.getOption4(), qw.getQuestionTitle()));
        }
        return new ResponseEntity<>(questionWrappers, HttpStatus.OK);
    }

    /** Scores the quiz for the logged-in student and stores the attempt in the result history. */
    @Transactional
    public ResponseEntity<Integer> calculateResult(Integer id, List<ResponseWrapper> responses) {
        AuthenticatedUser user = CurrentUser.get();
        Quiz quiz = findTakeable(id);
        List<Question> questions = quiz.getQuestions();

        Map<Integer, Question> byId = new HashMap<>();
        for (Question q : questions) {
            byId.put(q.getId(), q);
        }

        Set<Integer> counted = new HashSet<>();
        int right = 0;

        for (int i = 0; i < responses.size(); i++) {
            ResponseWrapper response = responses.get(i);
            if (response == null || response.getResponse() == null) {
                continue;
            }
            // Match by question id; fall back to position when no id is sent (old behaviour)
            Question question = response.getId() != null
                    ? byId.get(response.getId())
                    : (i < questions.size() ? questions.get(i) : null);

            if (question != null && counted.add(question.getId())
                    && response.getResponse().equals(question.getRightAnswer())) {
                right++;
            }
        }

        User student = userDao.findById(user.getId()).orElse(null);

        QuizAttempt attempt = new QuizAttempt();
        attempt.setOrganizationId(quiz.getOrganizationId());
        attempt.setCourseId(quiz.getCourseId());
        attempt.setUsername(user.getUsername());
        attempt.setStudentName(student != null && student.getFullName() != null ? student.getFullName() : user.getUsername());
        attempt.setQuizId(quiz.getId());
        attempt.setQuizTitle(quiz.getTitle());
        attempt.setScore(right);
        attempt.setTotalQuestions(questions.size());
        quizAttemptDao.save(attempt);

        return new ResponseEntity<>(right, HttpStatus.OK);
    }

    @Transactional(readOnly = true)
    public List<QuizSummary> getAllQuizzes() {
        AuthenticatedUser user = CurrentUser.get();
        Long organizationId = CurrentUser.organizationId();

        List<Quiz> quizzes;
        if (user.isAdmin()) {
            quizzes = quizdao.findByOrganizationId(organizationId);
        } else if (user.isTeacher()) {
            quizzes = quizdao.findForTeacher(organizationId, user.getUsername(),
                    nonEmpty(courseIdsOfTeacher(user, organizationId)));
        } else {
            quizzes = quizdao.findForStudent(organizationId, nonEmpty(courseIdsOfStudent(user, organizationId)));
        }

        Map<Long, String> courseNames = new HashMap<>();
        for (Course course : courseDao.findByOrganizationIdOrderByNameAsc(organizationId)) {
            courseNames.put(course.getId(), course.getName());
        }

        List<QuizSummary> result = new ArrayList<>();
        for (Quiz quiz : quizzes) {
            long attempts = user.isStudent() ? 0
                    : quizAttemptDao.countByOrganizationIdAndQuizId(organizationId, quiz.getId());
            result.add(new QuizSummary(quiz.getId(), quiz.getTitle(), quiz.getQuestions().size(),
                    quiz.getCourseId(), quiz.getCourseId() == null ? null : courseNames.get(quiz.getCourseId()),
                    quiz.isActive(), quiz.getCreatedBy(), attempts));
        }
        result.sort((a, b) -> Integer.compare(b.id(), a.id()));
        return result;
    }

    @Transactional
    public ResponseEntity<String> deleteQuiz(Integer id) {
        Quiz quiz = findManageable(id);
        quizdao.delete(quiz);
        auditService.log("QUIZ_DELETED", "Quiz", id, quiz.getTitle());
        return new ResponseEntity<>("Quiz deleted", HttpStatus.OK);
    }

    /** A student's own history. */
    public List<QuizAttempt> getMyAttempts() {
        AuthenticatedUser user = CurrentUser.get();
        return quizAttemptDao.findByOrganizationIdAndUsernameOrderByAttemptedAtDesc(
                CurrentUser.organizationId(), user.getUsername());
    }

    /** Results the logged-in staff member may see: all (admin) or only their own courses and quizzes (teacher). */
    @Transactional(readOnly = true)
    public List<QuizAttempt> getVisibleAttempts() {
        AuthenticatedUser user = CurrentUser.get();
        Long organizationId = CurrentUser.organizationId();

        if (user.isAdmin()) {
            return quizAttemptDao.findByOrganizationIdOrderByAttemptedAtDesc(organizationId);
        }

        List<Integer> ownQuizIds = new ArrayList<>();
        for (Quiz quiz : quizdao.findForTeacher(organizationId, user.getUsername(),
                nonEmpty(courseIdsOfTeacher(user, organizationId)))) {
            ownQuizIds.add(quiz.getId());
        }
        if (ownQuizIds.isEmpty()) {
            ownQuizIds.add(-1);
        }
        return quizAttemptDao.findForTeacher(organizationId,
                nonEmpty(courseIdsOfTeacher(user, organizationId)), ownQuizIds);
    }

    // ---------- access checks ----------

    /** A quiz the logged-in manager (admin, or teacher of the quiz) may change or delete. */
    private Quiz findManageable(Integer id) {
        AuthenticatedUser user = CurrentUser.get();
        Long organizationId = CurrentUser.organizationId();
        Quiz quiz = quizdao.findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz not found"));

        if (!user.isAdmin()) {
            boolean owner = user.getUsername().equals(quiz.getCreatedBy());
            boolean ownCourse = quiz.getCourseId() != null
                    && courseIdsOfTeacher(user, organizationId).contains(quiz.getCourseId());
            if (!owner && !ownCourse) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This quiz is not assigned to you");
            }
        }
        return quiz;
    }

    /** A quiz a student may take: same organization, active, and for the student's course (or organization-wide). */
    private Quiz findTakeable(Integer id) {
        AuthenticatedUser user = CurrentUser.get();
        Long organizationId = CurrentUser.organizationId();
        Quiz quiz = quizdao.findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz not found"));

        boolean allowed = quiz.isActive()
                && (quiz.getCourseId() == null
                || courseIdsOfStudent(user, organizationId).contains(quiz.getCourseId()));
        if (!allowed) {
            // Same answer as a missing quiz, so ids of other classes are not revealed
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz not found");
        }
        return quiz;
    }

    /** Teachers may only attach quizzes to their own courses; administrators to any course of the organization. */
    private void validateCourseForManager(Long courseId, AuthenticatedUser user, Long organizationId) {
        if (courseId == null) {
            return;
        }
        courseDao.findByIdAndOrganizationId(courseId, organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected course does not exist"));
        if (user.isTeacher() && !courseIdsOfTeacher(user, organizationId).contains(courseId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not assigned to this course");
        }
    }

    private Set<Long> courseIdsOfTeacher(AuthenticatedUser user, Long organizationId) {
        Set<Long> ids = new HashSet<>();
        for (Course c : courseDao.findByTeacher(user.getId(), organizationId)) {
            ids.add(c.getId());
        }
        return ids;
    }

    private Set<Long> courseIdsOfStudent(AuthenticatedUser user, Long organizationId) {
        Set<Long> ids = new HashSet<>();
        for (Course c : courseDao.findByStudent(user.getId(), organizationId)) {
            ids.add(c.getId());
        }
        return ids;
    }

    private Collection<Long> nonEmpty(Collection<Long> ids) {
        if (ids.isEmpty()) {
            List<Long> sentinel = new ArrayList<>();
            sentinel.add(NO_ID);
            return sentinel;
        }
        return ids;
    }
}
