CREATE TYPE channel_type AS ENUM ('MOBILE_BANKING', 'INTERNET_BANKING', 'ATM');
CREATE TYPE status_type AS ENUM ('PENDING', 'SUCCESS', 'FAILED');

CREATE TABLE transactions (
    id                  uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id            VARCHAR(64) NOT NULL UNIQUE,
    channel             channel_type NOT NULL,
    amount              NUMERIC(19,2) NOT NULL,
    account             VARCHAR(64) NOT NULL,
    currency            VARCHAR(3) NOT NULL DEFAULT 'IDR',
    payment_method      VARCHAR(64) NOT NULL,
    status              status_type NOT NULL,
    corebank_reference  VARCHAR(64),
    biller_reference    VARCHAR(64),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_transactions_amount_positive CHECK (amount > 0)
);