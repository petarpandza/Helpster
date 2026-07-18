CREATE SCHEMA IF NOT EXISTS core;

-- Set search path so we don't have to prefix every table with app_schema.
SET search_path TO core, public;

CREATE TABLE "user" (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(255) NOT NULL,
    first_name VARCHAR(30) NOT NULL,
    last_name VARCHAR(30) NOT NULL,
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE project (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    short_name VARCHAR(15) NOT NULL,
    long_name VARCHAR(100) NOT NULL,
    auto_assign_enabled BOOLEAN DEFAULT FALSE,
    auto_assign_delay_minutes INTEGER NULL,
    auto_close_delay_hours INTEGER NULL,
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE field (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    name VARCHAR(100),
    project_id BIGINT NOT NULL REFERENCES project(id),
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE field_value (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    name VARCHAR(100),
    field_id BIGINT NOT NULL REFERENCES field(id),
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE ticket_status (
    id BIGINT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    icon VARCHAR(50) NOT NULL
);

CREATE TABLE ticket (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(10000) NOT NULL,
    project_id BIGINT NOT NULL REFERENCES project(id),
    author_id BIGINT REFERENCES "user"(id) ON DELETE SET NULL,
    agent_id BIGINT REFERENCES "user"(id) ON DELETE SET NULL,
    first_responder_id BIGINT REFERENCES "user"(id) ON DELETE SET NULL,
    first_response_date TIMESTAMP,
    answer_date TIMESTAMP,
    status_id BIGINT NOT NULL REFERENCES ticket_status(id),
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE article_type (
    id BIGINT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE article (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    title VARCHAR(200),
    description VARCHAR(10000) NOT NULL,
    ticket_id BIGINT NOT NULL REFERENCES ticket(id),
    article_type_id BIGINT NOT NULL REFERENCES article_type(id),
    creator_id BIGINT REFERENCES "user"(id),
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE user_function (
    id BIGINT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500)
);

CREATE TABLE user_function_on_project (
    project_id BIGINT NOT NULL REFERENCES project(id),
    user_function_id BIGINT NOT NULL REFERENCES user_function(id),
    user_id BIGINT NOT NULL REFERENCES "user"(id),
    PRIMARY KEY (project_id, user_function_id, user_id),
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE worklog (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    minutes INTEGER NOT NULL,
    ticket_id BIGINT NOT NULL REFERENCES ticket(id),
    user_id BIGINT NOT NULL REFERENCES "user"(id),
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE email_template (
    id BIGINT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    subject VARCHAR(500) NOT NULL,
    body VARCHAR(10000) NOT NULL
);

CREATE TABLE answer_template (
    id BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 100000) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    content VARCHAR(10000) NOT NULL,
    project_id BIGINT NOT NULL REFERENCES project(id),
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE user_x_project (
    user_id BIGINT NOT NULL REFERENCES "user"(id),
    project_id BIGINT NOT NULL REFERENCES project(id),
    PRIMARY KEY (user_id, project_id),
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE ticket_x_field_value (
    ticket_id BIGINT NOT NULL REFERENCES ticket(id),
    field_value_id BIGINT NOT NULL REFERENCES field_value(id),
    PRIMARY KEY (ticket_id, field_value_id),
    active INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT NOW(),
    modified_at TIMESTAMP DEFAULT NOW()
);

-- ============================================================
-- FUNCTIONS
-- ============================================================

CREATE OR REPLACE FUNCTION get_ticket_register(
    p_project_id BIGINT,
    p_start_date TIMESTAMP,
    p_end_date TIMESTAMP,
    p_user_id BIGINT DEFAULT NULL
)
RETURNS TABLE (
    ticket_id BIGINT,
    title VARCHAR(200),
    created_at TIMESTAMP,
    author_username VARCHAR(255),
    agent_username VARCHAR(255),
    status_name VARCHAR(50),
    field_values TEXT,
    total_worklog_minutes BIGINT,
    modified_at TIMESTAMP
)
LANGUAGE sql
STABLE
AS $$
    SELECT
        t.id AS ticket_id,
        t.title,
        t.created_at,
        author.username AS author_username,
        agent.username AS agent_username,
        ts.name AS status_name,
        (
            SELECT string_agg(f.name || ': ' || fv.name, '; ' ORDER BY f.id, fv.id)
            FROM ticket_x_field_value txfv
            JOIN field_value fv ON fv.id = txfv.field_value_id AND fv.active = 1
            JOIN field f ON f.id = fv.field_id AND f.active = 1
            WHERE txfv.ticket_id = t.id
              AND txfv.active = 1
        ) AS field_values,
        COALESCE((
            SELECT SUM(w.minutes)
            FROM worklog w
            WHERE w.ticket_id = t.id
              AND w.active = 1
        ), 0) AS total_worklog_minutes,
        t.modified_at
    FROM ticket t
    JOIN ticket_status ts ON ts.id = t.status_id
    LEFT JOIN "user" author ON author.id = t.author_id
    LEFT JOIN "user" agent ON agent.id = t.agent_id
    WHERE t.project_id = p_project_id
      AND t.active = 1
      AND t.created_at >= p_start_date
      AND t.created_at <= p_end_date
      AND (p_user_id IS NULL OR t.author_id = p_user_id OR t.agent_id = p_user_id)
    ORDER BY t.created_at, t.id;
$$;

CREATE OR REPLACE FUNCTION get_ticket_register_summary(
    p_project_id BIGINT,
    p_start_date TIMESTAMP,
    p_end_date TIMESTAMP,
    p_user_id BIGINT DEFAULT NULL
)
RETURNS TABLE (
    total_tickets BIGINT,
    total_worklog_minutes BIGINT
)
LANGUAGE sql
STABLE
AS $$
    SELECT
        COUNT(t.id) AS total_tickets,
        COALESCE(SUM(wl.total_minutes), 0) AS total_worklog_minutes
    FROM ticket t
    LEFT JOIN LATERAL (
        SELECT SUM(w.minutes) AS total_minutes
        FROM worklog w
        WHERE w.ticket_id = t.id
          AND w.active = 1
    ) wl ON TRUE
    WHERE t.project_id = p_project_id
      AND t.active = 1
      AND t.created_at >= p_start_date
      AND t.created_at <= p_end_date
      AND (p_user_id IS NULL OR t.author_id = p_user_id OR t.agent_id = p_user_id);
$$;

-- ============================================================
-- SEED DATA
-- ============================================================

-- 1. Users
INSERT INTO "user" (id, email, username, first_name, last_name)
OVERRIDING SYSTEM VALUE VALUES
(-100000, 'system@helpster.com', 'system', 'Helpster', 'System'),
(1, 'marko@helpster.com', 'shoppy_agent', 'Marko', 'Marulic'),
(2, 'pero@mail.com', 'shoppy_client', 'Pero', 'Peric');

-- 2. Project
INSERT INTO project (id, short_name, long_name)
OVERRIDING SYSTEM VALUE VALUES
(1, 'SHOP', 'Shoppy Webshop');

-- 3. Link Users to Project
INSERT INTO user_x_project (user_id, project_id) VALUES
(1, 1), -- Agent linked to Shop
(2, 1); -- Client linked to Shop

-- 4. Fields
INSERT INTO field (id, name, project_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Browser', 1),
(2, 'Category', 1);

-- 5. Field Values
INSERT INTO field_value (id, name, field_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Chrome',  1), -- Browser
(2, 'Firefox', 1), -- Browser
(3, 'Billing', 2), -- Category
(4, 'Bug',     2); -- Category

-- 6. Ticket Statuses
INSERT INTO ticket_status (id, name, icon) VALUES
(1, 'New Ticket',              'release_alert'),
(2, 'In Analysis',             'search'),
(3, 'In Development',          'handyman'),
(4, 'Additional Info Required', 'info'),
(5, 'Answered',                'question_answer'),
(6, 'Cancelled',               'cancel'),
(7, 'Closed',                  'check_circle');

-- 7. Tickets
INSERT INTO ticket (id, title, description, project_id, author_id, status_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Login page 404',               'I cannot access the login page.',        1, 2, 1),
(2, 'Cart item delete fails',       'Clicking the trash icon does nothing.',  1, 2, 1),
(3, 'Wrong currency displayed',     'I see USD instead of EUR.',              1, 2, 1),
(4, 'Checkout freezes',             'The spinner keeps loading forever.',     1, 2, 1),
(5, 'Forgot password email invalid','The link in the email is broken.',       1, 2, 1);

-- 8. Article Types
INSERT INTO article_type (id, name) VALUES
(1,  'New Ticket'),
(2,  'Agent Change'),
(3,  'Information Change'),
(4,  'Development'),
(5,  'Additional Info Draft'),
(6,  'Additional Info'),
(7,  'Internal Note'),
(8,  'Public Note'),
(9,  'Answer Draft'),
(10, 'Answer'),
(11, 'Worklog');

-- 9. Articles (one per ticket)
INSERT INTO article (id, title, description, ticket_id, article_type_id, creator_id, created_at, modified_at)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Login page 404',                'I cannot access the login page.',       1, 1, 2, NOW(), NOW()),
(2, 'Cart item delete fails',        'Clicking the trash icon does nothing.', 2, 1, 2, NOW(), NOW()),
(3, 'Wrong currency displayed',      'I see USD instead of EUR.',             3, 1, 2, NOW(), NOW()),
(4, 'Checkout freezes',              'The spinner keeps loading forever.',    4, 1, 2, NOW(), NOW()),
(5, 'Forgot password email invalid', 'The link in the email is broken.',     5, 1, 2, NOW(), NOW());

-- 10. Ticket Field Values
INSERT INTO ticket_x_field_value (ticket_id, field_value_id) VALUES
-- Ticket 1: Chrome, Bug
(1, 1),
(1, 4),
-- Ticket 2: Firefox, Bug
(2, 2),
(2, 4),
-- Ticket 3: Chrome, Billing
(3, 1),
(3, 3),
-- Ticket 4: Chrome, Bug
(4, 1),
(4, 4),
-- Ticket 5: Firefox, Bug
(5, 2),
(5, 4);

-- 11. User Functions
INSERT INTO user_function (id, name, description) VALUES
(4,  'createTicket',       'Create a new ticket'),
(5,  'supplementTicket',   'Add additional information to an existing ticket'),
(6,  'ticketList',         'Access the ticket list tab'),
(7,  'ticketOverview',     'Access the ticket overview tab'),
(8,  'changeTicketFields', 'Modify ticket field values'),
(9,  'assignAgent',        'Assign an agent to a ticket'),
(10, 'addNote',            'Add a note to a ticket'),
(11, 'sendToDevelopment',  'Send ticket to development status'),
(12, 'answerTicket',       'Create answer for ticket'),
(13, 'addWorklog',         'Add a worklog entry to a ticket'),
(14, 'printTicket',        'Print a ticket'),
(15, 'autoAssignEnabled',  'Allow tickets to be auto-assigned to this user'),
(16, 'search',             'Access the search module'),
(17, 'projectAdmin',       'Full administrative access to project settings'),
(18, 'viewProject',        'View project details'),
(19, 'fieldValueAdmin',    'Administer field values'),
(20, 'templateAdmin',      'Administer answer templates'),
(21, 'userAdmin',          'Administer users'),
(22, 'myStatistics',       'View personal statistics on a project'),
(23, 'projectStatistics',  'View project-wide statistics on a project'),
(24, 'ticketRegisterReport', 'Create ticket register report on a project'),
(25, 'agentWorkloadReport', 'Create agent workload detail report on a project');

-- 12. User Functions on Project
-- Marko (user 1): Agent + all functions except createTicket and supplementTicket
INSERT INTO user_function_on_project (project_id, user_function_id, user_id) VALUES
(1, 6,  1),
(1, 7,  1),
(1, 8,  1),
(1, 9,  1),
(1, 10, 1),
(1, 11, 1),
(1, 12, 1),
(1, 13, 1),
(1, 14, 1),
(1, 15, 1),
(1, 16, 1),
(1, 17, 1),
(1, 18, 1),
(1, 19, 1),
(1, 20, 1),
(1, 21, 1),
(1, 22, 1),
(1, 23, 1),
(1, 24, 1),
(1, 25, 1),
-- Pero (user 2): Client + createTicket, supplementTicket, ticketList, ticketOverview, printTicket
(1, 4,  2),
(1, 5,  2),
(1, 6,  2),
(1, 7,  2),
(1, 14, 2),
(1, 22, 2),
(1, 24, 2);

-- 13. Email Templates
INSERT INTO email_template (id, name, subject, body) VALUES
(1, 'New Ticket',
    'Ticket {{ticketId}} has been created - {{ticketTitle}}',
    '<p>Dear {{authorName}},</p><p>Your ticket <b>#{{ticketId}} - {{ticketTitle}}</b> has been successfully created on project <b>{{projectName}}</b>.</p><p>Our team will review it shortly. You will receive a notification once there is an update.</p><p>You can view your ticket <a href="{{ticketUrl}}">here</a></p><p>Best regards,<br/>{{projectName}} Support</p>'),
(2, 'New Ticket Agent Notification',
    'New ticket created on {{projectName}} - {{ticketTitle}}',
    '<p>Greetings,</p><p>A new ticket <b>#{{ticketId}} - {{ticketTitle}}</b> has been created on project <b>{{projectName}}</b> by <b>{{authorName}}</b>.</p><p>You can view the ticket <a href="{{ticketUrl}}">here</a></p><p>Best regards,<br/>{{projectName}} Support</p>'),
(3, 'Supplement on Ticket',
    'Ticket {{ticketId}} - additional information received',
    '<p>Dear {{agentName}},</p><p>New additional information has been submitted on ticket <b>#{{ticketId}} - {{ticketTitle}}</b> by <b>{{authorName}}</b>.</p><p>Please review the supplement <a href="{{ticketUrl}}">here</a></p><p>Best regards,<br/>{{projectName}} Support</p>'),
(4, 'Received Answer for Ticket',
    'Ticket {{ticketId}} - you have received an answer',
    '<p>Dear {{authorName}},</p><p>An answer has been posted on your ticket <b>#{{ticketId}} - {{ticketTitle}}</b>.</p><p>You can review the response <a href="{{ticketUrl}}">here</a>. </p><p>Best regards,<br/>{{projectName}} Support</p>');

-- 120 tickets for list/pagination testing (ids 6–125)
INSERT INTO ticket (id, title, description, project_id, author_id, status_id)
OVERRIDING SYSTEM VALUE
SELECT
    5 + i,
    'Ticket ' || i,
    'Description ' || i,
    1,
    2,
    1
FROM generate_series(1, 120) AS i;
