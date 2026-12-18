-- V1__initial_schema.sql
-- ConsultFlow Initial Database Schema
-- PostgreSQL 16+

-- Enable required extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Function for current tenant (RLS)
CREATE OR REPLACE FUNCTION current_tenant_id() RETURNS UUID AS $$
    SELECT NULLIF(current_setting('app.current_tenant', true), '')::UUID;
$$ LANGUAGE sql STABLE;

-- Platform admin check
CREATE OR REPLACE FUNCTION is_platform_admin() RETURNS BOOLEAN AS $$
    SELECT COALESCE(current_setting('app.is_platform_admin', true)::BOOLEAN, FALSE);
$$ LANGUAGE sql STABLE;

-- ============================================
-- IDENTITY & TENANCY
-- ============================================

-- Organizations (Tenants)
CREATE TABLE organizations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(200) NOT NULL,
    legal_name VARCHAR(300),
    registration_number VARCHAR(100),
    website VARCHAR(500),
    email VARCHAR(255),
    phone VARCHAR(50),
    address TEXT,
    city VARCHAR(100),
    country CHAR(2) DEFAULT 'FR',
    subscription_plan VARCHAR(50) NOT NULL DEFAULT 'TRIAL',
    subscription_status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    subscription_ends_at TIMESTAMPTZ,
    settings JSONB NOT NULL DEFAULT '{}',
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_organizations_status ON organizations(status);

-- Users
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(50),
    avatar_url VARCHAR(500),
    locale VARCHAR(10) DEFAULT 'en',
    timezone VARCHAR(50) DEFAULT 'UTC',
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    email_verified_at TIMESTAMPTZ,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED', 'DELETED')),
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);

-- Organization Memberships
CREATE TABLE organization_memberships (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'PENDING', 'REVOKED')),
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    left_at TIMESTAMPTZ,
    UNIQUE (organization_id, user_id)
);

CREATE INDEX idx_org_memberships_user ON organization_memberships(user_id);
CREATE INDEX idx_org_memberships_org_status ON organization_memberships(organization_id, status);

-- Roles
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    level VARCHAR(20) NOT NULL CHECK (level IN ('PLATFORM', 'ORGANIZATION')),
    is_system BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Permissions
CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    resource VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Role-Permission Mapping
CREATE TABLE role_permissions (
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- Membership-Role Mapping
CREATE TABLE membership_roles (
    membership_id UUID NOT NULL REFERENCES organization_memberships(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    assigned_by UUID REFERENCES users(id),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (membership_id, role_id)
);

-- Refresh Tokens
CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL,
    family_id UUID NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    replaced_by_token_id UUID REFERENCES refresh_tokens(id),
    user_agent TEXT,
    ip_address INET,
    UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_family ON refresh_tokens(family_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at) WHERE revoked_at IS NULL;

-- Invitations
CREATE TABLE invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    email VARCHAR(255) NOT NULL,
    role_ids UUID[] NOT NULL DEFAULT '{}',
    invited_by UUID NOT NULL REFERENCES users(id),
    token_hash VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'EXPIRED', 'REVOKED')),
    expires_at TIMESTAMPTZ NOT NULL,
    accepted_at TIMESTAMPTZ,
    accepted_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (organization_id, email, status) WHERE status = 'PENDING'
);

CREATE INDEX idx_invitations_token ON invitations(token_hash);
CREATE INDEX idx_invitations_email ON invitations(email);

-- Audit Logs
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    actor_id UUID REFERENCES users(id),
    action VARCHAR(50) NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id UUID,
    resource_reference VARCHAR(300),
    metadata JSONB NOT NULL DEFAULT '{}',
    ip_address INET,
    user_agent TEXT,
    timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    success BOOLEAN NOT NULL DEFAULT TRUE,
    failure_reason TEXT
);

CREATE INDEX idx_audit_logs_tenant ON audit_logs(tenant_id);
CREATE INDEX idx_audit_logs_actor ON audit_logs(actor_id);
CREATE INDEX idx_audit_logs_resource ON audit_logs(resource_type, resource_id);
CREATE INDEX idx_audit_logs_timestamp ON audit_logs(timestamp DESC);

