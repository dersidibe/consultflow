# ConsultFlow - Database Steering Document

## Database Technology

**PostgreSQL 16** - Primary and only database for MVP

### Why PostgreSQL
- ACID compliance for financial data
- Rich data types (UUID, JSONB, NUMERIC, TIMESTAMPTZ, ENUM)
- Row-Level Security for multi-tenancy
- Advanced indexing (B-tree, GIN, GiST, BRIN)
- Mature, battle-tested, cloud-managed options
- Strong ecosystem and tooling

---

## Naming Conventions

| Object | Convention | Example |
|--------|------------|---------|
| Tables | snake_case, plural | `projects`, `project_members` |
| Columns | snake_case | `tenant_id`, `created_at`, `progress_percentage` |
| Primary Keys | `id` (UUID) | `id UUID PRIMARY KEY` |
| Foreign Keys | `<singular>_id` | `client_id`, `project_id` |
| Indexes | `idx_<table>_<columns>` | `idx_projects_tenant_id_status` |
| Unique Constraints | `uk_<table>_<columns>` | `uk_projects_tenant_id_reference` |
| Foreign Key Constraints | `fk_<table>_<ref_table>` | `fk_projects_clients` |
| Check Constraints | `ck_<table>_<condition>` | `ck_projects_progress_range` |
| Sequences | `<table>_<col>_seq` | (not used - UUIDs) |
| ENUM Types | `<domain>_<name>` | `project_status`, `task_priority` |

---

## Core Design Principles

### 1. UUID Primary Keys
```sql
-- All tables use UUID v7 (time-ordered) or v4
id UUID PRIMARY KEY DEFAULT gen_random_uuid()
-- Or for time-ordered (better index locality):
-- id UUID PRIMARY KEY DEFAULT uuid_generate_v7() -- requires uuid-ossp or pg 16+
```

### 2. Tenant Isolation Column
```sql
-- Every tenant-owned table
tenant_id UUID NOT NULL REFERENCES organizations(id)

-- Composite index for common queries
CREATE INDEX idx_<table>_tenant_id ON <table>(tenant_id);
CREATE INDEX idx_<table>_tenant_id_status ON <table>(tenant_id, status);
```

### 3. Audit Columns
```sql
created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
created_by UUID REFERENCES users(id),
updated_by UUID REFERENCES users(id),
version BIGINT NOT NULL DEFAULT 0  -- Optimistic locking
```

### 4. Soft Delete Pattern
```sql
-- Status column with ARCHIVED value
status <entity>_status NOT NULL DEFAULT 'ACTIVE'

-- Check constraint for valid statuses
CONSTRAINT ck_<table>_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'ARCHIVED', ...))

-- Partial index for active records
CREATE INDEX idx_<table>_tenant_id_active ON <table>(tenant_id) WHERE status != 'ARCHIVED';
```

### 5. Monetary Values
```sql
-- ALWAYS NUMERIC, never FLOAT/REAL/DOUBLE PRECISION
amount NUMERIC(19, 2) NOT NULL CHECK (amount >= 0),
currency CHAR(3) NOT NULL DEFAULT 'EUR'  -- ISO 4217
```

### 6. Timestamps
```sql
-- ALWAYS TIMESTAMPTZ (timezone-aware)
created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
completed_at TIMESTAMPTZ  -- Nullable for future dates
```

### 7. JSONB Usage
```sql
-- ONLY for genuinely flexible/extensible structures
-- Examples: questionnaire answers, configuration, metadata
metadata JSONB NOT NULL DEFAULT '{}',
configuration JSONB NOT NULL DEFAULT '{}'

-- GIN index for querying
CREATE INDEX idx_<table>_metadata_gin ON <table> USING GIN (metadata);
```

---

## Entity Relationship Diagram (Mermaid)

