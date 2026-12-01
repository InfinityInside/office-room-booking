package io.github.infinityinside.roombooking.room;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.booking.Booking;
import io.github.infinityinside.roombooking.booking.BookingRepository;
import io.github.infinityinside.roombooking.grant.AccessGrant;
import io.github.infinityinside.roombooking.grant.AccessGrantRepository;
import io.github.infinityinside.roombooking.grant.GrantType;
import io.github.infinityinside.roombooking.security.TestUsers;
import io.github.infinityinside.roombooking.user.AppUser;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** The office zone is Europe/Warsaw, UTC+1 in January: 10 January runs from 09T23:00Z to 10T23:00Z. */
@IntegrationTest
@Transactional
class RoomTimelineTests {

    private static final Instant BOOKED_AT = Instant.parse("2030-01-01T12:00:00Z");

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private RoomRepository rooms;
    @Autowired private BookingRepository bookings;
    @Autowired private AccessGrantRepository grants;

    private AppUser me;
    private String myToken;
    private Room aurora;

    @BeforeEach
    void createBookings() {
        me = testUsers.create();
        myToken = testUsers.bearer(me);
        AppUser colleague = testUsers.create();
        aurora = rooms.save(new Room("Aurora", 1, 6, ""));

        book(colleague, "Their meeting", "2030-01-10T12:00:00Z", "2030-01-10T13:00:00Z");
        book(me, "Early standup", "2030-01-09T23:30:00Z", "2030-01-10T00:00:00Z");   // 00:30 on the 10th in Warsaw
        book(me, "Too late", "2030-01-10T23:30:00Z", "2030-01-11T00:00:00Z");        // 00:30 on the 11th in Warsaw

        Booking cancelled = book(me, "Cancelled", "2030-01-10T15:00:00Z", "2030-01-10T16:00:00Z");
        cancelled.cancel(BOOKED_AT);
        bookings.flush();
    }

    @Test
    void returnsTheDaysConfirmedBookingsInTheOfficeTimeZoneSortedByStart() {
        assertThat(timeline(aurora, "2030-01-10", myToken))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        [
                            { "id": %d, "start": "2030-01-09T23:30:00Z", "end": "2030-01-10T00:00:00Z",
                              "own": true, "title": "Early standup" },
                            { "id": %d, "start": "2030-01-10T12:00:00Z", "end": "2030-01-10T13:00:00Z",
                              "own": false }
                        ]
                        """.formatted(idOf("Early standup"), idOf("Their meeting")));
    }

    @Test
    void restrictedRoomsAre404ForUsersWhoCannotBookThem() {
        AccessGrant it = grants.save(new AccessGrant("IT", "IT", GrantType.ROOM_ACCESS, ""));
        Room huddle = new Room("Huddle", 2, 3, "");
        huddle.update("Huddle", 2, 3, "", true, Set.of(), Set.of(it));
        rooms.save(huddle);

        assertThat(timeline(huddle, "2030-01-10", myToken)).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void requiresADate() {
        assertThat(mvc.get().uri("/api/rooms/" + aurora.getId() + "/bookings")
                .header(HttpHeaders.AUTHORIZATION, myToken))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    private Booking book(AppUser user, String title, String start, String end) {
        return bookings.save(new Booking(aurora, user, title, "", Instant.parse(start), Instant.parse(end), BOOKED_AT));
    }

    private long idOf(String title) {
        return bookings.findAll().stream()
                .filter(booking -> booking.getTitle().equals(title))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private MockMvcRequestBuilder timeline(Room room, String date, String bearer) {
        return mvc.get().uri("/api/rooms/" + room.getId() + "/bookings")
                .param("date", date)
                .header(HttpHeaders.AUTHORIZATION, bearer);
    }
}