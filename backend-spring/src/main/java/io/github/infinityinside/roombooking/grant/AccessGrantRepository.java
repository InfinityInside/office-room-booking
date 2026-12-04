package io.github.infinityinside.roombooking.grant;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AccessGrantRepository extends JpaRepository<AccessGrant, Long> {

    Optional<AccessGrant> findByCode(String code);

    boolean existsByCode(String code);

    @Query("select count(g) > 0 from AccessGrant g where lower(g.name) = lower(:name)")
    boolean existsByNameIgnoringCase(String name);

    @Query("select count(g) > 0 from AccessGrant g where lower(g.name) = lower(:name) and g.id <> :id")
    boolean existsByNameIgnoringCaseExcept(String name, Long id);
}