```mermaid
erDiagram
    %% Identity & Tenancy
    ORGANIZATIONS ||--o{ ORGANIZATION_MEMBERSHIPS : has
    USERS ||--o{ ORGANIZATION_MEMBERSHIPS : belongs_to
    ORGANIZATION_MEMBERSHIPS }|--o{ MEMBERSHIP_ROLES : has
    ROLES ||--o{ MEMBERSHIP_ROLES : assigned_to
    ROLES ||--o{ ROLE_PERMISSIONS : has
    PERMISSIONS ||--o{ ROLE_PERMISSIONS : granted_to
    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ INVITATIONS : invites
    
    %% CRM & Pre-Sales
    ORGANIZATIONS ||--o{ CLIENTS : owns
    CLIENTS ||--o{ CLIENT_CONTACTS : has
    CLIENTS ||--o{ OPPORTUNITIES : has
    OPPORTUNITIES ||--o{ OPPORTUNITY_REQUIREMENTS : has
    OPPORTUNITIES ||--o{ PROPOSALS : generates
    PROPOSALS ||--o{ PROPOSAL_LINES : contains
    OPPORTUNITIES ||--o{ ESTIMATES : has
    
    %% Diagnostics & Architecture
    CLIENTS ||--o{ DIAGNOSTICS : undergoes
    PROJECTS ||--o{ DIAGNOSTICS : includes
    DIAGNOSTICS ||--o{ DIAGNOSTIC_SECTIONS : contains
    DIAGNOSTIC_SECTIONS ||--o{ DIAGNOSTIC_QUESTIONS : contains
    DIAGNOSTIC_QUESTIONS ||--o{ DIAGNOSTIC_ANSWERS : answered_by
    DIAGNOSTIC_ANSWERS ||--o{ DIAGNOSTIC_EVIDENCE : supported_by
    DIAGNOSTICS ||--o{ GAP_ANALYSES : produces
    GAP_ANALYSES ||--o{ IDENTIFIED_GAPS : identifies
    CLIENTS ||--o{ BUSINESS_DOMAINS : defines
    BUSINESS_DOMAINS ||--o{ BUSINESS_CAPABILITIES : contains
    BUSINESS_CAPABILITIES ||--o{ BUSINESS_PROCESSES : contains
    BUSINESS_PROCESSES ||--o{ BUSINESS_PROCESSES : parent_child
    CLIENTS ||--o{ INFORMATION_SYSTEMS : owns
    INFORMATION_SYSTEMS ||--o{ SYSTEM_RELATIONSHIPS : source
    INFORMATION_SYSTEMS ||--o{ SYSTEM_RELATIONSHIPS : target
    
    %% Projects
    CLIENTS ||--o{ PROJECTS : engages
    OPPORTUNITIES ||--o| PROJECTS : converts_to
    PROJECTS ||--o{ PROJECT_MEMBERS : staffs
    USERS ||--o{ PROJECT_MEMBERS : assigned_to
    PROJECTS ||--o{ PROJECT_MILESTONES : has
    PROJECTS ||--o{ TASKS : contains
    TASKS ||--o{ TASKS : parent_child
    TASKS ||--o{ TASK_DEPENDENCIES : depends_on
    TASKS ||--o{ TASK_DEPENDENCIES : dependency_of
    TASKS ||--o{ TASK_COMMENTS : has
    TASKS ||--o{ TASK_ATTACHMENTS : has
    PROJECTS ||--o{ RESOURCES : allocates
    RESOURCES ||--o{ RESOURCE_ALLOCATIONS : allocated_in
    
    %% Deployment & TOM
    PROJECTS ||--o{ DEPLOYMENT_PLANS : has
    DEPLOYMENT_PLANS ||--o{ DEPLOYMENT_PHASES : contains
    DEPLOYMENT_PHASES ||--o{ MIGRATION_ACTIVITIES : includes
    DEPLOYMENT_PHASES ||--o{ MIGRATION_CHECKLISTS : has
    PROJECTS ||--o{ OPERATING_MODELS : defines
    OPERATING_MODELS ||--o{ OPERATING_MODEL_COMPONENTS : contains
    OPERATING_MODELS ||--o{ IMPACT_ASSESSMENTS : analyzes
    IMPACT_ASSESSMENTS ||--o{ CHANGE_ACTIONS : drives
    
    %% Governance
    PROJECTS ||--o{ MEETINGS : governs
    MEETINGS ||--o{ MEETING_PARTICIPANTS : attended_by
    MEETINGS ||--o{ MEETING_AGENDAS : has
    MEETINGS ||--o{ MEETING_DECISIONS : produces
    MEETINGS ||--o{ ACTION_ITEMS : generates
    USERS ||--o{ ACTION_ITEMS : owns
    
    %% Risks
    PROJECTS ||--o{ PROJECT_RISKS : faces
    PROJECT_RISKS ||--o{ RISK_MITIGATIONS : mitigated_by
    PROJECTS ||--o{ PROJECT_ISSUES : encounters
    
    %% Contracts & Finance
    CLIENTS ||--o{ CONTRACTS : signs
    PROJECTS ||--o| CONTRACTS : governed_by
    CONTRACTS ||--o{ CONTRACTUAL_OBLIGATIONS : specifies
    CLIENTS ||--o{ QUOTES : receives
    QUOTES ||--o{ QUOTE_LINES : itemizes
    CONTRACTS ||--o{ INVOICES : bills
    INVOICES ||--o{ INVOICE_LINES : itemizes
    INVOICES ||--o{ PAYMENTS : receives
    PROJECTS ||--o{ PROJECT_EXPENSES : incurs
    CLIENTS ||--o{ REVENUE_OPPORTUNITIES : identified_for
    PROJECTS ||--o| REVENUE_OPPORTUNITIES : related_to
    
    %% Documents & Audit
    ORGANIZATIONS ||--o{ DOCUMENTS : owns
    DOCUMENTS ||--o{ DOCUMENT_VERSIONS : versions
    PROJECTS ||--o{ DOCUMENTS : associated_with
    CLIENTS ||--o{ DOCUMENTS : associated_with
    ORGANIZATIONS ||--o{ NOTIFICATIONS : sends
    USERS ||--o{ NOTIFICATIONS : receives
    ORGANIZATIONS ||--o{ AUDIT_LOGS : generates
```

---

## Core Table Definitions

### Identity & Tenancy

```sql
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
    code VARCHAR(50) NOT NULL UNIQUE,  -- PLATFORM_ADMIN, ORGANIZATION_OWNER, etc.
    name VARCHAR(100) NOT NULL,
    description TEXT,
    level VARCHAR(20) NOT NULL CHECK (level IN ('PLATFORM', 'ORGANIZATION')),
    is_system BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Permissions
CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(100) NOT NULL UNIQUE,  -- PROJECT_READ, INVOICE_CREATE, etc.
    name VARCHAR(100) NOT NULL,
    resource VARCHAR(50) NOT NULL,  -- PROJECT, INVOICE, CLIENT
    action VARCHAR(50) NOT NULL,    -- READ, CREATE, UPDATE, DELETE, MANAGE
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Role-Permission Mapping
CREATE TABLE role_permissions (
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- Membership-Role Mapping (User's roles within an org)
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
    token_hash VARCHAR(255) NOT NULL,  -- SHA-256 hash
    family_id UUID NOT NULL,           -- For rotation detection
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
```

