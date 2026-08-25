ALTER TABLE media_attachments DROP CONSTRAINT IF EXISTS chk_media_size;
ALTER TABLE media_attachments
    ADD CONSTRAINT chk_media_size CHECK (file_size > 0 AND file_size <= 52428800);
