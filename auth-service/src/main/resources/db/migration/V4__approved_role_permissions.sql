INSERT INTO permissions (name)
VALUES ('ACTIVITY_CREATE'), ('ACTIVITY_UPDATE'), ('USER_MANAGE'), ('ROLE_ASSIGN');

INSERT INTO role_permissions (role_name, permission_name)
VALUES ('COLLABORATOR', 'TRIP_READ'),
       ('COLLABORATOR', 'ACTIVITY_CREATE'),
       ('COLLABORATOR', 'ACTIVITY_UPDATE'),
       ('ADMIN', 'USER_MANAGE'),
       ('ADMIN', 'ROLE_ASSIGN');