-- ============================================
-- ROW LEVEL SECURITY POLICIES
-- ============================================

-- Enable RLS on tenant-owned tables
ALTER TABLE organization_memberships ENABLE ROW LEVEL SECURITY;
ALTER TABLE roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE role_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE membership_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE refresh_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE invitations ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;

-- RLS Policies
CREATE POLICY tenant_isolation ON organization_memberships
    USING (organization_id = current_tenant_id() OR is_platform_admin())
    WITH CHECK (organization_id = current_tenant_id() OR is_platform_admin());

CREATE POLICY tenant_isolation ON roles
    USING (is_platform_admin() OR level = 'ORGANIZATION')
    WITH CHECK (is_platform_admin());

CREATE POLICY tenant_isolation ON permissions
    USING (true)
    WITH CHECK (is_platform_admin());

CREATE POLICY tenant_isolation ON role_permissions
    USING (true)
    WITH CHECK (is_platform_admin());

CREATE POLICY tenant_isolation ON membership_roles
    USING (EXISTS (
        SELECT 1 FROM organization_memberships om 
        WHERE om.id = membership_roles.membership_id 
        AND (om.organization_id = current_tenant_id() OR is_platform_admin())
    ))
    WITH CHECK (EXISTS (
        SELECT 1 FROM organization_memberships om 
        WHERE om.id = membership_roles.membership_id 
        AND om.organization_id = current_tenant_id()
    ));

CREATE POLICY tenant_isolation ON refresh_tokens
    USING (EXISTS (
        SELECT 1 FROM users u 
        JOIN organization_memberships om ON om.user_id = u.id 
        WHERE u.id = refresh_tokens.user_id 
        AND (om.organization_id = current_tenant_id() OR is_platform_admin())
    ))
    WITH CHECK (EXISTS (
        SELECT 1 FROM users u 
        JOIN organization_memberships om ON om.user_id = u.id 
        WHERE u.id = refresh_tokens.user_id 
        AND om.organization_id = current_tenant_id()
    ));

CREATE POLICY tenant_isolation ON invitations
    USING (organization_id = current_tenant_id() OR is_platform_admin())
    WITH CHECK (organization_id = current_tenant_id() OR is_platform_admin());

CREATE POLICY tenant_isolation ON audit_logs
    USING (tenant_id = current_tenant_id() OR is_platform_admin())
    WITH CHECK (tenant_id = current_tenant_id() OR is_platform_admin());

-- ============================================
-- REFERENCE DATA
-- ============================================

-- Default Roles
INSERT INTO roles (code, name, level, description) VALUES
('PLATFORM_ADMIN', 'Platform Administrator', 'PLATFORM', 'Full system access across all organizations'),
('ORGANIZATION_OWNER', 'Organization Owner', 'ORGANIZATION', 'Firm leadership with full organization access'),
('ORGANIZATION_ADMIN', 'Organization Administrator', 'ORGANIZATION', 'Operational management within organization'),
('ACCOUNT_EXECUTIVE', 'Account Executive', 'ORGANIZATION', 'Sales and business development'),
('PROJECT_MANAGER', 'Project Manager', 'ORGANIZATION', 'Project delivery and team coordination'),
('CONSULTANT', 'Consultant', 'ORGANIZATION', 'Billable delivery work'),
('DELIVERY_MANAGER', 'Delivery Manager', 'ORGANIZATION', 'Resource management and capacity planning'),
('FINANCE_MANAGER', 'Finance Manager', 'ORGANIZATION', 'Revenue, invoicing, profitability'),
('CLIENT_USER', 'Client User', 'ORGANIZATION', 'Client portal access only'),
('VIEWER', 'Viewer', 'ORGANIZATION', 'Read-only access');

