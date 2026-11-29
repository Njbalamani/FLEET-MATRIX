CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE IF NOT EXISTS tenants (
    id uuid PRIMARY KEY,
    name varchar(160) NOT NULL,
    slug varchar(80) NOT NULL UNIQUE,
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS users (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    email varchar(200) NOT NULL UNIQUE,
    password_hash varchar(200) NOT NULL,
    full_name varchar(160),
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_users_tenant ON users(tenant_id);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role varchar(60) NOT NULL,
    PRIMARY KEY (user_id, role)
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    action varchar(80) NOT NULL,
    entity_type varchar(80) NOT NULL,
    entity_id uuid NOT NULL,
    actor varchar(120) NOT NULL,
    details jsonb NOT NULL DEFAULT '{}'::jsonb,
    occurred_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_audit_tenant_time ON audit_logs(tenant_id, occurred_at DESC);

CREATE TABLE IF NOT EXISTS vehicles (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    registration_number varchar(40) NOT NULL,
    vin varchar(80),
    make varchar(80),
    model varchar(80),
    model_year integer,
    vehicle_type varchar(40),
    capacity_kg numeric(12,2),
    status varchar(30) NOT NULL DEFAULT 'AVAILABLE',
    current_driver_id uuid,
    odometer_km numeric(14,2) NOT NULL DEFAULT 0,
    gps_device_id varchar(80),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system',
    CONSTRAINT uq_vehicle_registration UNIQUE (tenant_id, registration_number)
);
CREATE INDEX IF NOT EXISTS idx_vehicles_tenant_status ON vehicles(tenant_id, status);

CREATE TABLE IF NOT EXISTS maintenance_records (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    vehicle_id uuid NOT NULL REFERENCES vehicles(id),
    service_type varchar(60) NOT NULL,
    service_date date NOT NULL,
    odometer_km numeric(14,2),
    cost numeric(14,2),
    currency varchar(3) NOT NULL DEFAULT 'USD',
    vendor varchar(120),
    notes text,
    next_due_date date,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_maintenance_vehicle ON maintenance_records(tenant_id, vehicle_id);

CREATE TABLE IF NOT EXISTS vehicle_documents (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    vehicle_id uuid NOT NULL REFERENCES vehicles(id),
    document_type varchar(60) NOT NULL,
    document_number varchar(100),
    issued_date date,
    expiry_date date NOT NULL,
    reminder_days integer NOT NULL DEFAULT 30,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_vehicle_documents_expiry ON vehicle_documents(tenant_id, expiry_date);

CREATE TABLE IF NOT EXISTS drivers (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    employee_code varchar(40) NOT NULL,
    first_name varchar(80) NOT NULL,
    last_name varchar(80) NOT NULL,
    email varchar(200),
    phone varchar(40),
    license_number varchar(80) NOT NULL,
    license_expiry date NOT NULL,
    status varchar(30) NOT NULL DEFAULT 'ACTIVE',
    joined_at date,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system',
    CONSTRAINT uq_driver_code UNIQUE (tenant_id, employee_code)
);
CREATE INDEX IF NOT EXISTS idx_drivers_tenant_status ON drivers(tenant_id, status);

CREATE TABLE IF NOT EXISTS license_records (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    driver_id uuid NOT NULL REFERENCES drivers(id),
    license_number varchar(80) NOT NULL,
    issuing_authority varchar(120),
    category varchar(40),
    issued_date date,
    expiry_date date NOT NULL,
    verified boolean NOT NULL DEFAULT false,
    verified_at timestamptz,
    verified_by varchar(120),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);

CREATE TABLE IF NOT EXISTS shifts (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    driver_id uuid NOT NULL REFERENCES drivers(id),
    start_time timestamptz NOT NULL,
    end_time timestamptz,
    status varchar(30) NOT NULL DEFAULT 'SCHEDULED',
    planned_hours numeric(6,2),
    actual_hours numeric(6,2),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_shifts_driver ON shifts(tenant_id, driver_id, start_time DESC);

CREATE TABLE IF NOT EXISTS driver_assignments (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    driver_id uuid NOT NULL REFERENCES drivers(id),
    vehicle_id uuid REFERENCES vehicles(id),
    shipment_id uuid,
    assigned_at timestamptz NOT NULL DEFAULT now(),
    released_at timestamptz,
    status varchar(30) NOT NULL DEFAULT 'ASSIGNED',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);

CREATE TABLE IF NOT EXISTS warehouses (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    code varchar(40) NOT NULL,
    name varchar(160) NOT NULL,
    address text,
    city varchar(100),
    country varchar(100),
    latitude double precision,
    longitude double precision,
    capacity_pallets integer,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system',
    CONSTRAINT uq_warehouse_code UNIQUE (tenant_id, code)
);

CREATE TABLE IF NOT EXISTS inventory_items (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    warehouse_id uuid NOT NULL REFERENCES warehouses(id),
    sku varchar(80) NOT NULL,
    name varchar(160) NOT NULL,
    quantity_on_hand numeric(14,2) NOT NULL DEFAULT 0,
    quantity_reserved numeric(14,2) NOT NULL DEFAULT 0,
    unit varchar(20) NOT NULL DEFAULT 'EA',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system',
    CONSTRAINT uq_inventory_sku UNIQUE (tenant_id, warehouse_id, sku)
);

CREATE TABLE IF NOT EXISTS shipments (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    shipment_number varchar(60) NOT NULL,
    origin varchar(160) NOT NULL,
    destination varchar(160) NOT NULL,
    pickup_time timestamptz,
    delivery_time timestamptz,
    status varchar(30) NOT NULL DEFAULT 'CREATED',
    priority varchar(20) NOT NULL DEFAULT 'NORMAL',
    weight_kg numeric(14,2),
    volume_m3 numeric(14,2),
    driver_id uuid REFERENCES drivers(id),
    vehicle_id uuid REFERENCES vehicles(id),
    warehouse_id uuid REFERENCES warehouses(id),
    pod_document_url varchar(500),
    pod_signature varchar(500),
    delivered_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system',
    CONSTRAINT uq_shipment_number UNIQUE (tenant_id, shipment_number)
);
CREATE INDEX IF NOT EXISTS idx_shipments_tenant_status ON shipments(tenant_id, status);

CREATE TABLE IF NOT EXISTS shipment_stops (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    shipment_id uuid NOT NULL REFERENCES shipments(id) ON DELETE CASCADE,
    sequence integer NOT NULL,
    location_name varchar(200) NOT NULL,
    latitude double precision,
    longitude double precision,
    stop_type varchar(20) NOT NULL DEFAULT 'DELIVERY',
    planned_arrival timestamptz,
    actual_arrival timestamptz,
    status varchar(30) NOT NULL DEFAULT 'PENDING',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_shipment_stops ON shipment_stops(tenant_id, shipment_id, sequence);

CREATE TABLE IF NOT EXISTS shipment_events (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    shipment_id uuid NOT NULL REFERENCES shipments(id) ON DELETE CASCADE,
    status varchar(30) NOT NULL,
    location varchar(200),
    latitude double precision,
    longitude double precision,
    note text,
    occurred_at timestamptz NOT NULL DEFAULT now(),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_shipment_events ON shipment_events(tenant_id, shipment_id, occurred_at DESC);

CREATE TABLE IF NOT EXISTS routes (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    route_number varchar(60) NOT NULL,
    origin_lat double precision NOT NULL,
    origin_lng double precision NOT NULL,
    status varchar(30) NOT NULL DEFAULT 'PLANNED',
    total_distance_km numeric(14,2),
    total_duration_min numeric(14,2),
    optimized boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system',
    CONSTRAINT uq_route_number UNIQUE (tenant_id, route_number)
);

CREATE TABLE IF NOT EXISTS route_stops (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    route_id uuid NOT NULL REFERENCES routes(id) ON DELETE CASCADE,
    sequence integer NOT NULL,
    shipment_id uuid,
    name varchar(200) NOT NULL,
    latitude double precision NOT NULL,
    longitude double precision NOT NULL,
    priority varchar(20) NOT NULL DEFAULT 'NORMAL',
    eta timestamptz,
    distance_from_previous_km numeric(14,2),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_route_stops ON route_stops(tenant_id, route_id, sequence);

CREATE TABLE IF NOT EXISTS dispatches (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    warehouse_id uuid NOT NULL REFERENCES warehouses(id),
    shipment_id uuid REFERENCES shipments(id),
    scheduled_at timestamptz NOT NULL,
    status varchar(30) NOT NULL DEFAULT 'SCHEDULED',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);

CREATE TABLE IF NOT EXISTS handovers (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    dispatch_id uuid REFERENCES dispatches(id),
    shipment_id uuid NOT NULL REFERENCES shipments(id),
    handed_over_at timestamptz NOT NULL DEFAULT now(),
    received_by varchar(120),
    notes text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);

CREATE TABLE IF NOT EXISTS gps_readings (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    vehicle_id uuid NOT NULL REFERENCES vehicles(id),
    latitude double precision NOT NULL,
    longitude double precision NOT NULL,
    speed_kph numeric(8,2),
    heading numeric(8,2),
    recorded_at timestamptz NOT NULL DEFAULT now(),
    source varchar(20) NOT NULL DEFAULT 'SIMULATED',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_gps_vehicle_time ON gps_readings(tenant_id, vehicle_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS fuel_expenses (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    vehicle_id uuid REFERENCES vehicles(id),
    driver_id uuid REFERENCES drivers(id),
    shipment_id uuid REFERENCES shipments(id),
    liters numeric(12,3),
    amount numeric(14,2) NOT NULL,
    currency varchar(3) NOT NULL DEFAULT 'USD',
    station varchar(160),
    expense_date date NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);

CREATE TABLE IF NOT EXISTS trip_expenses (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    shipment_id uuid REFERENCES shipments(id),
    category varchar(60) NOT NULL,
    amount numeric(14,2) NOT NULL,
    currency varchar(3) NOT NULL DEFAULT 'USD',
    description text,
    expense_date date NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);

CREATE TABLE IF NOT EXISTS delivery_costs (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    shipment_id uuid NOT NULL REFERENCES shipments(id),
    distance_km numeric(14,2),
    fuel_cost numeric(14,2) NOT NULL DEFAULT 0,
    toll_cost numeric(14,2) NOT NULL DEFAULT 0,
    labor_cost numeric(14,2) NOT NULL DEFAULT 0,
    total_cost numeric(14,2) NOT NULL,
    currency varchar(3) NOT NULL DEFAULT 'USD',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);

CREATE TABLE IF NOT EXISTS invoices (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    invoice_number varchar(60) NOT NULL,
    customer varchar(200) NOT NULL,
    shipment_id uuid REFERENCES shipments(id),
    amount numeric(14,2) NOT NULL,
    currency varchar(3) NOT NULL DEFAULT 'USD',
    status varchar(30) NOT NULL DEFAULT 'DRAFT',
    issued_at timestamptz,
    due_at timestamptz,
    paid_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system',
    CONSTRAINT uq_invoice_number UNIQUE (tenant_id, invoice_number)
);

CREATE TABLE IF NOT EXISTS notifications (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id),
    recipient varchar(200),
    channel varchar(30) NOT NULL DEFAULT 'IN_APP',
    title varchar(200) NOT NULL,
    message text NOT NULL,
    status varchar(30) NOT NULL DEFAULT 'UNREAD',
    event_type varchar(80),
    aggregate_id uuid,
    read_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    created_by varchar(120) NOT NULL DEFAULT 'system',
    updated_by varchar(120) NOT NULL DEFAULT 'system'
);
CREATE INDEX IF NOT EXISTS idx_notifications_tenant_status ON notifications(tenant_id, status, created_at DESC);
