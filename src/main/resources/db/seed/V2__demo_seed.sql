-- SYNTHETIC DEMO DATA ONLY. No real people, no real health data.
-- Every demo user below has password: Demo123!  (BCrypt hash)
-- Disable this seed outside local/demo use:
--   FLYWAY_LOCATIONS=classpath:db/migration

INSERT INTO tenants (id, name, slug) VALUES
    ('11111111-1111-1111-1111-111111111111', 'Demo Clinic', 'demo-clinic'),
    ('22222222-2222-2222-2222-222222222222', 'Other Clinic', 'other-clinic')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_users (id, tenant_id, email, password_hash, full_name, role) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '11111111-1111-1111-1111-111111111111',
     'admin@demo.clinic', '$2a$10$LFToyQIxhNdjnPKi870Knede9zH9Dfbulh/EdfY7WJoeP04c9Qepa',
     'Demo Admin', 'ADMIN'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', '11111111-1111-1111-1111-111111111111',
     'reception@demo.clinic', '$2a$10$LFToyQIxhNdjnPKi870Knede9zH9Dfbulh/EdfY7WJoeP04c9Qepa',
     'Demo Receptionist', 'RECEPTIONIST'),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', '22222222-2222-2222-2222-222222222222',
     'admin@other.clinic', '$2a$10$LFToyQIxhNdjnPKi870Knede9zH9Dfbulh/EdfY7WJoeP04c9Qepa',
     'Other Clinic Admin', 'ADMIN')
ON CONFLICT (id) DO NOTHING;

INSERT INTO professionals (id, tenant_id, full_name, specialty, email) VALUES
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', '11111111-1111-1111-1111-111111111111',
     'Dr. Demo Silva', 'Cardiology', 'silva@demo.clinic'),
    ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', '22222222-2222-2222-2222-222222222222',
     'Dr. Other Souza', 'Dermatology', 'souza@other.clinic')
ON CONFLICT (id) DO NOTHING;

INSERT INTO patients (id, tenant_id, full_name, email, phone) VALUES
    ('ffffffff-ffff-ffff-ffff-ffffffffffff', '11111111-1111-1111-1111-111111111111',
     'Demo Patient One', 'patient.one@example.com', '+55 61 90000-0001'),
    ('99999999-9999-9999-9999-999999999999', '22222222-2222-2222-2222-222222222222',
     'Other Patient One', 'other.patient@example.com', '+55 61 90000-0002')
ON CONFLICT (id) DO NOTHING;
