package com.dimitrimonteiro.clinicflow.auth;

import com.dimitrimonteiro.clinicflow.user.Role;
import java.util.UUID;

/**
 * Principal extracted from a verified JWT. The tenant id always comes from the token, never from a
 * request parameter or body, so a client cannot ask for another clinic's data by changing an id in
 * the URL.
 */
public record AuthenticatedUser(UUID userId, UUID tenantId, String email, Role role) {}
