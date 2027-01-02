-- The old default paths were written with two backslashes, which SQL does not read as one.
ALTER TABLE "settings" ALTER COLUMN data_path SET DEFAULT 'C:\aasm';
ALTER TABLE "settings" ALTER COLUMN steamcmd_path SET DEFAULT 'C:\steamcmd';
UPDATE "settings" SET data_path = 'C:\aasm' WHERE data_path = 'C:\\aasm';
UPDATE "settings" SET steamcmd_path = 'C:\steamcmd' WHERE steamcmd_path = 'C:\\steamcmd';
UPDATE servers SET installation_location = REPLACE(installation_location, 'C:\\aasm', 'C:\aasm');
