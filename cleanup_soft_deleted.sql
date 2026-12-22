-- ==============================================================================
-- ONE-TIME DATABASE CLEANUP SCRIPT: SOFT DELETE TO HARD DELETE MIGRATION
-- Database: healthcare_support_db
-- ==============================================================================
-- ⚠️ IMPORTANT / CRITICAL WARNING:
-- ALWAYS BACK UP YOUR DATABASE BEFORE RUNNING THIS MIGRATION SCRIPT!
-- E.g.: mysqldump -u root -p healthcare_support_db > backup_before_cleanup.sql
--
-- This script permanently removes legacy records that were soft-deleted 
-- (is_deleted = 1 or true), handles all foreign key child constraints in safe
-- order, and finally drops the obsolete 'is_deleted' columns.
-- DO NOT RUN AUTOMATICALLY. Run intentionally via MySQL Workbench or mysql CLI.
-- ==============================================================================

USE healthcare_support_db;

-- Step 1: Disable autocommit for safe transaction block
SET autocommit = 0;
START TRANSACTION;

-- ------------------------------------------------------------------------------
-- Step 2: Identify and clean up legacy soft-deleted tickets (is_deleted = 1)
-- ------------------------------------------------------------------------------

-- Temporary table to hold soft-deleted ticket IDs
DROP TEMPORARY TABLE IF EXISTS temp_deleted_tickets;
CREATE TEMPORARY TABLE temp_deleted_tickets AS
SELECT ticket_id 
FROM ticket 
WHERE is_deleted = 1 OR is_deleted = b'1';

-- Unlink external references (appointments and conversations linked to these tickets)
UPDATE appointment 
SET linked_ticket_id = NULL 
WHERE linked_ticket_id IN (SELECT ticket_id FROM temp_deleted_tickets);

UPDATE conversation 
SET linked_ticket_id = NULL 
WHERE linked_ticket_id IN (SELECT ticket_id FROM temp_deleted_tickets);

-- Unlink patient reports referencing these service requests
UPDATE patient_report 
SET service_request_id = NULL 
WHERE service_request_id IN (SELECT ticket_id FROM temp_deleted_tickets);

-- Delete comments associated with feedback on these tickets
DELETE fc FROM feedback_comment fc
INNER JOIN feedback f ON fc.feedback_id = f.id
WHERE f.service_request_id IN (SELECT ticket_id FROM temp_deleted_tickets);

-- Delete feedback records on these tickets
DELETE FROM feedback 
WHERE service_request_id IN (SELECT ticket_id FROM temp_deleted_tickets);

-- Delete ticket updates (audit history)
DELETE FROM ticket_update 
WHERE ticket_id IN (SELECT ticket_id FROM temp_deleted_tickets);

-- Delete ticket attachments metadata
DELETE FROM ticket_attachment 
WHERE ticket_id IN (SELECT ticket_id FROM temp_deleted_tickets);

-- Delete internal notes
DELETE FROM internal_note 
WHERE ticket_id IN (SELECT ticket_id FROM temp_deleted_tickets);

-- Delete satisfaction feedback
DELETE FROM satisfaction_feedback 
WHERE ticket_id IN (SELECT ticket_id FROM temp_deleted_tickets);

-- Delete mirrored service_requests table records (if present)
DELETE FROM service_requests 
WHERE id IN (SELECT ticket_id FROM temp_deleted_tickets);

-- Finally delete the tickets themselves
DELETE FROM ticket 
WHERE ticket_id IN (SELECT ticket_id FROM temp_deleted_tickets);

DROP TEMPORARY TABLE IF EXISTS temp_deleted_tickets;

-- ------------------------------------------------------------------------------
-- Step 3: Clean up legacy soft-deleted messages (is_deleted = 1)
-- ------------------------------------------------------------------------------

DELETE FROM message 
WHERE is_deleted = 1 OR is_deleted = b'1';

-- Commit all deletions
COMMIT;
SET autocommit = 1;

-- ------------------------------------------------------------------------------
-- Step 4: Drop obsolete 'is_deleted' columns
-- ------------------------------------------------------------------------------
-- These statements remove the soft delete columns now that the application
-- performs direct physical deletes everywhere.

ALTER TABLE ticket DROP COLUMN is_deleted;
ALTER TABLE message DROP COLUMN is_deleted;

-- Verification queries:
-- SELECT COUNT(*) FROM ticket;
-- SELECT COUNT(*) FROM message;
-- DESCRIBE ticket;
-- DESCRIBE message;
