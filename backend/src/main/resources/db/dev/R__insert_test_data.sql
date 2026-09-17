-- Jeu de donnees local reproductible pour StationPilot (profil dev uniquement).
-- Cette migration efface les anciennes donnees metier avant de les recreer.
-- Mot de passe initial de tous les utilisateurs : 123456789

TRUNCATE TABLE public.stations, public.suppliers, public.app_user_audits
    RESTART IDENTITY CASCADE;
ALTER SEQUENCE public.app_user_code_seq RESTART WITH 1;

-- Stations
INSERT INTO stations
    (code, name, street, city, country, delivery_tolerance_percentage)
VALUES
    ('ST-CAS-01', 'StationPilot Ain Sebaa', 'Route Cotiere, Ain Sebaa', 'Casablanca', 'Maroc', 0.50),
    ('ST-RBT-01', 'StationPilot Agdal', 'Avenue Fal Ould Oumeir, Agdal', 'Rabat', 'Maroc', 0.50);

-- Utilisateurs : hash BCrypt de 123456789, changement obligatoire a la connexion.
INSERT INTO app_users
    (code, first_name, last_name, username, email, password, phone,
     street, city, country, role, user_status, station_id,
     must_change_password, token_version, activated_at)
SELECT u.code, u.first_name, u.last_name, u.username, u.email,
       '$2a$10$rBB.PbQG5bOx7DNaBATtC.9BYBlq4m0SnKxpsXgeJ.Pkf8RPwCG76',
       u.phone, u.street, s.city, 'Maroc', u.role, 'ACTIVE', s.id, TRUE, 0, CURRENT_TIMESTAMP
FROM (VALUES
    ('USR-CAS-ADM-01', 'Nadia',   'El Mansouri', 'admin.casablanca',     'nadia.elmansouri@stationpilot.test', '+212661100101', 'Roches Noires', 'ADMIN',    'ST-CAS-01'),
    ('USR-CAS-OPE-01', 'Youssef', 'Bennani',     'operator.casablanca1', 'youssef.bennani@stationpilot.test',  '+212661100102', 'Hay Mohammadi', 'OPERATOR', 'ST-CAS-01'),
    ('USR-CAS-OPE-02', 'Imane',   'Alaoui',      'operator.casablanca2', 'imane.alaoui@stationpilot.test',     '+212661100103', 'Sidi Bernoussi','OPERATOR', 'ST-CAS-01'),
    ('USR-CAS-CAI-01', 'Salma',   'Idrissi',     'cashier.casablanca1',  'salma.idrissi@stationpilot.test',    '+212661100104', 'Maarif',        'CASHIER',  'ST-CAS-01'),
    ('USR-CAS-CAI-02', 'Mehdi',   'Chraibi',     'cashier.casablanca2',  'mehdi.chraibi@stationpilot.test',    '+212661100105', 'Belvedere',     'CASHIER',  'ST-CAS-01'),
    ('USR-RBT-ADM-01', 'Karim',   'Lahlou',      'admin.rabat',          'karim.lahlou@stationpilot.test',     '+212662200101', 'Hay Riad',      'ADMIN',    'ST-RBT-01'),
    ('USR-RBT-OPE-01', 'Sara',    'Amrani',      'operator.rabat1',      'sara.amrani@stationpilot.test',      '+212662200102', 'Agdal',         'OPERATOR', 'ST-RBT-01'),
    ('USR-RBT-OPE-02', 'Omar',    'Tazi',        'operator.rabat2',      'omar.tazi@stationpilot.test',        '+212662200103', 'Hassan',        'OPERATOR', 'ST-RBT-01'),
    ('USR-RBT-CAI-01', 'Lina',    'Berrada',     'cashier.rabat1',       'lina.berrada@stationpilot.test',     '+212662200104', 'Ocean',         'CASHIER',  'ST-RBT-01'),
    ('USR-RBT-CAI-02', 'Anas',    'Fassi',       'cashier.rabat2',       'anas.fassi@stationpilot.test',       '+212662200105', 'Akkari',        'CASHIER',  'ST-RBT-01')
) AS u(code, first_name, last_name, username, email, phone, street, role, station_code)
JOIN stations s ON s.code = u.station_code;

