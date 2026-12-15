package com.dimitrimonteiro.clinicflow.professional;

import com.dimitrimonteiro.clinicflow.auth.AuthenticatedUser;
import com.dimitrimonteiro.clinicflow.common.PageResponse;
import com.dimitrimonteiro.clinicflow.professional.ProfessionalDtos.ProfessionalRequest;
import com.dimitrimonteiro.clinicflow.professional.ProfessionalDtos.ProfessionalResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Thin HTTP adapter: validation + delegation only, no business logic. */
@RestController
@RequestMapping("/api/v1/professionals")
@Tag(name = "Professionals")
@SecurityRequirement(name = "bearerAuth")
public class ProfessionalController {

    private final ProfessionalService service;

    public ProfessionalController(ProfessionalService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a professional in the caller's clinic (ADMIN only)")
    public ProfessionalResponse create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ProfessionalRequest request) {
        return service.create(user, request);
    }

    @GetMapping
    @Operation(summary = "List professionals in the caller's clinic")
    public PageResponse<ProfessionalResponse> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PageableDefault(size = 20, sort = "fullName") Pageable pageable) {
        return service.list(user, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one professional (404 if it belongs to another clinic)")
    public ProfessionalResponse get(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.get(user, id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a professional (ADMIN only)")
    public ProfessionalResponse update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody ProfessionalRequest request) {
        return service.update(user, id, request);
    }
}
