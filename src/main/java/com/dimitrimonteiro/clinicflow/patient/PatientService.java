package com.dimitrimonteiro.clinicflow.patient;

import com.dimitrimonteiro.clinicflow.auth.AuthenticatedUser;
import com.dimitrimonteiro.clinicflow.common.NotFoundException;
import com.dimitrimonteiro.clinicflow.common.PageResponse;
import com.dimitrimonteiro.clinicflow.patient.PatientDtos.PatientRequest;
import com.dimitrimonteiro.clinicflow.patient.PatientDtos.PatientResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Patient use cases; every operation is scoped to the caller's tenant. */
@Service
public class PatientService {

    private final PatientRepository patients;

    public PatientService(PatientRepository patients) {
        this.patients = patients;
    }

    @Transactional
    public PatientResponse create(AuthenticatedUser user, PatientRequest request) {
        Patient saved =
                patients.save(
                        new Patient(
                                user.tenantId(),
                                request.fullName(),
                                request.email(),
                                request.phone()));
        return PatientResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<PatientResponse> list(AuthenticatedUser user, Pageable pageable) {
        return PageResponse.from(
                patients.findByTenantId(user.tenantId(), pageable).map(PatientResponse::from));
    }

    @Transactional(readOnly = true)
    public PatientResponse get(AuthenticatedUser user, UUID id) {
        return PatientResponse.from(findInTenant(user, id));
    }

    @Transactional
    public PatientResponse update(AuthenticatedUser user, UUID id, PatientRequest request) {
        Patient patient = findInTenant(user, id);
        patient.update(request.fullName(), request.email(), request.phone());
        return PatientResponse.from(patient);
    }

    private Patient findInTenant(AuthenticatedUser user, UUID id) {
        return patients.findByIdAndTenantId(id, user.tenantId())
                .orElseThrow(() -> new NotFoundException("Patient"));
    }
}
