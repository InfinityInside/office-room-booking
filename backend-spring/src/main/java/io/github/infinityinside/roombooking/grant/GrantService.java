package io.github.infinityinside.roombooking.grant;

import io.github.infinityinside.roombooking.error.ConflictException;
import io.github.infinityinside.roombooking.error.InvalidInputException;
import io.github.infinityinside.roombooking.error.NotFoundException;
import io.github.infinityinside.roombooking.grant.GrantUsageQuery.RoomRef;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GrantService {

    /** A grant with what the admin overview shows about it. */
    public record GrantOverview(AccessGrant grant, long userCount, List<RoomRef> rooms) {
    }

    /** System grants first (they come first in GrantType), then by name. */
    private static final Comparator<AccessGrant> SYSTEM_FIRST_THEN_NAME =
            Comparator.comparing(AccessGrant::getType)
                    .thenComparing(AccessGrant::getName, String.CASE_INSENSITIVE_ORDER);

    private final AccessGrantRepository grants;
    private final GrantUsageQuery usage;

    public GrantService(AccessGrantRepository grants, GrantUsageQuery usage) {
        this.grants = grants;
        this.usage = usage;
    }

    @Transactional(readOnly = true)
    public List<GrantOverview> overview() {
        Map<Long, Long> userCounts = usage.userCounts();
        Map<Long, List<RoomRef>> rooms = usage.roomsRequiring();
        return grants.findAll().stream()
                .sorted(SYSTEM_FIRST_THEN_NAME)
                .map(grant -> new GrantOverview(
                        grant,
                        userCounts.getOrDefault(grant.getId(), 0L),
                        rooms.getOrDefault(grant.getId(), List.of())))
                .toList();
    }

    /** Creates a room-access grant. System grants are defined in code, never through the API. */
    @Transactional
    public AccessGrant create(String code, String name, @Nullable String description) {
        String trimmedName = name.strip();
        if (grants.existsByCode(code)) {
            throw new ConflictException("A grant with the code %s already exists.".formatted(code));
        }
        if (grants.existsByNameIgnoringCase(trimmedName)) {
            throw new ConflictException("A grant named %s already exists.".formatted(trimmedName));
        }
        return grants.save(new AccessGrant(code, trimmedName, GrantType.ROOM_ACCESS,
                Objects.requireNonNullElse(description, "")));
    }

    /** Changes only the fields that are given (PATCH). */
    @Transactional
    public AccessGrant update(long id, @Nullable String name, @Nullable String description, @Nullable Boolean active) {
        if (name == null && description == null && active == null) {
            throw new InvalidInputException("request", "Send at least one field to change.");
        }
        AccessGrant grant = grants.findById(id).orElseThrow(() -> NotFoundException.of("Grant", id));
        if (name != null) {
            String trimmedName = name.strip();
            if (grants.existsByNameIgnoringCaseExcept(trimmedName, id)) {
                throw new ConflictException("A grant named %s already exists.".formatted(trimmedName));
            }
            grant.rename(trimmedName);
        }
        if (description != null) {
            grant.changeDescription(description);
        }
        if (active != null) {
            grant.setActive(active);   // SystemGrantChangeException (409) for deactivating a system grant
        }
        grants.flush();
        return grant;
    }
}