-- CareerPilot Flyway Migration V6: Resume Analysis AI Provenance & Structured Result

ALTER TABLE resume_analyses ADD COLUMN model_provider VARCHAR(50);
ALTER TABLE resume_analyses ADD COLUMN model_name VARCHAR(100);
ALTER TABLE resume_analyses ADD COLUMN prompt_version VARCHAR(50);
ALTER TABLE resume_analyses ADD COLUMN status VARCHAR(50) NOT NULL DEFAULT 'COMPLETED';
ALTER TABLE resume_analyses ADD COLUMN structured_result TEXT;
