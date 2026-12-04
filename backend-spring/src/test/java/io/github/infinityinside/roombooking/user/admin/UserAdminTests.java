package io.github.infinityinside.roombooking.user.admin;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.grant.AccessGrant;
import io.github.infinityinside.roombooking.grant.AccessGrantRepository;
import io.github.infinityinside.roombooking.grant.GrantType;
import io.github.infinityinside.roombooking.grant.SystemGrants;
import io.github.infinityinside.roombooking.security.TestUsers;
import io.github.infinityinside.roombooking.user.AppUser;
import io.github.infinityinside.roombooking.user.AppUserRepository;
import java.time.Instant;

import jakarta.persistence.EntityManager;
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
class UserAdminTests {

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private AppUserRepository users;
    @Autowired private AccessGrantRepository grants;
    @Autowired private EntityManager entityManager;

    private AppUser admin;
    private String adminToken;
    private AppUser tom;
    private AccessGrant it;
    private AccessGrant adminGrant;

    @BeforeEach
    void setUp() {
        admin = testUsers.create(SystemGrants.ADMIN);                  // "Test User"
        adminToken = testUsers.bearer(admin);
        adminGrant = grants.findByCode(SystemGrants.ADMIN).orElseThrow();
        it = grants.save(new AccessGrant("IT", "IT", GrantType.ROOM_ACCESS, ""));

        tom = users.save(new AppUser("Tom", "Novak", "tom@office.test", "unused", Instant.now()));
        AppUser ivy = users.save(new AppUser("Ivy", "Tech", "ivy@office.test", "unused", Instant.now()));
        ivy.addGrant(it);
        users.save(new AppUser("Anna", "kowalska", "anna@office.test", "unused", Instant.now()));
    }

    // List

    @Test
    void listsUsersByLastNameIgnoringCaseWithTheirGrants() {
        entityManager.flush();
        entityManager.clear();

        assertThat(request(mvc.get().uri("/api/admin/users")))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "totalItems": 4,
                          "items": [ { "lastName": "kowalska" }, { "lastName": "Novak", "grantIds": [] },
                                     { "lastName": "Tech", "grantIds": [%d] }, { "lastName": "User" } ] }
                        """.formatted(it.getId()));
    }

    @Test
    void searchesNamesAndEmails() {
        assertThat(request(mvc.get().uri("/api/admin/users").param("q", "tom novak")))
                .bodyJson().extractingPath("$.items[*].email").asArray().containsExactly("tom@office.test");
        assertThat(request(mvc.get().uri("/api/admin/users").param("q", "IVY@")))
                .bodyJson().extractingPath("$.items[*].email").asArray().containsExactly("ivy@office.test");
    }

    @Test
    void paginates() {
        assertThat(request(mvc.get().uri("/api/admin/users").param("page", "2").param("size", "3")))
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "page": 2, "size": 3, "totalItems": 4, "totalPages": 2, "items": [ { "lastName": "User" } ] }
                        """);
    }

    // Grants

    @Test
    void assigningAGrantIsIdempotent() {
        assertThat(request(mvc.put().uri(grantUri(tom, it)))).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(request(mvc.put().uri(grantUri(tom, it)))).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(tom.getGrants()).extracting(AccessGrant::getCode).containsExactly("IT");
    }

    @Test
    void removingAGrantIsIdempotent() {
        assertThat(request(mvc.delete().uri(grantUri(tom, it)))).hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void unknownUsersAndGrantsAre404() {
        assertThat(request(mvc.put().uri("/api/admin/users/999999/grants/" + it.getId())))
                .hasStatus(HttpStatus.NOT_FOUND);
        assertThat(request(mvc.put().uri("/api/admin/users/" + tom.getId() + "/grants/999999")))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void adminsCannotRemoveTheirOwnAdminGrant() {
        assertThat(request(mvc.delete().uri(grantUri(admin, adminGrant))))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "detail": "You can't remove your own Admin grant." }
                        """);
    }

    @Test
    void adminsCanRemoveAnotherAdminsAdminGrant() {
        AppUser otherAdmin = testUsers.create(SystemGrants.ADMIN);

        assertThat(request(mvc.delete().uri(grantUri(otherAdmin, adminGrant)))).hasStatus(HttpStatus.NO_CONTENT);
    }

    // Activation

    @Test
    void deactivatingAUserLocksThemOutAtOnce() {
        String tomsToken = testUsers.bearer(tom);

        assertThat(request(patchActive(tom, false)))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "email": "tom@office.test", "active": false }
                        """);
        assertThat(mvc.get().uri("/api/equipment-types").header(HttpHeaders.AUTHORIZATION, tomsToken))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void adminsCannotDeactivateThemselves() {
        assertThat(request(patchActive(admin, false))).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void regularUsersGet403() {
        assertThat(mvc.get().uri("/api/admin/users").header(HttpHeaders.AUTHORIZATION, testUsers.bearerForNewUser()))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    // Helpers

    private MockMvcRequestBuilder request(MockMvcRequestBuilder builder) {
        return builder.header(HttpHeaders.AUTHORIZATION, adminToken);
    }

    private MockMvcRequestBuilder patchActive(AppUser user, boolean active) {
        return mvc.patch().uri("/api/admin/users/" + user.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "active": %s }
                        """.formatted(active));
    }

    private static String grantUri(AppUser user, AccessGrant grant) {
        return "/api/admin/users/" + user.getId() + "/grants/" + grant.getId();
    }
}