### CRM & Pre-Sales

```sql
-- Clients
CREATE TABLE clients (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    legal_name VARCHAR(300) NOT NULL,
    trade_name VARCHAR(300),
    registration_number VARCHAR(100),
    industry VARCHAR(100),
    company_size VARCHAR(50),
    website VARCHAR(500),
    email VARCHAR(255),
    phone VARCHAR(50),
    address TEXT,
    city VARCHAR(100),
    country CHAR(2) DEFAULT 'FR',
    status VARCHAR(50) NOT NULL DEFAULT 'LEAD' CHECK (status IN ('LEAD', 'PROSPECT', 'ACTIVE', 'INACTIVE', 'ARCHIVED')),
    source VARCHAR(100),
    assigned_to UUID REFERENCES users(id),
    metadata JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_clients_tenant ON clients(tenant_id);
CREATE INDEX idx_clients_tenant_status ON clients(tenant_id, status);
CREATE INDEX idx_clients_tenant_assigned ON clients(tenant_id, assigned_to);
CREATE UNIQUE INDEX uk_clients_tenant_registration ON clients(tenant_id, registration_number) WHERE registration_number IS NOT NULL;

-- Client Contacts
CREATE TABLE client_contacts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    client_id UUID NOT NULL REFERENCES clients(id) ON DELETE CASCADE,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(50),
    mobile VARCHAR(50),
    title VARCHAR(100),
    department VARCHAR(100),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    is_decision_maker BOOLEAN NOT NULL DEFAULT FALSE,
    is_technical_contact BOOLEAN NOT NULL DEFAULT FALSE,
    notes TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'ARCHIVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id)
);

CREATE INDEX idx_client_contacts_tenant_client ON client_contacts(tenant_id, client_id);
CREATE INDEX idx_client_contacts_email ON client_contacts(email) WHERE email IS NOT NULL;

-- Opportunities
CREATE TABLE opportunities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    client_id UUID NOT NULL REFERENCES clients(id),
    name VARCHAR(300) NOT NULL,
    description TEXT,
    business_need TEXT,
    estimated_value NUMERIC(19, 2),
    estimated_duration_days INT,
    probability SMALLINT NOT NULL DEFAULT 0 CHECK (probability BETWEEN 0 AND 100),
    expected_closing_date DATE,
    owner_id UUID NOT NULL REFERENCES users(id),
    status VARCHAR(50) NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'QUALIFICATION', 'DISCOVERY', 'PROPOSAL', 'NEGOTIATION', 'WON', 'LOST')),
    lost_reason TEXT,
    source VARCHAR(100),
    metadata JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_opportunities_tenant ON opportunities(tenant_id);
CREATE INDEX idx_opportunities_tenant_client ON opportunities(tenant_id, client_id);
CREATE INDEX idx_opportunities_tenant_owner ON opportunities(tenant_id, owner_id);
CREATE INDEX idx_opportunities_tenant_status ON opportunities(tenant_id, status);

-- Opportunity Requirements
CREATE TABLE opportunity_requirements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    opportunity_id UUID NOT NULL REFERENCES opportunities(id) ON DELETE CASCADE,
    category VARCHAR(100) NOT NULL,  -- FUNCTIONAL, NON_FUNCTIONAL, TECHNICAL, CONSTRAINT
    title VARCHAR(300) NOT NULL,
    description TEXT,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(50) NOT NULL DEFAULT 'IDENTIFIED' CHECK (status IN ('IDENTIFIED', 'ANALYZED', 'APPROVED', 'DEFERRED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Proposals
CREATE TABLE proposals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    opportunity_id UUID NOT NULL REFERENCES opportunities(id),
    reference VARCHAR(50) NOT NULL,
    title VARCHAR(300) NOT NULL,
    executive_summary TEXT,
    scope TEXT,
    methodology TEXT,
    terms_conditions TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'REVIEW', 'SENT', 'ACCEPTED', 'REJECTED', 'WITHDRAWN')),
    valid_until DATE,
    total_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    sent_at TIMESTAMPTZ,
    responded_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_proposals_tenant_reference ON proposals(tenant_id, reference);

-- Proposal Lines
CREATE TABLE proposal_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    proposal_id UUID NOT NULL REFERENCES proposals(id) ON DELETE CASCADE,
    line_number INT NOT NULL,
    description TEXT NOT NULL,
    quantity NUMERIC(10, 2) NOT NULL DEFAULT 1,
    unit_price NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    line_total NUMERIC(19, 2) GENERATED ALWAYS AS (quantity * unit_price) STORED,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Estimates
CREATE TABLE estimates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    opportunity_id UUID NOT NULL REFERENCES opportunities(id),
    consultant_count INT NOT NULL DEFAULT 1,
    daily_rate NUMERIC(19, 2) NOT NULL,
    estimated_days NUMERIC(10, 2) NOT NULL,
    estimated_expenses NUMERIC(19, 2) NOT NULL DEFAULT 0,
    additional_services NUMERIC(19, 2) NOT NULL DEFAULT 0,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    total_amount NUMERIC(19, 2) GENERATED ALWAYS AS (
        consultant_count * daily_rate * estimated_days + estimated_expenses + additional_services
    ) STORED,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id)
);
```

### Projects

