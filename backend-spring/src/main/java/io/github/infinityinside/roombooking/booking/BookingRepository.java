package io.github.infinityinside.roombooking.booking;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    /** The user's bookings with the given status that haven't ended yet. */
    @EntityGraph(attributePaths = "room")
    @Query("select b from Booking b where b.user.id = :userId and b.status = :status and b.endTime > :now")
    Page<Booking> findUpcoming(Long userId, BookingStatus status, Instant now, Pageable pageable);

    /** The user's bookings that have ended, or have the given (cancelled) status. */
    @EntityGraph(attributePaths = "room")
    @Query("select b from Booking b where b.user.id = :userId and (b.endTime <= :now or b.status = :status)")
    Page<Booking> findPast(Long userId, BookingStatus status, Instant now, Pageable pageable);

    @EntityGraph(attributePaths = "room")
    Optional<Booking> findWithRoomById(Long id);

    @Override
    @EntityGraph(attributePaths = {"room", "user"})
    Page<Booking> findAll(Specification<Booking> specification, Pageable pageable);
}