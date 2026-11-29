ALTER TABLE categories ADD COLUMN name_key varchar(100);
UPDATE categories SET name_key=lower(trim(name));
ALTER TABLE categories ALTER COLUMN name_key SET NOT NULL;
CREATE UNIQUE INDEX uk_categories_name_key ON categories(name_key);
ALTER TABLE tags ADD COLUMN name_key varchar(60);
UPDATE tags SET name_key=lower(trim(name));
ALTER TABLE tags ALTER COLUMN name_key SET NOT NULL;
CREATE UNIQUE INDEX uk_tags_name_key ON tags(name_key);
