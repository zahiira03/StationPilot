-- Donnees de test locales pour Station Management
-- Mot de passe de tous les utilisateurs : password
-- Le hash BCrypt ci-dessous correspond a la valeur brute "password".

-- =====================================================
-- 1. STATIONS
-- =====================================================
INSERT INTO stations (code, name, street, city, country)
SELECT 'ST-AGA-01', 'Station Agadir Centre', 'Avenue Mohammed V', 'Agadir', 'Maroc'
    WHERE NOT EXISTS (SELECT 1 FROM stations WHERE code = 'ST-AGA-01');

INSERT INTO stations (code, name, street, city, country)
SELECT 'ST-MRK-01', 'Station Marrakech Sud', 'Route de Casablanca', 'Marrakech', 'Maroc'
    WHERE NOT EXISTS (SELECT 1 FROM stations WHERE code = 'ST-MRK-01');

-- =====================================================
-- 2. GRADES
-- Le code d'un grade est unique dans sa station.
-- =====================================================
INSERT INTO grades (code, name, price_per_liter, station_id)
SELECT grade_data.code, grade_data.name, grade_data.price, station.id
FROM (VALUES
    ('GASOIL-AGA', 'Gasoil', 12.50, 'ST-AGA-01'),
    ('SP95-AGA', 'Sans Plomb 95', 14.20, 'ST-AGA-01'),
    ('GASOIL-MRK', 'Gasoil', 12.60, 'ST-MRK-01'),
    ('SP95-MRK', 'Sans Plomb 95', 14.30, 'ST-MRK-01')
) AS grade_data(code, name, price, station_code)
JOIN stations station ON station.code = grade_data.station_code
ON CONFLICT (station_id, code) DO NOTHING;

-- =====================================================
-- 3. TANKS
-- Plusieurs cuves d'une meme station peuvent contenir le meme grade.
-- =====================================================
INSERT INTO tanks
(code, name, location, capacity, usable_capacity, current_stock,
 minimum_operational_stock, minimum_alert_level, critical_level,
 allowed_difference_threshold, stock_level, station_id, grade_id)
SELECT
    'TK-AGA-G01', 'Cuve Gasoil Agadir', 'Zone A', 30000, 28500, 22000, 500, 6000,
    3000, 150, 'NORMAL', s.id, g.id
FROM stations s
         JOIN grades g ON g.code = 'GASOIL-AGA'
WHERE s.code = 'ST-AGA-01'
  AND NOT EXISTS (
    SELECT 1 FROM tanks t WHERE t.station_id = s.id AND t.code = 'TK-AGA-G01'
);

INSERT INTO tanks
(code, name, location, capacity, usable_capacity, current_stock,
 minimum_operational_stock, minimum_alert_level, critical_level,
 allowed_difference_threshold, stock_level, station_id, grade_id)
SELECT
    'TK-AGA-S95', 'Cuve SP95 Agadir', 'Zone B', 20000, 19000, 14500, 400, 4000,
    2000, 100, 'NORMAL', s.id, g.id
FROM stations s
         JOIN grades g ON g.code = 'SP95-AGA'
WHERE s.code = 'ST-AGA-01'
  AND NOT EXISTS (
    SELECT 1 FROM tanks t WHERE t.station_id = s.id AND t.code = 'TK-AGA-S95'
);

INSERT INTO tanks
(code, name, location, capacity, usable_capacity, current_stock,
 minimum_operational_stock, minimum_alert_level, critical_level,
 allowed_difference_threshold, stock_level, station_id, grade_id)
SELECT
    'TK-MRK-G01', 'Cuve Gasoil Marrakech', 'Zone A', 30000, 28500, 18500, 500, 6000,
    3000, 150, 'NORMAL', s.id, g.id
FROM stations s
         JOIN grades g ON g.code = 'GASOIL-MRK'
