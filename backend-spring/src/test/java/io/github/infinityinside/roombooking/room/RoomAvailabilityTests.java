package io.github.infinityinside.roombooking.room;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.booking.Booking;
import io.github.infinityinside.roombooking.booking.BookingRepository;
import io.github.infinityinside.roombooking.security.TestUsers;
import io.github.infinityinside.roombooking.user.AppUser;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class RoomAvailabilityTests {

    private static final Instant NINE = Instant.parse("2030-01-10T09:00:00Z");
    private static final Instant TEN = Instant.parse("2030-01-10T10:00:00Z");

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private RoomRepository rooms;
    @Autowired private BookingRepository bookings;

    private String token;

    @BeforeEach
    void createRoomsAndBookings() {
        AppUser user = testUsers.create();
        token = testUsers.bearer(user);

        Room aurora = rooms.save(new Room("Aurora", 1, 6, ""));
        Room cosmos = rooms.save(new Room("Cosmos", 2, 4, ""));

        bookings.save(new Booking(aurora, user, "Standup", "", NINE, TEN, NINE.minusSeconds(86_400)));

        Booking cancelled = new Booking(cosmos, user, "Cancelled", "", NINE, TEN, NINE.minusSeconds(86_400));
        cancelled.cancel(NINE.minusSeconds(3_600));
        bookings.save(cancelled);
    }

    @Test
    void overlappingConfirmedBookingsMakeARoomUnavailable() {
        assertThat(search("2030-01-10T09:30:00Z", "2030-01-10T10:30:00Z"))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        [
                            { "room": { "name": "Aurora" }, "available": false },
                            { "room": { "name": "Cosmos" }, "available": true }
                        ]
                        """);
    }

    @Test
    void aSearchStartingWhenABookingEndsIsAvailable() {
        assertThat(search("2030-01-10T10:00:00Z", "2030-01-10T11:00:00Z"))
                .bodyJson()
                .extractingPath("$[?(@.room.name == 'Aurora')].available")
                .asArray()
                .containsExactly(true);
    }

    @Test
    void filtersStillApply() {
        assertThat(search("2030-01-10T09:30:00Z", "2030-01-10T10:30:00Z").param("floor", "2"))
                .bodyJson()
                .extractingPath("$[*].room.name")
                .asArray()
                .containsExactly("Cosmos");
    }

    @Test
    void rejectsAnEndThatIsNotAfterTheStart() {
        assertThat(search("2030-01-10T10:00:00Z", "2030-01-10T10:00:00Z"))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .extractingPath("$.errors[0].field")
                .isEqualTo("end");
    }

    @Test
    void requiresStartAndEnd() {
        assertThat(mvc.get().uri("/api/rooms/availability").header(HttpHeaders.AUTHORIZATION, token))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    private MockMvcRequestBuilder search(String start, String end) {
        return mvc.get().uri("/api/rooms/availability")
                .param("start", start)
                .param("end", end)
                .header(HttpHeaders.AUTHORIZATION, token);
    }
}