package com.trinadh.quizapp.dao;

import com.trinadh.quizapp.model.Role;
import com.trinadh.quizapp.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * "OrganizationId" lookups go through the memberships table, so one organization can never reach
 * another organization's users, and one person can belong to several organizations.
 */
public interface UserDao extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByRole(Role role);

    @Query("select u from User u where u.id = :id and u.id in "
            + "(select m.userId from Membership m where m.organizationId = :orgId)")
    Optional<User> findByIdAndOrganizationId(@Param("id") Long id, @Param("orgId") Long organizationId);

    @Query("select u from User u where u.role in :roles and u.id in "
            + "(select m.userId from Membership m where m.organizationId = :orgId)")
    List<User> findByOrganizationIdAndRoleIn(@Param("orgId") Long organizationId,
                                             @Param("roles") Collection<Role> roles);

    @Query("select u from User u where u.role = :role and u.id in "
            + "(select m.userId from Membership m where m.organizationId = :orgId)")
    List<User> findByOrganizationIdAndRole(@Param("orgId") Long organizationId, @Param("role") Role role);

    @Query("select u from User u where u.role = :role and u.id in :ids and u.id in "
            + "(select m.userId from Membership m where m.organizationId = :orgId)")
    List<User> findByOrganizationIdAndRoleAndIdIn(@Param("orgId") Long organizationId, @Param("role") Role role,
                                                  @Param("ids") Collection<Long> ids);

    List<User> findByRole(Role role);

    @Query("select count(u) from User u where u.role = :role and u.id in "
            + "(select m.userId from Membership m where m.organizationId = :orgId)")
    long countByOrganizationIdAndRole(@Param("orgId") Long organizationId, @Param("role") Role role);

    long countByRole(Role role);
}
