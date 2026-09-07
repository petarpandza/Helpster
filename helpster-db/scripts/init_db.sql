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
    auto_close_delay_hours INTEGER NOT NULL DEFAULT 24,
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

-- 1. Users (3 agents + 2 clients on Shoppy)
INSERT INTO "user" (id, email, username, first_name, last_name)
OVERRIDING SYSTEM VALUE VALUES
(-100000, 'system@helpster.com', 'system', 'Helpster', 'System'),
(1, 'marko@helpster.com',           'marko.marulic', 'Marko', 'Marulic'),
(2, 'pero@mail.com',                'pero.peric',    'Pero',  'Peric'),
(3, 'ana@helpster.com',             'ana.anic',      'Ana',   'Anic'),
(4, 'ivana@mail.com',               'ivana.ivic',    'Ivana', 'Ivic'),
(5, 'petar.pandza28@gmail.com',     'petar.pandza',  'Petar', 'Pandza');

-- 2. Project
INSERT INTO project (id, short_name, long_name, auto_close_delay_hours)
OVERRIDING SYSTEM VALUE VALUES
(1, 'SHOP', 'Shoppy Webshop', 24);

-- 3. Link Users to Project
INSERT INTO user_x_project (user_id, project_id) VALUES
(1, 1),
(2, 1),
(3, 1),
(4, 1),
(5, 1);

