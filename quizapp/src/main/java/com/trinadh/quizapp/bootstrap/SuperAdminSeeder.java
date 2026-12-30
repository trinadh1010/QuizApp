package com.trinadh.quizapp.bootstrap;

import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.model.Role;
import com.trinadh.quizapp.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the platform's Super Administrator on first start, from environment settings.
 * There is intentionally no public way to become a Super Administrator.
 */
@Component
@Order(2)
public class SuperAdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminSeeder.class);

    @Autowired private UserDao userDao;
    @Autowired private PasswordEncoder passwordEncoder;

    @Value("${app.super-admin.username:}") private String username;
    @Value("${app.super-admin.password:}") private String password;
    @Value("${app.super-admin.email:}") private String email;

    @Override
    public void run(ApplicationArguments args) {
        if (userDao.existsByRole(Role.SUPER_ADMIN)) {
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            log.warn("No Super Administrator exists. Set SUPER_ADMIN_USERNAME and SUPER_ADMIN_PASSWORD "
                    + "(see .env.example) and restart, otherwise nobody can approve organizations.");
            return;
        }
        if (password.length() < 8) {
            log.warn("SUPER_ADMIN_PASSWORD is too short (minimum 8 characters). Super Administrator was not created.");
            return;
        }
        if (userDao.existsByUsername(username.trim())) {
            log.warn("The username '{}' from SUPER_ADMIN_USERNAME already belongs to another account. "
                    + "Choose a different username.", username.trim());
            return;
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(Role.SUPER_ADMIN);
        user.setFullName("Platform Administrator");
        user.setEmail(email.isBlank() ? null : email.trim());
        user.setActive(true);
        userDao.save(user);

        log.info("Super Administrator '{}' was created.", user.getUsername());
    }
}
