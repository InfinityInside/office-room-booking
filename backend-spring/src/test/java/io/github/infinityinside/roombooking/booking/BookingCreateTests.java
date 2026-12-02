package io.github.infinityinside.roombooking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.grant.AccessGrant;
import io.github.infinityinside.roombooking.grant.AccessGrantRepository;
import io.github.infinityinside.roombooking.grant.GrantType;
import io.github.infinityinside.roombooking.room.Room;
import io.github.infinityinside.roombooking.room.RoomRepository;
import io.github.infinityinside.roombooking.security.TestUsers;
import io.github.infinityinside.roombooking.user.AppUser;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class BookingCreateTests {

    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private RoomRepository rooms;
    @Autowired private BookingRepository bookings;
    @Autowired private AccessGrantRepository grants;

    private AppUser me;
    private String token;
    private Room aurora;

    @BeforeEach
    void setUp() {
        me = testUsers.create();
        token = testUsers.bearer(me);
        aurora = rooms.save(new Room("Aurora", 1, 6, ""));
    }

    @Test
    void createsABooking() {
        assertThat(post(aurora, "  Sprint review ", tomorrowAt(10, 0), tomorrowAt(11, 0)))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "room": { "id": %d, "name": "Aurora" }, "title": "Sprint review", "description": "",
                          "start": "%s", "end": "%s", "status": "CONFIRMED" }
                        """.formatted(aurora.getId(), tomorrowAt(10, 0), tomorrowAt(11, 0)));
    }

    @Test
    void overlappingAConfirmedBookingIs409() {
        bookings.save(new Booking(aurora, me, "Existing", "", tomorrowAt(10, 0), tomorrowAt(11, 0), Instant.now()));

        assertThat(post(aurora, "Clash", tomorrowAt(10, 30), tomorrowAt(11, 30)))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "detail": "This room is already booked at that time." }
                        """);
    }

    @Test
    void backToBackBookingsAreFine() {
        bookings.save(new Booking(aurora, me, "Existing", "", tomorrowAt(10, 0), tomorrowAt(11, 0), Instant.now()));

        assertThat(post(aurora, "Right after", tomorrowAt(11, 0), tomorrowAt(12, 0)))
                .hasStatus(HttpStatus.CREATED);
    }

    @Test
    void ruleViolationsAre422() {
        assertThat(post(aurora, "Off grid", tomorrowAt(10, 5), tomorrowAt(11, 0)))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .extractingPath("$.errors[0].field")
                .isEqualTo("start");
    }

    @Test
    void roomsTheUserCannotBookAre404() {
        AccessGrant it = grants.save(new AccessGrant("IT", "IT", GrantType.ROOM_ACCESS, ""));
        Room huddle = new Room("Huddle", 2, 3, "");
        huddle.update("Huddle", 2, 3, "", true, Set.of(), Set.of(it));
        rooms.save(huddle);

        assertThat(post(huddle, "Sneaky", tomorrowAt(10, 0), tomorrowAt(11, 0)))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    // Helpers

    private static Instant tomorrowAt(int hour, int minute) {
        return LocalDate.now(WARSAW).plusDays(1).atTime(hour, minute).atZone(WARSAW).toInstant();
    }

    private MockMvcRequestBuilder post(Room room, String title, Instant start, Instant end) {
        return mvc.post().uri("/api/bookings")
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "roomId": %d, "title": "%s", "start": "%s", "end": "%s" }
                        """.formatted(room.getId(), title, start, end));
    }
}