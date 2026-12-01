package io.github.infinityinside.roombooking.room;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

    @EntityGraph(Room.WITH_DETAILS)
    List<Room> findAllByOrderByFloorAscNameAsc();

    @Override
    @EntityGraph(Room.WITH_DETAILS)
    List<Room> findAll(Specification<Room> specification, Sort sort);

    @Override
    @EntityGraph(Room.WITH_DETAILS)
    Optional<Room> findOne(Specification<Room> specification);
}