-- Default Permissions
INSERT INTO permissions (code, name, resource, action) VALUES
('PROJECT_READ', 'Read Projects', 'PROJECT', 'READ'),
('PROJECT_CREATE', 'Create Projects', 'PROJECT', 'CREATE'),
('PROJECT_UPDATE', 'Update Projects', 'PROJECT', 'UPDATE'),
('PROJECT_DELETE', 'Delete Projects', 'PROJECT', 'DELETE'),
('PROJECT_ARCHIVE', 'Archive Projects', 'PROJECT', 'ARCHIVE'),
('CLIENT_READ', 'Read Clients', 'CLIENT', 'READ'),
('CLIENT_CREATE', 'Create Clients', 'CLIENT', 'CREATE'),
('CLIENT_UPDATE', 'Update Clients', 'CLIENT', 'UPDATE'),
('CLIENT_DELETE', 'Delete Clients', 'CLIENT', 'DELETE'),
('CLIENT_ARCHIVE', 'Archive Clients', 'CLIENT', 'ARCHIVE'),
('CONTACT_READ', 'Read Contacts', 'CONTACT', 'READ'),
('CONTACT_CREATE', 'Create Contacts', 'CONTACT', 'CREATE'),
('CONTACT_UPDATE', 'Update Contacts', 'CONTACT', 'UPDATE'),
('CONTACT_DELETE', 'Delete Contacts', 'CONTACT', 'DELETE'),
('OPPORTUNITY_READ', 'Read Opportunities', 'OPPORTUNITY', 'READ'),
('OPPORTUNITY_CREATE', 'Create Opportunities', 'OPPORTUNITY', 'CREATE'),
('OPPORTUNITY_UPDATE', 'Update Opportunities', 'OPPORTUNITY', 'UPDATE'),
('OPPORTUNITY_DELETE', 'Delete Opportunities', 'OPPORTUNITY', 'DELETE'),
('OPPORTUNITY_CONVERT', 'Convert Opportunities', 'OPPORTUNITY', 'CONVERT'),
('DIAGNOSTIC_READ', 'Read Diagnostics', 'DIAGNOSTIC', 'READ'),
('DIAGNOSTIC_CREATE', 'Create Diagnostics', 'DIAGNOSTIC', 'CREATE'),
('DIAGNOSTIC_UPDATE', 'Update Diagnostics', 'DIAGNOSTIC', 'UPDATE'),
('DIAGNOSTIC_DELETE', 'Delete Diagnostics', 'DIAGNOSTIC', 'DELETE'),
('DIAGNOSTIC_REPORT', 'Generate Diagnostic Reports', 'DIAGNOSTIC', 'REPORT'),
('GAP_ANALYSIS_READ', 'Read Gap Analysis', 'GAP_ANALYSIS', 'READ'),
('GAP_ANALYSIS_CREATE', 'Create Gap Analysis', 'GAP_ANALYSIS', 'CREATE'),
('GAP_ANALYSIS_UPDATE', 'Update Gap Analysis', 'GAP_ANALYSIS', 'UPDATE'),
('PROCESS_READ', 'Read Business Processes', 'PROCESS', 'READ'),
('PROCESS_CREATE', 'Create Business Processes', 'PROCESS', 'CREATE'),
('PROCESS_UPDATE', 'Update Business Processes', 'PROCESS', 'UPDATE'),
('PROCESS_DELETE', 'Delete Business Processes', 'PROCESS', 'DELETE'),
('INFORMATION_SYSTEM_READ', 'Read Information Systems', 'INFORMATION_SYSTEM', 'READ'),
('INFORMATION_SYSTEM_CREATE', 'Create Information Systems', 'INFORMATION_SYSTEM', 'CREATE'),
('INFORMATION_SYSTEM_UPDATE', 'Update Information Systems', 'INFORMATION_SYSTEM', 'UPDATE'),
('INFORMATION_SYSTEM_DELETE', 'Delete Information Systems', 'INFORMATION_SYSTEM', 'DELETE'),
('DEPLOYMENT_READ', 'Read Deployments', 'DEPLOYMENT', 'READ'),
('DEPLOYMENT_CREATE', 'Create Deployments', 'DEPLOYMENT', 'CREATE'),
('DEPLOYMENT_UPDATE', 'Update Deployments', 'DEPLOYMENT', 'UPDATE'),
('DEPLOYMENT_DELETE', 'Delete Deployments', 'DEPLOYMENT', 'DELETE'),
('OPERATING_MODEL_READ', 'Read Operating Models', 'OPERATING_MODEL', 'READ'),
('OPERATING_MODEL_CREATE', 'Create Operating Models', 'OPERATING_MODEL', 'CREATE'),
('OPERATING_MODEL_UPDATE', 'Update Operating Models', 'OPERATING_MODEL', 'UPDATE'),
('MEETING_READ', 'Read Meetings', 'MEETING', 'READ'),
('MEETING_CREATE', 'Create Meetings', 'MEETING', 'CREATE'),
('MEETING_UPDATE', 'Update Meetings', 'MEETING', 'UPDATE'),
('MEETING_DELETE', 'Delete Meetings', 'MEETING', 'DELETE'),
('MEETING_MINUTES', 'Generate Meeting Minutes', 'MEETING', 'MINUTES'),
('ACTION_READ', 'Read Actions', 'ACTION', 'READ'),
('ACTION_CREATE', 'Create Actions', 'ACTION', 'CREATE'),
('ACTION_UPDATE', 'Update Actions', 'ACTION', 'UPDATE'),
('ACTION_DELETE', 'Delete Actions', 'ACTION', 'DELETE'),
('RISK_READ', 'Read Risks', 'RISK', 'READ'),
('RISK_CREATE', 'Create Risks', 'RISK', 'CREATE'),
('RISK_UPDATE', 'Update Risks', 'RISK', 'UPDATE'),
('RISK_DELETE', 'Delete Risks', 'RISK', 'DELETE'),
('RISK_ESCALATE', 'Escalate Risks', 'RISK', 'ESCALATE'),
('ISSUE_READ', 'Read Issues', 'ISSUE', 'READ'),
('ISSUE_CREATE', 'Create Issues', 'ISSUE', 'CREATE'),
('ISSUE_UPDATE', 'Update Issues', 'ISSUE', 'UPDATE'),
('ISSUE_DELETE', 'Delete Issues', 'ISSUE', 'DELETE'),
('ISSUE_ESCALATE', 'Escalate Issues', 'ISSUE', 'ESCALATE'),
('CONTRACT_READ', 'Read Contracts', 'CONTRACT', 'READ'),
('CONTRACT_CREATE', 'Create Contracts', 'CONTRACT', 'CREATE'),
('CONTRACT_UPDATE', 'Update Contracts', 'CONTRACT', 'UPDATE'),
('CONTRACT_DELETE', 'Delete Contracts', 'CONTRACT', 'DELETE'),
('CONTRACT_MANAGE', 'Manage Contracts', 'CONTRACT', 'MANAGE'),
('QUOTE_READ', 'Read Quotes', 'QUOTE', 'READ'),
('QUOTE_CREATE', 'Create Quotes', 'QUOTE', 'CREATE'),
('QUOTE_UPDATE', 'Update Quotes', 'QUOTE', 'UPDATE'),
('QUOTE_DELETE', 'Delete Quotes', 'QUOTE', 'DELETE'),
('QUOTE_ISSUE', 'Issue Quotes', 'QUOTE', 'ISSUE'),
('INVOICE_READ', 'Read Invoices', 'INVOICE', 'READ'),
('INVOICE_CREATE', 'Create Invoices', 'INVOICE', 'CREATE'),
('INVOICE_UPDATE', 'Update Invoices', 'INVOICE', 'UPDATE'),
('INVOICE_DELETE', 'Delete Invoices', 'INVOICE', 'DELETE'),
('INVOICE_ISSUE', 'Issue Invoices', 'INVOICE', 'ISSUE'),
('INVOICE_PAYMENT', 'Record Invoice Payments', 'INVOICE', 'PAYMENT'),
('FINANCIAL_READ', 'Read Financial Data', 'FINANCIAL', 'READ'),
('FINANCIAL_MANAGE', 'Manage Financial Data', 'FINANCIAL', 'MANAGE'),
('FINANCIAL_REPORT', 'Generate Financial Reports', 'FINANCIAL', 'REPORT'),
('DOCUMENT_READ', 'Read Documents', 'DOCUMENT', 'READ'),
('DOCUMENT_CREATE', 'Create Documents', 'DOCUMENT', 'CREATE'),
('DOCUMENT_UPDATE', 'Update Documents', 'DOCUMENT', 'UPDATE'),
('DOCUMENT_DELETE', 'Delete Documents', 'DOCUMENT', 'DELETE'),
('DOCUMENT_DOWNLOAD', 'Download Documents', 'DOCUMENT', 'DOWNLOAD'),
('USER_INVITE', 'Invite Users', 'USER', 'INVITE'),
('USER_REMOVE', 'Remove Users', 'USER', 'REMOVE'),
('USER_ROLE_ASSIGN', 'Assign User Roles', 'USER', 'ROLE_ASSIGN'),
('ORGANIZATION_READ', 'Read Organization', 'ORGANIZATION', 'READ'),
('ORGANIZATION_UPDATE', 'Update Organization', 'ORGANIZATION', 'UPDATE'),
('ORGANIZATION_SETTINGS', 'Manage Organization Settings', 'ORGANIZATION', 'SETTINGS'),
('REPORT_READ', 'Read Reports', 'REPORT', 'READ'),
('REPORT_EXPORT', 'Export Reports', 'REPORT', 'EXPORT'),
('AUDIT_READ', 'Read Audit Logs', 'AUDIT', 'READ');

