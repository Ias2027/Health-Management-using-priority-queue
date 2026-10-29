-- CareFlow assistant FAQ repository. Apply after V1__careflow_integrity.sql.
-- The application seeds records from the supplied JSON and leaves them unapproved
-- unless local demo approval is explicitly enabled.
CREATE TABLE IF NOT EXISTS assistant_faq (
    id VARCHAR(40) PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    question VARCHAR(1000) NOT NULL,
    answer TEXT NOT NULL,
    category VARCHAR(80) NOT NULL,
    keywords_json TEXT NOT NULL,
    source VARCHAR(300) NOT NULL,
    language VARCHAR(12) NOT NULL,
    approved BOOLEAN NOT NULL DEFAULT FALSE,
    demo_content BOOLEAN NOT NULL DEFAULT TRUE,
    approved_by VARCHAR(100) NULL,
    approved_at DATETIME NULL,
    INDEX idx_assistant_faq_approval_category (approved, category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;