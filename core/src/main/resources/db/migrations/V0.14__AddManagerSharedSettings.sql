-- The settings every server shares, as JSON; a cluster's shared settings go over them.
ALTER TABLE "settings" ADD COLUMN shared JSON;
