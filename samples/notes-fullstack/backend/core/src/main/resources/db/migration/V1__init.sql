CREATE TABLE users (
    user_id BIGSERIAL PRIMARY KEY,
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    nickname TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE refresh_tokens (
    refresh_token_id BIGSERIAL PRIMARY KEY,
    token_hash TEXT NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_refresh_tokens_user_id__user_id
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON UPDATE RESTRICT ON DELETE CASCADE
);

CREATE TABLE projects (
    project_id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL,
    project_name TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_projects_user_id__user_id
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON UPDATE RESTRICT ON DELETE CASCADE
);
CREATE INDEX idx_projects_user_id ON projects (user_id);

CREATE TABLE tags (
    tag_id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL,
    tag_name TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_tags_user_id__user_id
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON UPDATE RESTRICT ON DELETE CASCADE
);
CREATE INDEX idx_tags_user_id ON tags (user_id);

CREATE TABLE notes (
    note_id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL,
    project_id UUID NULL,
    title TEXT NOT NULL,
    content TEXT NOT NULL,
    is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    reminder TIMESTAMP NULL,
    note_color TEXT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_notes_user_id__user_id
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT fk_notes_project_id__project_id
        FOREIGN KEY (project_id) REFERENCES projects (project_id)
        ON UPDATE RESTRICT ON DELETE SET NULL
);
CREATE INDEX idx_notes_user_id_created_at ON notes (user_id, created_at);
CREATE INDEX idx_notes_user_id_is_deleted ON notes (user_id, is_deleted);
CREATE INDEX idx_notes_user_id_reminder ON notes (user_id, reminder);
CREATE INDEX idx_notes_project_id ON notes (project_id);

CREATE TABLE note_tags (
    note_id UUID NOT NULL,
    tag_id UUID NOT NULL,
    PRIMARY KEY (note_id, tag_id),
    CONSTRAINT fk_note_tags_note_id__note_id
        FOREIGN KEY (note_id) REFERENCES notes (note_id)
        ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT fk_note_tags_tag_id__tag_id
        FOREIGN KEY (tag_id) REFERENCES tags (tag_id)
        ON UPDATE RESTRICT ON DELETE CASCADE
);
CREATE INDEX idx_note_tags_tag_id ON note_tags (tag_id);

CREATE TABLE note_attachments (
    attachment_id UUID PRIMARY KEY,
    note_id UUID NOT NULL,
    user_id BIGINT NOT NULL,
    attachment_type TEXT NOT NULL,
    storage_key TEXT NOT NULL UNIQUE,
    original_file_name TEXT NOT NULL,
    mime_type TEXT NOT NULL,
    size_bytes BIGINT NOT NULL,
    duration_ms BIGINT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_note_attachments_note_id__note_id
        FOREIGN KEY (note_id) REFERENCES notes (note_id)
        ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT fk_note_attachments_user_id__user_id
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON UPDATE RESTRICT ON DELETE CASCADE
);
CREATE INDEX idx_note_attachments_note_id ON note_attachments (note_id);
CREATE INDEX idx_note_attachments_user_id ON note_attachments (user_id);
