-- Apply to an existing PostgreSQL schema before first use of UNP fields.
-- Preserve all existing field values and extend the Hibernate enum check.
BEGIN;

ALTER TABLE extracted_fields DROP CONSTRAINT IF EXISTS extracted_fields_fieldtype_check;
ALTER TABLE extracted_fields ADD CONSTRAINT extracted_fields_fieldtype_check
    CHECK (fieldtype IN ('DATE', 'INN', 'AMOUNT', 'DOC_NUMBER', 'KPP', 'INN_UNVERIFIED', 'UNP', 'UNP_UNVERIFIED'));

COMMIT;
