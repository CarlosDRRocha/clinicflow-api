package com.dimitrimonteiro.clinicflow.appointment;

import com.dimitrimonteiro.clinicflow.appointment.AppointmentDtos.AppointmentResponse;
import com.dimitrimonteiro.clinicflow.appointment.AppointmentDtos.CreateAppointmentRequest;
import com.dimitrimonteiro.clinicflow.auth.AuthenticatedUser;
import com.dimitrimonteiro.clinicflow.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/appointments")
@Tag(name = "Appointments")
@SecurityRequirement(name = "bearerAuth")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Book an appointment (409 if the professional is busy in that range)")
    public AppointmentResponse book(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateAppointmentRequest request) {
        return service.book(user, request);
    }

    @GetMapping
    @Operation(summary = "List appointments in the caller's clinic, optionally filtered")
    public PageResponse<AppointmentResponse> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) UUID professionalId,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    Instant to,
            @PageableDefault(size = 20) Pageable pageable) {
        return service.list(user, professionalId, status, from, to, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one appointment (404 if it belongs to another clinic)")
    public AppointmentResponse get(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.get(user, id);
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel an appointment, freeing the professional's slot")
    public AppointmentResponse cancel(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.cancel(user, id);
    }
}
