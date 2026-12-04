package io.github.infinityinside.roombooking.useradmin;

import io.github.infinityinside.roombooking.api.UsersApi;
import io.github.infinityinside.roombooking.api.model.UserDto;
import io.github.infinityinside.roombooking.api.model.UserPageDto;
import io.github.infinityinside.roombooking.api.model.UserUpdateDto;
import io.github.infinityinside.roombooking.useradmin.UserAdminService.UserView;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class UserAdminController implements UsersApi {

    private final UserAdminService users;

    UserAdminController(UserAdminService users) {
        this.users = users;
    }

    @Override
    public ResponseEntity<UserPageDto> listUsers(String q, Integer page, Integer size) {
        Page<UserView> found = users.find(q, page, size);
        return ResponseEntity.ok(new UserPageDto()
                .page(found.getNumber() + 1)
                .size(found.getSize())
                .totalItems(Math.toIntExact(found.getTotalElements()))
                .totalPages(found.getTotalPages())
                .items(found.getContent().stream().map(UserAdminController::toDto).toList()));
    }

    @Override
    public ResponseEntity<Void> assignGrant(Long userId, Long grantId) {
        users.assignGrant(userId, grantId);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> removeGrant(Long userId, Long grantId) {
        users.removeGrant(userId, grantId);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<UserDto> updateUser(Long userId, UserUpdateDto update) {
        return ResponseEntity.ok(toDto(users.setActive(userId, update.getActive())));
    }

    private static UserDto toDto(UserView user) {
        return new UserDto()
                .id(user.id())
                .firstName(user.firstName())
                .lastName(user.lastName())
                .email(user.email())
                .active(user.active())
                .grantIds(user.grantIds());
    }
}