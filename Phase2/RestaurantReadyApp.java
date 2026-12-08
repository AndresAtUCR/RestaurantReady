import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;

public class RestaurantReadyApp {
    interface Action { void run() throws SQLException; }
    static final Scanner in = new Scanner(System.in);
    static Connection conn;
    static final List<String> STATUSES =
            Arrays.asList("Pending", "Preparing", "Ready", "Completed", "Canceled");
    // Whitelist for free-text fields: letters, digits, space and  . , ' & # / ( ) -
    static final String TEXT_RE = "[\\p{L}\\p{N} .,'&#/()\\-]+";

    // -- Main menu loop
    public static void main(String[] args) {
        String url  = System.getenv().getOrDefault("RR_URL", "");
        String user = System.getenv().getOrDefault("RR_USER", "");
        String pass = System.getenv().getOrDefault("RR_PASS", "");
    // If any of the three are missing, prompt for them (with defaults for URL and user).
        if (url.isEmpty()) {
            // CHANGE THESE DEFAULTS TO MATCH YOUR LOCAL DATABASE SETUP, OR LEAVE THEM AS IS AND ENTER YOUR OWN VALUES WHEN PROMPTED.
            url = promptDefault("JDBC URL", "jdbc:postgresql://localhost:xxxxx/xxxxx_DB");  // <-- CHANGE THIS PORT AND DATABASE NAME TO MATCH YOUR LOCAL SETUP
            user = promptDefault("DB user", System.getProperty("user.name"));
            pass = prompt("DB password (blank if none)");
        }
        try {
            conn = DriverManager.getConnection(url, user, pass);
            System.out.println("Connected to PostgreSQL.");
        } catch (SQLException e) {
            System.out.println("ERROR: could not connect to the database.");
            System.out.println("  " + firstLine(e.getMessage()));
            return;
        }

        boolean running = true;
        while (running) {
            System.out.println("\n===== RestaurantReady =====");
            System.out.println(" 1) Insert a record");
            System.out.println(" 2) Search / view records");
            System.out.println(" 3) Update a record");
            System.out.println(" 4) Delete a record");
            System.out.println(" 5) Reports (6 SQL queries)");
            System.out.println(" 6) Table row counts");
            System.out.println(" 0) Exit");
            switch (prompt("Choose")) {
                case "1": insertMenu(); break;
                case "2": searchMenu(); break;
                case "3": updateMenu(); break;
                case "4": deleteMenu(); break;
                case "5": reportMenu(); break;
                case "6": run(RestaurantReadyApp::tableCounts); break;
                case "0": running = false; break;
                default:  System.out.println("Please choose a number from the menu.");
            }
        }
        // Close the connection (ignore errors) and exit.
        try { conn.close(); } catch (SQLException ignored) { }
        System.out.println("Goodbye.");
    }

    // -- Action wrapper to catch and report errors, so the main loop can continue. Heart of Error Handling
    static void run(Action a) {
        try {
            a.run();
        } catch (IllegalArgumentException e) {
            System.out.println("INVALID INPUT: " + e.getMessage() + "  (nothing was saved)");
        } catch (SQLException e) {
            handleSQL(e);
        }
    }

    // -- SQL error handler: translate SQLState codes into user-friendly messages.
    static void handleSQL(SQLException e) {
        String st = e.getSQLState() == null ? "" : e.getSQLState();
        String msg = e.getMessage() == null ? "" : e.getMessage();
        String friendly;
        switch (st) {
            case "23505":
                friendly = "Duplicate record - a row with that ID/key already exists.";
                break;
            case "23503":
                friendly = msg.contains("update or delete on table")
                        ? "Cannot delete - other records still reference this one."
                        : "Referenced record does not exist (or belongs to a different restaurant).";
                break;
            case "23502":
                friendly = "A required value was missing (NULL not allowed).";
                break;
            case "23514":
                friendly = "A value violated a CHECK rule (e.g. negative price or quantity <= 0).";
                break;
            case "22001":
                friendly = "A value is too long for its column.";
                break;
            case "22003":
                friendly = "A number is out of range for its column.";
                break;
            default:
                friendly = st.startsWith("08")
                        ? "Database connection problem."
                        : "Database error.";
        }
        System.out.println("ERROR: " + friendly);
        System.out.println("  [SQLState " + st + "] " + firstLine(msg));
    }
    // ztrims the multi-line message so the output stays short.
    static String firstLine(String s) {
        if (s == null) return "";
        int i = s.indexOf('\n');
        return i < 0 ? s : s.substring(0, i);
    }

