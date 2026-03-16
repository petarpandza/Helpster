CREATE SCHEMA IF NOT EXISTS core;

-- Set search path so we don't have to prefix every table with app_schema.
SET search_path TO core, public;

CREATE TABLE "user" (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(255) NOT NULL,
    first_name VARCHAR(30) NOT NULL,
    last_name VARCHAR(30) NOT NULL
);

CREATE TABLE project (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    short_name VARCHAR(15) NOT NULL,
    long_name VARCHAR(100) NOT NULL
);

CREATE TABLE ticket (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(10000) NOT NULL,
    project_id BIGINT NOT NULL REFERENCES project(id),
    author_id BIGINT REFERENCES "user"(id) ON DELETE SET NULL,
    agent_id BIGINT REFERENCES "user"(id) ON DELETE SET NULL,
    status INTEGER NOT NULL,
    created_at TIMESTAMP,
    modified_at TIMESTAMP
);

CREATE TABLE article (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    title VARCHAR(200),
    description VARCHAR(10000) NOT NULL,
    ticket_id BIGINT NOT NULL REFERENCES ticket(id),
    type INTEGER NOT NULL,
    creator_id BIGINT REFERENCES "user"(id) ON DELETE SET NULL,
    created_at TIMESTAMP,
    modified_at TIMESTAMP
);

CREATE TABLE field (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    name VARCHAR(100),
    project_id BIGINT NOT NULL REFERENCES project(id)
);

CREATE TABLE field_value (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    name VARCHAR(100),
    field_id BIGINT NOT NULL REFERENCES field(id)
);

CREATE TABLE ticket_x_field_value (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    ticket_id BIGINT NOT NULL REFERENCES ticket(id),
    field_value_id BIGINT NOT NULL REFERENCES field_value(id)
);

CREATE TABLE user_x_project (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES "user"(id) ON DELETE CASCADE,
    project_id BIGINT NOT NULL REFERENCES project(id)
);

INSERT INTO "user" (id, email, username, first_name, last_name)
OVERRIDING SYSTEM VALUE VALUES
(1, 'marko@helpster.com', 'shoppy_agent', 'Marko', 'Marulic'),
(2, 'pero@mail.com', 'shoppy_client', 'Pero', 'Peric');

-- 2. Create Project
INSERT INTO project (id, short_name, long_name)
OVERRIDING SYSTEM VALUE VALUES
(1, 'SHOP', 'Shoppy Webshop');

-- 3. Link Users to Project
INSERT INTO user_x_project (id, user_id, project_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 1, 1), -- Agent linked to Shop
(2, 2, 1); -- Client linked to Shop

-- 4. Create Fields
INSERT INTO field (id, name, project_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Browser', 1),
(2, 'Category', 1);

-- 5. Create Field Values
INSERT INTO field_value (id, name, field_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Chrome',  1), -- Browser
(2, 'Firefox', 1), -- Browser
(3, 'Billing', 2), -- Category
(4, 'Bug',     2); -- Category

-- 6. Create 5 Tickets
INSERT INTO ticket (id, title, description, project_id, author_id, status, created_at, modified_at)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Login page 404', 'I cannot access the login page.', 1, 2, 1, NOW(), NOW()),
(2, 'Cart item delete fails', 'Clicking the trash icon does nothing.', 1, 2, 1, NOW(), NOW()),
(3, 'Wrong currency displayed', 'I see USD instead of EUR.', 1, 2, 1, NOW(), NOW()),
(4, 'Checkout freezes', 'The spinner keeps loading forever.', 1, 2, 1, NOW(), NOW()),
(5, 'Forgot password email invalid', 'The link in the email is broken.', 1, 2, 1, NOW(), NOW());

-- 7. Create 1 Article per Ticket (Type 1)
INSERT INTO article (id, title, description, ticket_id, type, creator_id, created_at, modified_at)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Login page 404', 'I cannot access the login page.', 1, 1, 2, NOW(), NOW()),
(2, 'Cart item delete fails', 'Clicking the trash icon does nothing.', 2, 1, 2, NOW(), NOW()),
(3, 'Wrong currency displayed', 'I see USD instead of EUR.', 3, 1, 2, NOW(), NOW()),
(4, 'Checkout freezes', 'The spinner keeps loading forever.', 4, 1, 2, NOW(), NOW()),
(5, 'Forgot password email invalid', 'The link in the email is broken.', 5, 1, 2, NOW(), NOW());

-- 8. Populate Ticket Fields (All tickets have both Browser and Category filled)
INSERT INTO ticket_x_field_value (id, ticket_id, field_value_id)
OVERRIDING SYSTEM VALUE VALUES
-- Ticket 1: Chrome, Bug
(1, 1, 1), 
(2, 1, 4),
-- Ticket 2: Firefox, Bug
(3, 2, 2),
(4, 2, 4),
-- Ticket 3: Chrome, Billing
(5, 3, 1),
(6, 3, 3),
-- Ticket 4: Chrome, Bug
(7, 4, 1),
(8, 4, 4),
-- Ticket 5: Firefox, Bug
(9, 5, 2),
(10, 5, 4);