-- 4. Fields
INSERT INTO field (id, name, project_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Browser', 1),
(2, 'Category', 1);

-- 5. Field Values
INSERT INTO field_value (id, name, field_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 'Chrome',  1),
(2, 'Firefox', 1),
(3, 'Billing', 2),
(4, 'Bug',     2);

-- 6. Ticket Statuses
INSERT INTO ticket_status (id, name, icon) VALUES
(1, 'New Ticket',              'release_alert'),
(2, 'In Analysis',             'search'),
(3, 'In Development',          'handyman'),
(4, 'Additional Info Required', 'info'),
(5, 'Answered',                'question_answer'),
(6, 'Cancelled',               'cancel'),
(7, 'Closed',                  'check_circle');

-- 7. Article Types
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

-- 8. Tickets (20 realistic tickets over the last ~15 days)
-- status: 1 New, 2 Analysis, 3 Development, 4 Add.Info, 5 Answered, 6 Cancelled, 7 Closed
-- users: 1 Marko (agent), 2 Pero (client), 3 Ana (agent), 4 Ivana (client), 5 Petar (agent)
INSERT INTO ticket (
    id, title, description, project_id, author_id, agent_id,
    first_responder_id, first_response_date, answer_date,
    status_id, created_at, modified_at
)
OVERRIDING SYSTEM VALUE VALUES
-- Original 5 (enriched)
(1,  'Login page 404',
     'I cannot access the login page. Navigating to /login returns a blank 404 page.',
     1, 2, NULL, NULL, NULL, NULL, 1,
     NOW() - INTERVAL '2 hours', NOW() - INTERVAL '2 hours'),
(2,  'Cart item delete fails',
     'Clicking the trash icon on a cart line does nothing. The item stays in the cart.',
     1, 2, 1, 1, NOW() - INTERVAL '1 day' + INTERVAL '3 hours', NULL, 2,
     NOW() - INTERVAL '1 day', NOW() - INTERVAL '20 hours'),
(3,  'Wrong currency displayed',
     'Product prices show USD instead of EUR on the catalog and product detail pages.',
     1, 4, 3, 3, NOW() - INTERVAL '3 days' + INTERVAL '2 hours', NULL, 3,
     NOW() - INTERVAL '3 days', NOW() - INTERVAL '2 days'),
(4,  'Checkout freezes',
     'After confirming payment the spinner keeps loading forever and the order is not created.',
     1, 2, 1, 1, NOW() - INTERVAL '5 days' + INTERVAL '4 hours',
     NOW() - INTERVAL '4 days' + INTERVAL '2 hours', 2,
     NOW() - INTERVAL '5 days', NOW() - INTERVAL '4 days'),
(5,  'Forgot password email invalid',
     'The reset link in the forgot-password email opens an error page.',
     1, 4, 3, 3, NOW() - INTERVAL '7 days' + INTERVAL '1 hour',
     NOW() - INTERVAL '6 days', 5,
     NOW() - INTERVAL '7 days', NOW() - INTERVAL '6 days'),
-- 15 additional tickets
(6,  'Order confirmation email missing',
     'I placed order #A-88421 yesterday but never received a confirmation email.',
     1, 2, 1, 1, NOW() - INTERVAL '4 days' + INTERVAL '2 hours',
     NOW() - INTERVAL '3 days' + INTERVAL '2 hours', 7,
     NOW() - INTERVAL '4 days', NOW() - INTERVAL '3 days'),
(7,  'Search returns unrelated products',
     'Searching for "wireless mouse" also lists kitchen appliances and clothing.',
     1, 4, 3, 3, NOW() - INTERVAL '6 days' + INTERVAL '5 hours', NULL, 2,
     NOW() - INTERVAL '6 days', NOW() - INTERVAL '5 days'),
(8,  'Promo code rejected at checkout',
     'Valid promo code SPRING15 is rejected with "code expired" even though it should still be active.',
     1, 2, 1, 1, NOW() - INTERVAL '8 days' + INTERVAL '3 hours',
     NOW() - INTERVAL '7 days', 5,
     NOW() - INTERVAL '8 days', NOW() - INTERVAL '7 days'),
(9,  'Product images not loading on mobile',
     'On Android Chrome, product gallery images stay blank. Desktop works fine.',
     1, 4, 3, 3, NOW() - INTERVAL '9 days' + INTERVAL '2 hours', NULL, 3,
     NOW() - INTERVAL '9 days', NOW() - INTERVAL '8 days'),
(10, 'Duplicate charge on credit card',
     'I was charged twice for the same order #B-12009. Please refund the duplicate payment.',
     1, 2, 1, 1, NOW() - INTERVAL '10 days' + INTERVAL '1 hour',
     NOW() - INTERVAL '9 days' + INTERVAL '2 hours', 7,
     NOW() - INTERVAL '10 days', NOW() - INTERVAL '9 days'),
(11, 'Wishlist button does nothing',
     'Clicking the heart icon on a product page does not add the item to my wishlist.',
     1, 4, NULL, NULL, NULL, NULL, 1,
     NOW() - INTERVAL '30 minutes', NOW() - INTERVAL '30 minutes'),
(12, 'Account deletion request',
     'Please delete my Shoppy account and all associated personal data.',
     1, 2, 3, 3, NOW() - INTERVAL '11 days' + INTERVAL '4 hours',
     NOW() - INTERVAL '10 days' + INTERVAL '2 hours', 6,
     NOW() - INTERVAL '11 days', NOW() - INTERVAL '10 days'),
(13, 'VAT invoice PDF is empty',
     'Downloading the VAT invoice for order #C-33102 produces a blank PDF.',
     1, 4, 1, 1, NOW() - INTERVAL '12 days' + INTERVAL '2 hours', NULL, 2,
     NOW() - INTERVAL '12 days', NOW() - INTERVAL '11 days'),
(14, 'Newsletter unsubscribe link broken',
     'The unsubscribe link in the weekly newsletter returns HTTP 500.',
     1, 2, 3, 3, NOW() - INTERVAL '13 days' + INTERVAL '3 hours',
     NOW() - INTERVAL '12 days', 5,
     NOW() - INTERVAL '13 days', NOW() - INTERVAL '12 days'),
(15, 'Filter by size resets after page change',
     'When browsing shoes filtered by size 42, going to page 2 clears the size filter.',
     1, 4, 1, 1, NOW() - INTERVAL '14 days' + INTERVAL '5 hours', NULL, 3,
     NOW() - INTERVAL '14 days', NOW() - INTERVAL '13 days'),
(16, 'Slow product page load',
     'Product detail pages take 8–12 seconds to load during peak hours.',
     1, 2, 3, 3, NOW() - INTERVAL '15 days' + INTERVAL '2 hours',
     NOW() - INTERVAL '14 days' + INTERVAL '3 hours', 7,
     NOW() - INTERVAL '15 days', NOW() - INTERVAL '14 days'),
(17, 'Gift wrap option missing for books',
     'Gift wrap is available for clothing but not for books even though the FAQ says it should be.',
     1, 4, 1, 1, NOW() - INTERVAL '2 days' + INTERVAL '1 hour',
     NOW() - INTERVAL '1 day' + INTERVAL '2 hours', 4,
     NOW() - INTERVAL '2 days', NOW() - INTERVAL '1 day'),
(18, 'Return label QR code unreadable',
     'The QR code on the return shipping label cannot be scanned at the post office.',
     1, 2, 3, 3, NOW() - INTERVAL '6 days' + INTERVAL '6 hours', NULL, 2,
     NOW() - INTERVAL '6 days' + INTERVAL '4 hours', NOW() - INTERVAL '5 days'),
(19, 'Two-factor authentication SMS delay',
     'Login SMS codes arrive 5–10 minutes late, so the code often expires before I can use it.',
     1, 4, 1, 1, NOW() - INTERVAL '8 days' + INTERVAL '6 hours',
     NOW() - INTERVAL '7 days' + INTERVAL '2 hours', 5,
     NOW() - INTERVAL '8 days' + INTERVAL '2 hours', NOW() - INTERVAL '7 days'),
(20, 'Incorrect stock quantity shown',
     'Product "Ceramic Mug Blue" shows 12 in stock but checkout says item is unavailable.',
     1, 2, 3, 3, NOW() - INTERVAL '1 day' + INTERVAL '6 hours', NULL, 2,
     NOW() - INTERVAL '1 day' + INTERVAL '2 hours', NOW() - INTERVAL '18 hours');

-- 9. Articles (titles/descriptions match TicketService / WorklogService / frontend)
INSERT INTO article (id, title, description, ticket_id, article_type_id, creator_id, created_at, modified_at)
OVERRIDING SYSTEM VALUE VALUES
-- Ticket 1 (New)
(1,  'Login page 404',
     'I cannot access the login page. Navigating to /login returns a blank 404 page.',
     1, 1, 2, NOW() - INTERVAL '2 hours', NOW() - INTERVAL '2 hours'),
-- Ticket 2 (Analysis + internal note + worklog)
(2,  'Cart item delete fails',
     'Clicking the trash icon on a cart line does nothing. The item stays in the cart.',
     2, 1, 2, NOW() - INTERVAL '1 day', NOW() - INTERVAL '1 day'),
(3,  'Agent Change',
     'Agent assigned: marko_marulic',
     2, 2, 1, NOW() - INTERVAL '1 day' + INTERVAL '3 hours', NOW() - INTERVAL '1 day' + INTERVAL '3 hours'),
(4,  'Internal note',
     'Confirmed on staging with Firefox 128. DELETE /api/cart/items/{id} returns 204 but UI does not refresh.',
     2, 7, 1, NOW() - INTERVAL '22 hours', NOW() - INTERVAL '22 hours'),
(5,  'Worklog added: 45 min',
     E'Added 45 minutes.\n\nInvestigated cart delete API and frontend handler.',
     2, 11, 1, NOW() - INTERVAL '20 hours', NOW() - INTERVAL '20 hours'),
-- Ticket 3 (Development)
(6,  'Wrong currency displayed',
     'Product prices show USD instead of EUR on the catalog and product detail pages.',
     3, 1, 4, NOW() - INTERVAL '3 days', NOW() - INTERVAL '3 days'),
(7,  'Agent Change',
     'Agent assigned: ana_anic',
     3, 2, 3, NOW() - INTERVAL '3 days' + INTERVAL '2 hours', NOW() - INTERVAL '3 days' + INTERVAL '2 hours'),
(8,  'Development',
     E'Ticket sent to development.\n\nLocale resolution ignores Accept-Language and always falls back to en-US. Fix required in pricing service.',
     3, 4, 3, NOW() - INTERVAL '2 days' + INTERVAL '4 hours', NOW() - INTERVAL '2 days' + INTERVAL '4 hours'),
(9,  'Worklog added: 90 min',
     E'Added 90 minutes.\n\nTraced currency fallback and prepared fix branch.',
     3, 11, 3, NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days'),
-- Ticket 4 (was Additional Info Required → client supplemented → In Analysis)
(10, 'Checkout freezes',
     'After confirming payment the spinner keeps loading forever and the order is not created.',
     4, 1, 2, NOW() - INTERVAL '5 days', NOW() - INTERVAL '5 days'),
(11, 'Agent Change',
     'Agent assigned: marko_marulic',
     4, 2, 1, NOW() - INTERVAL '5 days' + INTERVAL '4 hours', NOW() - INTERVAL '5 days' + INTERVAL '4 hours'),
(12, 'Answer draft',
     'Please provide the exact payment method used and whether the amount was reserved on your card.',
     4, 10, 1, NOW() - INTERVAL '4 days' + INTERVAL '2 hours', NOW() - INTERVAL '4 days' + INTERVAL '2 hours'),
(13, 'Additional info draft',
     'I paid with Visa ending 4242. The bank shows a pending authorization of 89.90 EUR.',
     4, 6, 2, NOW() - INTERVAL '4 days', NOW() - INTERVAL '4 days'),
(14, 'Worklog added: 30 min',
     E'Added 30 minutes.\n\nChecked payment gateway callbacks for order session.',
     4, 11, 1, NOW() - INTERVAL '4 days' + INTERVAL '1 hour', NOW() - INTERVAL '4 days' + INTERVAL '1 hour'),
-- Ticket 5 (Answered)
(15, 'Forgot password email invalid',
     'The reset link in the forgot-password email opens an error page.',
     5, 1, 4, NOW() - INTERVAL '7 days', NOW() - INTERVAL '7 days'),
(16, 'Agent Change',
     'Agent assigned: ana_anic',
     5, 2, 3, NOW() - INTERVAL '7 days' + INTERVAL '1 hour', NOW() - INTERVAL '7 days' + INTERVAL '1 hour'),
(17, 'Internal note',
     'Reset tokens were signed with a 15-minute TTL but email template used an older base URL.',
     5, 7, 3, NOW() - INTERVAL '6 days' + INTERVAL '4 hours', NOW() - INTERVAL '6 days' + INTERVAL '4 hours'),
(18, 'Answer draft',
     'The reset link base URL was incorrect after the last deployment. It has been corrected and verified. Please request a new reset email.',
     5, 10, 3, NOW() - INTERVAL '6 days', NOW() - INTERVAL '6 days'),
(19, 'Worklog added: 60 min',
     E'Added 60 minutes.\n\nFixed reset URL and verified end-to-end flow.',
     5, 11, 3, NOW() - INTERVAL '6 days' + INTERVAL '30 minutes', NOW() - INTERVAL '6 days' + INTERVAL '30 minutes'),
-- Ticket 6 (Answered then auto-closed)
(20, 'Order confirmation email missing',
     'I placed order #A-88421 yesterday but never received a confirmation email.',
     6, 1, 2, NOW() - INTERVAL '4 days', NOW() - INTERVAL '4 days'),
(21, 'Agent Change',
     'Agent assigned: marko_marulic',
     6, 2, 1, NOW() - INTERVAL '4 days' + INTERVAL '2 hours', NOW() - INTERVAL '4 days' + INTERVAL '2 hours'),
(22, 'Answer draft',
     'Order #A-88421 confirmation was stuck in the mail queue. We resent it to your address and confirmed delivery.',
     6, 10, 1, NOW() - INTERVAL '3 days' + INTERVAL '2 hours', NOW() - INTERVAL '3 days' + INTERVAL '2 hours'),
(23, 'Worklog added: 25 min',
     E'Added 25 minutes.\n\nCleared stuck mail job and resent confirmation.',
     6, 11, 1, NOW() - INTERVAL '3 days' + INTERVAL '1 hour', NOW() - INTERVAL '3 days' + INTERVAL '1 hour'),
(24, 'Information change',
     'Status: Answered → Closed',
     6, 3, -100000, NOW() - INTERVAL '3 days', NOW() - INTERVAL '3 days'),
-- Ticket 7 (Analysis)
(25, 'Search returns unrelated products',
     'Searching for "wireless mouse" also lists kitchen appliances and clothing.',
     7, 1, 4, NOW() - INTERVAL '6 days', NOW() - INTERVAL '6 days'),
(26, 'Agent Change',
     'Agent assigned: ana_anic',
     7, 2, 3, NOW() - INTERVAL '6 days' + INTERVAL '5 hours', NOW() - INTERVAL '6 days' + INTERVAL '5 hours'),
(27, 'Internal note',
     'Synonym expansion is too aggressive for short queries. Checking search analyzer config.',
     7, 7, 3, NOW() - INTERVAL '5 days' + INTERVAL '3 hours', NOW() - INTERVAL '5 days' + INTERVAL '3 hours'),
(28, 'Worklog added: 75 min',
     E'Added 75 minutes.\n\nCompared production vs staging search analyzers.',
     7, 11, 3, NOW() - INTERVAL '5 days', NOW() - INTERVAL '5 days'),
-- Ticket 8 (Answered)
(29, 'Promo code rejected at checkout',
     'Valid promo code SPRING15 is rejected with "code expired" even though it should still be active.',
     8, 1, 2, NOW() - INTERVAL '8 days', NOW() - INTERVAL '8 days'),
(30, 'Agent Change',
     'Agent assigned: marko_marulic',
     8, 2, 1, NOW() - INTERVAL '8 days' + INTERVAL '3 hours', NOW() - INTERVAL '8 days' + INTERVAL '3 hours'),
(31, 'Answer draft',
     'SPRING15 had an incorrect end date (timezone UTC vs Europe/Zagreb). Validity has been extended through the end of the campaign. Please try again.',
     8, 10, 1, NOW() - INTERVAL '7 days', NOW() - INTERVAL '7 days'),
(32, 'Worklog added: 40 min',
     E'Added 40 minutes.\n\nFixed promo validity timezone handling.',
     8, 11, 1, NOW() - INTERVAL '7 days' + INTERVAL '1 hour', NOW() - INTERVAL '7 days' + INTERVAL '1 hour'),
-- Ticket 9 (Development)
(33, 'Product images not loading on mobile',
     'On Android Chrome, product gallery images stay blank. Desktop works fine.',
     9, 1, 4, NOW() - INTERVAL '9 days', NOW() - INTERVAL '9 days'),
(34, 'Agent Change',
     'Agent assigned: ana_anic',
     9, 2, 3, NOW() - INTERVAL '9 days' + INTERVAL '2 hours', NOW() - INTERVAL '9 days' + INTERVAL '2 hours'),
(35, 'Development',
     E'Ticket sent to development.\n\nLazy-load observer fails on Android when images use data-src. Patch in CDN image component.',
     9, 4, 3, NOW() - INTERVAL '8 days' + INTERVAL '4 hours', NOW() - INTERVAL '8 days' + INTERVAL '4 hours'),
(36, 'Public note',
     'We reproduced the issue on Android Chrome and are preparing a fix for the next release.',
     9, 8, 3, NOW() - INTERVAL '8 days', NOW() - INTERVAL '8 days'),
(37, 'Worklog added: 120 min',
     E'Added 120 minutes.\n\nDebugged mobile gallery and drafted patch.',
     9, 11, 3, NOW() - INTERVAL '8 days' + INTERVAL '1 hour', NOW() - INTERVAL '8 days' + INTERVAL '1 hour'),
-- Ticket 10 (Answered then auto-closed)
(38, 'Duplicate charge on credit card',
     'I was charged twice for the same order #B-12009. Please refund the duplicate payment.',
     10, 1, 2, NOW() - INTERVAL '10 days', NOW() - INTERVAL '10 days'),
(39, 'Agent Change',
     'Agent assigned: marko_marulic',
     10, 2, 1, NOW() - INTERVAL '10 days' + INTERVAL '1 hour', NOW() - INTERVAL '10 days' + INTERVAL '1 hour'),
(40, 'Answer draft',
     'Duplicate authorization for order #B-12009 has been refunded. Funds should appear within 3–5 business days.',
     10, 10, 1, NOW() - INTERVAL '9 days' + INTERVAL '2 hours', NOW() - INTERVAL '9 days' + INTERVAL '2 hours'),
(41, 'Worklog added: 55 min',
     E'Added 55 minutes.\n\nVerified payment logs and issued refund.',
     10, 11, 1, NOW() - INTERVAL '9 days' + INTERVAL '1 hour', NOW() - INTERVAL '9 days' + INTERVAL '1 hour'),
(42, 'Information change',
     'Status: Answered → Closed',
     10, 3, -100000, NOW() - INTERVAL '9 days', NOW() - INTERVAL '9 days'),
-- Ticket 11 (New)
(43, 'Wishlist button does nothing',
     'Clicking the heart icon on a product page does not add the item to my wishlist.',
     11, 1, 4, NOW() - INTERVAL '30 minutes', NOW() - INTERVAL '30 minutes'),
-- Ticket 12 (Cancelled via answer)
(44, 'Account deletion request',
     'Please delete my Shoppy account and all associated personal data.',
     12, 1, 2, NOW() - INTERVAL '11 days', NOW() - INTERVAL '11 days'),
(45, 'Agent Change',
     'Agent assigned: ana_anic',
     12, 2, 3, NOW() - INTERVAL '11 days' + INTERVAL '4 hours', NOW() - INTERVAL '11 days' + INTERVAL '4 hours'),
(46, 'Answer draft',
     'Customer confirmed they no longer want the account deleted after reviewing order history retention. Ticket cancelled.',
     12, 10, 3, NOW() - INTERVAL '10 days' + INTERVAL '2 hours', NOW() - INTERVAL '10 days' + INTERVAL '2 hours'),
-- Ticket 13 (Analysis)
(47, 'VAT invoice PDF is empty',
     'Downloading the VAT invoice for order #C-33102 produces a blank PDF.',
     13, 1, 4, NOW() - INTERVAL '12 days', NOW() - INTERVAL '12 days'),
(48, 'Agent Change',
     'Agent assigned: marko_marulic',
     13, 2, 1, NOW() - INTERVAL '12 days' + INTERVAL '2 hours', NOW() - INTERVAL '12 days' + INTERVAL '2 hours'),
(49, 'Internal note',
     'Invoice template fails when company VAT ID is missing on the order snapshot.',
     13, 7, 1, NOW() - INTERVAL '11 days' + INTERVAL '3 hours', NOW() - INTERVAL '11 days' + INTERVAL '3 hours'),
(50, 'Worklog added: 50 min',
     E'Added 50 minutes.\n\nIsolated empty PDF root cause in invoice renderer.',
     13, 11, 1, NOW() - INTERVAL '11 days', NOW() - INTERVAL '11 days'),
-- Ticket 14 (Answered)
(51, 'Newsletter unsubscribe link broken',
     'The unsubscribe link in the weekly newsletter returns HTTP 500.',
     14, 1, 2, NOW() - INTERVAL '13 days', NOW() - INTERVAL '13 days'),
(52, 'Agent Change',
     'Agent assigned: ana_anic',
     14, 2, 3, NOW() - INTERVAL '13 days' + INTERVAL '3 hours', NOW() - INTERVAL '13 days' + INTERVAL '3 hours'),
(53, 'Answer draft',
     'The unsubscribe endpoint failed on expired signed tokens. Links are regenerated correctly now. You can use the latest newsletter link.',
     14, 10, 3, NOW() - INTERVAL '12 days', NOW() - INTERVAL '12 days'),
(54, 'Worklog added: 35 min',
     E'Added 35 minutes.\n\nFixed unsubscribe token validation.',
     14, 11, 3, NOW() - INTERVAL '12 days' + INTERVAL '1 hour', NOW() - INTERVAL '12 days' + INTERVAL '1 hour'),
-- Ticket 15 (Development)
(55, 'Filter by size resets after page change',
     'When browsing shoes filtered by size 42, going to page 2 clears the size filter.',
     15, 1, 4, NOW() - INTERVAL '14 days', NOW() - INTERVAL '14 days'),
(56, 'Agent Change',
     'Agent assigned: marko_marulic',
     15, 2, 1, NOW() - INTERVAL '14 days' + INTERVAL '5 hours', NOW() - INTERVAL '14 days' + INTERVAL '5 hours'),
(57, 'Development',
     E'Ticket sent to development.\n\nPagination drops query params for multi-select filters. Fix in catalog listing router.',
     15, 4, 1, NOW() - INTERVAL '13 days' + INTERVAL '2 hours', NOW() - INTERVAL '13 days' + INTERVAL '2 hours'),
(58, 'Worklog added: 80 min',
     E'Added 80 minutes.\n\nReproduced filter reset and prepared router fix.',
     15, 11, 1, NOW() - INTERVAL '13 days', NOW() - INTERVAL '13 days'),
-- Ticket 16 (Answered then auto-closed)
(59, 'Slow product page load',
     'Product detail pages take 8–12 seconds to load during peak hours.',
     16, 1, 2, NOW() - INTERVAL '15 days', NOW() - INTERVAL '15 days'),
(60, 'Agent Change',
     'Agent assigned: ana_anic',
     16, 2, 3, NOW() - INTERVAL '15 days' + INTERVAL '2 hours', NOW() - INTERVAL '15 days' + INTERVAL '2 hours'),
(61, 'Answer draft',
     'We added CDN caching for product media and optimized related-products queries. Median load time is now under 2 seconds.',
     16, 10, 3, NOW() - INTERVAL '14 days' + INTERVAL '3 hours', NOW() - INTERVAL '14 days' + INTERVAL '3 hours'),
(62, 'Worklog added: 150 min',
     E'Added 150 minutes.\n\nProfiled product page and rolled out cache improvements.',
     16, 11, 3, NOW() - INTERVAL '14 days' + INTERVAL '1 hour', NOW() - INTERVAL '14 days' + INTERVAL '1 hour'),
(63, 'Worklog added: 45 min',
     E'Added 45 minutes.\n\nPost-deploy verification on staging and production.',
     16, 11, 3, NOW() - INTERVAL '14 days' + INTERVAL '4 hours', NOW() - INTERVAL '14 days' + INTERVAL '4 hours'),
(64, 'Information change',
     'Status: Answered → Closed',
     16, 3, -100000, NOW() - INTERVAL '14 days', NOW() - INTERVAL '14 days'),
-- Ticket 17 (Additional Info Required via answer)
(65, 'Gift wrap option missing for books',
     'Gift wrap is available for clothing but not for books even though the FAQ says it should be.',
     17, 1, 4, NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days'),
(66, 'Agent Change',
     'Agent assigned: marko_marulic',
     17, 2, 1, NOW() - INTERVAL '2 days' + INTERVAL '1 hour', NOW() - INTERVAL '2 days' + INTERVAL '1 hour'),
(67, 'Answer draft',
     'Can you confirm whether this is for physical books only, or also e-books?',
     17, 10, 1, NOW() - INTERVAL '1 day' + INTERVAL '2 hours', NOW() - INTERVAL '1 day' + INTERVAL '2 hours'),
-- Ticket 18 (Analysis)
(68, 'Return label QR code unreadable',
     'The QR code on the return shipping label cannot be scanned at the post office.',
     18, 1, 2, NOW() - INTERVAL '6 days' + INTERVAL '4 hours', NOW() - INTERVAL '6 days' + INTERVAL '4 hours'),
(69, 'Agent Change',
     'Agent assigned: ana_anic',
     18, 2, 3, NOW() - INTERVAL '6 days' + INTERVAL '6 hours', NOW() - INTERVAL '6 days' + INTERVAL '6 hours'),
(70, 'Internal note',
     'PDF renderer compresses QR modules too aggressively. Checking DPI settings.',
     18, 7, 3, NOW() - INTERVAL '5 days' + INTERVAL '2 hours', NOW() - INTERVAL '5 days' + INTERVAL '2 hours'),
(71, 'Worklog added: 65 min',
     E'Added 65 minutes.\n\nCompared label PDFs across printer settings.',
     18, 11, 3, NOW() - INTERVAL '5 days', NOW() - INTERVAL '5 days'),
-- Ticket 19 (Answered)
(72, 'Two-factor authentication SMS delay',
     'Login SMS codes arrive 5–10 minutes late, so the code often expires before I can use it.',
     19, 1, 4, NOW() - INTERVAL '8 days' + INTERVAL '2 hours', NOW() - INTERVAL '8 days' + INTERVAL '2 hours'),
(73, 'Agent Change',
     'Agent assigned: marko_marulic',
     19, 2, 1, NOW() - INTERVAL '8 days' + INTERVAL '6 hours', NOW() - INTERVAL '8 days' + INTERVAL '6 hours'),
(74, 'Answer draft',
     'We switched SMS routing to a lower-latency provider for Croatia. Codes should arrive within about 30 seconds now.',
     19, 10, 1, NOW() - INTERVAL '7 days' + INTERVAL '2 hours', NOW() - INTERVAL '7 days' + INTERVAL '2 hours'),
(75, 'Worklog added: 70 min',
     E'Added 70 minutes.\n\nCoordinated SMS provider change and verified delivery times.',
     19, 11, 1, NOW() - INTERVAL '7 days', NOW() - INTERVAL '7 days'),
-- Ticket 20 (Analysis)
(76, 'Incorrect stock quantity shown',
     'Product "Ceramic Mug Blue" shows 12 in stock but checkout says item is unavailable.',
     20, 1, 2, NOW() - INTERVAL '1 day' + INTERVAL '2 hours', NOW() - INTERVAL '1 day' + INTERVAL '2 hours'),
(77, 'Agent Change',
     'Agent assigned: ana_anic',
     20, 2, 3, NOW() - INTERVAL '1 day' + INTERVAL '6 hours', NOW() - INTERVAL '1 day' + INTERVAL '6 hours'),
(78, 'Internal note',
     'Catalog stock count is cached for 30 minutes while reservation service is real-time. Aligning TTLs.',
     20, 7, 3, NOW() - INTERVAL '20 hours', NOW() - INTERVAL '20 hours'),
(79, 'Worklog added: 40 min',
     E'Added 40 minutes.\n\nCompared catalog cache vs reservation inventory.',
     20, 11, 3, NOW() - INTERVAL '18 hours', NOW() - INTERVAL '18 hours');

-- 10. Worklogs (paired with worklog articles above)
INSERT INTO worklog (id, minutes, ticket_id, user_id, created_at, modified_at)
OVERRIDING SYSTEM VALUE VALUES
(1,  45,  2,  1, NOW() - INTERVAL '20 hours', NOW() - INTERVAL '20 hours'),
(2,  90,  3,  3, NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days'),
(3,  30,  4,  1, NOW() - INTERVAL '4 days' + INTERVAL '1 hour', NOW() - INTERVAL '4 days' + INTERVAL '1 hour'),
(4,  60,  5,  3, NOW() - INTERVAL '6 days' + INTERVAL '30 minutes', NOW() - INTERVAL '6 days' + INTERVAL '30 minutes'),
(5,  25,  6,  1, NOW() - INTERVAL '3 days' + INTERVAL '1 hour', NOW() - INTERVAL '3 days' + INTERVAL '1 hour'),
(6,  75,  7,  3, NOW() - INTERVAL '5 days', NOW() - INTERVAL '5 days'),
(7,  40,  8,  1, NOW() - INTERVAL '7 days' + INTERVAL '1 hour', NOW() - INTERVAL '7 days' + INTERVAL '1 hour'),
(8, 120,  9,  3, NOW() - INTERVAL '8 days' + INTERVAL '1 hour', NOW() - INTERVAL '8 days' + INTERVAL '1 hour'),
(9,  55, 10,  1, NOW() - INTERVAL '9 days' + INTERVAL '1 hour', NOW() - INTERVAL '9 days' + INTERVAL '1 hour'),
(10, 50, 13,  1, NOW() - INTERVAL '11 days', NOW() - INTERVAL '11 days'),
(11, 35, 14,  3, NOW() - INTERVAL '12 days' + INTERVAL '1 hour', NOW() - INTERVAL '12 days' + INTERVAL '1 hour'),
(12, 80, 15,  1, NOW() - INTERVAL '13 days', NOW() - INTERVAL '13 days'),
(13, 150, 16, 3, NOW() - INTERVAL '14 days' + INTERVAL '1 hour', NOW() - INTERVAL '14 days' + INTERVAL '1 hour'),
(14, 45, 16,  3, NOW() - INTERVAL '14 days' + INTERVAL '4 hours', NOW() - INTERVAL '14 days' + INTERVAL '4 hours'),
(15, 65, 18,  3, NOW() - INTERVAL '5 days', NOW() - INTERVAL '5 days'),
(16, 70, 19,  1, NOW() - INTERVAL '7 days', NOW() - INTERVAL '7 days'),
(17, 40, 20,  3, NOW() - INTERVAL '18 hours', NOW() - INTERVAL '18 hours');

-- 11. Ticket Field Values
INSERT INTO ticket_x_field_value (ticket_id, field_value_id) VALUES
(1,  1), (1,  4),  -- Chrome, Bug
(2,  2), (2,  4),  -- Firefox, Bug
(3,  1), (3,  3),  -- Chrome, Billing
(4,  1), (4,  4),  -- Chrome, Bug
(5,  2), (5,  4),  -- Firefox, Bug
(6,  1), (6,  3),  -- Chrome, Billing
(7,  1), (7,  4),  -- Chrome, Bug
(8,  2), (8,  3),  -- Firefox, Billing
(9,  1), (9,  4),  -- Chrome, Bug
(10, 1), (10, 3),  -- Chrome, Billing
(11, 2), (11, 4),  -- Firefox, Bug
(12, 1), (12, 3),  -- Chrome, Billing
(13, 1), (13, 3),  -- Chrome, Billing
(14, 2), (14, 4),  -- Firefox, Bug
(15, 1), (15, 4),  -- Chrome, Bug
(16, 1), (16, 4),  -- Chrome, Bug
(17, 2), (17, 4),  -- Firefox, Bug
(18, 1), (18, 4),  -- Chrome, Bug
(19, 2), (19, 4),  -- Firefox, Bug
(20, 1), (20, 4);  -- Chrome, Bug

-- 12. User Functions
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

-- 13. User Functions on Project
-- Agents Marko (1), Ana (3) and Petar (5): all agent functions
INSERT INTO user_function_on_project (project_id, user_function_id, user_id) VALUES
(1, 6,  1), (1, 7,  1), (1, 8,  1), (1, 9,  1), (1, 10, 1),
(1, 11, 1), (1, 12, 1), (1, 13, 1), (1, 14, 1), (1, 15, 1),
(1, 16, 1), (1, 17, 1), (1, 18, 1), (1, 19, 1), (1, 20, 1),
(1, 21, 1), (1, 22, 1), (1, 23, 1), (1, 24, 1), (1, 25, 1),
(1, 6,  3), (1, 7,  3), (1, 8,  3), (1, 9,  3), (1, 10, 3),
(1, 11, 3), (1, 12, 3), (1, 13, 3), (1, 14, 3), (1, 15, 3),
(1, 16, 3), (1, 17, 3), (1, 18, 3), (1, 19, 3), (1, 20, 3),
(1, 21, 3), (1, 22, 3), (1, 23, 3), (1, 24, 3), (1, 25, 3),
(1, 6,  5), (1, 7,  5), (1, 8,  5), (1, 9,  5), (1, 10, 5),
(1, 11, 5), (1, 12, 5), (1, 13, 5), (1, 14, 5), (1, 15, 5),
(1, 16, 5), (1, 17, 5), (1, 18, 5), (1, 19, 5), (1, 20, 5),
(1, 21, 5), (1, 22, 5), (1, 23, 5), (1, 24, 5), (1, 25, 5),
-- Clients Pero (2) and Ivana (4)
(1, 4,  2), (1, 5,  2), (1, 6,  2), (1, 7,  2), (1, 14, 2),
(1, 22, 2), (1, 24, 2),
(1, 4,  4), (1, 5,  4), (1, 6,  4), (1, 7,  4), (1, 14, 4),
(1, 22, 4), (1, 24, 4);

-- 14. Email Templates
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
