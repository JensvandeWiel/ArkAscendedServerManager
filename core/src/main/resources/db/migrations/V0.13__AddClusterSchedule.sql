-- Scheduled saves and backups of a cluster; zero is off.
ALTER TABLE clusters ADD COLUMN save_every_minutes INT NOT NULL DEFAULT 0;
ALTER TABLE clusters ADD COLUMN backup_every_hours INT NOT NULL DEFAULT 0;
ALTER TABLE clusters ADD COLUMN backups_kept INT NOT NULL DEFAULT 5;
ALTER TABLE clusters ADD COLUMN last_backup BIGINT NOT NULL DEFAULT 0;
