package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.authlib.exceptions.InvalidCredentialsException;

/** authlib 4's {@code UserMigratedException} (a legacy account moved to a Mojang account), which authlib 6 dropped; same parent as before. */
public class LegacyUserMigratedException extends InvalidCredentialsException {
    public LegacyUserMigratedException() {
        super();
    }

    public LegacyUserMigratedException(String message) {
        super(message);
    }

    public LegacyUserMigratedException(String message, Throwable cause) {
        super(message, cause);
    }

    public LegacyUserMigratedException(Throwable cause) {
        super(cause);
    }
}
