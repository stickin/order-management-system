--liquibase formatted sql

--changeset stickin:seed-customer-1 context:local
INSERT INTO oms_customer (id, email, first_name, last_name, status) VALUES
    ('11111111-1111-1111-1111-111111111101', 'alice.johnson@example.com', 'Alice', 'Johnson', 'ACTIVE'),
    ('11111111-1111-1111-1111-111111111102', 'bob.smith@example.com', 'Bob', 'Smith', 'ACTIVE'),
    ('11111111-1111-1111-1111-111111111103', 'carol.williams@example.com', 'Carol', 'Williams', 'INACTIVE'),
    ('11111111-1111-1111-1111-111111111104', 'david.brown@example.com', 'David', 'Brown', 'ACTIVE'),
    ('11111111-1111-1111-1111-111111111105', 'emma.davis@example.com', 'Emma', 'Davis', 'ACTIVE'),
    ('11111111-1111-1111-1111-111111111106', 'frank.miller@example.com', 'Frank', 'Miller', 'INACTIVE'),
    ('11111111-1111-1111-1111-111111111107', 'grace.wilson@example.com', 'Grace', 'Wilson', 'ACTIVE'),
    ('11111111-1111-1111-1111-111111111108', 'henry.moore@example.com', 'Henry', 'Moore', 'ACTIVE'),
    ('11111111-1111-1111-1111-111111111109', 'isabella.taylor@example.com', 'Isabella', 'Taylor', 'INACTIVE'),
    ('11111111-1111-1111-1111-111111111110', 'jack.anderson@example.com', 'Jack', 'Anderson', 'ACTIVE');