```sql
-- Projects
CREATE TABLE projects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    client_id UUID NOT NULL REFERENCES clients(id),
    opportunity_id UUID REFERENCES opportunities(id),
    name VARCHAR(300) NOT NULL,
    reference VARCHAR(50) NOT NULL,
    description TEXT,
    project_type VARCHAR(50) NOT NULL DEFAULT 'IMPLEMENTATION' CHECK (project_type IN ('IMPLEMENTATION', 'CONSULTING', 'AUDIT', 'TRAINING', 'SUPPORT', 'MIGRATION')),
    project_manager_id UUID REFERENCES users(id),
    start_date DATE,
    planned_end_date DATE,
    actual_end_date DATE,
    budget NUMERIC(19, 2),
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PLANNING', 'APPROVED', 'IN_PROGRESS', 'ON_HOLD', 'AT_RISK', 'COMPLETED', 'CANCELLED')),
    progress_percentage NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (progress_percentage BETWEEN 0 AND 100),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    methodology VARCHAR(50),
    metadata JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_projects_tenant ON projects(tenant_id);
CREATE INDEX idx_projects_tenant_client ON projects(tenant_id, client_id);
CREATE INDEX idx_projects_tenant_pm ON projects(tenant_id, project_manager_id);
CREATE INDEX idx_projects_tenant_status ON projects(tenant_id, status);
CREATE UNIQUE INDEX uk_projects_tenant_reference ON projects(tenant_id, reference);

-- Project Members
CREATE TABLE project_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id),
    role VARCHAR(50) NOT NULL DEFAULT 'CONSULTANT' CHECK (role IN ('PM', 'CONSULTANT', 'TECH_LEAD', 'BA', 'QA', 'ARCHITECT', 'STAKEHOLDER')),
    allocation_percentage SMALLINT NOT NULL DEFAULT 100 CHECK (allocation_percentage BETWEEN 0 AND 100),
    start_date DATE,
    end_date DATE,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'REMOVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (project_id, user_id)
);

CREATE INDEX idx_project_members_project ON project_members(project_id);
CREATE INDEX idx_project_members_user ON project_members(user_id);

-- Project Milestones
CREATE TABLE project_milestones (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name VARCHAR(300) NOT NULL,
    description TEXT,
    planned_date DATE NOT NULL,
    actual_date DATE,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'OVERDUE', 'CANCELLED')),
    deliverable_description TEXT,
    acceptance_criteria TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id)
);

CREATE INDEX idx_milestones_project ON project_milestones(project_id);
CREATE INDEX idx_milestones_tenant_date ON project_milestones(tenant_id, planned_date);

-- Tasks
CREATE TABLE tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    parent_task_id UUID REFERENCES tasks(id) ON DELETE SET NULL,
    title VARCHAR(300) NOT NULL,
    description TEXT,
    assigned_to UUID REFERENCES users(id),
    created_by UUID NOT NULL REFERENCES users(id),
    start_date DATE,
    due_date DATE,
    estimated_hours NUMERIC(6, 2),
    actual_hours NUMERIC(6, 2) NOT NULL DEFAULT 0,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL', 'URGENT')),
    status VARCHAR(50) NOT NULL DEFAULT 'TODO' CHECK (status IN ('TODO', 'IN_PROGRESS', 'BLOCKED', 'IN_REVIEW', 'DONE', 'CANCELLED')),
    completion_percentage NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (completion_percentage BETWEEN 0 AND 100),
    task_type VARCHAR(50) DEFAULT 'TASK' CHECK (task_type IN ('TASK', 'MILESTONE', 'DELIVERABLE', 'MEETING', 'REVIEW')),
    metadata JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_tasks_tenant ON tasks(tenant_id);
CREATE INDEX idx_tasks_project ON tasks(project_id);
CREATE INDEX idx_tasks_assigned ON tasks(assigned_to) WHERE status NOT IN ('DONE', 'CANCELLED');
CREATE INDEX idx_tasks_due_date ON tasks(due_date) WHERE status NOT IN ('DONE', 'CANCELLED');
CREATE INDEX idx_tasks_parent ON tasks(parent_task_id);
CREATE INDEX idx_tasks_status ON tasks(status);

-- Task Dependencies
CREATE TABLE task_dependencies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    depends_on_task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    dependency_type VARCHAR(20) NOT NULL DEFAULT 'FS' CHECK (dependency_type IN ('FS', 'SS', 'FF', 'SF')),  -- Finish-Start, Start-Start, Finish-Finish, Start-Finish
    lag_days INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (task_id, depends_on_task_id)
);

-- Task Comments
CREATE TABLE task_comments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    author_id UUID NOT NULL REFERENCES users(id),
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ
);

-- Task Attachments
CREATE TABLE task_attachments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    document_id UUID REFERENCES documents(id),
    uploaded_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Resources (Consultants, Equipment, etc.)
CREATE TABLE resources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    name VARCHAR(200) NOT NULL,
    resource_type VARCHAR(50) NOT NULL CHECK (resource_type IN ('CONSULTANT', 'EQUIPMENT', 'LICENSE', 'FACILITY', 'OTHER')),
    user_id UUID REFERENCES users(id),  -- For consultants
    daily_rate NUMERIC(19, 2),
    currency CHAR(3) DEFAULT 'EUR',
    skills TEXT[],
    capacity_hours_per_week NUMERIC(5, 2) DEFAULT 40,
    status VARCHAR(50) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'ALLOCATED', 'UNAVAILABLE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Resource Allocations
CREATE TABLE resource_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    resource_id UUID NOT NULL REFERENCES resources(id),
    project_id UUID NOT NULL REFERENCES projects(id),
    task_id UUID REFERENCES tasks(id),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    allocation_percentage SMALLINT NOT NULL DEFAULT 100 CHECK (allocation_percentage BETWEEN 0 AND 100),
    allocated_hours NUMERIC(6, 2),
    status VARCHAR(50) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'CONFIRMED', 'ACTIVE', 'COMPLETED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_resource_allocations_resource_date ON resource_allocations(resource_id, start_date, end_date);
CREATE INDEX idx_resource_allocations_project ON resource_allocations(project_id);
```

