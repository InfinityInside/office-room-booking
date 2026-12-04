package io.github.infinityinside.roombooking.grant;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.room.Room;
import io.github.infinityinside.roombooking.room.RoomRepository;
import io.github.infinityinside.roombooking.security.TestUsers;
import io.github.infinityinside.roombooking.user.AppUser;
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
class GrantAdminTests {

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private AccessGrantRepository grants;
    @Autowired private RoomRepository rooms;

    private String adminToken;
    private AccessGrant it;
    private AppUser itPerson;
    private Room huddle;

    @BeforeEach
    void setUp() {
        adminToken = testUsers.bearerForNewAdmin();                    // also creates ADMIN, held by 1 user
        it = grants.save(new AccessGrant("IT", "IT", GrantType.ROOM_ACCESS, ""));
        grants.save(new AccessGrant("MANAGEMENT", "Management", GrantType.ROOM_ACCESS, ""));
        itPerson = testUsers.create("IT");
        testUsers.create("IT");

        huddle = new Room("Huddle", 2, 3, "");
        huddle.update("Huddle", 2, 3, "", true, Set.of(), Set.of(it));
        rooms.save(huddle);
    }

    // List

    @Test
    void listsSystemGrantsFirstWithUsageNumbers() {
        assertThat(mvc.get().uri("/api/admin/grants").header(HttpHeaders.AUTHORIZATION, adminToken))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        [
                            { "code": "ADMIN", "type": "SYSTEM", "userCount": 1, "rooms": [] },
                            { "code": "IT", "type": "ROOM_ACCESS", "userCount": 2, "rooms": [ { "name": "Huddle" } ] },
                            { "code": "MANAGEMENT", "userCount": 0, "rooms": [] }
                        ]
                        """);
    }

    // Create

    @Test
    void createsARoomAccessGrant() {
        assertThat(post("""
                { "code": "FINANCE", "name": "  Finance " }
                """))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "code": "FINANCE", "name": "Finance", "type": "ROOM_ACCESS", "description": "", "active": true }
                        """);
    }

    @Test
    void rejectsTakenCodesAndNames() {
        assertThat(post("""
                { "code": "IT", "name": "Information technology" }
                """)).hasStatus(HttpStatus.CONFLICT);
        assertThat(post("""
                { "code": "MGMT", "name": "MANAGEMENT" }
                """)).hasStatus(HttpStatus.CONFLICT);
    }

    // Update

    @Test
    void changesOnlyTheGivenFields() {
        assertThat(patch(it, """
                { "name": "IT department" }
                """))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "code": "IT", "name": "IT department", "description": "", "active": true }
                        """);
    }

    @Test
    void deactivatingAGrantTakesAccessAwayAtOnce() {
        assertThat(patch(it, """
                { "active": false }
                """)).hasStatusOk();

        assertThat(mvc.get().uri("/api/rooms/" + huddle.getId())
                .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(itPerson)))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void systemGrantsCannotBeDeactivated() {
        AccessGrant admin = grants.findByCode(SystemGrants.ADMIN).orElseThrow();

        assertThat(patch(admin, """
                { "active": false }
                """))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "detail": "System grants can't be deactivated." }
                        """);
    }

    @Test
    void anEmptyChangeIs422() {
        assertThat(patch(it, "{}")).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    // Helpers

    private MockMvcRequestBuilder post(String json) {
        return mvc.post().uri("/api/admin/grants")
                .header(HttpHeaders.AUTHORIZATION, adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }

    private MockMvcRequestBuilder patch(AccessGrant grant, String json) {
        return mvc.patch().uri("/api/admin/grants/" + grant.getId())
                .header(HttpHeaders.AUTHORIZATION, adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }
}