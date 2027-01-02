-- The id ARK is given and, when not the manager's data path, the folder the cluster shares.
ALTER TABLE clusters ADD COLUMN game_id VARCHAR(255);
ALTER TABLE clusters ADD COLUMN folder VARCHAR(255);
UPDATE clusters SET game_id = CAST(id AS VARCHAR);
ALTER TABLE clusters ALTER COLUMN game_id SET NOT NULL;
