-- 1. RESTAURANTS
INSERT INTO Restaurant VALUES
(1, 'Burger Barn', '123 Main Street, Los Angeles, CA'),
(2, 'Pizza Palace', '456 Sunset Boulevard, Los Angeles, CA'),
(3, 'Taco Town', '789 Valley Road, Los Angeles, CA');


-- 2. EMPLOYEES
INSERT INTO Employee VALUES
(101, 'John Smith', 'Manager', 1),
(102, 'Sarah Johnson', 'Cashier', 1),
(103, 'Michael Brown', 'Kitchen Staff', 1),
(201, 'Emily Davis', 'Manager', 2),
(202, 'James Wilson', 'Cashier', 2),
(301, 'Jessica Miller', 'Manager', 3),
(302, 'David Garcia', 'Cashier', 3),
(303, 'Ashley Martinez', 'Kitchen Staff', 3);


-- 3. MENU ITEMS
INSERT INTO MenuItem VALUES
-- Burger Barn
(1001, 'Classic Burger', 9.99, TRUE, 1),
(1002, 'Cheeseburger', 11.49, TRUE, 1),
(1003, 'French Fries', 3.99, TRUE, 1),
(1004, 'Chocolate Shake', 5.49, TRUE, 1),
(1005, 'Chicken Sandwich', 10.99, FALSE, 1),

-- Pizza Palace
(2001, 'Pepperoni Pizza', 15.99, TRUE, 2),
(2002, 'Cheese Pizza', 13.99, TRUE, 2),
(2003, 'Garlic Bread', 5.99, TRUE, 2),
(2004, 'Chicken Wings', 9.99, TRUE, 2),

-- Taco Town
(3001, 'Beef Taco', 3.49, TRUE, 3),
(3002, 'Chicken Burrito', 9.49, TRUE, 3),
(3003, 'Nachos', 7.99, TRUE, 3),
(3004, 'Quesadilla', 8.99, TRUE, 3),
(3005, 'Churros', 4.49, FALSE, 3);


-- 4. ORDER SOURCES
INSERT INTO OrderSource VALUES
(1, 'In-Store', 'Walk-In', 1),
(2, 'DoorDash', 'Third-Party', 1),
(3, 'Website', 'Online', 1),
(4, 'In-Store', 'Walk-In', 2),
(5, 'Uber Eats', 'Third-Party', 2),
(6, 'Website', 'Online', 2),
(7, 'In-Store', 'Walk-In', 3),
(8, 'DoorDash', 'Third-Party', 3),
(9, 'Website', 'Online', 3);


-- 5. CUSTOMER ORDERS
INSERT INTO CustomerOrder VALUES
(10001, 1, 101, 1, '11:00:00', '11:20:00', 'Completed'),
(10002, 1, 102, 2, '11:15:00', '11:35:00', 'Preparing'),
(10003, 1, 102, 3, '11:30:00', '11:50:00', 'Ready'),
(10004, 1, 101, 2, '12:00:00', '12:20:00', 'Canceled'),
(10005, 1, 103, 1, '12:15:00', '12:35:00', 'Completed'),

(20001, 2, 201, 4, '11:10:00', '11:40:00', 'Completed'),
(20002, 2, 202, 5, '11:25:00', '11:55:00', 'Preparing'),
(20003, 2, 202, 6, '12:00:00', '12:30:00', 'Pending'),
(20004, 2, 201, 5, '12:20:00', '12:50:00', 'Canceled'),

(30001, 3, 301, 7, '11:05:00', '11:25:00', 'Completed'),
(30002, 3, 302, 8, '11:30:00', '11:50:00', 'Preparing'),
(30003, 3, 303, 9, '12:00:00', '12:20:00', 'Ready'),
(30004, 3, 302, 8, '12:15:00', '12:35:00', 'Pending'),
(30005, 3, 301, 7, '12:30:00', '12:50:00', 'Completed');


-- 6. ORDER ITEMS
INSERT INTO OrderItem VALUES
-- Burger Barn
(10001, 1, 1, 1001, 2, 9.99),
(10001, 1, 2, 1003, 2, 3.99),

(10002, 1, 1, 1002, 1, 11.49),
(10002, 1, 2, 1004, 1, 5.49),

(10003, 1, 1, 1001, 1, 9.99),
(10003, 1, 2, 1003, 1, 3.99),

(10004, 1, 1, 1002, 2, 11.49),

(10005, 1, 1, 1001, 1, 9.99),
(10005, 1, 2, 1004, 2, 5.49),

-- Pizza Palace
(20001, 2, 1, 2001, 1, 15.99),
(20001, 2, 2, 2003, 2, 5.99),

(20002, 2, 1, 2002, 1, 13.99),
(20002, 2, 2, 2004, 1, 9.99),

(20003, 2, 1, 2001, 2, 15.99),

(20004, 2, 1, 2002, 1, 13.99),

-- Taco Town
(30001, 3, 1, 3001, 3, 3.49),
(30001, 3, 2, 3003, 1, 7.99),

(30002, 3, 1, 3002, 2, 9.49),

(30003, 3, 1, 3004, 1, 8.99),
(30003, 3, 2, 3001, 2, 3.49),

(30004, 3, 1, 3003, 2, 7.99),

(30005, 3, 1, 3002, 1, 9.49),
(30005, 3, 2, 3004, 1, 8.99);