UPDATE stations s SET created_by_user_id = u.id
FROM app_users u WHERE u.station_id = s.id AND u.role = 'ADMIN';

-- Carburants, propres a chaque station.
INSERT INTO grades (code, name, price_per_liter, station_id)
SELECT g.code, g.name, g.price, s.id
FROM (VALUES
    ('GASOIL',      'Gasoil',         12.85, 'ST-CAS-01'),
    ('SP95',        'Sans Plomb 95',  14.60, 'ST-CAS-01'),
    ('GASOIL-PLUS', 'Gasoil Premium', 13.55, 'ST-CAS-01'),
    ('GASOIL',      'Gasoil',         12.90, 'ST-RBT-01'),
    ('SP95',        'Sans Plomb 95',  14.65, 'ST-RBT-01'),
    ('GASOIL-PLUS', 'Gasoil Premium', 13.60, 'ST-RBT-01')
) AS g(code, name, price, station_code)
JOIN stations s ON s.code = g.station_code;

-- Cuves : seuils coherents et une cuve LOW a Rabat pour tester les alertes.
INSERT INTO tanks
    (code, name, location, capacity, usable_capacity, current_stock,
     minimum_operational_stock, minimum_alert_level, critical_level,
     allowed_difference_threshold, stock_level, operational_status,
     station_id, grade_id, version)
SELECT t.code, t.name, t.location, t.capacity, t.usable, t.stock,
       t.minimum_operational, t.minimum_alert, t.critical, t.allowed_difference,
       t.stock_level, 'ACTIVE', s.id, g.id, 0
FROM (VALUES
    ('TK-CAS-G01','Cuve Gasoil principale','Zone cuves A',50000.0,47500.0,32650.0,2500.0,10000.0,6000.0,200.0,'NORMAL','ST-CAS-01','GASOIL'),
    ('TK-CAS-S01','Cuve Sans Plomb 95',    'Zone cuves B',30000.0,28500.0,17840.0,1500.0, 6000.0,3500.0,150.0,'NORMAL','ST-CAS-01','SP95'),
    ('TK-CAS-P01','Cuve Gasoil Premium',   'Zone cuves C',20000.0,19000.0, 7850.0,1000.0, 4500.0,2500.0,100.0,'NORMAL','ST-CAS-01','GASOIL-PLUS'),
    ('TK-RBT-G01','Cuve Gasoil principale','Zone cuves A',45000.0,42750.0,28120.0,2250.0, 9000.0,5200.0,200.0,'NORMAL','ST-RBT-01','GASOIL'),
    ('TK-RBT-S01','Cuve Sans Plomb 95',    'Zone cuves B',30000.0,28500.0, 5480.0,1500.0, 6000.0,3500.0,150.0,'LOW',   'ST-RBT-01','SP95'),
    ('TK-RBT-P01','Cuve Gasoil Premium',   'Zone cuves C',18000.0,17100.0, 9630.0, 900.0, 4000.0,2300.0,100.0,'NORMAL','ST-RBT-01','GASOIL-PLUS')
) AS t(code,name,location,capacity,usable,stock,minimum_operational,minimum_alert,
       critical,allowed_difference,stock_level,station_code,grade_code)
JOIN stations s ON s.code = t.station_code
JOIN grades g ON g.station_id = s.id AND g.code = t.grade_code;

INSERT INTO stock_movements
    (shop_item_id, station_id, performed_by_user_id, movement_type, quantity,
     stock_before, stock_after, reference, reason, created_at, tank_id, operation_key)
SELECT NULL, t.station_id, u.id, 'INITIAL_STOCK', t.current_stock, 0, t.current_stock,
       'INIT-' || t.code, 'Stock physique initial du jeu de demonstration',
       CURRENT_TIMESTAMP - INTERVAL '2 days', t.id, 'DEV-SEED-' || t.code
FROM tanks t JOIN app_users u ON u.station_id = t.station_id AND u.role = 'ADMIN';

-- Pompes.
INSERT INTO pumps
    (code, name, serial_number, island_code, pump_status, total_dispensed_volume, station_id)
