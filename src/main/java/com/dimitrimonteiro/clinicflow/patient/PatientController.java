package com.dimitrimonteiro.clinicflow.patient;

import com.dimitrimonteiro.clinicflow.auth.AuthenticatedUser;
import com.dimitrimonteiro.clinicflow.common.PageResponse;
import com.dimitrimonteiro.clinicflow.patient.PatientDtos.PatientRequest;
import com.dimitrimonteiro.clinicflow.patient.PatientDtos.PatientResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1/patients")
@Tag(name = "Patients")
@SecurityRequirement(name = "bearerAuth")
public class PatientController {

    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a patient in the caller's clinic")
    public PatientResponse create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody PatientRequest request) {
        return service.create(user, request);
    }

    @GetMapping
    @Operation(summary = "List patients in the caller's clinic")
    public PageResponse<PatientResponse> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PageableDefault(size = 20, sort = "fullName") Pageable pageable) {
        return service.list(user, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one patient (404 if it belongs to another clinic)")
    public PatientResponse get(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.get(user, id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a patient")
    public PatientResponse update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody PatientRequest request) {
        return service.update(user, id, request);
    }
}
