package com.trinadh.quizapp.security;

import com.trinadh.quizapp.dao.MembershipDao;
import com.trinadh.quizapp.dao.OrganizationDao;
import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.model.Membership;
import com.trinadh.quizapp.model.Organization;
import com.trinadh.quizapp.model.OrganizationStatus;
import com.trinadh.quizapp.model.Permission;
import com.trinadh.quizapp.model.Role;
import com.trinadh.quizapp.model.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Reads "Authorization: Bearer <token>", validates it and signs the user in for this request.
 *
 * The user, the membership, the permissions and the organization status are always read from the
 * database, so deactivating a user, removing a member or suspending an organization takes effect on
 * the very next request.
 *
 * The token names ONE active workspace (organization or group). If the user is no longer a usable member
 * of it: owners (ADMIN / TUTOR) are refused (ACCOUNT_DISABLED); teachers and students simply continue
 * without a workspace, so they can still find and join another one.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    /** Request attribute with the reason a token was refused (TOKEN_EXPIRED, TOKEN_INVALID, ACCOUNT_DISABLED). */
    public static final String ERROR_ATTRIBUTE = "auth.error";

    private final JwtService jwtService;
    private final UserDao userDao;
    private final MembershipDao membershipDao;
    private final OrganizationDao organizationDao;

    public JwtAuthFilter(JwtService jwtService, UserDao userDao,
                         MembershipDao membershipDao, OrganizationDao organizationDao) {
        this.jwtService = jwtService;
        this.userDao = userDao;
        this.membershipDao = membershipDao;
        this.organizationDao = organizationDao;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header != null && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            JwtService.ParsedToken parsed = jwtService.parse(header.substring(7).trim());

            if (parsed.status() == JwtService.TokenStatus.VALID) {
                Optional<User> found = userDao.findByUsername(parsed.username());
                if (found.isPresent() && found.get().isActive() && authenticate(found.get(), parsed.organizationId())) {
                    // signed in
                } else {
                    request.setAttribute(ERROR_ATTRIBUTE, "ACCOUNT_DISABLED");
                }
            } else if (parsed.status() == JwtService.TokenStatus.EXPIRED) {
                request.setAttribute(ERROR_ATTRIBUTE, "TOKEN_EXPIRED");
            } else {
                request.setAttribute(ERROR_ATTRIBUTE, "TOKEN_INVALID");
            }
        }

        chain.doFilter(request, response);
    }

    /** Returns false when the user may not be signed in at all. */
    private boolean authenticate(User user, Long tokenOrganizationId) {
        Role role = user.getRole();
        boolean owner = role == Role.ADMIN || role == Role.TUTOR;

        Long organizationId = null;
        Set<Permission> permissions = EnumSet.noneOf(Permission.class);

        if (role != Role.SUPER_ADMIN) {
            Membership membership = tokenOrganizationId == null ? null
                    : membershipDao.findByUserIdAndOrganizationId(user.getId(), tokenOrganizationId).orElse(null);
            Organization organization = membership == null ? null
                    : organizationDao.findById(tokenOrganizationId).orElse(null);
            boolean usable = membership != null && membership.isActive()
                    && organization != null && organization.getStatus() == OrganizationStatus.ACTIVE;

            if (usable) {
                organizationId = tokenOrganizationId;
                if (owner) {
                    permissions.addAll(EnumSet.allOf(Permission.class));
                } else if (role == Role.TEACHER) {
                    permissions.addAll(membership.getPermissions());
                }
            } else if (owner) {
                return false;
            }
        }

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
        for (Permission permission : permissions) {
            authorities.add(new SimpleGrantedAuthority("PERM_" + permission.name()));
        }

        AuthenticatedUser principal = new AuthenticatedUser(
                user.getId(), user.getUsername(), role, organizationId, permissions);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, authorities));
        return true;
    }
}