SELECT p.code, p.name, p.serial, p.island, 'ACTIVE', p.total_dispensed, s.id
FROM (VALUES
    ('P-CAS-01','Pompe 1 - Ilot A','PCAS20260001','ILOT-A',184520.40,'ST-CAS-01'),
    ('P-CAS-02','Pompe 2 - Ilot A','PCAS20260002','ILOT-A',163884.75,'ST-CAS-01'),
    ('P-CAS-03','Pompe 3 - Ilot B','PCAS20260003','ILOT-B',121450.10,'ST-CAS-01'),
    ('P-RBT-01','Pompe 1 - Ilot A','PRBT20260001','ILOT-A',155830.20,'ST-RBT-01'),
    ('P-RBT-02','Pompe 2 - Ilot A','PRBT20260002','ILOT-A',142610.90,'ST-RBT-01'),
    ('P-RBT-03','Pompe 3 - Ilot B','PRBT20260003','ILOT-B', 98245.35,'ST-RBT-01')
) AS p(code,name,serial,island,total_dispensed,station_code)
JOIN stations s ON s.code = p.station_code;

-- Pistolets : chaque pistolet est relie directement a sa cuve.
INSERT INTO nozzles
    (code, serial_number, flow_rate, total_dispensed_volume,
     last_maintenance_date, nozzle_status, pump_id, tank_id)
SELECT n.code, n.serial, n.flow_rate, n.total_dispensed, n.maintenance_date,
       'IDLE', p.id, t.id
FROM (VALUES
    ('NZ-G1','NCAS20260001',45.0, 98210.20,DATE '2026-08-12','ST-CAS-01','P-CAS-01','TK-CAS-G01'),
    ('NZ-S1','NCAS20260002',40.0, 86310.20,DATE '2026-08-12','ST-CAS-01','P-CAS-01','TK-CAS-S01'),
    ('NZ-G2','NCAS20260003',45.0,102450.60,DATE '2026-08-20','ST-CAS-01','P-CAS-02','TK-CAS-G01'),
    ('NZ-P1','NCAS20260004',40.0, 61434.15,DATE '2026-08-20','ST-CAS-01','P-CAS-02','TK-CAS-P01'),
    ('NZ-G3','NCAS20260005',45.0, 75540.30,DATE '2026-07-28','ST-CAS-01','P-CAS-03','TK-CAS-G01'),
    ('NZ-S2','NCAS20260006',40.0, 45909.80,DATE '2026-07-28','ST-CAS-01','P-CAS-03','TK-CAS-S01'),
    ('NZ-G1','NRBT20260001',45.0, 90420.10,DATE '2026-08-08','ST-RBT-01','P-RBT-01','TK-RBT-G01'),
    ('NZ-S1','NRBT20260002',40.0, 65410.10,DATE '2026-08-08','ST-RBT-01','P-RBT-01','TK-RBT-S01'),
    ('NZ-G2','NRBT20260003',45.0, 89760.40,DATE '2026-08-16','ST-RBT-01','P-RBT-02','TK-RBT-G01'),
    ('NZ-P1','NRBT20260004',40.0, 52850.50,DATE '2026-08-16','ST-RBT-01','P-RBT-02','TK-RBT-P01'),
    ('NZ-G3','NRBT20260005',45.0, 57215.25,DATE '2026-07-24','ST-RBT-01','P-RBT-03','TK-RBT-G01'),
    ('NZ-S2','NRBT20260006',40.0, 41030.10,DATE '2026-07-24','ST-RBT-01','P-RBT-03','TK-RBT-S01')
) AS n(code,serial,flow_rate,total_dispensed,maintenance_date,station_code,pump_code,tank_code)
JOIN stations s ON s.code = n.station_code
JOIN pumps p ON p.station_id = s.id AND p.code = n.pump_code
JOIN tanks t ON t.station_id = s.id AND t.code = n.tank_code;

-- Produits boutique : catalogue identique, prix et stocks adaptes a chaque station.
INSERT INTO shop_items
    (code, name, category, selling_price, stock, minimum_stock, active,
     station_id, created_at, updated_at, version)
