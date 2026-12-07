-- largedata.sql : bulk test data for the indexing experiments (Part E).
-- Run AFTER createTable.sql (and optionally sampledata.sql). IDs start at 1000+ so they never
-- collide with the sample data. Result: 50 restaurants, 1,000 employees, 1,500 menu items,
-- 150 order sources, 200,000 orders, 600,000 order items.
-- large data set is generated with AI.

INSERT INTO Restaurant
SELECT 1000 + r, 'Test Restaurant ' || r, r || ' Test Street, Riverside, CA'
FROM generate_series(1, 50) r;

INSERT INTO Employee
SELECT 100000 + r*100 + e, 'Employee ' || r || '-' || e, 'Cashier', 1000 + r
FROM generate_series(1, 50) r, generate_series(1, 20) e;

INSERT INTO MenuItem
SELECT 200000 + r*100 + m, 'Item ' || r || '-' || m, round((5 + random()*20)::numeric, 2), TRUE, 1000 + r
FROM generate_series(1, 50) r, generate_series(1, 30) m;

INSERT INTO OrderSource
SELECT 300000 + r*10 + s, 'Source ' || s, (ARRAY['Walk-In','Online','Third-Party'])[s], 1000 + r
FROM generate_series(1, 50) r, generate_series(1, 3) s;

-- 200,000 orders; ~2% Pending so a "Pending orders" search is selective
INSERT INTO CustomerOrder
SELECT 1000000 + n,
       1000 + (n % 50) + 1,
       100000 + ((n % 50) + 1)*100 + (n % 20) + 1,
       300000 + ((n % 50) + 1)*10 + (n % 3) + 1,
       time '08:00' + (n % 600) * interval '1 minute',
       time '08:00' + ((n % 600) + 20) * interval '1 minute',
       CASE WHEN n % 100 < 2 THEN 'Pending'
            WHEN n % 100 < 4 THEN 'Preparing'
            WHEN n % 100 < 6 THEN 'Ready'
            WHEN n % 100 < 8 THEN 'Canceled'
            ELSE 'Completed' END
FROM generate_series(1, 200000) n;

-- 3 lines per order, price copied from MenuItem
INSERT INTO OrderItem
SELECT o.customerOrderID, o.restaurantID, l, m.menuItemID, (o.customerOrderID % 4) + 1, m.price
FROM CustomerOrder o
CROSS JOIN generate_series(1, 3) l
JOIN MenuItem m
  ON m.restaurantID = o.restaurantID
 AND m.menuItemID = 200000 + (o.restaurantID - 1000)*100 + ((o.customerOrderID + l*7) % 30) + 1
WHERE o.customerOrderID >= 1000000;

ANALYZE;
