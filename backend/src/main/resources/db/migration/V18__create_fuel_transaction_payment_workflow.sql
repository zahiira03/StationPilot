DO $$ BEGIN
 IF EXISTS (SELECT 1 FROM transactions) THEN
   RAISE EXCEPTION 'V18 requires the legacy transactions table to be empty';
 END IF;
END $$;

ALTER TABLE transactions DROP CONSTRAINT transactions_transaction_status_check;
ALTER TABLE transactions DROP CONSTRAINT transactions_payment_method_check;
ALTER TABLE transactions DROP COLUMN volume;
ALTER TABLE transactions DROP COLUMN payment_method;
ALTER TABLE transactions DROP COLUMN date_time;
ALTER TABLE transactions DROP COLUMN cashier_id;
ALTER TABLE transactions
    ADD COLUMN requested_volume DOUBLE PRECISION,
    ADD COLUMN requested_amount DOUBLE PRECISION,
    ADD COLUMN authorized_volume DOUBLE PRECISION NOT NULL,
    ADD COLUMN actual_volume DOUBLE PRECISION,
    ADD COLUMN operation_key VARCHAR(100) NOT NULL,
    ADD COLUMN reduced_to_available BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    ADD COLUMN started_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN dispensed_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN cancelled_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN cancellation_reason VARCHAR(500),
    ADD COLUMN sale_id BIGINT,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT transactions_transaction_status_check CHECK(transaction_status IN ('CREATED','DISPENSING','DISPENSED','CANCELLED')),
    ADD CONSTRAINT ck_transaction_type_request CHECK(
      (transaction_type='VOLUME' AND requested_volume IS NOT NULL AND requested_amount IS NULL)
      OR (transaction_type='AMOUNT' AND requested_amount IS NOT NULL AND requested_volume IS NULL)
    ),
    ADD CONSTRAINT ck_transaction_volumes CHECK(authorized_volume > 0 AND (actual_volume IS NULL OR actual_volume > 0)),
    ADD CONSTRAINT uk_transaction_operation_key UNIQUE(operation_key),
    ADD CONSTRAINT fk_transaction_sale FOREIGN KEY(sale_id) REFERENCES sales(id),
    ADD CONSTRAINT uk_transaction_sale UNIQUE(sale_id);

CREATE UNIQUE INDEX uk_transaction_active_nozzle ON transactions(nozzle_id)
WHERE transaction_status IN ('CREATED','DISPENSING');

ALTER TABLE sales DROP CONSTRAINT ck_sales_status;
ALTER TABLE sales ALTER COLUMN cashier_id DROP NOT NULL;
ALTER TABLE sales ALTER COLUMN cash_register_session_id DROP NOT NULL;
ALTER TABLE sales
    ADD COLUMN sale_type VARCHAR(20) NOT NULL DEFAULT 'SHOP',
    ADD COLUMN unpaid_reported_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN unpaid_reported_by_id BIGINT,
    ADD COLUMN unpaid_reason VARCHAR(500),
    ADD CONSTRAINT ck_sales_type CHECK(sale_type IN ('SHOP','FUEL')),
    ADD CONSTRAINT ck_sales_status CHECK(status IN ('PENDING','PAYMENT_PENDING','PARTIALLY_PAID','PAID','UNPAID','CANCELLED','PARTIALLY_REFUNDED','REFUNDED')),
    ADD CONSTRAINT fk_sales_unpaid_reported_by FOREIGN KEY(unpaid_reported_by_id) REFERENCES app_users(id),
    ADD CONSTRAINT ck_sales_owner CHECK(sale_type='FUEL' OR (cashier_id IS NOT NULL AND cash_register_session_id IS NOT NULL));

ALTER TABLE sale_payments
    ADD COLUMN cash_received NUMERIC(19,2),
    ADD COLUMN change_given NUMERIC(19,2) NOT NULL DEFAULT 0,
    ADD COLUMN operation_key VARCHAR(100),
    ADD COLUMN failure_reason VARCHAR(500),
    ADD COLUMN cashier_id BIGINT,
    ADD COLUMN cash_register_session_id BIGINT;
UPDATE sale_payments payment SET
    operation_key='LEGACY-PAYMENT-' || payment.id,
    cashier_id=sale.cashier_id,
    cash_register_session_id=sale.cash_register_session_id
FROM sales sale WHERE sale.id=payment.sale_id;
ALTER TABLE sale_payments ALTER COLUMN operation_key SET NOT NULL;
ALTER TABLE sale_payments ALTER COLUMN cashier_id SET NOT NULL;
ALTER TABLE sale_payments ALTER COLUMN cash_register_session_id SET NOT NULL;
ALTER TABLE sale_payments
    ADD CONSTRAINT uk_sale_payment_operation_key UNIQUE(operation_key),
    ADD CONSTRAINT fk_sale_payment_cashier FOREIGN KEY(cashier_id) REFERENCES app_users(id),
    ADD CONSTRAINT fk_sale_payment_session FOREIGN KEY(cash_register_session_id) REFERENCES cash_register_sessions(id),
    ADD CONSTRAINT ck_sale_payment_change CHECK(change_given >= 0),
    ADD CONSTRAINT ck_sale_payment_cash CHECK(
      (status='FAILED' AND cash_received IS NULL AND change_given=0)
      OR (status='COMPLETED' AND payment_method='CASH' AND cash_received IS NOT NULL AND cash_received >= amount)
      OR (status='COMPLETED' AND payment_method<>'CASH' AND cash_received IS NULL AND change_given=0)
      OR status IN ('PENDING','REFUNDED')
    );
