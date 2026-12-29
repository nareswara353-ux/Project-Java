ALTER TABLE products ADD COLUMN search_vector tsvector;

UPDATE products SET search_vector = to_tsvector('simple', coalesce(name, ''));

CREATE INDEX idx_products_search_vector ON products USING GIN(search_vector);

CREATE TRIGGER trg_products_search_vector_update
BEFORE INSERT OR UPDATE ON products
FOR EACH ROW EXECUTE FUNCTION
tsvector_update_trigger(search_vector, 'pg_catalog.simple', name);
