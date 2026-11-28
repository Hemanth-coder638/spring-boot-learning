CREATE TABLE IF NOT EXISTS currency_history (
      id BIGSERIAL PRIMARY KEY,
      from_currency VARCHAR(10) NOT NULL,
      to_currency VARCHAR(10) NOT NULL,
      amount NUMERIC(19,4) NOT NULL,
      converted_amount NUMERIC(19,4) NOT NULL,
      created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