SELECT product.code, product.name, product.category,
       CASE WHEN s.code = 'ST-RBT-01' THEN product.price_rabat ELSE product.price_casa END,
       CASE WHEN s.code = 'ST-RBT-01' THEN product.stock_rabat ELSE product.stock_casa END,
       product.minimum_stock, TRUE, s.id,
       CURRENT_TIMESTAMP - INTERVAL '30 days', CURRENT_TIMESTAMP, 0
FROM stations s CROSS JOIN (VALUES
    ('EAU-050',  'Eau minerale 50 cl',       'BEVERAGES',       5.00,  5.00,120,100,24),
    ('EAU-150',  'Eau minerale 1,5 L',       'BEVERAGES',       8.00,  8.00, 70, 64,18),
    ('SODA-033', 'Soda canette 33 cl',       'BEVERAGES',       9.00,  9.00, 54, 48,12),
    ('JUS-025',  'Jus orange 25 cl',         'BEVERAGES',       8.00,  8.50, 42, 38,10),
    ('CAFE-EXP', 'Cafe espresso',            'BEVERAGES',      10.00, 10.00,100, 85,20),
    ('BISC-001', 'Biscuits chocolat',        'SNACKS',          7.50,  7.50, 36, 31, 8),
    ('CHIPS-001','Chips salees',             'SNACKS',          8.00,  8.00, 32, 28, 8),
    ('CHOC-001', 'Barre chocolatee',         'SNACKS',          6.00,  6.00, 45, 40,10),
    ('MOUCH-001','Mouchoirs en papier',      'ACCESSORIES',     5.00,  5.00, 26, 22, 6),
    ('LAVE-5L',  'Liquide lave-glace 5 L',   'CAR_CARE',       45.00, 47.00, 18, 14, 4),
    ('HUILE-5W', 'Huile moteur 5W-30 - 1 L','OILS_AND_FLUIDS',115.00,118.00, 14, 12, 3),
    ('ADBLUE-5', 'AdBlue - Bidon 5 L',       'OILS_AND_FLUIDS', 65.00, 67.00, 16, 15, 4)
) AS product(code,name,category,price_casa,price_rabat,stock_casa,stock_rabat,minimum_stock);

INSERT INTO stock_movements
    (shop_item_id, station_id, performed_by_user_id, movement_type, quantity,
     stock_before, stock_after, reference, reason, created_at, tank_id, operation_key)
SELECT i.id, i.station_id, u.id, 'INITIAL_STOCK', i.stock, 0, i.stock,
       'INIT-' || s.code || '-' || i.code,
       'Stock initial du produit dans le jeu de demonstration', i.created_at,
       NULL, 'DEV-SEED-' || s.code || '-' || i.code
FROM shop_items i
JOIN stations s ON s.id = i.station_id
JOIN app_users u ON u.station_id = i.station_id AND u.role = 'ADMIN';

-- Fournisseurs externes partages. Aucun bon n'est cree pour laisser le parcours testable.
INSERT INTO suppliers
    (code, name, company_name, contact_person, phone, email,
     supplier_status, tax_identifier, notes)
VALUES
    ('SUP-AFR-01','Afriquia Distribution','Afriquia SMDC','Service logistique','+212522350000','logistique.afriquia@stationpilot.test','ACTIVE','ICE-TEST-001','Fournisseur fictif pour les tests.'),
    ('SUP-TOT-01','TotalEnergies Maroc','TotalEnergies Marketing Maroc','Service livraisons','+212522390000','livraisons.total@stationpilot.test','ACTIVE','ICE-TEST-002','Fournisseur fictif pour les tests.');

-- Alerte volontaire pour tester le traitement d'un stock bas.
INSERT INTO alerts
    (code, created_at, last_detected_at, message, alert_type, alert_severity,
     alert_status, observed_value, expected_value, unit, tank_id)
SELECT 'ALT-RBT-SP95-LOW', CURRENT_TIMESTAMP - INTERVAL '3 hours', CURRENT_TIMESTAMP,
       'Le stock de Sans Plomb 95 est passe sous le seuil d''alerte.',
       'LOW_STOCK', 'MEDIUM', 'OPEN', t.current_stock, t.minimum_alert_level, 'LITER', t.id
FROM tanks t JOIN stations s ON s.id = t.station_id
WHERE s.code = 'ST-RBT-01' AND t.code = 'TK-RBT-S01';
