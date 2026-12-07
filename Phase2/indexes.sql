-- Index 1 : speeds "orders for restaurant X with status Y" (app: Search > Orders by restaurant + status)
CREATE INDEX idx_order_restaurant_status ON CustomerOrder (restaurantID, status);

-- Index 2 : speeds "all order lines for menu item X" (Report 5 best-sellers, per-item sales lookups).
-- The PK (orderID, lineNumber) cannot help because menuItemID is not its leading column.
CREATE INDEX idx_orderitem_menuitem ON OrderItem (menuItemID, restaurantID);

-- Index 3 : speeds Employee lookups by restaurant ("Employees of a restaurant")
CREATE INDEX idx_employee_restaurant ON Employee (restaurantID);

ANALYZE;