package io.github.infinityinside.roombooking.room;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.equipment.EquipmentType;
import io.github.infinityinside.roombooking.equipment.EquipmentTypeRepository;
import io.github.infinityinside.roombooking.grant.AccessGrant;
import io.github.infinityinside.roombooking.grant.AccessGrantRepository;
import io.github.infinityinside.roombooking.grant.GrantType;
import io.github.infinityinside.roombooking.grant.SystemGrants;
import io.github.infinityinside.roombooking.security.TestUsers;
import java.util.List;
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
class RoomAdminTests {

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private RoomRepository rooms;
    @Autowired private EquipmentTypeRepository equipmentTypes;
    @Autowired private AccessGrantRepository grants;

    private String adminToken;
    private EquipmentType tv;
    private EquipmentType whiteboard;
    private AccessGrant it;

    @BeforeEach
    void setUp() {
        adminToken = testUsers.bearerForNewAdmin();
        tv = equipmentTypes.save(new EquipmentType("TV", "TV"));
        whiteboard = equipmentTypes.save(new EquipmentType("WHITEBOARD", "Whiteboard"));
        it = grants.save(new AccessGrant("IT", "IT", GrantType.ROOM_ACCESS, ""));
    }

    // Create

    @Test
    void createsARestrictedRoom() {
        assertThat(post(roomJson("  Huddle ", List.of(tv.getId()), List.of(it.getId()), true)))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "name": "Huddle", "floor": 2, "capacity": 4, "active": true, "restricted": true,
                          "equipmentIds": [%d], "grantIds": [%d] }
                        """.formatted(tv.getId(), it.getId()));
    }

    @Test
    void rejectsUnknownEquipment() {
        assertThat(post(roomJson("Huddle", List.of(tv.getId(), 999_999L), List.of(), true)))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "errors": [ { "field": "equipmentIds", "message": "Unknown equipment type ids: [999999]." } ] }
                        """);
    }

    @Test
    void rejectsSystemGrantsAsRequirements() {
        AccessGrant admin = grants.findByCode(SystemGrants.ADMIN).orElseThrow();

        assertThat(post(roomJson("Huddle", List.of(), List.of(admin.getId()), true)))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .extractingPath("$.errors[0].field")
                .isEqualTo("grantIds");
    }

    @Test
    void rejectsATakenNameIgnoringCase() {
        rooms.save(new Room("Huddle", 1, 4, ""));

        assertThat(post(roomJson("HUDDLE", List.of(), List.of(), true)))
                .hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void rejectsABlankName() {
        assertThat(post(roomJson("   ", List.of(), List.of(), true)))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void regularUsersCannotCreateRooms() {
        assertThat(mvc.post().uri("/api/admin/rooms")
                .header(HttpHeaders.AUTHORIZATION, testUsers.bearerForNewUser())
                .contentType(MediaType.APPLICATION_JSON)
                .content(roomJson("Huddle", List.of(), List.of(), true)))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    // Update

    @Test
    void putReplacesEverything() {
        Room room = new Room("Huddle", 1, 4, "");
        room.update("Huddle", 1, 4, "", true, Set.of(tv), Set.of(it));
        rooms.save(room);

        assertThat(put(room, roomJson("Huddle", List.of(whiteboard.getId()), List.of(), false)))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "active": false, "restricted": false, "equipmentIds": [%d], "grantIds": [] }
                        """.formatted(whiteboard.getId()));
    }

    @Test
    void allowsChangingOnlyTheCaseOfTheName() {
        Room room = rooms.save(new Room("Huddle", 1, 4, ""));

        assertThat(put(room, roomJson("HUDDLE", List.of(), List.of(), true)))
                .hasStatusOk();
    }

    @Test
    void updatingAnUnknownRoomIs404() {
        assertThat(mvc.put().uri("/api/admin/rooms/999999")
                .header(HttpHeaders.AUTHORIZATION, adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(roomJson("Huddle", List.of(), List.of(), true)))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    // Helpers

    private static String roomJson(String name, List<Long> equipmentIds, List<Long> grantIds, boolean active) {
        return """
                { "name": "%s", "floor": 2, "capacity": 4, "description": "",
                  "equipmentIds": %s, "grantIds": %s, "active": %s }
                """.formatted(name, equipmentIds, grantIds, active);
    }

    private MockMvcRequestBuilder post(String json) {
        return mvc.post().uri("/api/admin/rooms")
                .header(HttpHeaders.AUTHORIZATION, adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }

    private MockMvcRequestBuilder put(Room room, String json) {
        return mvc.put().uri("/api/admin/rooms/" + room.getId())
                .header(HttpHeaders.AUTHORIZATION, adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }
}