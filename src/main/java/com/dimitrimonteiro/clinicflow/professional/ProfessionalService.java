package com.dimitrimonteiro.clinicflow.professional;

import com.dimitrimonteiro.clinicflow.auth.AuthenticatedUser;
import com.dimitrimonteiro.clinicflow.common.NotFoundException;
import com.dimitrimonteiro.clinicflow.common.PageResponse;
import com.dimitrimonteiro.clinicflow.professional.ProfessionalDtos.ProfessionalRequest;
import com.dimitrimonteiro.clinicflow.professional.ProfessionalDtos.ProfessionalResponse;
import com.dimitrimonteiro.clinicflow.user.Role;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Professional use cases. Authorization is enforced here (service layer), not only by annotations
 * on the controller, so the rule holds for any caller.
 */
@Service
public class ProfessionalService {

    private final ProfessionalRepository professionals;

    public ProfessionalService(ProfessionalRepository professionals) {
        this.professionals = professionals;
    }

    @Transactional
    public ProfessionalResponse create(AuthenticatedUser user, ProfessionalRequest request) {
        requireAdmin(user);
        Professional saved =
                professionals.save(
                        new Professional(
                                user.tenantId(),
                                request.fullName(),
                                request.specialty(),
                                request.email()));
        return ProfessionalResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProfessionalResponse> list(AuthenticatedUser user, Pageable pageable) {
        return PageResponse.from(
                professionals
                        .findByTenantId(user.tenantId(), pageable)
                        .map(ProfessionalResponse::from));
    }

    @Transactional(readOnly = true)
    public ProfessionalResponse get(AuthenticatedUser user, UUID id) {
        return ProfessionalResponse.from(findInTenant(user, id));
    }

    @Transactional
    public ProfessionalResponse update(
            AuthenticatedUser user, UUID id, ProfessionalRequest request) {
        requireAdmin(user);
        Professional professional = findInTenant(user, id);
        professional.update(request.fullName(), request.specialty(), request.email());
        return ProfessionalResponse.from(professional);
    }

    private Professional findInTenant(AuthenticatedUser user, UUID id) {
        return professionals
                .findByIdAndTenantId(id, user.tenantId())
                .orElseThrow(() -> new NotFoundException("Professional"));
    }

    private void requireAdmin(AuthenticatedUser user) {
        if (user.role() != Role.ADMIN) {
            throw new AccessDeniedException("Only ADMIN users can manage professionals");
        }
    }
}