WHERE s.code = 'ST-MRK-01'
  AND NOT EXISTS (
    SELECT 1 FROM tanks t WHERE t.station_id = s.id AND t.code = 'TK-MRK-G01'
);

INSERT INTO tanks
(code, name, location, capacity, usable_capacity, current_stock,
 minimum_operational_stock, minimum_alert_level, critical_level,
 allowed_difference_threshold, stock_level, station_id, grade_id)
SELECT
    'TK-MRK-S95', 'Cuve SP95 Marrakech', 'Zone B', 20000, 19000, 12500, 400, 4000,
    2000, 100, 'NORMAL', s.id, g.id
FROM stations s
         JOIN grades g ON g.code = 'SP95-MRK'
WHERE s.code = 'ST-MRK-01'
  AND NOT EXISTS (
    SELECT 1 FROM tanks t WHERE t.station_id = s.id AND t.code = 'TK-MRK-S95'
);

-- =====================================================
-- 4. PUMPS
-- =====================================================
INSERT INTO pumps
(code, name, serial_number, island_code, pump_status,
 total_dispensed_volume, station_id)
SELECT 'P-AGA-01', 'Pompe Agadir 1', 'SN-P-AGA-0001', 'ILOT-A', 'ACTIVE', 0, s.id
FROM stations s
WHERE s.code = 'ST-AGA-01'
    ON CONFLICT (station_id, code) DO NOTHING;

INSERT INTO pumps
(code, name, serial_number, island_code, pump_status,
 total_dispensed_volume, station_id)
SELECT 'P-AGA-02', 'Pompe Agadir 2', 'SN-P-AGA-0002', 'ILOT-B', 'INACTIVE', 0, s.id
FROM stations s
WHERE s.code = 'ST-AGA-01'
    ON CONFLICT (station_id, code) DO NOTHING;

INSERT INTO pumps
(code, name, serial_number, island_code, pump_status,
 total_dispensed_volume, station_id)
SELECT 'P-MRK-01', 'Pompe Marrakech 1', 'SN-P-MRK-0001', 'ILOT-A', 'ACTIVE', 0, s.id
FROM stations s
WHERE s.code = 'ST-MRK-01'
    ON CONFLICT (station_id, code) DO NOTHING;

-- =====================================================
-- 5. NOZZLES
-- Chaque nozzle est relie a la cuve physique qui l'alimente.
-- =====================================================
INSERT INTO nozzles
(code, serial_number, flow_rate, total_dispensed_volume,
 last_maintenance_date, nozzle_status, pump_id, tank_id)
SELECT 'NZ-01', 'SN-NZ-AGA-0001', 40, 0, DATE '2026-07-01', 'IDLE', p.id, t.id
FROM pumps p
         JOIN stations s ON s.id = p.station_id
         JOIN tanks t ON t.station_id = s.id AND t.code = 'TK-AGA-G01'
WHERE s.code = 'ST-AGA-01' AND p.code = 'P-AGA-01'
    ON CONFLICT (pump_id, code) DO NOTHING;

INSERT INTO nozzles
(code, serial_number, flow_rate, total_dispensed_volume,
 last_maintenance_date, nozzle_status, pump_id, tank_id)
SELECT 'NZ-02', 'SN-NZ-AGA-0002', 35, 0, DATE '2026-07-01', 'IDLE', p.id, t.id
FROM pumps p
         JOIN stations s ON s.id = p.station_id
         JOIN tanks t ON t.station_id = s.id AND t.code = 'TK-AGA-S95'
WHERE s.code = 'ST-AGA-01' AND p.code = 'P-AGA-01'
    ON CONFLICT (pump_id, code) DO NOTHING;

INSERT INTO nozzles
(code, serial_number, flow_rate, total_dispensed_volume,
 last_maintenance_date, nozzle_status, pump_id, tank_id)