-- Default role-permission mappings for ORGANIZATION_OWNER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ORGANIZATION_OWNER' 
AND p.code IN (
    'PROJECT_READ','PROJECT_CREATE','PROJECT_UPDATE','PROJECT_DELETE','PROJECT_ARCHIVE',
    'CLIENT_READ','CLIENT_CREATE','CLIENT_UPDATE','CLIENT_DELETE','CLIENT_ARCHIVE',
    'CONTACT_READ','CONTACT_CREATE','CONTACT_UPDATE','CONTACT_DELETE',
    'OPPORTUNITY_READ','OPPORTUNITY_CREATE','OPPORTUNITY_UPDATE','OPPORTUNITY_DELETE','OPPORTUNITY_CONVERT',
    'DIAGNOSTIC_READ','DIAGNOSTIC_CREATE','DIAGNOSTIC_UPDATE','DIAGNOSTIC_DELETE','DIAGNOSTIC_REPORT',
    'GAP_ANALYSIS_READ','GAP_ANALYSIS_CREATE','GAP_ANALYSIS_UPDATE',
    'PROCESS_READ','PROCESS_CREATE','PROCESS_UPDATE','PROCESS_DELETE',
    'INFORMATION_SYSTEM_READ','INFORMATION_SYSTEM_CREATE','INFORMATION_SYSTEM_UPDATE','INFORMATION_SYSTEM_DELETE',
    'DEPLOYMENT_READ','DEPLOYMENT_CREATE','DEPLOYMENT_UPDATE','DEPLOYMENT_DELETE',
    'OPERATING_MODEL_READ','OPERATING_MODEL_CREATE','OPERATING_MODEL_UPDATE',
    'MEETING_READ','MEETING_CREATE','MEETING_UPDATE','MEETING_DELETE','MEETING_MINUTES',
    'ACTION_READ','ACTION_CREATE','ACTION_UPDATE','ACTION_DELETE',
    'RISK_READ','RISK_CREATE','RISK_UPDATE','RISK_DELETE','RISK_ESCALATE',
    'ISSUE_READ','ISSUE_CREATE','ISSUE_UPDATE','ISSUE_DELETE','ISSUE_ESCALATE',
    'CONTRACT_READ','CONTRACT_CREATE','CONTRACT_UPDATE','CONTRACT_DELETE','CONTRACT_MANAGE',
    'QUOTE_READ','QUOTE_CREATE','QUOTE_UPDATE','QUOTE_DELETE','QUOTE_ISSUE',
    'INVOICE_READ','INVOICE_CREATE','INVOICE_UPDATE','INVOICE_DELETE','INVOICE_ISSUE','INVOICE_PAYMENT',
    'FINANCIAL_READ','FINANCIAL_MANAGE','FINANCIAL_REPORT',
    'DOCUMENT_READ','DOCUMENT_CREATE','DOCUMENT_UPDATE','DOCUMENT_DELETE','DOCUMENT_DOWNLOAD',
    'USER_INVITE','USER_REMOVE','USER_ROLE_ASSIGN',
    'ORGANIZATION_READ','ORGANIZATION_UPDATE','ORGANIZATION_SETTINGS',
    'REPORT_READ','REPORT_EXPORT',
    'AUDIT_READ'
);

