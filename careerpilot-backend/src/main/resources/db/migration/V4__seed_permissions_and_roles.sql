-- CareerPilot Flyway Migration V4: Seed Role Permissions, Company Roles, and Skill Requirements

-- 1. Map Permissions to STUDENT Role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name IN (
    'PROFILE.READ',
    'PROFILE.UPDATE',
    'RESUME.READ',
    'RESUME.CREATE',
    'RESUME.ANALYZE',
    'SKILL_GAP.READ',
    'LEARNING_PLAN.READ',
    'INTERVIEW.START',
    'INTERVIEW.ANSWER',
    'INTERVIEW.EVALUATE',
    'PROGRESS.READ'
)
WHERE r.name = 'STUDENT'
ON CONFLICT DO NOTHING;

-- 2. Map Permissions to STAFF Role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name IN (
    'STUDENT.READ',
    'REPORT.READ',
    'COMPANY.CREATE'
)
WHERE r.name = 'STAFF'
ON CONFLICT DO NOTHING;

-- 3. Map Permissions to SUPER_ADMIN Role (full administrative & monitoring capabilities)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'SUPER_ADMIN'
ON CONFLICT DO NOTHING;

-- 4. Seed Initial Company Roles for Google, Amazon, Microsoft, TCS
INSERT INTO company_roles (company_id, name, description, status)
SELECT c.id, 'Software Development Engineer (SDE-1)', 'Entry-level full-stack/backend software engineering role.', 'ACTIVE'
FROM companies c
WHERE c.normalized_name IN ('google', 'amazon', 'microsoft');

INSERT INTO company_roles (company_id, name, description, status)
SELECT c.id, 'Systems Engineer (Digital)', 'Software and cloud application engineering role.', 'ACTIVE'
FROM companies c
WHERE c.normalized_name = 'tcs';

-- 5. Seed Initial Skill Requirements for Seeded Company Roles
INSERT INTO company_role_skill_requirements (company_role_id, skill_name, requirement_type, importance, source)
SELECT cr.id, req.skill_name, req.requirement_type, req.importance, 'CURATED_BASELINE'
FROM company_roles cr
JOIN companies c ON cr.company_id = c.id
CROSS JOIN (
    VALUES
        ('Data Structures & Algorithms', 'REQUIRED', 5),
        ('Java', 'REQUIRED', 4),
        ('SQL', 'REQUIRED', 4),
        ('System Design Basics', 'PREFERRED', 3),
        ('Git', 'REQUIRED', 3)
) AS req(skill_name, requirement_type, importance)
WHERE c.normalized_name IN ('google', 'amazon', 'microsoft');

INSERT INTO company_role_skill_requirements (company_role_id, skill_name, requirement_type, importance, source)
SELECT cr.id, req.skill_name, req.requirement_type, req.importance, 'CURATED_BASELINE'
FROM company_roles cr
JOIN companies c ON cr.company_id = c.id
CROSS JOIN (
    VALUES
        ('Java', 'REQUIRED', 4),
        ('SQL', 'REQUIRED', 4),
        ('Spring Boot', 'PREFERRED', 3),
        ('Problem Solving', 'REQUIRED', 4),
        ('Git', 'REQUIRED', 3)
) AS req(skill_name, requirement_type, importance)
WHERE c.normalized_name = 'tcs';
