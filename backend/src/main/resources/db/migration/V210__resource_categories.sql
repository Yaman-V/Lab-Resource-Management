-- Categories are labels the system admin manages. They are separate from the four resource types, which are fixed in the code.
CREATE TABLE resource_categories (
  id   BIGSERIAL PRIMARY KEY,
  name VARCHAR(120) NOT NULL
);
CREATE UNIQUE INDEX uq_resource_categories_name ON resource_categories (lower(name));

ALTER TABLE resources ADD COLUMN category_id BIGINT REFERENCES resource_categories(id);
CREATE INDEX idx_resources_category ON resources (category_id);
