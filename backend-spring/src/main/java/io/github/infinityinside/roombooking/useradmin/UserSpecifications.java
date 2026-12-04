package io.github.infinityinside.roombooking.useradmin;

import io.github.infinityinside.roombooking.persistence.LikePatterns;
import io.github.infinityinside.roombooking.user.AppUser;
import jakarta.persistence.criteria.Expression;
import org.springframework.data.jpa.domain.Specification;

final class UserSpecifications {

    private UserSpecifications() {
    }

    /** The full name or email contains the text, ignoring case. */
    static Specification<AppUser> matches(String text) {
        String pattern = LikePatterns.contains(text);
        return (user, query, cb) -> {
            Expression<String> fullName = cb.concat(cb.concat(user.get("firstName"), " "), user.get("lastName"));
            return cb.or(
                    cb.like(cb.lower(fullName), pattern, LikePatterns.ESCAPE),
                    cb.like(cb.lower(user.get("email")), pattern, LikePatterns.ESCAPE));
        };
    }
}