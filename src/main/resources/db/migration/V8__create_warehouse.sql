CREATE TABLE public.warehouse (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id BIGINT NOT NULL,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT fk_warehouse_company
        FOREIGN KEY (company_id) REFERENCES public.company (id),

    CONSTRAINT uq_warehouse_company_code
        UNIQUE (company_id, code),

    CONSTRAINT uq_warehouse_company_id
        UNIQUE (company_id, id),

    CONSTRAINT ck_warehouse_code
        CHECK (code <> '' AND code = upper(code)
               AND code !~ '^[[:space:]]|[[:space:]]$'),

    CONSTRAINT ck_warehouse_name
        CHECK (name ~ '[^[:space:]]')
);

GRANT SELECT, INSERT ON TABLE public.warehouse
    TO stellar_erp_app;

GRANT USAGE ON SEQUENCE public.warehouse_id_seq
    TO stellar_erp_app;