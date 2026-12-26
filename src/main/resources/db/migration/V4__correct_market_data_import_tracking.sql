
ALTER TABLE market_data_import_files
    RENAME COLUMN records_inserted TO records_in_database;

ALTER TABLE market_data_import_files
    ADD COLUMN records_inserted BIGINT NOT NULL DEFAULT 0;
