package io.github.infinityinside.roombooking.room;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.equipment.EquipmentType;
import io.github.infinityinside.roombooking.equipment.EquipmentTypeRepository;
import io.github.infinityinside.roombooking.grant.AccessGrant;
import io.github.infinityinside.roombooking.grant.AccessGrantRepository;
import io.github.infinityinside.roombooking.grant.GrantType;
import io.github.infinityinside.roombooking.security.TestUsers;
import java.util.Set;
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
class RoomQueryTests {

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private RoomRepository rooms;
    @Autowired private EquipmentTypeRepository equipmentTypes;
    @Autowired private AccessGrantRepository grants;

    private EquipmentType tv;
    private EquipmentType whiteboard;
    private Room huddle;
    private Room oldLibrary;

    @BeforeEach
    void createRooms() {
        tv = equipmentTypes.save(new EquipmentType("TV", "TV"));
        whiteboard = equipmentTypes.save(new EquipmentType("WHITEBOARD", "Whiteboard"));
        AccessGrant it = grants.save(new AccessGrant("IT", "IT", GrantType.ROOM_ACCESS, ""));

        saveRoom("Aurora", 1, 6, true, Set.of(tv, whiteboard), Set.of());
        saveRoom("Cosmos", 2, 4, true, Set.of(tv), Set.of());
        huddle = saveRoom("Huddle", 2, 3, true, Set.of(whiteboard), Set.of(it));
        oldLibrary = saveRoom("Old Library", 0, 8, false, Set.of(), Set.of());
    }

    // Who sees what

    @Test
    void regularUsersSeeActiveUnrestrictedRoomsSortedByFloorAndName() {
        assertThat(get("/api/rooms", testUsers.bearerForNewUser()))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Aurora", "Cosmos");
    }

    @Test
    void grantHoldersAlsoSeeTheirRestrictedRooms() {
        assertThat(get("/api/rooms", testUsers.bearer(testUsers.create("IT"))))
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Aurora", "Cosmos", "Huddle");
    }

    @Test
    void adminsSeeEveryActiveRoom() {
        assertThat(get("/api/rooms", testUsers.bearerForNewAdmin()))
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Aurora", "Cosmos", "Huddle");
    }

    // Filters

    @Test
    void filtersByCapacityAndFloor() {
        String token = testUsers.bearerForNewUser();

        assertThat(get("/api/rooms?minCapacity=5", token))
                .bodyJson().extractingPath("$[*].name").asArray().containsExactly("Aurora");
        assertThat(get("/api/rooms?floor=2", token))
                .bodyJson().extractingPath("$[*].name").asArray().containsExactly("Cosmos");
    }

    @Test
    void equipmentFilterRequiresAllRequestedTypes() {
        assertThat(get("/api/rooms", testUsers.bearerForNewUser())
                .param("equipmentId", tv.getId().toString(), whiteboard.getId().toString()))
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Aurora");
    }

    @Test
    void rejectsAMinimumCapacityBelowOne() {
        assertThat(get("/api/rooms?minCapacity=0", testUsers.bearerForNewUser()))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    // One room

    @Test
    void returnsOneRoomWithItsDetails() {
        assertThat(get("/api/rooms/" + huddle.getId(), testUsers.bearer(testUsers.create("IT"))))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "name": "Huddle", "floor": 2, "capacity": 3, "restricted": true, "equipmentIds": [%d] }
                        """.formatted(whiteboard.getId()));
    }

    @Test
    void restrictedAndInactiveRoomsAre404ForThoseWhoCannotBookThem() {
        assertThat(get("/api/rooms/" + huddle.getId(), testUsers.bearerForNewUser()))
                .hasStatus(HttpStatus.NOT_FOUND);
        assertThat(get("/api/rooms/" + oldLibrary.getId(), testUsers.bearerForNewAdmin()))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    // Admin list

    @Test
    void adminListIncludesInactiveRoomsAndAccessSettings() {
        assertThat(get("/api/admin/rooms", testUsers.bearerForNewAdmin()))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Old Library", "Aurora", "Cosmos", "Huddle");
    }

    // Helpers

    private Room saveRoom(String name, int floor, int capacity, boolean active,
                          Set<EquipmentType> equipment, Set<AccessGrant> requiredGrants) {
        Room room = new Room(name, floor, capacity, "");
        room.update(name, floor, capacity, "", active, equipment, requiredGrants);
        return rooms.save(room);
    }

    private MockMvcRequestBuilder get(String uri, String bearer) {
        return mvc.get().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer);
    }
}