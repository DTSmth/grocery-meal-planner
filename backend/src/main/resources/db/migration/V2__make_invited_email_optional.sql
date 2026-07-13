-- V2: Make invited_email optional (invites are now token-only, no email required)
ALTER TABLE household_invitations ALTER COLUMN invited_email DROP NOT NULL;
