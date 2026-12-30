package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.Questiondao;
import com.trinadh.quizapp.model.CategoryCount;
import com.trinadh.quizapp.model.Question;
import com.trinadh.quizapp.security.AuthenticatedUser;
import com.trinadh.quizapp.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Question bank of one organization. Controllers decide who may call; this class keeps data inside the organization. */
@Service
public class QuestionService {

    @Autowired
    Questiondao questiondao;

    @Autowired
    AuditService auditService;

    public ResponseEntity<List<Question>> getAllQuestions() {
        return new ResponseEntity<>(questiondao.findByOrganizationId(CurrentUser.organizationId()), HttpStatus.OK);
    }

    public List<Question> getQuestionsByCategory(String category) {
        return questiondao.findByOrganizationIdAndCategory(CurrentUser.organizationId(), category);
    }

    public ResponseEntity<String> addQuestions(Question question) {
        AuthenticatedUser user = CurrentUser.get();
        validateRightAnswer(question);
        question.setId(null); // always create a new row
        // Owner is always taken from the login, never from the request body
        question.setOrganizationId(user.getOrganizationId());
        question.setCreatedBy(user.getUsername());
        questiondao.save(question);
        return new ResponseEntity<>("success", HttpStatus.CREATED);
    }

    public List<CategoryCount> getCategories() {
        return questiondao.findCategoryCounts(CurrentUser.organizationId());
    }

    public ResponseEntity<String> updateQuestion(Integer id, Question updated) {
        Question existing = findOwned(id);
        validateRightAnswer(updated);

        existing.setCategory(updated.getCategory());
        existing.setDifficultyLevel(updated.getDifficultyLevel());
        existing.setQuestionTitle(updated.getQuestionTitle());
        existing.setOption1(updated.getOption1());
        existing.setOption2(updated.getOption2());
        existing.setOption3(updated.getOption3());
        existing.setOption4(updated.getOption4());
        existing.setRightAnswer(updated.getRightAnswer());
        questiondao.save(existing);

        return new ResponseEntity<>("updated", HttpStatus.OK);
    }

    public ResponseEntity<String> deleteQuestion(Integer id) {
        Question existing = findOwned(id);
        // If the question belongs to a quiz, the database refuses and GlobalExceptionHandler returns 409
        questiondao.delete(existing);
        auditService.log("QUESTION_DELETED", "Question", id, existing.getCategory());
        return new ResponseEntity<>("deleted", HttpStatus.OK);
    }

    /**
     * A question of the user's own organization. A teacher may change only questions they wrote;
     * the organization administrator may change all of them. Other organizations get "not found".
     */
    private Question findOwned(Integer id) {
        AuthenticatedUser user = CurrentUser.get();
        Question question = questiondao.findByIdAndOrganizationId(id, CurrentUser.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Question not found"));

        boolean owner = user.getUsername().equals(question.getCreatedBy());
        if (!user.isAdmin() && !owner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only change questions you created");
        }
        return question;
    }

    private void validateRightAnswer(Question q) {
        String right = q.getRightAnswer();
        if (!right.equals(q.getOption1()) && !right.equals(q.getOption2())
                && !right.equals(q.getOption3()) && !right.equals(q.getOption4())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The correct answer must match one of the four options");
        }
    }
}
