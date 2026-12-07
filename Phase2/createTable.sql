
DROP TABLE IF EXISTS OrderItem CASCADE;
DROP TABLE IF EXISTS CustomerOrder CASCADE;
DROP TABLE IF EXISTS OrderSource CASCADE;
DROP TABLE IF EXISTS MenuItem CASCADE;
DROP TABLE IF EXISTS Employee CASCADE;
DROP TABLE IF EXISTS Restaurant CASCADE;

CREATE TABLE Restaurant (
    restaurantID INT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    address VARCHAR(100) NOT NULL
);

CREATE TABLE Employee (
    employeeID INT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    role VARCHAR(50) NOT NULL,
    restaurantID INT NOT NULL,

    UNIQUE (employeeID, restaurantID),

    FOREIGN KEY (restaurantID)
        REFERENCES Restaurant(restaurantID)
);

CREATE TABLE MenuItem (
    menuItemID INT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    price NUMERIC(10,2) NOT NULL CHECK (price >= 0),
    availability BOOLEAN NOT NULL,
    restaurantID INT NOT NULL,

    UNIQUE (menuItemID, restaurantID),

    FOREIGN KEY (restaurantID)
        REFERENCES Restaurant(restaurantID)
);

CREATE TABLE OrderSource (
    sourceID INT PRIMARY KEY,
    sourceName VARCHAR(50) NOT NULL,
    sourceType VARCHAR(50) NOT NULL,
    restaurantID INT NOT NULL,

    UNIQUE (sourceID, restaurantID),

    FOREIGN KEY (restaurantID)
        REFERENCES Restaurant(restaurantID)
);

CREATE TABLE CustomerOrder (
    customerOrderID INT PRIMARY KEY,
    restaurantID INT NOT NULL,
    employeeID INT NOT NULL,
    sourceID INT NOT NULL,
    orderTime TIME NOT NULL,
    readyTime TIME NOT NULL,
    status VARCHAR(50) NOT NULL,

    UNIQUE (customerOrderID, restaurantID),

    FOREIGN KEY (restaurantID)
        REFERENCES Restaurant(restaurantID),

    FOREIGN KEY (employeeID, restaurantID)
        REFERENCES Employee(employeeID, restaurantID),

    FOREIGN KEY (sourceID, restaurantID)
        REFERENCES OrderSource(sourceID, restaurantID)
);

CREATE TABLE OrderItem (
    orderID INT NOT NULL,
    restaurantID INT NOT NULL,
    lineNumber INT NOT NULL CHECK (lineNumber > 0),
    menuItemID INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    price NUMERIC(10,2) NOT NULL CHECK (price >= 0),

    PRIMARY KEY (orderID, lineNumber),

    FOREIGN KEY (orderID, restaurantID)
        REFERENCES CustomerOrder(customerOrderID, restaurantID),

    FOREIGN KEY (menuItemID, restaurantID)
        REFERENCES MenuItem(menuItemID, restaurantID)
);