### Diagnostics & Gap Analysis

```sql
-- Diagnostics
CREATE TABLE diagnostics (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    client_id UUID NOT NULL REFERENCES clients(id),
    project_id UUID REFERENCES projects(id),
    title VARCHAR(300) NOT NULL,
    description TEXT,
    diagnostic_type VARCHAR(50) NOT NULL CHECK (diagnostic_type IN ('BUSINESS_PROCESS', 'ORGANIZATION', 'INFORMATION_SYSTEM', 'OPERATIONAL', 'TECHNOLOGY', 'MATURITY')),
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'IN_PROGRESS', 'REVIEW', 'COMPLETED', 'ARCHIVED')),
    start_date DATE,
    completion_date DATE,
    overall_score NUMERIC(5, 2),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by UUID REFERENCES users(id),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_diagnostics_tenant ON diagnostics(tenant_id);
CREATE INDEX idx_diagnostics_client ON diagnostics(client_id);
CREATE INDEX idx_diagnostics_project ON diagnostics(project_id);

-- Diagnostic Sections
CREATE TABLE diagnostic_sections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    diagnostic_id UUID NOT NULL REFERENCES diagnostics(id) ON DELETE CASCADE,
    section_number INT NOT NULL,
    title VARCHAR(300) NOT NULL,
    description TEXT,
    weight NUMERIC(5, 2) NOT NULL DEFAULT 1.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (diagnostic_id, section_number)
);

-- Diagnostic Questions
CREATE TABLE diagnostic_questions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    section_id UUID NOT NULL REFERENCES diagnostic_sections(id) ON DELETE CASCADE,
    question_number INT NOT NULL,
    question_text TEXT NOT NULL,
    question_type VARCHAR(20) NOT NULL CHECK (question_type IN ('TEXT', 'LONG_TEXT', 'SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'BOOLEAN', 'NUMBER', 'DATE', 'SCORE', 'FILE')),
    options JSONB,  -- For choice questions: [{"value": "opt1", "label": "Option 1", "score": 10}, ...]
    scoring_rule JSONB,  -- e.g., {"type": "WEIGHTED", "maxScore": 100}
    is_required BOOLEAN NOT NULL DEFAULT TRUE,
    help_text TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (section_id, question_number)
);

-- Diagnostic Answers
CREATE TABLE diagnostic_answers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    question_id UUID NOT NULL REFERENCES diagnostic_questions(id) ON DELETE CASCADE,
    diagnostic_id UUID NOT NULL REFERENCES diagnostics(id) ON DELETE CASCADE,
    answer_value JSONB,  -- Stores answer based on type
    score NUMERIC(5, 2),
    answered_by UUID NOT NULL REFERENCES users(id),
    answered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewer_id UUID REFERENCES users(id),
    reviewed_at TIMESTAMPTZ,
    review_notes TEXT,
    UNIQUE (question_id, diagnostic_id)
);

-- Diagnostic Evidence
CREATE TABLE diagnostic_evidence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    answer_id UUID NOT NULL REFERENCES diagnostic_answers(id) ON DELETE CASCADE,
    document_id UUID REFERENCES documents(id),
    description TEXT,
    uploaded_by UUID NOT NULL REFERENCES users(id),
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Gap Analyses
CREATE TABLE gap_analyses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    diagnostic_id UUID NOT NULL REFERENCES diagnostics(id),
    title VARCHAR(300) NOT NULL,
    description TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'IN_PROGRESS', 'REVIEW', 'APPROVED', 'ARCHIVED')),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by UUID REFERENCES users(id)
);

-- Identified Gaps
CREATE TABLE identified_gaps (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    gap_analysis_id UUID NOT NULL REFERENCES gap_analyses(id) ON DELETE CASCADE,
    gap_number INT NOT NULL,
    current_state TEXT NOT NULL,  -- AS-IS
    desired_state TEXT NOT NULL,  -- TO-BE
    gap_description TEXT NOT NULL,
    business_impact TEXT,
    technical_impact TEXT,
    organizational_impact TEXT,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    recommended_action TEXT,
    estimated_effort_days NUMERIC(6, 2),
    responsible_person_id UUID REFERENCES users(id),
    target_date DATE,
    status VARCHAR(50) NOT NULL DEFAULT 'IDENTIFIED' CHECK (status IN ('IDENTIFIED', 'PLANNED', 'IN_PROGRESS', 'RESOLVED', 'DEFERRED', 'ACCEPTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (gap_analysis_id, gap_number)
);
```

### Finance