-- Default role-permission mappings for ORGANIZATION_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ORGANIZATION_ADMIN' 
AND p.code IN (
    'PROJECT_READ','PROJECT_CREATE','PROJECT_UPDATE','PROJECT_ARCHIVE',
    'CLIENT_READ','CLIENT_CREATE','CLIENT_UPDATE','CLIENT_ARCHIVE',
    'CONTACT_READ','CONTACT_CREATE','CONTACT_UPDATE','CONTACT_DELETE',
    'OPPORTUNITY_READ','OPPORTUNITY_CREATE','OPPORTUNITY_UPDATE','OPPORTUNITY_DELETE',
    'DIAGNOSTIC_READ','DIAGNOSTIC_CREATE','DIAGNOSTIC_UPDATE','DIAGNOSTIC_REPORT',
    'GAP_ANALYSIS_READ','GAP_ANALYSIS_CREATE','GAP_ANALYSIS_UPDATE',
    'PROCESS_READ','PROCESS_CREATE','PROCESS_UPDATE','PROCESS_DELETE',
    'INFORMATION_SYSTEM_READ','INFORMATION_SYSTEM_CREATE','INFORMATION_SYSTEM_UPDATE',
    'DEPLOYMENT_READ','DEPLOYMENT_CREATE','DEPLOYMENT_UPDATE',
    'OPERATING_MODEL_READ','OPERATING_MODEL_CREATE','OPERATING_MODEL_UPDATE',
    'MEETING_READ','MEETING_CREATE','MEETING_UPDATE','MEETING_MINUTES',
    'ACTION_READ','ACTION_CREATE','ACTION_UPDATE','ACTION_DELETE',
    'RISK_READ','RISK_CREATE','RISK_UPDATE','RISK_ESCALATE',
    'ISSUE_READ','ISSUE_CREATE','ISSUE_UPDATE','ISSUE_ESCALATE',
    'CONTRACT_READ','CONTRACT_UPDATE',
    'QUOTE_READ','QUOTE_CREATE','QUOTE_UPDATE',
    'INVOICE_READ','INVOICE_CREATE','INVOICE_UPDATE',
    'FINANCIAL_READ',
    'DOCUMENT_READ','DOCUMENT_CREATE','DOCUMENT_UPDATE','DOCUMENT_DOWNLOAD',
    'USER_INVITE','USER_ROLE_ASSIGN',
    'ORGANIZATION_READ','ORGANIZATION_UPDATE',
    'REPORT_READ',
    'AUDIT_READ'
);