SELECT 'NZ-01', 'SN-NZ-MRK-0001', 40, 0, DATE '2026-07-15', 'IDLE', p.id, t.id
FROM pumps p
         JOIN stations s ON s.id = p.station_id
         JOIN tanks t ON t.station_id = s.id AND t.code = 'TK-MRK-G01'
WHERE s.code = 'ST-MRK-01' AND p.code = 'P-MRK-01'
    ON CONFLICT (pump_id, code) DO NOTHING;

INSERT INTO nozzles
(code, serial_number, flow_rate, total_dispensed_volume,
 last_maintenance_date, nozzle_status, pump_id, tank_id)
SELECT 'NZ-02', 'SN-NZ-MRK-0002', 35, 0, DATE '2026-07-15', 'OUT_OF_SERVICE', p.id, t.id
FROM pumps p
         JOIN stations s ON s.id = p.station_id
         JOIN tanks t ON t.station_id = s.id AND t.code = 'TK-MRK-S95'
WHERE s.code = 'ST-MRK-01' AND p.code = 'P-MRK-01'
    ON CONFLICT (pump_id, code) DO NOTHING;

-- =====================================================
-- 6. APP USERS
-- Mot de passe de test commun : password
-- =====================================================
INSERT INTO app_users
(code, first_name, last_name, username, email, password, phone,
 street, city, country, role, user_status, station_id)
SELECT
    'USR-ADMIN-01', 'Sara', 'Admin', 'admin', 'admin@station.test',
    '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG',
    '+212600000001', 'Avenue Mohammed V', 'Agadir', 'Maroc',
    'ADMIN', 'ACTIVE', s.id
FROM stations s
WHERE s.code = 'ST-AGA-01'
    ON CONFLICT (username) DO NOTHING;

INSERT INTO app_users
(code, first_name, last_name, username, email, password, phone,
 street, city, country, role, user_status, station_id)
SELECT
    'USR-OPER-01', 'Youssef', 'Amrani', 'operator.agadir', 'operator.agadir@station.test',
    '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG',
    '+212600000002', 'Quartier Talborjt', 'Agadir', 'Maroc',
    'OPERATOR', 'ACTIVE', s.id
FROM stations s
WHERE s.code = 'ST-AGA-01'
    ON CONFLICT (username) DO NOTHING;

INSERT INTO app_users
(code, first_name, last_name, username, email, password, phone,
 street, city, country, role, user_status, station_id)
SELECT
    'USR-CASH-01', 'Salma', 'Idrissi', 'cashier.agadir', 'cashier.agadir@station.test',
    '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG',
    '+212600000003', 'Quartier Dakhla', 'Agadir', 'Maroc',
    'CASHIER', 'ACTIVE', s.id
FROM stations s
WHERE s.code = 'ST-AGA-01'
    ON CONFLICT (username) DO NOTHING;

INSERT INTO app_users
(code, first_name, last_name, username, email, password, phone,
 street, city, country, role, user_status, station_id)
SELECT
    'USR-OPER-02', 'Omar', 'Alaoui', 'operator.marrakech', 'operator.marrakech@station.test',
    '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG',
    '+212600000004', 'Gueliz', 'Marrakech', 'Maroc',
    'OPERATOR', 'SUSPENDED', s.id
FROM stations s
WHERE s.code = 'ST-MRK-01'
    ON CONFLICT (username) DO NOTHING;

-- =====================================================
-- 7. CREATEUR DES STATIONS DE DEMONSTRATION
-- Les donnees historiques ont ete inserees avant l'ajout de created_by_user_id.
-- En environnement dev uniquement, elles appartiennent a l'admin de test.
-- Un createur deja renseigne n'est jamais remplace.
-- =====================================================
UPDATE stations AS station
SET created_by_user_id = admin_user.id
FROM app_users AS admin_user
WHERE admin_user.username = 'admin'
  AND station.code IN ('ST-AGA-01', 'ST-MRK-01')
  AND station.created_by_user_id IS NULL;
