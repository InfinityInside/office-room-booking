package io.github.infinityinside.roombooking.grant;

import io.github.infinityinside.roombooking.api.GrantsApi;
import io.github.infinityinside.roombooking.api.model.AdminGrantDto;
import io.github.infinityinside.roombooking.api.model.GrantDto;
import io.github.infinityinside.roombooking.api.model.GrantInputDto;
import io.github.infinityinside.roombooking.api.model.GrantUpdateDto;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class GrantController implements GrantsApi {

    private final GrantService grants;

    GrantController(GrantService grants) {
        this.grants = grants;
    }

    @Override
    public ResponseEntity<List<AdminGrantDto>> listGrants() {
        return ResponseEntity.ok(grants.overview().stream().map(GrantMapper::toAdminDto).toList());
    }

    @Override
    public ResponseEntity<GrantDto> createGrant(GrantInputDto input) {
        AccessGrant created = grants.create(input.getCode(), input.getName(), input.getDescription());
        return ResponseEntity.status(HttpStatus.CREATED).body(GrantMapper.toDto(created));
    }

    @Override
    public ResponseEntity<GrantDto> updateGrant(Long grantId, GrantUpdateDto update) {
        AccessGrant updated = grants.update(grantId, update.getName(), update.getDescription(), update.getActive());
        return ResponseEntity.ok(GrantMapper.toDto(updated));
    }
}