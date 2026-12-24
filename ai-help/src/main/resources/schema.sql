CREATE TABLE IF NOT EXISTS knowledge_file (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(80) NOT NULL,
    extension VARCHAR(16) NOT NULL,
    uploaded_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_knowledge_file_name (file_name),
    UNIQUE KEY uk_knowledge_stored_name (stored_name),
    KEY idx_knowledge_uploaded_at (uploaded_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
