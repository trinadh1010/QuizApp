package com.trinadh.quizapp.bootstrap;

import com.trinadh.quizapp.model.Organization;
import com.trinadh.quizapp.model.OrganizationStatus;
import com.trinadh.quizapp.model.OrganizationType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Moves data created before multi-organization support into one default organization.
 *
 * It runs at every start and is safe to repeat: it only touches rows that have no organization yet.
 * Hibernate (ddl-auto=update) has already added the new columns and tables when this runs.
 */
@Component
@Order(1)
public class LegacyDataMigrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LegacyDataMigrator.class);
    static final String DEFAULT_ORG_CODE = "ORG-DEFAULT";

    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        dropOldRoleConstraint();

        // Databases from before "memberships" still have users.organization_id; a fresh database does not.
        boolean oldUserLink = columnExists("users", "organization_id");

        long orphanUsers = oldUserLink
                ? count("select count(*) from users where organization_id is null and role <> 'SUPER_ADMIN' "
                + "and id not in (select user_id from memberships)")
                : 0;
        long orphanQuestions = count("select count(*) from questions where organization_id is null");
        long orphanQuizzes = count("select count(*) from quiz where organization_id is null");
        long orphanAttempts = count("select count(*) from quiz_attempt where organization_id is null");

        if (orphanUsers + orphanQuestions + orphanQuizzes + orphanAttempts > 0) {
            Long orgId = findOrCreateDefaultOrganization();
            if (oldUserLink) {
                for (String permission : new String[]{"CREATE_QUIZ", "MANAGE_QUESTIONS", "DELETE_QUIZ", "VIEW_RESULTS"}) {
                    em.createNativeQuery("insert into user_permissions (user_id, permission) "
                                    + "select u.id, :perm from users u "
                                    + "where u.role = 'TEACHER' and u.organization_id is null "
                                    + "and not exists (select 1 from user_permissions p where p.user_id = u.id and p.permission = :perm)")
                            .setParameter("perm", permission)
                            .executeUpdate();
                }
                update("update users set organization_id = :org where organization_id is null and role <> 'SUPER_ADMIN' "
                        + "and id not in (select user_id from memberships)", orgId);
            }
            update("update questions set organization_id = :org where organization_id is null", orgId);
            update("update quiz set organization_id = :org where organization_id is null", orgId);
            update("update quiz_attempt set organization_id = :org where organization_id is null", orgId);
            log.info("Moved existing data into the default organization (id {}): {} user(s), {} question(s), "
                            + "{} quiz(zes), {} attempt(s).", orgId, orphanUsers, orphanQuestions, orphanQuizzes, orphanAttempts);
        }

        if (oldUserLink) {
            convertUserLinksToMemberships();
        }

        // Rows created before these columns existed
        em.createNativeQuery("update users set active = true where active is null").executeUpdate();
        em.createNativeQuery("update quiz set active = true where active is null").executeUpdate();
    }

    /**
     * One-time conversion: every "user belongs to one organization" link becomes a membership, the old
     * per-user permissions move to the membership, and the old column is dropped. Afterwards the
     * column no longer exists, so this never runs twice.
     */
    private void convertUserLinksToMemberships() {
        int created = em.createNativeQuery(
                "insert into memberships (user_id, organization_id, active, created_at) "
                        + "select u.id, u.organization_id, coalesce(u.active, true), now() from users u "
                        + "where u.organization_id is not null and u.role <> 'SUPER_ADMIN' "
                        + "and not exists (select 1 from memberships m where m.user_id = u.id and m.organization_id = u.organization_id)")
                .executeUpdate();
        em.createNativeQuery(
                "insert into membership_permissions (membership_id, permission) "
                        + "select m.id, p.permission from user_permissions p "
                        + "join users u on u.id = p.user_id and u.role = 'TEACHER' "
                        + "join memberships m on m.user_id = u.id and m.organization_id = u.organization_id "
                        + "where not exists (select 1 from membership_permissions mp "
                        + "where mp.membership_id = m.id and mp.permission = p.permission)")
                .executeUpdate();
        em.createNativeQuery("alter table users drop column organization_id").executeUpdate();
        log.info("Converted {} user-organization link(s) to memberships and removed users.organization_id.", created);
    }

    private boolean columnExists(String table, String column) {
        return count("select count(*) from information_schema.columns where table_schema = current_schema() "
                + "and table_name = '" + table + "' and column_name = '" + column + "'") > 0;
    }

    /**
     * Older databases have a CHECK constraint that only allows the old roles, and Hibernate does not
     * change existing constraints. Without this, inserting a SUPER_ADMIN would fail.
     */
    private void dropOldRoleConstraint() {
        em.createNativeQuery(
                "DO $$ DECLARE r record; BEGIN "
                        + "FOR r IN SELECT conname FROM pg_constraint "
                        + "WHERE conrelid = CAST('users' AS regclass) AND contype = 'c' "
                        + "LOOP EXECUTE 'ALTER TABLE users DROP CONSTRAINT ' || quote_ident(r.conname); END LOOP; "
                        + "END $$").executeUpdate();
    }

    private Long findOrCreateDefaultOrganization() {
        var existing = em.createQuery("select o.id from Organization o where o.orgCode = :code", Long.class)
                .setParameter("code", DEFAULT_ORG_CODE)
                .getResultList();
        if (!existing.isEmpty()) {
            return existing.get(0);
        }

        Organization organization = new Organization();
        organization.setOrgCode(DEFAULT_ORG_CODE);
        organization.setName("Default Organization");
        organization.setType(OrganizationType.OTHER);
        organization.setOfficialEmail("default-organization@example.invalid");
        organization.setContactNumber("0000000000");
        organization.setAddress("Created automatically for data that existed before organizations were introduced");
        organization.setStatus(OrganizationStatus.ACTIVE);
        organization.setStatusChangedAt(LocalDateTime.now());
        em.persist(organization);
        em.flush();
        return organization.getId();
    }

    private long count(String sql) {
        Object result = em.createNativeQuery(sql).getSingleResult();
        return ((Number) result).longValue();
    }

    private void update(String sql, Long orgId) {
        em.createNativeQuery(sql).setParameter("org", orgId).executeUpdate();
    }
}
