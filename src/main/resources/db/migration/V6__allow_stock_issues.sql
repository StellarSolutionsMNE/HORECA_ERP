ALTER TABLE public.stock_movement
    DROP CONSTRAINT ck_stock_movement_receipt,
    ADD CONSTRAINT ck_stock_movement_type_quantity
        CHECK (
            quantity_delta <> 'NaN'::NUMERIC
            AND (
                (movement_type = 'RECEIPT' AND quantity_delta > 0)
                OR
                (movement_type = 'ISSUE' AND quantity_delta < 0)
            )
        );