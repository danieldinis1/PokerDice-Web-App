-- Migration script to add totalBets_placed column to users table
-- This script should be run on existing databases to update the schema

ALTER TABLE dbo.USERS 
ADD COLUMN IF NOT EXISTS totalBets_placed integer NOT NULL DEFAULT 0;
