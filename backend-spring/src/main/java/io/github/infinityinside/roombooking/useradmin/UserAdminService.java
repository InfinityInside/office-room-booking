package io.github.infinityinside.roombooking.useradmin;

import io.github.infinityinside.roombooking.error.ConflictException;
import io.github.infinityinside.roombooking.error.NotFoundException;
import io.github.infinityinside.roombooking.grant.AccessGrant;
import io.github.infinityinside.roombooking.grant.AccessGrantRepository;
import io.github.infinityinside.roombooking.grant.SystemGrants;
import io.github.infinityinside.roombooking.security.AuthenticatedUser;
import io.github.infinityinside.roombooking.user.AppUser;
import io.github.infinityinside.roombooking.user.AppUserRepository;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What admins can do with users. All methods are for admin endpoints only. */
@Service
public class UserAdminService {

    /** A user as the admin list shows them: a detached snapshot, safe to use outside the transaction. */
    public record UserView(long id, String firstName, String lastName, String email, boolean active, List<Long> grantIds) {
    }

    private static final Sort BY_NAME = Sort.by(
            Sort.Order.asc("lastName").ignoreCase(),
            Sort.Order.asc("firstName").ignoreCase(),
            Sort.Order.asc("id"));

    private final AppUserRepository users;
    private final AccessGrantRepository grants;
    private final AuthenticatedUser currentUser;

    public UserAdminService(AppUserRepository users, AccessGrantRepository grants, AuthenticatedUser currentUser) {
        this.users = users;
        this.grants = grants;
        this.currentUser = currentUser;
    }

    /** One page of users, sorted by last name. Pages are numbered from 1. */
    @Transactional(readOnly = true)
    public Page<UserView> find(@Nullable String text, int page, int size) {
        Specification<AppUser> filter = text == null || text.isBlank()
                ? Specification.allOf()
                : UserSpecifications.matches(text.strip());
        return users.findAll(filter, PageRequest.of(page - 1, size, BY_NAME))
                .map(UserAdminService::toView);
    }

    /** Idempotent: a user who already has the grant keeps it. */
    @Transactional
    public void assignGrant(long userId, long grantId) {
        findUser(userId).addGrant(findGrant(grantId));
    }

    /** Idempotent: a user without the grant stays without it. Nobody can remove their own Admin grant. */
    @Transactional
    public void removeGrant(long userId, long grantId) {
        AppUser user = findUser(userId);
        AccessGrant grant = findGrant(grantId);
        if (userId == currentUser.id() && SystemGrants.ADMIN.equals(grant.getCode())) {
            throw new ConflictException("You can't remove your own Admin grant.");
        }
        user.removeGrant(grant);
    }

    /** Nobody can deactivate their own account. */
    @Transactional
    public UserView setActive(long userId, boolean active) {
        if (!active && userId == currentUser.id()) {
            throw new ConflictException("You can't deactivate your own account.");
        }
        AppUser user = findUser(userId);
        user.setActive(active);
        return toView(user);
    }

    private AppUser findUser(long id) {
        return users.findById(id).orElseThrow(() -> NotFoundException.of("User", id));
    }

    private AccessGrant findGrant(long id) {
        return grants.findById(id).orElseThrow(() -> NotFoundException.of("Grant", id));
    }

    private static UserView toView(AppUser user) {
        List<Long> grantIds = user.getGrants().stream().map(AccessGrant::getId).sorted().toList();
        return new UserView(user.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                user.isActive(), grantIds);
    }
}