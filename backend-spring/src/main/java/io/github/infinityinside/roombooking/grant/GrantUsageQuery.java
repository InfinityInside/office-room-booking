package io.github.infinityinside.roombooking.grant;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Who holds and which rooms require each grant, for all grants at once. */
@Repository
class GrantUsageQuery {

    record RoomRef(long id, String name) {
    }

    private record UserCount(long grantId, long count) {
    }

    private record GrantRoom(long grantId, RoomRef room) {
    }

    private final JdbcClient jdbc;

    GrantUsageQuery(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Grant id → number of users holding it. Grants nobody holds are missing. */
    Map<Long, Long> userCounts() {
        return jdbc.sql("select grant_id, count(*) as holders from user_grant group by grant_id")
                .query((rs, rowNumber) -> new UserCount(rs.getLong("grant_id"), rs.getLong("holders")))
                .list().stream()
                .collect(Collectors.toMap(UserCount::grantId, UserCount::count));
    }

    /** Grant id → rooms requiring it, sorted by name. Grants no room requires are missing. */
    Map<Long, List<RoomRef>> roomsRequiring() {
        return jdbc.sql("""
                        select rg.grant_id, r.id, r.name
                        from room_grant rg
                        join room r on r.id = rg.room_id
                        order by r.name
                        """)
                .query((rs, rowNumber) -> new GrantRoom(
                        rs.getLong("grant_id"), new RoomRef(rs.getLong("id"), rs.getString("name"))))
                .list().stream()
                .collect(Collectors.groupingBy(
                        GrantRoom::grantId,
                        Collectors.mapping(GrantRoom::room, Collectors.toList())));
    }
}