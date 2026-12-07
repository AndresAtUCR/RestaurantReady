-- index_analysis.sql : run with  cs166_psql -p 31350 <yourDB> < index_analysis.sql
-- Copy the "Execution Time" lines into your report. Run it twice if you want to see cache effects.

DROP INDEX IF EXISTS idx_order_restaurant_status;
DROP INDEX IF EXISTS idx_orderitem_menuitem;
ANALYZE;

\echo '=== QUERY 1 BEFORE INDEX: Pending orders at restaurant 1007 ==='
EXPLAIN ANALYZE
SELECT customerOrderID, orderTime, status
FROM CustomerOrder WHERE restaurantID = 1007 AND status = 'Pending';

\echo '=== QUERY 2 BEFORE INDEX: sales of menu item 200701 at restaurant 1007 ==='
EXPLAIN ANALYZE
SELECT COUNT(*), SUM(quantity * price)
FROM OrderItem WHERE menuItemID = 200701 AND restaurantID = 1007;

CREATE INDEX idx_order_restaurant_status ON CustomerOrder (restaurantID, status);
CREATE INDEX idx_orderitem_menuitem ON OrderItem (menuItemID, restaurantID);
ANALYZE;

\echo '=== QUERY 1 AFTER INDEX ==='
EXPLAIN ANALYZE
SELECT customerOrderID, orderTime, status
FROM CustomerOrder WHERE restaurantID = 1007 AND status = 'Pending';

\echo '=== QUERY 2 AFTER INDEX ==='
EXPLAIN ANALYZE
SELECT COUNT(*), SUM(quantity * price)
FROM OrderItem WHERE menuItemID = 200701 AND restaurantID = 1007;

-- Demo: time a bulk insert with/without the indexes if you want a write-cost number.