```sql
-- Contracts
CREATE TABLE contracts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    client_id UUID NOT NULL REFERENCES clients(id),
    project_id UUID REFERENCES projects(id),
    reference VARCHAR(50) NOT NULL,
    contract_type VARCHAR(50) NOT NULL CHECK (contract_type IN ('FIXED_PRICE', 'TIME_MATERIAL', 'RETAINER', 'SUPPORT', 'LICENSE', 'TRAINING')),
    start_date DATE NOT NULL,
    end_date DATE,
    total_amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    payment_terms VARCHAR(200),
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'SUSPENDED', 'COMPLETED', 'TERMINATED', 'EXPIRED')),
    auto_renew BOOLEAN NOT NULL DEFAULT FALSE,
    renewal_notice_days INT DEFAULT 30,
    metadata JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_contracts_tenant_reference ON contracts(tenant_id, reference);

-- Contractual Obligations
CREATE TABLE contractual_obligations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    contract_id UUID NOT NULL REFERENCES contracts(id) ON DELETE CASCADE,
    obligation_number INT NOT NULL,
    description TEXT NOT NULL,
    deliverable_description TEXT,
    due_date DATE,
    acceptance_criteria TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'SUBMITTED', 'ACCEPTED', 'REJECTED', 'WAIVED')),
    responsible_party VARCHAR(50) NOT NULL CHECK (responsible_party IN ('PROVIDER', 'CLIENT', 'BOTH')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (contract_id, obligation_number)
);

-- Quotes
CREATE TABLE quotes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    client_id UUID NOT NULL REFERENCES clients(id),
    project_id UUID REFERENCES projects(id),
    reference VARCHAR(50) NOT NULL,
    title VARCHAR(300),
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SENT', 'ACCEPTED', 'REJECTED', 'EXPIRED', 'CONVERTED')),
    valid_until DATE,
    total_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    sent_at TIMESTAMPTZ,
    responded_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_quotes_tenant_reference ON quotes(tenant_id, reference);

-- Quote Lines
CREATE TABLE quote_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    quote_id UUID NOT NULL REFERENCES quotes(id) ON DELETE CASCADE,
    line_number INT NOT NULL,
    description TEXT NOT NULL,
    quantity NUMERIC(10, 2) NOT NULL DEFAULT 1,
    unit_price NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    line_total NUMERIC(19, 2) GENERATED ALWAYS AS (quantity * unit_price) STORED,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Invoices
CREATE TABLE invoices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    client_id UUID NOT NULL REFERENCES clients(id),
    contract_id UUID REFERENCES contracts(id),
    project_id UUID REFERENCES projects(id),
    reference VARCHAR(50) NOT NULL,
    invoice_date DATE NOT NULL DEFAULT CURRENT_DATE,
    due_date DATE NOT NULL,
    total_amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    paid_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'CANCELLED', 'REFUNDED')),
    notes TEXT,
    issued_at TIMESTAMPTZ,
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_invoices_tenant_reference ON invoices(tenant_id, reference);
CREATE INDEX idx_invoices_tenant_status ON invoices(tenant_id, status);
CREATE INDEX idx_invoices_due_date ON invoices(due_date) WHERE status IN ('ISSUED', 'PARTIALLY_PAID', 'OVERDUE');

-- Invoice Lines
CREATE TABLE invoice_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    line_number INT NOT NULL,
    description TEXT NOT NULL,
    quantity NUMERIC(10, 2) NOT NULL DEFAULT 1,
    unit_price NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    line_total NUMERIC(19, 2) GENERATED ALWAYS AS (quantity * unit_price) STORED,
    tax_rate NUMERIC(5, 2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(19, 2) GENERATED ALWAYS AS (line_total * tax_rate / 100) STORED,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Payments
CREATE TABLE payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    payment_date DATE NOT NULL DEFAULT CURRENT_DATE,
    payment_method VARCHAR(50) CHECK (payment_method IN ('BANK_TRANSFER', 'CHECK', 'CARD', 'DIRECT_DEBIT', 'OTHER')),
    reference VARCHAR(200),
    status VARCHAR(50) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'PENDING', 'FAILED', 'REFUNDED')),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id)
);

CREATE INDEX idx_payments_invoice ON payments(invoice_id);

-- Project Expenses
CREATE TABLE project_expenses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    expense_date DATE NOT NULL,
    category VARCHAR(50) NOT NULL CHECK (category IN ('TRAVEL', 'ACCOMMODATION', 'MEALS', 'SOFTWARE', 'HARDWARE', 'LICENSES', 'TRAINING', 'SUBCONTRACTOR', 'OTHER')),
    description TEXT NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    tax_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    receipt_document_id UUID REFERENCES documents(id),
    submitted_by UUID NOT NULL REFERENCES users(id),
    approved_by UUID REFERENCES users(id),
    status VARCHAR(50) NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN ('SUBMITTED', 'APPROVED', 'REJECTED', 'REIMBURSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_project_expenses_project ON project_expenses(project_id);
CREATE INDEX idx_project_expenses_status ON project_expenses(status);

-- Revenue Opportunities
CREATE TABLE revenue_opportunities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    client_id UUID NOT NULL REFERENCES clients(id),
    project_id UUID REFERENCES projects(id),
    title VARCHAR(300) NOT NULL,
    description TEXT,
    opportunity_type VARCHAR(50) NOT NULL CHECK (opportunity_type IN ('TRAINING', 'CONNECTOR', 'ADDITIONAL_DAYS', 'SUPPORT_PACKAGE', 'INTEGRATION', 'UPGRADE', 'OTHER')),
    estimated_value NUMERIC(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'EUR',
    probability SMALLINT NOT NULL DEFAULT 50 CHECK (probability BETWEEN 0 AND 100),
    expected_close_date DATE,
    status VARCHAR(50) NOT NULL DEFAULT 'IDENTIFIED' CHECK (status IN ('IDENTIFIED', 'QUALIFIED', 'PROPOSAL', 'NEGOTIATION', 'WON', 'LOST')),
    source VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id)
);

CREATE INDEX idx_revenue_opps_tenant_client ON revenue_opportunities(tenant_id, client_id);
```

### Documents

