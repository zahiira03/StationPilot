-- V2__harden_nozzles_constraints.sql
-- Alignement de la table nozzles sur l'entité durcie
-- (NOT NULL, tailles varchar, contraintes d'unicité nommées, DEFAULT compteur)

-- 1) Nettoyer les données existantes AVANT de poser les NOT NULL
--    (un SET NOT NULL échoue s'il reste des NULL dans la colonne)
UPDATE nozzles SET total_dispensed_volume = 0 WHERE total_dispensed_volume IS NULL;
UPDATE nozzles SET flow_rate = 0 WHERE flow_rate IS NULL;

-- 2) Tailles de colonnes
ALTER TABLE nozzles ALTER COLUMN code TYPE varchar(20);
ALTER TABLE nozzles ALTER COLUMN nozzle_status TYPE varchar(20);
ALTER TABLE nozzles ALTER COLUMN serial_number TYPE varchar(50);

-- 3) Contraintes NOT NULL
ALTER TABLE nozzles ALTER COLUMN code SET NOT NULL;
ALTER TABLE nozzles ALTER COLUMN nozzle_status SET NOT NULL;
ALTER TABLE nozzles ALTER COLUMN flow_rate SET NOT NULL;
ALTER TABLE nozzles ALTER COLUMN total_dispensed_volume SET NOT NULL;

-- 4) Défaut serveur pour le compteur (même règle que pumps)
ALTER TABLE nozzles ALTER COLUMN total_dispensed_volume SET DEFAULT 0;

-- 5) Contraintes d'unicité nommées (identiques aux @UniqueConstraint de l'entité)
ALTER TABLE nozzles ADD CONSTRAINT uk_nozzles_pump_code UNIQUE (pump_id, code);
ALTER TABLE nozzles ADD CONSTRAINT uk_nozzles_serial_number UNIQUE (serial_number);