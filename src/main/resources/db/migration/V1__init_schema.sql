-- V1__init_schema.sql
-- Core tables for SmartHub

-- deliveries table
CREATE TABLE deliveries (
    id BIGSERIAL PRIMARY KEY,
    tracking_code VARCHAR(50) UNIQUE NOT NULL,
    customer_name VARCHAR(100) NOT NULL,
    hub_code VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL CHECK (status IN ('IN_TRANSIT', 'DELIVERED', 'DELAYED', 'DAMAGED')),
    cod_amount DECIMAL(12,2) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- incidents table
CREATE TABLE incidents (
    id BIGSERIAL PRIMARY KEY,
    tracking_code VARCHAR(50) NOT NULL,
    incident_type VARCHAR(50) NOT NULL CHECK (incident_type IN ('HONG_HOC', 'GIAO_TRE', 'THAT_LAC')),
    hub_code VARCHAR(20) NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'CRITICAL')),
    description TEXT NOT NULL,
    status VARCHAR(30) DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Indexes for performance
CREATE INDEX idx_deliveries_tracking_code ON deliveries(tracking_code);
CREATE INDEX idx_deliveries_hub_code ON deliveries(hub_code);
CREATE INDEX idx_deliveries_status ON deliveries(status);
CREATE INDEX idx_incidents_tracking_code ON incidents(tracking_code);
CREATE INDEX idx_incidents_hub_code ON incidents(hub_code);
CREATE INDEX idx_incidents_status ON incidents(status);