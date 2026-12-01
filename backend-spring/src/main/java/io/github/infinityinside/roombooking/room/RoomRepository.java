package io.github.infinityinside.roombooking.room;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

    @EntityGraph(Room.WITH_DETAILS)
    List<Room> findAllByOrderByFloorAscNameAsc();

    @Override
    @EntityGraph(Room.WITH_DETAILS)
    List<Room> findAll(Specification<Room> specification, Sort sort);

    @Override
    @EntityGraph(Room.WITH_DETAILS)
    Optional<Room> findOne(Specification<Room> specification);

    /** Of the given rooms, those with a confirmed booking that overlaps [start, end). */
    @Query(value = """
            select distinct b.room_id
            from booking b
            where b.status = 'CONFIRMED'
              and b.room_id in (:roomIds)
              and tstzrange(b.start_time, b.end_time, '[)')
                  && tstzrange(cast(:start as timestamptz), cast(:end as timestamptz), '[)')
            """, nativeQuery = true)
    List<Long> findRoomIdsBookedBetween(Collection<Long> roomIds, Instant start, Instant end);

    @Query("select count(r) > 0 from Room r where lower(r.name) = lower(:name)")
    boolean existsByNameIgnoringCase(String name);

    @Query("select count(r) > 0 from Room r where lower(r.name) = lower(:name) and r.id <> :id")
    boolean existsByNameIgnoringCaseExcept(String name, Long id);
}