    // -- Input helpers 
    // Prints a label and reads a line. If input ends, it exits cleanly instead of crashing.
    static String prompt(String label) {
        System.out.print(label + ": ");
        if (!in.hasNextLine()) { System.out.println(); System.exit(0); }
        return in.nextLine().trim();
    }

    // The same, but an empty Enter uses a default value.
    static String promptDefault(String label, String def) {
        String s = prompt(label + " [" + def + "]");
        return s.isEmpty() ? def : s;
    }

    // Requires a non-empty value, enforces the length limit, applies the character whitelist.
    static String readText(String label, int max) {
        String s = prompt(label);
        if (s.isEmpty()) throw new IllegalArgumentException(label + " is required.");
        if (s.length() > max) throw new IllegalArgumentException(label + " must be at most " + max + " characters.");
        if (!s.matches(TEXT_RE))
            throw new IllegalArgumentException(label + " contains characters that are not allowed "
                    + "(allowed: letters, digits, space and . , ' & # / ( ) -).");
        return s;
    }

    // Requires a positive whole number (for IDs, quantities, etc.).
    static int readId(String label) {
        String s = prompt(label);
        if (s.isEmpty()) throw new IllegalArgumentException(label + " is required.");
        try {
            int v = Integer.parseInt(s);
            if (v <= 0) throw new IllegalArgumentException(label + " must be a positive whole number.");
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a whole number (got \"" + s + "\").");
        }
    }

    // Requires a non-negative decimal with at most 2 decimal places, and not too large.
    static BigDecimal readPrice(String label) {
        String s = prompt(label);
        try {
            BigDecimal v = new BigDecimal(s);
            if (v.signum() < 0) throw new IllegalArgumentException(label + " cannot be negative.");
            if (v.scale() > 2) throw new IllegalArgumentException(label + " can have at most 2 decimal places.");
            if (v.compareTo(new BigDecimal("99999999.99")) > 0)
                throw new IllegalArgumentException(label + " is too large.");
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a number like 9.99.");
        }
    }

    // Requires a time in HH:MM or HH:MM:SS format. Uses LocalTime to validate.
    static LocalTime readTime(String label) {
        String s = prompt(label + " (HH:MM)");
        try {
            return LocalTime.parse(s);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(label + " must look like 11:30 or 11:30:00.");
        }
    }

    // Requires a boolean value (y/n, yes/no, true/false).
    static boolean readBool(String label) {
        String s = prompt(label + " (y/n)").toLowerCase();
        if (s.equals("y") || s.equals("yes") || s.equals("true")) return true;
        if (s.equals("n") || s.equals("no") || s.equals("false")) return false;
        throw new IllegalArgumentException(label + " must be y or n.");
    }

    // Matches the input case-insensitively against STATUSES and returns the proper spelling, so ready becomes Ready.
    static String readStatus(String label) {
        String s = prompt(label + " " + STATUSES);
        for (String st : STATUSES) if (st.equalsIgnoreCase(s)) return st;
        throw new IllegalArgumentException("Status must be one of " + STATUSES + ".");
    }

    // -- JDBC helpers
    /* Loops through the parameters and fills ? placeholders with setObject. 
    Converts LocalTime to java.sql.Time, which JDBC understands. */
    static void bind(PreparedStatement ps, Object... p) throws SQLException {
        for (int i = 0; i < p.length; i++) {
            Object o = p[i];
            if (o instanceof LocalTime) o = Time.valueOf((LocalTime) o);
            ps.setObject(i + 1, o);
        }
    }

