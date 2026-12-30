package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.dto.SimpleRegistrationRequest;
import com.trinadh.quizapp.model.Organization;
import com.trinadh.quizapp.model.Role;
import com.trinadh.quizapp.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Public sign-up of teachers, students and private tutors. Nobody can register as an organization owner here. */
@Service
public class SelfRegistrationService {

    @Autowired private UserDao userDao;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private GroupService groupService;
    @Autowired private AuditService auditService;

    @Transactional
    public User register(Role role, SimpleRegistrationRequest request) {
        if (role != Role.TEACHER && role != Role.STUDENT && role != Role.TUTOR) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This kind of account cannot be registered here");
        }
        String username = request.username().trim();
        if (userDao.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This username is already taken");
        }
        if (role == Role.TUTOR && (request.groupName() == null || request.groupName().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give your first group a name");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim());
        user.setActive(true);
        user = userDao.save(user);

        Long workspaceId = null;
        if (role == Role.TUTOR) {
            Organization group = groupService.createGroup(user, request.groupName(), true);
            user.setLastOrganizationId(group.getId());
            userDao.save(user);
            workspaceId = group.getId();
        }
        auditService.logAs(username, role.name(), workspaceId, "SELF_REGISTERED", "User", user.getId(), role.name());
        return user;
    }
}
