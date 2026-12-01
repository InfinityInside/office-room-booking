package io.github.infinityinside.roombooking.room;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads a room's confirmed bookings in a time range, for its timeline. */
@Repository
class RoomTimelineQuery {

    record Row(long id, Instant start, Instant end, long userId, String title) {
    }

    private final JdbcClient jdbc;

    RoomTimelineQuery(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Confirmed bookings of the room that overlap [from, to), sorted by start. */
    List<Row> findConfirmed(long roomId, Instant from, Instant to) {
        return jdbc.sql("""
                        select id, start_time, end_time, user_id, title
                        from booking
                        where room_id = :roomId
                          and status = 'CONFIRMED'
                          and tstzrange(start_time, end_time, '[)') && tstzrange(:from, :to, '[)')
                        order by start_time
                        """)
                .param("roomId", roomId)
                .param("from", utc(from))
                .param("to", utc(to))
                .query((rs, rowNumber) -> new Row(
                        rs.getLong("id"),
                        rs.getObject("start_time", OffsetDateTime.class).toInstant(),
                        rs.getObject("end_time", OffsetDateTime.class).toInstant(),
                        rs.getLong("user_id"),
                        rs.getString("title")))
                .list();
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}