-- Default role-permission mappings for ACCOUNT_EXECUTIVE
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ACCOUNT_EXECUTIVE' 
AND p.code IN (
    'CLIENT_READ','CLIENT_CREATE','CLIENT_UPDATE',
    'CONTACT_READ','CONTACT_CREATE','CONTACT_UPDATE',
    'OPPORTUNITY_READ','OPPORTUNITY_CREATE','OPPORTUNITY_UPDATE','OPPORTUNITY_CONVERT',
    'PROJECT_READ',
    'REPORT_READ'
);

-- Default role-permission mappings for PROJECT_MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PROJECT_MANAGER' 
AND p.code IN (
    'PROJECT_READ','PROJECT_CREATE','PROJECT_UPDATE','PROJECT_ARCHIVE',
    'CLIENT_READ',
    'CONTACT_READ',
    'DIAGNOSTIC_READ','DIAGNOSTIC_CREATE','DIAGNOSTIC_UPDATE','DIAGNOSTIC_REPORT',
    'GAP_ANALYSIS_READ','GAP_ANALYSIS_CREATE','GAP_ANALYSIS_UPDATE',
    'PROCESS_READ','PROCESS_CREATE','PROCESS_UPDATE',
    'INFORMATION_SYSTEM_READ','INFORMATION_SYSTEM_CREATE','INFORMATION_SYSTEM_UPDATE',
    'DEPLOYMENT_READ','DEPLOYMENT_CREATE','DEPLOYMENT_UPDATE',
    'OPERATING_MODEL_READ','OPERATING_MODEL_CREATE','OPERATING_MODEL_UPDATE',
    'MEETING_READ','MEETING_CREATE','MEETING_UPDATE','MEETING_MINUTES',
    'ACTION_READ','ACTION_CREATE','ACTION_UPDATE','ACTION_DELETE',
    'RISK_READ','RISK_CREATE','RISK_UPDATE','RISK_ESCALATE',
    'ISSUE_READ','ISSUE_CREATE','ISSUE_UPDATE','ISSUE_ESCALATE',
    'CONTRACT_READ',
    'DOCUMENT_READ','DOCUMENT_CREATE','DOCUMENT_UPDATE','DOCUMENT_DOWNLOAD',
    'REPORT_READ'
);

