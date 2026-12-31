CREATE TABLE roles (
    name text PRIMARY KEY
);

CREATE TABLE permissions (
    name text PRIMARY KEY
);

CREATE TABLE user_roles (
    user_id uuid REFERENCES users(id) ON DELETE CASCADE,
    role_name text REFERENCES roles(name),
    PRIMARY KEY (user_id, role_name)
);

CREATE TABLE role_permissions (
    role_name text REFERENCES roles(name),
    permission_name text REFERENCES permissions(name),
    PRIMARY KEY (role_name, permission_name)
);

INSERT INTO roles (name) VALUES ('USER'), ('COLLABORATOR'), ('AGENT'), ('ADMIN');

-- PLA-57: grant only the permissions specified for personal trips.
INSERT INTO permissions (name) VALUES ('TRIP_READ'), ('TRIP_WRITE_OWN');
INSERT INTO role_permissions (role_name, permission_name)
VALUES ('USER', 'TRIP_READ'), ('USER', 'TRIP_WRITE_OWN');

INSERT INTO user_roles (user_id, role_name)
SELECT id, 'USER' FROM users;