```sql
-- Documents
CREATE TABLE documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    project_id UUID REFERENCES projects(id),
    client_id UUID REFERENCES clients(id),
    category VARCHAR(50) NOT NULL CHECK (category IN ('CONTRACT', 'REQUIREMENT', 'DIAGNOSTIC', 'GAP_ANALYSIS', 'PROJECT_PLAN', 'MIGRATION_PLAN', 'MEETING_MINUTES', 'DELIVERABLE', 'INVOICE', 'TECHNICAL_DOCUMENTATION', 'OTHER')),
    title VARCHAR(300) NOT NULL,
    description TEXT,
    storage_key VARCHAR(500) NOT NULL,  -- RustFS/S3 object key
    storage_bucket VARCHAR(100) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    checksum VARCHAR(64) NOT NULL,  -- SHA-256
    version INT NOT NULL DEFAULT 1,
    is_latest BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARCHIVED', 'DELETED')),
    uploaded_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_documents_tenant ON documents(tenant_id);
CREATE INDEX idx_documents_project ON documents(project_id);
CREATE INDEX idx_documents_client ON documents(client_id);
CREATE INDEX idx_documents_category ON documents(category);
CREATE UNIQUE INDEX uk_documents_storage ON documents(storage_bucket, storage_key) WHERE status = 'ACTIVE';

-- Document Versions
CREATE TABLE document_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    version INT NOT NULL,
    storage_key VARCHAR(500) NOT NULL,
    storage_bucket VARCHAR(100) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    checksum VARCHAR(64) NOT NULL,
    change_summary TEXT,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (document_id, version)
);
```

### Notifications & Audit

```sql
-- Notifications
CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    recipient_id UUID NOT NULL REFERENCES users(id),
    type VARCHAR(50) NOT NULL,  -- PROJECT_ASSIGNED, TASK_OVERDUE, RISK_ESCALATED, etc.
    title VARCHAR(300) NOT NULL,
    message TEXT,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL' CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    reference_type VARCHAR(50),  -- PROJECT, TASK, RISK, MEETING
    reference_id UUID,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMPTZ,
    metadata JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_recipient ON notifications(recipient_id, is_read);
CREATE INDEX idx_notifications_tenant_created ON notifications(tenant_id, created_at DESC);

-- Audit Logs
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    actor_id UUID REFERENCES users(id),
    action VARCHAR(50) NOT NULL,  -- CREATE, UPDATE, DELETE, LOGIN, LOGOUT, EXPORT, VIEW, etc.
    resource_type VARCHAR(50) NOT NULL,  -- PROJECT, CLIENT, INVOICE, DOCUMENT, USER
    resource_id UUID,
    resource_reference VARCHAR(300),  -- Human-readable identifier
    metadata JSONB NOT NULL DEFAULT '{}',  -- Changed fields, old/new values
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
CREATE INDEX idx_audit_logs_action ON audit_logs(action);

-- Partition by month for audit logs (future optimization)
-- CREATE TABLE audit_logs_2026_01 PARTITION OF audit_logs FOR VALUES FROM ('2026-01-01') TO ('2026-02-01');
```

---

## Flyway Migration Strategy

### Versioning
```
V1__initial_schema.sql
V2__add_clients_crm.sql
V3__add_opportunities_presales.sql
V4__add_diagnostics_gap_analysis.sql
V5__add_projects_tasks.sql
V6__add_deployment_tom.sql
V7__add_governance_meetings.sql
V8__add_risks_issues.sql
V9__add_contracts_finance.sql
V10__add_documents_notifications.sql
V11__add_audit_logs.sql
V12__add_rls_policies.sql
V13__add_indexes_optimization.sql
...
```

### Naming Convention
- `V{version}__{description}.sql`
- Version: Integer, incrementing (1, 2, 3...)
- Description: snake_case, concise
- **No underscores in version number** (V1_1 is invalid)

### Migration Rules
1. **Never modify** applied migrations
2. **Always add new** migration for changes
3. **Test migrations** on copy of production data
4. **Backward compatible** - no breaking changes without deprecation
5. **Idempotent where possible** - use `IF NOT EXISTS`, `ON CONFLICT`
6. **Transaction per migration** - Flyway default
7. **Rollback scripts** - Not used (forward-only)

### Baseline
```sql
-- V1__baseline.sql (if existing database)
-- Flyway baseline command: flyway baseline -baselineVersion=0
```

---

## Indexing Strategy

### Mandatory Indexes
1. **Primary Key** - Automatic (UUID)
2. **Foreign Keys** - All FK columns indexed
3. **Tenant ID** - Every tenant-owned table
4. **Status** - For filtering active records
5. **Composite (tenant_id, status)** - Most common query pattern

### Query-Driven Indexes
- Analyze `pg_stat_statements` and `EXPLAIN ANALYZE`
- Add indexes for slow queries (>100ms)
- Partial indexes for common filters (`WHERE status = 'ACTIVE'`)
- Covering indexes for read-heavy queries

### Index Maintenance
- `REINDEX CONCURRENTLY` for bloat (scheduled)
- Monitor index usage: `pg_stat_user_indexes`
- Drop unused indexes (idx_scan = 0 for extended period)

---

## Row-Level Security (RLS)

