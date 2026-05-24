CREATE TABLE IF NOT EXISTS finance_bank_account (
    id BIGSERIAL PRIMARY KEY,
    bank_name VARCHAR(120) NOT NULL,
    account_name VARCHAR(120) NOT NULL,
    account_number VARCHAR(80) NOT NULL,
    iban VARCHAR(80),
    currency_code VARCHAR(10) NOT NULL DEFAULT 'EGP',
    current_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
    available_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    last_reconciled_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS finance_payable_invoice (
    id BIGSERIAL PRIMARY KEY,
    document_number VARCHAR(80) NOT NULL UNIQUE,
    supplier_id BIGINT,
    purchase_order_id BIGINT,
    issue_date DATE NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    priority_level VARCHAR(30) NOT NULL DEFAULT 'NORMAL',
    subtotal_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    paid_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    balance_due NUMERIC(14,2) NOT NULL DEFAULT 0,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_finance_payable_supplier FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id) ON DELETE SET NULL,
    CONSTRAINT fk_finance_payable_po FOREIGN KEY (purchase_order_id) REFERENCES purchase_order(po_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS finance_receivable_invoice (
    id BIGSERIAL PRIMARY KEY,
    document_number VARCHAR(80) NOT NULL UNIQUE,
    sale_transaction_id BIGINT,
    customer_name VARCHAR(120) NOT NULL,
    payer_type VARCHAR(30) NOT NULL DEFAULT 'INSURANCE',
    issue_date DATE NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    collected_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    balance_due NUMERIC(14,2) NOT NULL DEFAULT 0,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_finance_receivable_sale FOREIGN KEY (sale_transaction_id) REFERENCES sale_transaction(sale_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS finance_payment (
    id BIGSERIAL PRIMARY KEY,
    payment_type VARCHAR(30) NOT NULL,
    payable_invoice_id BIGINT,
    receivable_invoice_id BIGINT,
    bank_account_id BIGINT,
    payment_date DATE NOT NULL,
    amount NUMERIC(14,2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    reference_number VARCHAR(100),
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_finance_payment_payable FOREIGN KEY (payable_invoice_id) REFERENCES finance_payable_invoice(id) ON DELETE CASCADE,
    CONSTRAINT fk_finance_payment_receivable FOREIGN KEY (receivable_invoice_id) REFERENCES finance_receivable_invoice(id) ON DELETE CASCADE,
    CONSTRAINT fk_finance_payment_bank FOREIGN KEY (bank_account_id) REFERENCES finance_bank_account(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS gl_account (
    id BIGSERIAL PRIMARY KEY,
    account_code VARCHAR(30) NOT NULL UNIQUE,
    account_name VARCHAR(120) NOT NULL,
    account_category VARCHAR(30) NOT NULL,
    parent_account_id BIGINT,
    allow_posting BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    system_generated BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_gl_account_parent FOREIGN KEY (parent_account_id) REFERENCES gl_account(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS journal_entry (
    id BIGSERIAL PRIMARY KEY,
    entry_number VARCHAR(80) NOT NULL UNIQUE,
    entry_date DATE NOT NULL,
    reference_type VARCHAR(40),
    reference_id BIGINT,
    description TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'POSTED',
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS journal_entry_line (
    id BIGSERIAL PRIMARY KEY,
    journal_entry_id BIGINT NOT NULL,
    gl_account_id BIGINT NOT NULL,
    line_description VARCHAR(255),
    debit_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    credit_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    CONSTRAINT fk_je_line_header FOREIGN KEY (journal_entry_id) REFERENCES journal_entry(id) ON DELETE CASCADE,
    CONSTRAINT fk_je_line_account FOREIGN KEY (gl_account_id) REFERENCES gl_account(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_finance_payable_status ON finance_payable_invoice(status);
CREATE INDEX IF NOT EXISTS idx_finance_payable_due_date ON finance_payable_invoice(due_date);
CREATE INDEX IF NOT EXISTS idx_finance_receivable_status ON finance_receivable_invoice(status);
CREATE INDEX IF NOT EXISTS idx_finance_receivable_due_date ON finance_receivable_invoice(due_date);
CREATE INDEX IF NOT EXISTS idx_finance_payment_type ON finance_payment(payment_type);
CREATE INDEX IF NOT EXISTS idx_journal_entry_reference ON journal_entry(reference_type, reference_id);

INSERT INTO finance_bank_account (bank_name, account_name, account_number, iban, currency_code, current_balance, available_balance, status, last_reconciled_at)
SELECT 'Banque Misr', 'Main Operating Account', '010020030040', 'EG380190000500000000263180002', 'EGP', 150000.00, 145000.00, 'ACTIVE', NOW()
WHERE NOT EXISTS (SELECT 1 FROM finance_bank_account);

INSERT INTO gl_account (account_code, account_name, account_category, allow_posting, active, system_generated)
SELECT * FROM (
    VALUES
        ('1110', 'Cash on Hand', 'ASSET', TRUE, TRUE, TRUE),
        ('1120', 'Bank Current Account', 'ASSET', TRUE, TRUE, TRUE),
        ('1130', 'Accounts Receivable', 'ASSET', TRUE, TRUE, TRUE),
        ('1140', 'Inventory', 'ASSET', TRUE, TRUE, TRUE),
        ('2110', 'Accounts Payable', 'LIABILITY', TRUE, TRUE, TRUE),
        ('4110', 'Pharmacy Revenue', 'REVENUE', TRUE, TRUE, TRUE),
        ('5110', 'Cost of Goods Sold', 'EXPENSE', TRUE, TRUE, TRUE),
        ('6120', 'Operating Expense', 'EXPENSE', TRUE, TRUE, TRUE)
) AS seed(account_code, account_name, account_category, allow_posting, active, system_generated)
WHERE NOT EXISTS (SELECT 1 FROM gl_account ga WHERE ga.account_code = seed.account_code);