-- Default role-permission mappings for CONSULTANT
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'CONSULTANT' 
AND p.code IN (
    'PROJECT_READ',
    'TASK_READ','TASK_UPDATE',
    'DIAGNOSTIC_READ','DIAGNOSTIC_CREATE','DIAGNOSTIC_UPDATE',
    'GAP_ANALYSIS_READ','GAP_ANALYSIS_CREATE','GAP_ANALYSIS_UPDATE',
    'PROCESS_READ','PROCESS_CREATE','PROCESS_UPDATE',
    'INFORMATION_SYSTEM_READ','INFORMATION_SYSTEM_CREATE','INFORMATION_SYSTEM_UPDATE',
    'DEPLOYMENT_READ',
    'MEETING_READ',
    'ACTION_READ','ACTION_UPDATE',
    'RISK_READ','RISK_CREATE',
    'ISSUE_READ','ISSUE_CREATE',
    'DOCUMENT_READ','DOCUMENT_CREATE','DOCUMENT_DOWNLOAD'
);

-- Default role-permission mappings for DELIVERY_MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'DELIVERY_MANAGER' 
AND p.code IN (
    'PROJECT_READ',
    'CLIENT_READ',
    'CONTACT_READ',
    'REPORT_READ'
);

-- Default role-permission mappings for FINANCE_MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'FINANCE_MANAGER' 
AND p.code IN (
    'PROJECT_READ',
    'CLIENT_READ',
    'CONTRACT_READ',
    'QUOTE_READ','QUOTE_CREATE','QUOTE_UPDATE','QUOTE_ISSUE',
    'INVOICE_READ','INVOICE_CREATE','INVOICE_UPDATE','INVOICE_ISSUE','INVOICE_PAYMENT',
    'FINANCIAL_READ','FINANCIAL_MANAGE','FINANCIAL_REPORT',
    'REPORT_READ','REPORT_EXPORT'
);

-- Default role-permission mappings for CLIENT_USER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'CLIENT_USER' 
AND p.code IN (
    'PROJECT_READ',
    'MEETING_READ',
    'DOCUMENT_READ','DOCUMENT_DOWNLOAD'
);

-- Default role-permission mappings for VIEWER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'VIEWER' 
AND p.code IN (
    'PROJECT_READ',
    'CLIENT_READ',
    'MEETING_READ',
    'DOCUMENT_READ',
    'REPORT_READ'
);