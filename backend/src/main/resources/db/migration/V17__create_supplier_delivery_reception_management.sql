ALTER TABLE stations
    ADD COLUMN delivery_tolerance_percentage DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    ADD CONSTRAINT ck_stations_delivery_tolerance CHECK (delivery_tolerance_percentage >= 0 AND delivery_tolerance_percentage <= 100);

ALTER TABLE suppliers DROP CONSTRAINT suppliers_supplier_status_check;
ALTER TABLE suppliers
    ADD COLUMN tax_identifier VARCHAR(100),
    ADD COLUMN notes VARCHAR(500);
UPDATE suppliers SET supplier_status='INACTIVE' WHERE supplier_status='PENDING_APPROVAL';
UPDATE suppliers SET code='SUP-' || id WHERE code IS NULL OR BTRIM(code)='';
UPDATE suppliers SET company_name=COALESCE(company_name,name,'Supplier ' || id) WHERE company_name IS NULL;
UPDATE suppliers SET supplier_status='ACTIVE' WHERE supplier_status IS NULL;
ALTER TABLE suppliers ALTER COLUMN code SET NOT NULL;
ALTER TABLE suppliers ALTER COLUMN company_name SET NOT NULL;
ALTER TABLE suppliers ALTER COLUMN supplier_status SET NOT NULL;
ALTER TABLE suppliers ADD CONSTRAINT uk_suppliers_code UNIQUE(code);
ALTER TABLE suppliers ADD CONSTRAINT suppliers_supplier_status_check CHECK (supplier_status IN ('ACTIVE','INACTIVE','SUSPENDED','BLACKLISTED'));

DO $$ BEGIN
 IF EXISTS (SELECT 1 FROM delivery_receipts) THEN
   RAISE EXCEPTION 'V17 requires delivery_receipts to be empty before the new reception workflow is installed';
 END IF;
END $$;

ALTER TABLE delivery_receipts DROP CONSTRAINT delivery_receipts_delivery_status_check;
ALTER TABLE delivery_receipts
    DROP COLUMN delivery_date,
    DROP COLUMN grade_id,
    ADD COLUMN station_id BIGINT NOT NULL,
    ADD COLUMN trailer_number VARCHAR(50),
    ADD COLUMN driver_name VARCHAR(150),
    ADD COLUMN arrival_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN unloading_started_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN unloading_ended_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    ADD COLUMN submitted_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN validated_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN rejected_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN tolerance_percentage DOUBLE PRECISION NOT NULL,
    ADD COLUMN remarks VARCHAR(1000),
    ADD COLUMN issue_report VARCHAR(1000),
    ADD COLUMN decision_reason VARCHAR(1000),
    ADD COLUMN created_by_id BIGINT NOT NULL,
    ADD COLUMN validated_by_id BIGINT,
    ADD COLUMN rejected_by_id BIGINT,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT fk_delivery_station FOREIGN KEY(station_id) REFERENCES stations(id),
    ADD CONSTRAINT fk_delivery_created_by FOREIGN KEY(created_by_id) REFERENCES app_users(id),
    ADD CONSTRAINT fk_delivery_validated_by FOREIGN KEY(validated_by_id) REFERENCES app_users(id),
    ADD CONSTRAINT fk_delivery_rejected_by FOREIGN KEY(rejected_by_id) REFERENCES app_users(id),
    ADD CONSTRAINT ck_delivery_status CHECK (delivery_status IN ('DRAFT','IN_RECEPTION','PENDING_VALIDATION','VALIDATED','REJECTED','CANCELLED')),
    ADD CONSTRAINT ck_delivery_tolerance CHECK (tolerance_percentage >= 0 AND tolerance_percentage <= 100),
    ADD CONSTRAINT uk_delivery_supplier_note UNIQUE(supplier_id,supplier_delivery_note),
    ADD CONSTRAINT uk_delivery_code UNIQUE(code);

ALTER TABLE reception_details
    DROP COLUMN quantity_received,
    DROP COLUMN level_before,
    DROP COLUMN level_after,
    ADD COLUMN document_quantity DOUBLE PRECISION NOT NULL,
    ADD COLUMN meter_quantity DOUBLE PRECISION,
    ADD COLUMN measured_quantity DOUBLE PRECISION,
    ADD COLUMN accepted_quantity DOUBLE PRECISION,
    ADD COLUMN difference_quantity DOUBLE PRECISION,
    ADD COLUMN difference_percentage DOUBLE PRECISION,
    ADD COLUMN within_tolerance BOOLEAN,
    ADD COLUMN compartment_number VARCHAR(50),
    ADD COLUMN detail_status VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    ADD COLUMN before_measure_id BIGINT,
    ADD COLUMN after_measure_id BIGINT,
    ADD CONSTRAINT fk_reception_before_measure FOREIGN KEY(before_measure_id) REFERENCES tank_measures(id),
    ADD CONSTRAINT fk_reception_after_measure FOREIGN KEY(after_measure_id) REFERENCES tank_measures(id),
    ADD CONSTRAINT ck_reception_detail_status CHECK(detail_status IN ('PLANNED','COMPLETED')),
    ADD CONSTRAINT ck_reception_document_quantity CHECK(document_quantity > 0),
    ADD CONSTRAINT ck_reception_meter_quantity CHECK(meter_quantity IS NULL OR meter_quantity >= 0),
    ADD CONSTRAINT uk_reception_receipt_tank UNIQUE(delivery_receipt_id,tank_id);

CREATE INDEX idx_delivery_station_created ON delivery_receipts(station_id,created_at DESC);
CREATE INDEX idx_delivery_status ON delivery_receipts(delivery_status);
CREATE INDEX idx_reception_tank_status ON reception_details(tank_id,detail_status);
