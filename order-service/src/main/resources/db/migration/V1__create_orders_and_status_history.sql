CREATE SEQUENCE order_seq AS BIGINT START WITH 1 INCREMENT BY 50;

CREATE TABLE orders (
    id BIGINT PRIMARY KEY,
    customer_id UUID NOT NULL,
    courier_id UUID,
    pickup_address TEXT NOT NULL,
    delivery_address TEXT NOT NULL,
    pickup_latitude NUMERIC NOT NULL,
    pickup_longitude NUMERIC NOT NULL,
    delivery_latitude NUMERIC NOT NULL,
    delivery_longitude NUMERIC NOT NULL,
    price NUMERIC NOT NULL,
    currency TEXT NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL
);

CREATE TABLE order_status_history (
    id UUID PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders (id),
    previous_status VARCHAR(255) NOT NULL,
    new_status VARCHAR(255) NOT NULL,
    reason TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_order_status_history_order_id_created_at
    ON order_status_history (order_id, created_at);