    /* Runs INSERT, UPDATE or DELETE through a PreparedStatement and 
    returns the number of rows changed. 
    The try form closes the statement automatically.*/
    static int exec(String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, p);
            return ps.executeUpdate();
        }
    }

    /* Runs a SELECT query through a PreparedStatement and prints the results. */
    static void query(String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) { printResult(rs); }
        }
    }

    /* Prints the results of a SELECT query. */
    static void printResult(ResultSet rs) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int n = md.getColumnCount();
        List<String[]> rows = new ArrayList<>();
        int[] w = new int[n];
        for (int i = 0; i < n; i++) w[i] = md.getColumnLabel(i + 1).length();
        while (rs.next()) {
            String[] r = new String[n];
            for (int i = 0; i < n; i++) {
                String v = rs.getString(i + 1);
                r[i] = v == null ? "NULL" : v;
                w[i] = Math.max(w[i], r[i].length());
            }
            rows.add(r);
        }
        if (rows.isEmpty()) { System.out.println("(no rows)"); return; }
        StringBuilder head = new StringBuilder(), line = new StringBuilder();
        for (int i = 0; i < n; i++) {
            head.append(String.format("%-" + w[i] + "s | ", md.getColumnLabel(i + 1)));
            for (int k = 0; k < w[i]; k++) line.append('-');
            line.append("-+-");
        }
        System.out.println(head);
        System.out.println(line);
        for (String[] r : rows) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append(String.format("%-" + w[i] + "s | ", r[i]));
            System.out.println(sb);
        }
        System.out.println("(" + rows.size() + " row" + (rows.size() == 1 ? "" : "s") + ")");
    }

    // == INSERTS
    static void insertMenu() {
        System.out.println("\n-- Insert --");
        System.out.println(" 1) Restaurant   2) Employee   3) Menu item   4) Order source");
        System.out.println(" 5) Customer order (with items)   6) Add item to an existing order");
        switch (prompt("Choose")) {
            case "1": run(RestaurantReadyApp::insertRestaurant); break;
            case "2": run(RestaurantReadyApp::insertEmployee); break;
            case "3": run(RestaurantReadyApp::insertMenuItem); break;
            case "4": run(RestaurantReadyApp::insertOrderSource); break;
            case "5": run(RestaurantReadyApp::insertOrder); break;
            case "6": run(RestaurantReadyApp::insertOrderItem); break;
            default:  System.out.println("Cancelled.");
        }
    }

    static void insertRestaurant() throws SQLException {
        int id = readId("restaurantID");
        String name = readText("name", 50);
        String addr = readText("address", 100);
        exec("INSERT INTO Restaurant (restaurantID, name, address) VALUES (?, ?, ?)", id, name, addr);
        System.out.println("SUCCESS: restaurant " + id + " inserted.");
    }

    static void insertEmployee() throws SQLException {
        int id = readId("employeeID");
        String name = readText("name", 50);
        String role = readText("role", 50);
        int rid = readId("restaurantID");
        exec("INSERT INTO Employee (employeeID, name, role, restaurantID) VALUES (?, ?, ?, ?)",
                id, name, role, rid);
        System.out.println("SUCCESS: employee " + id + " inserted.");
    }

    static void insertMenuItem() throws SQLException {
        int id = readId("menuItemID");
        String name = readText("name", 50);
        BigDecimal price = readPrice("price");
        boolean avail = readBool("available");
        int rid = readId("restaurantID");
        exec("INSERT INTO MenuItem (menuItemID, name, price, availability, restaurantID) VALUES (?, ?, ?, ?, ?)",
                id, name, price, avail, rid);
        System.out.println("SUCCESS: menu item " + id + " inserted.");
    }

    static void insertOrderSource() throws SQLException {
        int id = readId("sourceID");
        String name = readText("sourceName", 50);
        String type = readText("sourceType (e.g. Walk-In, Online, Third-Party)", 50);
        int rid = readId("restaurantID");
        exec("INSERT INTO OrderSource (sourceID, sourceName, sourceType, restaurantID) VALUES (?, ?, ?, ?)",
                id, name, type, rid);
        System.out.println("SUCCESS: order source " + id + " inserted.");
    }

    // Looks up the current menu price (also proves the item exists for this restaurant).
    static BigDecimal menuPrice(int menuItemID, int restaurantID) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT price FROM MenuItem WHERE menuItemID = ? AND restaurantID = ?")) {
            ps.setInt(1, menuItemID);
            ps.setInt(2, restaurantID);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new IllegalArgumentException("Menu item " + menuItemID
                            + " does not exist for restaurant " + restaurantID + ".");
                return rs.getBigDecimal(1);
            }
        }
    }

    // Business rule: an order must have at least one item, so order + items go in ONE transaction.
    static void insertOrder() throws SQLException {
        int oid = readId("customerOrderID");
        int rid = readId("restaurantID");
        int eid = readId("employeeID");
        int sid = readId("sourceID");
        LocalTime ot = readTime("orderTime");
        LocalTime rt = readTime("readyTime");
        if (rt.isBefore(ot)) throw new IllegalArgumentException("readyTime cannot be before orderTime.");
        String status = readStatus("status");

        List<int[]> items = new ArrayList<>();      // {menuItemID, quantity}
        List<BigDecimal> prices = new ArrayList<>();
        System.out.println("Add items (an order needs at least one). Leave menuItemID blank to finish.");
        while (true) {
            String m = prompt("menuItemID");
            if (m.isEmpty()) break;
            int mid;
            try { mid = Integer.parseInt(m); if (mid <= 0) throw new NumberFormatException(); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("menuItemID must be a positive whole number."); }
            int qty = readId("quantity");
            prices.add(menuPrice(mid, rid));
            items.add(new int[]{mid, qty});
        }
        if (items.isEmpty()) throw new IllegalArgumentException("An order must contain at least one item.");

        conn.setAutoCommit(false);
        try {
            exec("INSERT INTO CustomerOrder (customerOrderID, restaurantID, employeeID, sourceID, "
                    + "orderTime, readyTime, status) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    oid, rid, eid, sid, ot, rt, status);
            for (int i = 0; i < items.size(); i++) {
                exec("INSERT INTO OrderItem (orderID, restaurantID, lineNumber, menuItemID, quantity, price) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                        oid, rid, i + 1, items.get(i)[0], items.get(i)[1], prices.get(i));
            }
            conn.commit();
            System.out.println("SUCCESS: order " + oid + " saved with " + items.size() + " item(s).");
        } catch (SQLException e) {
            conn.rollback();
            System.out.println("Transaction rolled back - nothing was saved.");
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    static void insertOrderItem() throws SQLException {
        int oid = readId("orderID");
        int rid = readId("restaurantID");
        int line = readId("lineNumber");
        int mid = readId("menuItemID");
        int qty = readId("quantity");
        BigDecimal price = menuPrice(mid, rid);
        exec("INSERT INTO OrderItem (orderID, restaurantID, lineNumber, menuItemID, quantity, price) "
                + "VALUES (?, ?, ?, ?, ?, ?)", oid, rid, line, mid, qty, price);
        System.out.println("SUCCESS: line " + line + " added to order " + oid + " at price " + price + ".");
    }

    // == SEARCH
    static void searchMenu() {
        System.out.println("\n-- Search --");
        System.out.println(" 1) Menu items by name   2) Orders by restaurant + status");
        System.out.println(" 3) Employees of a restaurant   4) Items in an order");
        switch (prompt("Choose")) {
            case "1": run(() -> {
                String kw = readText("name contains", 50);
                query("SELECT m.menuItemID, m.name, m.price, m.availability, r.name AS restaurant "
                        + "FROM MenuItem m JOIN Restaurant r ON r.restaurantID = m.restaurantID "
                        + "WHERE m.name ILIKE ? ORDER BY m.menuItemID LIMIT 50", "%" + kw + "%");
            }); break;
            case "2": run(() -> {
                int rid = readId("restaurantID");
                String st = readStatus("status");
                query("SELECT customerOrderID, employeeID, sourceID, orderTime, readyTime, status "
                        + "FROM CustomerOrder WHERE restaurantID = ? AND status = ? "
                        + "ORDER BY customerOrderID LIMIT 50", rid, st);
            }); break;
            case "3": run(() -> {
                int rid = readId("restaurantID");
                query("SELECT employeeID, name, role FROM Employee WHERE restaurantID = ? ORDER BY employeeID", rid);
            }); break;
            case "4": run(() -> {
                int oid = readId("customerOrderID");
                query("SELECT oi.lineNumber, m.name, oi.quantity, oi.price, oi.quantity * oi.price AS line_total "
                        + "FROM OrderItem oi JOIN MenuItem m ON m.menuItemID = oi.menuItemID "
                        + "AND m.restaurantID = oi.restaurantID WHERE oi.orderID = ? ORDER BY oi.lineNumber", oid);
            }); break;
            default: System.out.println("Cancelled.");
        }
    }

    // == UPDATE
    static void updateMenu() {
        System.out.println("\n-- Update --");
        System.out.println(" 1) Menu item price/availability   2) Order status   3) Employee role");
        switch (prompt("Choose")) {
            case "1": run(() -> {
                int id = readId("menuItemID");
                BigDecimal price = readPrice("new price");
                boolean avail = readBool("available");
                int n = exec("UPDATE MenuItem SET price = ?, availability = ? WHERE menuItemID = ?", price, avail, id);
                System.out.println(n == 0 ? "ERROR: no menu item with ID " + id + "." : "SUCCESS: menu item updated.");
            }); break;
            case "2": run(RestaurantReadyApp::updateOrderStatus); break;
            case "3": run(() -> {
                int id = readId("employeeID");
                String role = readText("new role", 50);
                int n = exec("UPDATE Employee SET role = ? WHERE employeeID = ?", role, id);
                System.out.println(n == 0 ? "ERROR: no employee with ID " + id + "." : "SUCCESS: employee updated.");
            }); break;
            default: System.out.println("Cancelled.");
        }
    }

    /* Enforces: Pending -> Preparing -> Ready -> Completed (Canceled any time); final orders are locked. */
    static void updateOrderStatus() throws SQLException {
        int id = readId("customerOrderID");
        String next = readStatus("new status");
        String cur;
        try (PreparedStatement ps = conn.prepareStatement("SELECT status FROM CustomerOrder WHERE customerOrderID = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Order " + id + " does not exist.");
                cur = rs.getString(1);
            }
        }
        if (cur.equals("Completed") || cur.equals("Canceled"))
            throw new IllegalArgumentException("Order " + id + " is " + cur + " and can no longer be modified.");
        boolean ok = next.equals("Canceled") || STATUSES.indexOf(next) == STATUSES.indexOf(cur) + 1;
        if (!ok) throw new IllegalArgumentException("Invalid status change " + cur + " -> " + next
                + ". Orders move Pending -> Preparing -> Ready -> Completed (or Canceled).");
        exec("UPDATE CustomerOrder SET status = ? WHERE customerOrderID = ?", next, id);
        System.out.println("SUCCESS: order " + id + " is now " + next + ".");
    }

    // == DELETE
    static void deleteMenu() {
        System.out.println("\n-- Delete --");
        System.out.println(" 1) Restaurant  2) Employee  3) Menu item  4) Order source  5) Customer order");
        switch (prompt("Choose")) {
            case "1": run(() -> deleteById("Restaurant", "restaurantID")); break;
            case "2": run(() -> deleteById("Employee", "employeeID")); break;
            case "3": run(() -> deleteById("MenuItem", "menuItemID")); break;
            case "4": run(() -> deleteById("OrderSource", "sourceID")); break;
            case "5": run(RestaurantReadyApp::deleteOrder); break;
            default: System.out.println("Cancelled.");
        }
    }

    /* Table/column names come from the hard-coded calls above, never from the user. */
    static void deleteById(String table, String idCol) throws SQLException {
        int id = readId(idCol);
        int n = exec("DELETE FROM " + table + " WHERE " + idCol + " = ?", id);
        System.out.println(n == 0 ? "ERROR: no " + table + " with ID " + id + "."
                                  : "SUCCESS: " + table + " " + id + " deleted.");
    }

    static void deleteOrder() throws SQLException {
        int id = readId("customerOrderID");
        String cur;
        try (PreparedStatement ps = conn.prepareStatement("SELECT status FROM CustomerOrder WHERE customerOrderID = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Order " + id + " does not exist.");
                cur = rs.getString(1);
            }
        }
        if (cur.equals("Completed"))
            throw new IllegalArgumentException("Completed orders are preserved and cannot be deleted.");
        conn.setAutoCommit(false);
        try {
            exec("DELETE FROM OrderItem WHERE orderID = ?", id);
            exec("DELETE FROM CustomerOrder WHERE customerOrderID = ?", id);
            conn.commit();
            System.out.println("SUCCESS: order " + id + " and its items deleted.");
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    // == REPORTS
    static void reportMenu() {
        System.out.println("\n-- Reports --");
        System.out.println(" 1) Orders with restaurant, employee, source and total   [multi-table JOIN]");
        System.out.println(" 2) Revenue and order count per restaurant               [AGGREGATE]");
        System.out.println(" 3) Menu items priced above their restaurant's average    [SUBQUERY]");
        System.out.println(" 4) Employees who handled orders from EVERY source        [NOT EXISTS / 'all']");
        System.out.println(" 5) Top 10 best-selling menu items                        [RANKING]");
        System.out.println(" 6) Menu items that have never been ordered               [ANTI-JOIN]");
        run(() -> {
            switch (prompt("Choose")) {
                case "1":
                    int rid = readId("restaurantID");
                    query("SELECT o.customerOrderID AS order_id, r.name AS restaurant, e.name AS employee, "
                        + "s.sourceName AS source, o.status, o.orderTime, SUM(oi.quantity * oi.price) AS total "
                        + "FROM CustomerOrder o "
                        + "JOIN Restaurant r  ON r.restaurantID = o.restaurantID "
                        + "JOIN Employee e    ON e.employeeID = o.employeeID AND e.restaurantID = o.restaurantID "
                        + "JOIN OrderSource s ON s.sourceID = o.sourceID AND s.restaurantID = o.restaurantID "
                        + "JOIN OrderItem oi  ON oi.orderID = o.customerOrderID AND oi.restaurantID = o.restaurantID "
                        + "WHERE o.restaurantID = ? "
                        + "GROUP BY o.customerOrderID, r.name, e.name, s.sourceName, o.status, o.orderTime "
                        + "ORDER BY o.customerOrderID LIMIT 50", rid);
                    break;
                case "2":
                    query("SELECT r.name AS restaurant, COUNT(DISTINCT o.customerOrderID) AS orders, "
                        + "SUM(oi.quantity * oi.price) AS revenue, "
                        + "ROUND(AVG(oi.quantity * oi.price), 2) AS avg_line_total "
                        + "FROM Restaurant r JOIN CustomerOrder o ON o.restaurantID = r.restaurantID "
                        + "JOIN OrderItem oi ON oi.orderID = o.customerOrderID AND oi.restaurantID = o.restaurantID "
                        + "WHERE o.status <> 'Canceled' "
                        + "GROUP BY r.restaurantID, r.name ORDER BY revenue DESC LIMIT 20");
                    break;
                case "3":
                    query("SELECT m.name AS item, r.name AS restaurant, m.price, "
                        + "(SELECT ROUND(AVG(m2.price), 2) FROM MenuItem m2 WHERE m2.restaurantID = m.restaurantID) AS restaurant_avg "
                        + "FROM MenuItem m JOIN Restaurant r ON r.restaurantID = m.restaurantID "
                        + "WHERE m.price > (SELECT AVG(m3.price) FROM MenuItem m3 WHERE m3.restaurantID = m.restaurantID) "
                        + "ORDER BY m.price DESC LIMIT 25");
                    break;
                case "4":
                    query("SELECT e.employeeID, e.name AS employee, e.role, r.name AS restaurant "
                        + "FROM Employee e JOIN Restaurant r ON r.restaurantID = e.restaurantID "
                        + "WHERE NOT EXISTS (SELECT 1 FROM OrderSource s WHERE s.restaurantID = e.restaurantID "
                        + "  AND NOT EXISTS (SELECT 1 FROM CustomerOrder o WHERE o.employeeID = e.employeeID "
                        + "    AND o.sourceID = s.sourceID AND o.restaurantID = e.restaurantID)) "
                        + "ORDER BY e.employeeID LIMIT 50");
                    break;
                case "5":
                    query("SELECT m.name AS item, r.name AS restaurant, SUM(oi.quantity) AS units_sold "
                        + "FROM OrderItem oi "
                        + "JOIN CustomerOrder o ON o.customerOrderID = oi.orderID AND o.restaurantID = oi.restaurantID "
                        + "JOIN MenuItem m ON m.menuItemID = oi.menuItemID AND m.restaurantID = oi.restaurantID "
                        + "JOIN Restaurant r ON r.restaurantID = m.restaurantID "
                        + "WHERE o.status <> 'Canceled' "
                        + "GROUP BY m.menuItemID, m.name, r.name ORDER BY units_sold DESC LIMIT 10");
                    break;
                case "6":
                    query("SELECT m.menuItemID, m.name AS item, r.name AS restaurant, m.availability "
                        + "FROM MenuItem m JOIN Restaurant r ON r.restaurantID = m.restaurantID "
                        + "WHERE NOT EXISTS (SELECT 1 FROM OrderItem oi WHERE oi.menuItemID = m.menuItemID "
                        + "  AND oi.restaurantID = m.restaurantID) ORDER BY m.menuItemID LIMIT 50");
                    break;
                default:
                    System.out.println("Cancelled.");
            }
        });
    }

    static void tableCounts() throws SQLException {
        query("SELECT 'Restaurant' AS table_name, COUNT(*) AS records FROM Restaurant "
            + "UNION ALL SELECT 'Employee', COUNT(*) FROM Employee "
            + "UNION ALL SELECT 'MenuItem', COUNT(*) FROM MenuItem "
            + "UNION ALL SELECT 'OrderSource', COUNT(*) FROM OrderSource "
            + "UNION ALL SELECT 'CustomerOrder', COUNT(*) FROM CustomerOrder "
            + "UNION ALL SELECT 'OrderItem', COUNT(*) FROM OrderItem");
    }
}
