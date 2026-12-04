ALTER TABLE public.stock_movement
    ADD COLUMN adjustment_reason VARCHAR(255),
    DROP CONSTRAINT ck_stock_movement_type_quantity,
    ADD CONSTRAINT ck_stock_movement_type_quantity
        CHECK (
            quantity_delta <> 'NaN'::NUMERIC
            AND (
                (movement_type = 'RECEIPT' AND quantity_delta > 0)
                OR (movement_type = 'ISSUE' AND quantity_delta < 0)
                OR (movement_type = 'ADJUSTMENT' AND quantity_delta <> 0)
            )
        ),
    ADD CONSTRAINT ck_stock_movement_adjustment_reason
        CHECK (
            (movement_type <> 'ADJUSTMENT' AND adjustment_reason IS NULL)
            OR (
                movement_type = 'ADJUSTMENT'
                AND adjustment_reason IS NOT NULL
                AND adjustment_reason ~ '[^[:space:]]'
            )
        );