```sql
-- Enable RLS on all tenant-owned tables
ALTER TABLE projects ENABLE ROW LEVEL SECURITY;
ALTER TABLE clients ENABLE ROW LEVEL SECURITY;
ALTER TABLE tasks ENABLE ROW LEVEL SECURITY;
-- ... all tenant tables

-- Policy function (set by application)
CREATE OR REPLACE FUNCTION current_tenant_id() RETURNS UUID AS $$
    SELECT current_setting('app.current_tenant')::UUID;
$$ LANGUAGE sql STABLE;

-- Standard policy
CREATE POLICY tenant_isolation ON projects
    USING (tenant_id = current_tenant_id())
    WITH CHECK (tenant_id = current_tenant_id());

-- For cross-tenant admin access (platform admin)
CREATE POLICY platform_admin_access ON projects
    USING (current_setting('app.is_platform_admin', true)::BOOLEAN = TRUE)
    WITH CHECK (current_setting('app.is_platform_admin', true)::BOOLEAN = TRUE);
```

### RLS Requirements
- Application **must** set `app.current_tenant` session variable on every request
- Application **must** set `app.is_platform_admin` for platform admins
- RLS is **defense in depth**, not replacement for application-level checks
- Test RLS policies with integration tests

---

## Transaction Policies

### Read Committed (Default)
- Suitable for most operations
- Non-repeatable reads acceptable

### Repeatable Read
- For financial calculations (invoicing, revenue recognition)
- Prevents phantom reads in multi-step operations

### Serializable
- Rarely needed
- High contention risk

### Optimistic Locking
```java
// All aggregate entities have version field
@Version
private Long version;

// Repository save throws OptimisticLockingFailureException on conflict
// Application service handles retry or user notification
```

### Transaction Boundaries
- **Application Service** = Transaction boundary (`@Transactional`)
- **Controllers** - No transactions
- **Domain Services** - No transactions (called within app service)
- **Repositories** - No transactions (called within app service)

---

## Performance Guidelines

### Query Optimization
1. **Avoid N+1** - Use `JOIN FETCH` or entity graphs
2. **Pagination** - Always use `Pageable` with reasonable page sizes (default 20, max 100)
3. **Projections** - Use DTO projections for lists, not full entities
4. **Batch Operations** - `saveAll()` for bulk inserts, `@BatchSize` for collections

### Connection Pool (HikariCP)
```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      idle-timeout: 300000
      max-lifetime: 1200000
      connection-timeout: 20000
      leak-detection-threshold: 60000
```

### Monitoring
- Slow query log: `log_min_duration_statement = 1000` (1s)
- `pg_stat_statements` enabled
- Connection pool metrics via Actuator

---

## Backup & Recovery

### Development
- Docker volume persistence
- No automated backups needed

### Production (Managed Service)
- **Point-in-time recovery** (PITR) enabled
- **Daily automated backups** retained 30 days
- **Weekly backups** retained 12 weeks
- **Monthly backups** retained 12 months
- **Cross-region replication** for DR

### RPO/RTO Targets
| Tier | RPO | RTO |
|------|-----|-----|
| Critical (Finance, Contracts) | < 1 min | < 1 hour |
| Standard (Projects, Clients) | < 1 hour | < 4 hours |
| Audit Logs | < 24 hours | < 24 hours |

---

## Data Migration & Seeding

### Reference Data (Flyway)
```sql
-- V2__reference_data.sql
INSERT INTO roles (code, name, level, description) VALUES
('PLATFORM_ADMIN', 'Platform Administrator', 'PLATFORM', 'Full system access'),
('ORGANIZATION_OWNER', 'Organization Owner', 'ORGANIZATION', 'Firm leadership'),
('ORGANIZATION_ADMIN', 'Organization Administrator', 'ORGANIZATION', 'Operational management'),
...;

INSERT INTO permissions (code, name, resource, action) VALUES
('PROJECT_READ', 'Read Projects', 'PROJECT', 'READ'),
('PROJECT_CREATE', 'Create Projects', 'PROJECT', 'CREATE'),
...;
```

### Test Data (Testcontainers)
- `@Sql` scripts for integration tests
- Builders/factories for programmatic creation
- No shared test data between tests

### Development Seeding (Dev Profile)
```java
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder implements CommandLineRunner {
    // Creates demo organization, users, sample projects
    // Only runs in dev profile
}
```

---

## Database Maintenance

### Routine
- **Vacuum/Analyze**: Autovacuum tuned for workload
- **Statistics**: `ANALYZE` after bulk loads
- **Bloat Monitoring**: `pgstattuple` extension
- **Index Usage**: Quarterly review

### Extensions
```sql
-- Required
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";  -- uuid_generate_v4()
CREATE EXTENSION IF NOT EXISTS "pgcrypto";   -- gen_random_uuid(), cryptographic
CREATE EXTENSION IF NOT EXISTS "pg_stat_statements";  -- Query stats

-- Optional (future)
-- CREATE EXTENSION IF NOT EXISTS "pg_trgm";  -- Fuzzy search
-- CREATE EXTENSION IF NOT EXISTS "btree_gin"; -- GIN indexes on scalar types
```

---

## Schema Evolution Checklist

Before adding migration:
- [ ] Follows naming conventions
- [ ] Includes `tenant_id` for tenant-owned tables
- [ ] Includes audit columns (`created_at`, `updated_at`, `version`)
- [ ] Uses `NUMERIC` for monetary values
- [ ] Uses `TIMESTAMPTZ` for timestamps
- [ ] Foreign keys reference correct tables
- [ ] Check constraints for enums/ranges
- [ ] Indexes on `tenant_id`, FKs, query predicates
- [ ] Partial indexes for status filters
- [ ] RLS policy defined
- [ ] Migration tested on production-like data
- [ ] Rollback plan documented (or forward-only justified)
- [ ] No breaking changes to existing API contracts