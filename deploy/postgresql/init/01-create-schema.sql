-- PostgreSQL initialization script
-- Create schema and extensions

-- Enable extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";
CREATE EXTENSION IF NOT EXISTS "btree_gin";
CREATE EXTENSION IF NOT EXISTS "btree_gist";

-- Set timezone
SET timezone = 'Asia/Shanghai';

-- Grant privileges to business_user
GRANT ALL PRIVILEGES ON DATABASE business_integration TO business_user;
GRANT ALL PRIVILEGES ON SCHEMA public TO business_user;

-- Create schema
CREATE SCHEMA IF NOT EXISTS business AUTHORIZATION business_user;

-- Set default search path
ALTER DATABASE business_integration SET search_path TO business, public;

COMMENT ON DATABASE business_integration IS 'Business Integration System Database';

