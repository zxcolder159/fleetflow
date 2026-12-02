-- Prevent writes between the precision check and the column type changes.
LOCK TABLE orders IN ACCESS EXCLUSIVE MODE;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM orders
        WHERE price <> round(price, 2)
           OR pickup_latitude <> round(pickup_latitude, 6)
           OR pickup_longitude <> round(pickup_longitude, 6)
           OR delivery_latitude <> round(delivery_latitude, 6)
           OR delivery_longitude <> round(delivery_longitude, 6)
    ) THEN
        RAISE EXCEPTION 'Existing orders exceed the new price or coordinate scale. Review these values before migrating.';
    END IF;
END;
$$;

ALTER TABLE orders
    ALTER COLUMN pickup_latitude TYPE NUMERIC(9, 6),
    ALTER COLUMN pickup_longitude TYPE NUMERIC(9, 6),
    ALTER COLUMN delivery_latitude TYPE NUMERIC(9, 6),
    ALTER COLUMN delivery_longitude TYPE NUMERIC(9, 6),
    ALTER COLUMN price TYPE NUMERIC(19, 2),
    ADD CONSTRAINT orders_pickup_latitude_check CHECK (pickup_latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT orders_pickup_longitude_check CHECK (pickup_longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT orders_delivery_latitude_check CHECK (delivery_latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT orders_delivery_longitude_check CHECK (delivery_longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT orders_price_check CHECK (price >= 0 AND price <> 'NaN'::numeric),
    ADD CONSTRAINT orders_currency_check CHECK (currency ~ '^[A-Z]{3}$'),
    ADD CONSTRAINT orders_status_check CHECK (
        status IN ('CREATED', 'PAID', 'COURIER_ASSIGNED', 'PICKED_UP', 'DELIVERED', 'CANCELLED', 'PAYMENT_FAILED')
    );

ALTER TABLE order_status_history
    ADD CONSTRAINT order_status_history_previous_status_check CHECK (
        previous_status IN ('CREATED', 'PAID', 'COURIER_ASSIGNED', 'PICKED_UP', 'DELIVERED', 'CANCELLED', 'PAYMENT_FAILED')
    ),
    ADD CONSTRAINT order_status_history_new_status_check CHECK (
        new_status IN ('CREATED', 'PAID', 'COURIER_ASSIGNED', 'PICKED_UP', 'DELIVERED', 'CANCELLED', 'PAYMENT_FAILED')
    );

CREATE INDEX idx_orders_customer_id_id ON orders (customer_id, id);
CREATE INDEX idx_orders_status_id ON orders (status, id);
