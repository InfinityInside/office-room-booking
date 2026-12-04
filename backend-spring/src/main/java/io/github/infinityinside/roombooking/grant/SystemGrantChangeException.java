package io.github.infinityinside.roombooking.grant;

import io.github.infinityinside.roombooking.error.ConflictException;

/** A change that system grants don't allow, e.g. deactivating ADMIN. Becomes a 409. */
public class SystemGrantChangeException extends ConflictException {

    public SystemGrantChangeException(String message) {
        super(message);
    }
}