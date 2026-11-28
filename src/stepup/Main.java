package stepup;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

import stepup.exception.FootwearNotFoundException;
import stepup.exception.InsufficientStockException;
import stepup.model.Customer;
import stepup.model.Footwear;
import stepup.model.ItemStack;
import stepup.model.Member;
import stepup.model.Order;
import stepup.model.OrderItem;
import stepup.model.Regular;

// StepUp - Java Hackathon Problem 26
// Menu-driven console billing program for a shoe store. Arrays only.
// Units covered:
//   I   : Footwear[] , Order[] ; int, double, char, boolean ; final GST = 0.12
//   II  : do-while + switch for the menu ; ?: for LOW/OK ; token & 1 for counter
//   III : recursive subtotal ; ItemStack for undo (-1) ; constructors + this ;
//         one overloaded method ; static order counter (SHO1, SHO2, ...)
//   IV  : packages ; Person to abstract Customer to Regular/Member with super ;
//         overridden getDiscountRate() ; Billable interface ; final method ; toString()
//   V   : throws, multiple catch, nested try, finally, try-with-resources ;
//         checked exceptions FootwearNotFoundException, InsufficientStockException
public class Main {

    // Unit I - final GST rate
    public static final double GST = 0.12;

    // Shop details printed on the PDF bill (demo store).
    private static final String SHOP_NAME = "Luffy Footwears";
    private static final String SHOP_ADDRESS = "JP Nagar, Bangalore";
    private static final String SHOP_PHONE = "+91 7398379277";
    private static final String SHOP_GSTIN = "29AAKFL4821P1Z5"; // sample GSTIN
    private static final String SHOP_PAN = "AAKFL4821P";

    public static void main(String[] args) {
        // Unit I - arrays only
        Footwear[] products = loadProducts();
        Order[] orders = new Order[100];
        int orderCount = 0;
        int[] soldQty = new int[products.length]; // soldQty[i] = qty sold of products[i]

        // Unit V - try-with-resources: Scanner is closed automatically.
        // Multiple catch + finally are at the bottom of main().
        try (Scanner sc = new Scanner(System.in)) {
            int choice;
            // Unit II - do-while + switch for the menu
            do {
                showMenu();
                choice = readInt(sc, "Enter your choice (1-5): ");
                switch (choice) {
                    case 1:
                        viewProductList(products);
                        break;
                    case 2:
                        // newOrder returns the new Order, or null if cancelled / empty.
                        // Stock is deducted ONLY inside newOrder, after the order
                        // is finished (0). A rejected item never changes stock.
                        Order newOrder = newOrder(sc, products, soldQty);
                        if (newOrder != null && orderCount < orders.length) {
                            orders[orderCount] = newOrder;
                            orderCount++;
                        }
                        break;
                    case 3:
                        viewBill(sc, orders, orderCount);
                        break;
                    case 4:
                        salesReport(products, orders, orderCount, soldQty);
                        if (orderCount > 0) {
                            String answer = readLine(sc,
                                    "Download sales report as PDF? (Y/N): ");
                            if (answer.equalsIgnoreCase("Y")) {
                                downloadSalesReportPdf(products, orders,
                                        orderCount, soldQty);
                            }
                        }
                        break;
                    case 5:
                        System.out.println("\nThank you for using StepUp. Goodbye!");
                        break;
                    default:
                        System.out.println("Invalid choice! Please enter 1 to 5.");
                        break;
                }
            } while (choice != 5);

        } catch (Exception e) {
            // Unit V - multiple catch: this is the outer catch-all.
            // Inner catches in newOrder() handle the expected errors first.
            System.out.println("Something went wrong: " + e.getMessage());
        } finally {
            // Unit V - finally always runs, even if an exception happened.
            System.out.println("StepUp closed.");
        }
    }

    // ---------- Products ----------

    private static Footwear[] loadProducts() {
        Footwear[] products = new Footwear[6];
        products[0] = new Footwear(101, "Running Shoes", "Sports", 2499, 12);
        products[1] = new Footwear(102, "Formal Shoes", "Formal", 1999, 10);
        products[2] = new Footwear(103, "Canvas Sneakers", "Casual", 1299, 15);
        products[3] = new Footwear(104, "Flip Flops", "Casual", 299, 40);
        products[4] = new Footwear(105, "School Shoes", "School", 899, 25);
        products[5] = new Footwear(106, "Sports Socks (3 pairs)", "Accessory", 249, 30);
        return products;
    }

    private static void showMenu() {
        System.out.println("\n========== StepUp ==========");
        System.out.println("1. View product list");
        System.out.println("2. New order");
        System.out.println("3. View bill");
        System.out.println("4. Sales report");
        System.out.println("5. Exit");
        System.out.println("============================");
    }

    private static void viewProductList(Footwear[] products) {
        System.out.println("\n--- Product List ---");
        System.out.printf("%-6s %-26s %-12s %-11s %-6s %s%n",
                "ID", "Name", "Category", "Price", "Stock", "Status");
        for (int i = 0; i < products.length; i++) {
            // Footwear.toString() already uses ?: for LOW / OK
            System.out.println(products[i].toString());
        }
    }

    // ---------- Order ----------

    // Unit V - throws: this method declares the checked exception it can throw.
    // In practice the per-item try-catch below handles it, so a bad id
    // is skipped and the order continues instead of crashing.
    private static Footwear findFootwear(Footwear[] products, int id)
            throws FootwearNotFoundException {
        for (int i = 0; i < products.length; i++) {
            if (products[i].getId() == id) {
                return products[i];
            }
        }
        throw new FootwearNotFoundException(id);
    }

    private static Order newOrder(Scanner sc, Footwear[] products, int[] soldQty) {
        System.out.println("\n--- New Order ---");
        String name = readLine(sc, "Enter customer name: ");
        if (name.isEmpty()) {
            name = "Customer";
        }

        // Unit I - char and boolean
        char type = readCustomerType(sc);
        boolean isMember = (type == 'M');
        Customer customer = isMember ? new Member(name) : new Regular(name);
        System.out.println(customer.getWelcomeMessage());

        ItemStack stack = new ItemStack(20);

        // Keep taking products until the cashier enters 0.
        while (true) {
            int id = readInt(sc,
                    "Enter product id (0 to finish, -1 to undo last item): ");

            if (id == 0) {
                break;
            }
            if (id == -1) {
                // Unit III - undo with our own ItemStack
                if (stack.isEmpty()) {
                    System.out.println("Nothing to undo.");
                } else {
                    OrderItem removed = stack.pop();
                    System.out.println("Removed: " + removed.getFootwear().getName());
                }
                continue;
            }

            // Unit V - nested try: this inner try is inside the outer
            // try-with-resources in main(). Multiple catch below.
            try {
                Footwear product = findFootwear(products, id); // may throw FootwearNotFoundException
                int qty = readInt(sc, "Enter quantity for " + product.getName() + ": ");
                if (qty <= 0) {
                    System.out.println("Quantity must be positive. Item not added.");
                    continue;
                }
                // Count what is already in this order, so 8 + 5 is checked as 13.
                int already = stack.getQuantityForProduct(id);
                if (qty + already > product.getStock()) {
                    throw new InsufficientStockException(
                            product.getName(), qty + already, product.getStock());
                }
                stack.push(new OrderItem(product, qty));
                System.out.println("Added: " + product.getName() + " x " + qty);
            } catch (FootwearNotFoundException e) {
                System.out.println("Error: " + e.getMessage() + " Please try again.");
            } catch (InsufficientStockException e) {
                System.out.println("Error: " + e.getMessage() + " Item not added.");
            } finally {
                // Unit V - finally: runs after every item attempt, success or not.
                // Nothing to clean up here, but it proves the order is still alive.
            }
        }

        if (stack.isEmpty()) {
            System.out.println("Order cancelled - no items added.");
            return null;
        }

        // Commit point: only NOW deduct stock. A rejected order never reaches here.
        OrderItem[] items = stack.toArray();
        Order order = new Order(customer, items, stack.size());
        for (int i = 0; i < items.length; i++) {
            Footwear p = items[i].getFootwear();
            p.setStock(p.getStock() - items[i].getQuantity());
            // Track sales for the report (same index as in products[])
            for (int j = 0; j < products.length; j++) {
                if (products[j].getId() == p.getId()) {
                    soldQty[j] += items[i].getQuantity();
                }
            }
        }

        // Nested try around printing, so a print problem never loses the order.
        try {
            order.printBill();
        } finally {
            System.out.println("Thank you, " + customer.getName() + "!");
        }
        return order;
    }

    // ---------- View bill / Sales report ----------

    private static void viewBill(Scanner sc, Order[] orders, int orderCount) {
        String orderId = readLine(sc, "Enter order id (e.g. SHO1): ").toUpperCase();
        for (int i = 0; i < orderCount; i++) {
            if (orders[i].getOrderId().equalsIgnoreCase(orderId)) {
                orders[i].printBill();
                // Extra feature: download this bill as a PDF file.
                String answer = readLine(sc, "Download bill as PDF? (Y/N): ");
                if (answer.equalsIgnoreCase("Y")) {
                    downloadBillPdf(orders[i]);
                }
                return;
            }
        }
        System.out.println("Bill not found for " + orderId + ".");
    }

    // ---------- Bill PDF download (extra feature) ----------

    // HSN code for footwear (Chapter 64) and socks (6115).
    private static String hsnFor(int id) {
        if (id == 102 || id == 105) {
            return "6403";
        }
        if (id == 104) {
            return "6405";
        }
        if (id == 106) {
            return "6115";
        }
        return "6404";
    }

    // Money with commas, e.g. 1,999.00
    private static String money(double amount) {
        return String.format("%,.2f", amount);
    }

    // ( ) and \ must be escaped inside a PDF text string.
    private static String pdfEscape(String text) {
        String out = "";
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(' || c == ')' || c == '\\') {
                out = out + "\\";
            }
            out = out + c;
        }
        return out;
    }

    // Width of one letter in Helvetica, in units of 1000 per em.
    // Used to line up right-aligned and centred text exactly.
    private static int pdfCharWidth(char c) {
        if (c >= '0' && c <= '9') {
            return 556;
        }
        if (c == ' ' || c == '.' || c == ',' || c == ':' || c == ';'
                || c == 'I' || c == 'f' || c == 't') {
            return 278;
        }
        if (c == 'i' || c == 'j' || c == 'l') {
            return 222;
        }
        if (c == 'm' || c == 'M') {
            return 833;
        }
        if (c == 'W') {
            return 944;
        }
        if (c == 'O' || c == 'G' || c == 'Q') {
            return 778;
        }
        if (c == 'w' || c == 'N' || c == 'C' || c == 'D'
                || c == 'H' || c == 'R' || c == 'U') {
            return 722;
        }
        if (c == 'A' || c == 'B' || c == 'E' || c == 'K'
                || c == 'S' || c == 'X' || c == 'Y' || c == 'P' || c == 'V') {
            return 667;
        }
        if (c == 'F' || c == 'T' || c == 'Z') {
            return 611;
        }
        if (c == 'J' || c == 'c' || c == 'k' || c == 's'
                || c == 'v' || c == 'x' || c == 'y' || c == 'z') {
            return 500;
        }
        if (c == 'r' || c == '-' || c == '(' || c == ')') {
            return 333;
        }
        if (c == '%') {
            return 889;
        }
        if (c == '+') {
            return 584;
        }
        return 556;
    }

    // Width of a line of text in Helvetica, in points.
    private static double pdfTextWidth(String text, double size) {
        double width = 0;
        for (int i = 0; i < text.length(); i++) {
            width = width + pdfCharWidth(text.charAt(i)) * size / 1000.0;
        }
        return width;
    }

    // One line of text at an exact spot. Font is "F1" (regular)
    // or "F2" (bold). (x, y) is the bottom-left of the text.
    private static String pdfText(String font, double size,
                                  double x, double y, String text) {
        return "BT /" + font + " " + size + " Tf 1 0 0 1 "
                + x + " " + y + " Tm (" + pdfEscape(text) + ") Tj ET\n";
    }

    // Text that ends exactly at rightX (for money columns).
    private static String pdfTextRight(String font, double size,
                                       double rightX, double y, String text) {
        double x = rightX - pdfTextWidth(text, size);
        return pdfText(font, size, x, y, text);
    }

    // Text centred on centreX (for headings and the seal).
    private static String pdfTextCentre(String font, double size,
                                        double centreX, double y, String text) {
        double x = centreX - pdfTextWidth(text, size) / 2;
        return pdfText(font, size, x, y, text);
    }

    // A straight line from (x1, y1) to (x2, y2).
    private static String pdfLine(double x1, double y1, double x2, double y2) {
        return x1 + " " + y1 + " m " + x2 + " " + y2 + " l S\n";
    }

    // An empty rectangle (border only).
    private static String pdfRect(double x, double y, double w, double h) {
        return x + " " + y + " " + w + " " + h + " re S\n";
    }

    // A circle drawn with 4 bezier curves (k = 0.5523).
    private static String pdfCircle(double cx, double cy, double r) {
        double k = 0.5523 * r;
        String c = "";
        c = c + (cx + r) + " " + cy + " m\n";
        c = c + (cx + r) + " " + (cy + k) + " " + (cx + k) + " " + (cy + r)
                + " " + cx + " " + (cy + r) + " c\n";
        c = c + (cx - k) + " " + (cy + r) + " " + (cx - r) + " " + (cy + k)
                + " " + (cx - r) + " " + cy + " c\n";
        c = c + (cx - r) + " " + (cy - k) + " " + (cx - k) + " " + (cy - r)
                + " " + cx + " " + (cy - r) + " c\n";
        c = c + (cx + k) + " " + (cy - r) + " " + (cx + r) + " " + (cy - k)
                + " " + (cx + r) + " " + cy + " c\n";
        c = c + "S\n";
        return c;
    }

    // One horizontal bar for a chart: product name on the left,
    // the bar in the middle, its value at the end of the bar.
    private static String pdfHBar(double y, String label, double value,
                                  double maxValue, double maxBarWidth) {
        String s = "";
        s = s + pdfTextRight("F1", 9, 145, y, label);
        double w = 0;
        if (maxValue > 0) {
            w = value / maxValue * maxBarWidth;
        }
        s = s + "0.10 0.16 0.35 rg\n";
        s = s + "150 " + (y - 3) + " " + w + " 10 re f\n";
        s = s + "0 0 0 rg\n";
        s = s + pdfText("F1", 9, 155 + w, y, "Rs. " + money(value));
        return s;
    }

    // One slice of a pie chart: from startDeg, sweeping sweepDeg
    // clockwise. The arc is split into pieces of 90 degrees or less,
    // each drawn with one bezier curve. colour is {red, green, blue}.
    private static String pdfPieSlice(double cx, double cy, double r,
                                      double startDeg, double sweepDeg,
                                      double[] colour) {
        String s = colour[0] + " " + colour[1] + " " + colour[2] + " rg\n";
        double a1 = startDeg;
        double x1 = cx + r * Math.cos(Math.toRadians(a1));
        double y1 = cy + r * Math.sin(Math.toRadians(a1));
        s = s + cx + " " + cy + " m " + x1 + " " + y1 + " l\n";
        double remaining = sweepDeg;
        double cur = a1;
        while (remaining > 0.0001) {
            double seg = Math.min(90, remaining);
            double a2 = cur - seg;
            double k = 4.0 / 3.0 * Math.tan(Math.toRadians(seg) / 4.0);
            double p1x = cx + r * Math.cos(Math.toRadians(cur));
            double p1y = cy + r * Math.sin(Math.toRadians(cur));
            double p2x = cx + r * Math.cos(Math.toRadians(a2));
            double p2y = cy + r * Math.sin(Math.toRadians(a2));
            double c1x = p1x + k * r * Math.sin(Math.toRadians(cur));
            double c1y = p1y - k * r * Math.cos(Math.toRadians(cur));
            double c2x = p2x - k * r * Math.sin(Math.toRadians(a2));
            double c2y = p2y + k * r * Math.cos(Math.toRadians(a2));
            s = s + c1x + " " + c1y + " " + c2x + " " + c2y + " "
                    + p2x + " " + p2y + " c\n";
            cur = a2;
            remaining = remaining - seg;
        }
        s = s + cx + " " + cy + " l h f\n0 0 0 rg\n";
        return s;
    }

    // Writes a professional TAX INVOICE PDF by hand, using only the
    // Java standard library. No extra library is needed. The page is
    // half A4, landscape (595 x 420 points). All bills go into a
    // BILLS folder: BILLS/SHO1-bill.pdf, BILLS/SHO2-bill.pdf, ...
    private static void downloadBillPdf(Order order) {
        File folder = new File("BILLS");
        if (!folder.exists()) {
            folder.mkdir(); // create the folder the first time a bill is saved
        }
        String fileName = "BILLS" + File.separator
                + order.getOrderId() + "-bill.pdf";
        String date = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy"));
        double discRate = order.getCustomer().getDiscountRate();

        double left = 30;
        double right = 565;
        double width = right - left;
        String c = "";

        // --- Header: logo mark, shop name, TAX INVOICE ---
        c = c + "0.10 0.16 0.35 RG\n";
        c = c + pdfCircle(54, 372, 20);
        c = c + pdfCircle(54, 372, 15);
        c = c + "0.10 0.16 0.35 rg\n";
        c = c + pdfTextCentre("F2", 13, 54, 368, "LF");
        c = c + "0 0 0 rg\n";
        c = c + pdfText("F2", 19, 82, 378, SHOP_NAME);
        c = c + "0.45 0.45 0.45 rg\n";
        c = c + pdfText("F1", 9, 82, 364, "Walk with style and comfort");
        c = c + "0 0 0 rg\n";
        c = c + pdfTextRight("F2", 15, right, 380, "TAX INVOICE");
        c = c + pdfTextRight("F1", 8, right, 366, "ORIGINAL FOR RECIPIENT");
        c = c + "0.6 0.6 0.6 RG\n";
        c = c + pdfLine(left, 352, right, 352);

        // --- Shop details ---
        c = c + pdfText("F1", 9, left, 340, SHOP_ADDRESS);
        c = c + pdfText("F1", 9, left, 328, "Ph: " + SHOP_PHONE);
        c = c + pdfText("F1", 9, left, 316,
                "GSTIN: " + SHOP_GSTIN + "   PAN: " + SHOP_PAN);
        c = c + pdfTextRight("F1", 9, right, 340, "Token No.: " + order.getToken());
        c = c + pdfTextRight("F1", 9, right, 328, "Counter: " + order.getCounter());
        c = c + "0 0 0 RG\n";

        // --- Customer + invoice box ---
        double boxTop = 306;
        double boxBottom = 254;
        c = c + pdfRect(left, boxBottom, width, boxTop - boxBottom);
        c = c + pdfLine(300, boxBottom, 300, boxTop);
        String customerType = order.getCustomer().isMember()
                ? " (Member)" : " (Regular)";
        c = c + pdfText("F2", 8.5, 40, 296, "Name");
        c = c + pdfText("F1", 8.5, 130, 296,
                order.getCustomer().getName() + customerType);
        c = c + pdfText("F2", 8.5, 40, 286, "Address");
        // Default address for every customer (the program does not ask
        // for the customer's address, so the shop address is used).
        c = c + pdfText("F1", 8.5, 130, 286, SHOP_ADDRESS);
        c = c + pdfText("F2", 8.5, 40, 276, "Phone");
        c = c + pdfText("F1", 8.5, 130, 276, "-");
        c = c + pdfText("F2", 8.5, 40, 266, "GSTIN");
        c = c + pdfText("F1", 8.5, 130, 266, "-");
        c = c + pdfText("F2", 8.5, 40, 256, "Place of Supply");
        c = c + pdfText("F1", 8.5, 130, 256, "Karnataka ( 29 )");
        c = c + pdfText("F2", 8.5, 310, 296, "Invoice No.");
        c = c + pdfText("F1", 8.5, 400, 296, order.getOrderId());
        c = c + pdfText("F2", 8.5, 310, 286, "Invoice Date");
        c = c + pdfText("F1", 8.5, 400, 286, date);

        // --- Items table ---
        // Columns: Sr. | Product | HSN | Qty | Rate | Disc. (%) | Total
        double[] colX = {30, 58, 300, 348, 392, 452, 496, 565};
        double tableTop = 246;
        double headerH = 18;
        double rowH = 16;
        double tableBottom = tableTop - headerH
                - rowH * order.getItemCount() - rowH; // last row = total row
        c = c + "0.93 0.93 0.93 rg\n";
        c = c + colX[0] + " " + (tableTop - headerH) + " "
                + width + " " + headerH + " re f\n";
        c = c + "0 0 0 rg\n";
        c = c + pdfRect(left, tableBottom, width, tableTop - tableBottom);
        for (int i = 1; i < 7; i++) {
            c = c + pdfLine(colX[i], tableBottom, colX[i], tableTop);
        }
        c = c + pdfLine(left, tableTop - headerH, right, tableTop - headerH);
        c = c + pdfTextCentre("F2", 9, 44, tableTop - 12, "Sr.");
        c = c + pdfText("F2", 9, 64, tableTop - 12, "Name of Product / Service");
        c = c + pdfTextCentre("F2", 9, 324, tableTop - 12, "HSN / SAC");
        c = c + pdfTextCentre("F2", 9, 370, tableTop - 12, "Qty");
        c = c + pdfTextCentre("F2", 9, 422, tableTop - 12, "Rate");
        c = c + pdfTextCentre("F2", 9, 474, tableTop - 12, "Disc. (%)");
        c = c + pdfTextCentre("F2", 9, 530, tableTop - 12, "Total");
        // Row total = line amount after discount, plus GST, so the
        // column adds up to the grand total. Each row is rounded to
        // paise, and any 1-paisa rounding difference is put on the
        // last row, so the column total is exact.
        double[] rowTotals = new double[order.getItemCount()];
        double rowSum = 0;
        for (int i = 0; i < order.getItemCount(); i++) {
            rowTotals[i] = order.getItems()[i].getAmount()
                    * (1 - discRate) * (1 + GST);
            rowTotals[i] = Math.round(rowTotals[i] * 100) / 100.0;
            rowSum = rowSum + rowTotals[i];
        }
        double diff = Math.round((order.calculateTotal() - rowSum) * 100) / 100.0;
        rowTotals[order.getItemCount() - 1] = rowTotals[order.getItemCount() - 1] + diff;
        int totalQty = 0;
        for (int i = 0; i < order.getItemCount(); i++) {
            OrderItem item = order.getItems()[i];
            double rowTop = tableTop - headerH - rowH * i;
            double y = rowTop - 11;
            if (i > 0) {
                c = c + pdfLine(left, rowTop, right, rowTop);
            }
            c = c + pdfTextCentre("F1", 9, 44, y, "" + (i + 1));
            c = c + pdfText("F1", 9, 64, y, item.getFootwear().getName());
            c = c + pdfTextCentre("F1", 9, 324, y,
                    hsnFor(item.getFootwear().getId()));
            c = c + pdfTextCentre("F1", 9, 370, y, item.getQuantity() + " NOS");
            c = c + pdfTextRight("F1", 9, 446, y,
                    "Rs. " + money(item.getFootwear().getPrice()));
            c = c + pdfTextCentre("F1", 9, 474, y,
                    String.format("%.0f", discRate * 100));
            c = c + pdfTextRight("F1", 9, 559, y, "Rs. " + money(rowTotals[i]));
            totalQty = totalQty + item.getQuantity();
        }
        // Total row of the table
        double totalRowTop = tableTop - headerH - rowH * order.getItemCount();
        c = c + pdfLine(left, totalRowTop, right, totalRowTop);
        double ty = totalRowTop - 11;
        c = c + pdfTextRight("F2", 9, 294, ty, "Total");
        c = c + pdfTextCentre("F2", 9, 370, ty, totalQty + " NOS");
        c = c + pdfTextRight("F2", 9, 559, ty,
                "Rs. " + money(order.calculateTotal()));

        // --- Totals breakdown (right side, under the table) ---
        double tTop = tableBottom - 10;
        c = c + pdfText("F1", 9, 380, tTop, "Subtotal:");
        c = c + pdfTextRight("F1", 9, right, tTop,
                "Rs. " + money(order.getSubtotal()));
        c = c + pdfText("F1", 9, 380, tTop - 13, "Discount:");
        c = c + pdfTextRight("F1", 9, right, tTop - 13,
                "- Rs. " + money(order.getDiscountAmount()));
        c = c + pdfText("F1", 9, 380, tTop - 26, "GST (12%):");
        c = c + pdfTextRight("F1", 9, right, tTop - 26,
                "+ Rs. " + money(order.getGstAmount()));
        c = c + pdfLine(380, tTop - 32, right, tTop - 32);
        c = c + pdfText("F2", 10, 380, tTop - 46, "Grand Total:");
        c = c + pdfTextRight("F2", 10, right, tTop - 46,
                "Rs. " + money(order.calculateTotal()));

        // --- Seal (bottom left) ---
        double sealY = 78;
        c = c + "0.10 0.16 0.35 RG\n";
        c = c + pdfCircle(105, sealY, 24);
        c = c + pdfCircle(105, sealY, 20);
        c = c + "0.10 0.16 0.35 rg\n";
        c = c + pdfTextCentre("F2", 6.5, 105, sealY + 7, "LUFFY");
        c = c + pdfTextCentre("F2", 5.5, 105, sealY - 2, "FOOTWEARS");
        c = c + pdfTextCentre("F1", 4.5, 105, sealY - 10, "BANGALORE");
        c = c + "0 0 0 rg\n";

        // --- Digital signature (bottom right) ---
        c = c + "0.10 0.16 0.35 RG\n";
        c = c + "400 82 m\n415 98 425 70 440 88 c\n450 100 460 72 475 86 c\nS\n";
        c = c + pdfText("F1", 8, 400, 100, "For Luffy Footwears");
        c = c + pdfTextRight("F1", 8, right, 60, "Authorised Signatory");
        c = c + "0 0 0 RG\n";

        // --- Thank you ---
        c = c + pdfTextCentre("F1", 8.5, 297, 28,
                "Thank you for shopping with us! We hope you enjoy your "
                + "new pair - walk with style and comfort!");

        if (writePdfFile(fileName, new String[]{c})) {
            System.out.println("Bill downloaded as " + fileName);
        }
    }

    // Sales report PDF, same Luffy Footwears TAX INVOICE style as the
    // bill: half-A4 landscape page, header, summary box, bordered
    // table, totals, seal and digital signature. Saved in BILLS as
    // Sales-Report-22-Nov-2026.pdf (with today's date).
    private static void downloadSalesReportPdf(Footwear[] products, Order[] orders,
                                               int orderCount, int[] soldQty) {
        File folder = new File("BILLS");
        if (!folder.exists()) {
            folder.mkdir();
        }
        String date = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy"));
        String fileName = "BILLS" + File.separator + "Sales-Report-" + date + ".pdf";

        double totalRevenue = 0;
        double totalDiscount = 0;
        double totalGst = 0;
        double grossSales = 0;
        int totalItems = 0;
        for (int i = 0; i < orderCount; i++) {
            totalRevenue = totalRevenue + orders[i].calculateTotal();
            totalDiscount = totalDiscount + orders[i].getDiscountAmount();
            totalGst = totalGst + orders[i].getGstAmount();
            grossSales = grossSales + orders[i].getSubtotal();
        }
        int bestIndex = 0;
        for (int i = 1; i < products.length; i++) {
            if (soldQty[i] > soldQty[bestIndex]) {
                bestIndex = i;
            }
        }
        for (int i = 0; i < products.length; i++) {
            totalItems = totalItems + soldQty[i];
        }

        double left = 30;
        double right = 565;
        double width = right - left;
        String c = "";

        // --- Header: logo mark, shop name, SALES REPORT ---
        c = c + "0.10 0.16 0.35 RG\n";
        c = c + pdfCircle(54, 372, 20);
        c = c + pdfCircle(54, 372, 15);
        c = c + "0.10 0.16 0.35 rg\n";
        c = c + pdfTextCentre("F2", 13, 54, 368, "LF");
        c = c + "0 0 0 rg\n";
        c = c + pdfText("F2", 19, 82, 378, SHOP_NAME);
        c = c + "0.45 0.45 0.45 rg\n";
        c = c + pdfText("F1", 9, 82, 364, "Walk with style and comfort");
        c = c + "0 0 0 rg\n";
        c = c + pdfTextRight("F2", 15, right, 380, "SALES REPORT");
        c = c + pdfTextRight("F1", 8, right, 366, "END OF DAY");
        c = c + "0.6 0.6 0.6 RG\n";
        c = c + pdfLine(left, 352, right, 352);

        // --- Shop details ---
        c = c + pdfText("F1", 9, left, 340, SHOP_ADDRESS);
        c = c + pdfText("F1", 9, left, 328, "Ph: " + SHOP_PHONE);
        c = c + pdfText("F1", 9, left, 316,
                "GSTIN: " + SHOP_GSTIN + "   PAN: " + SHOP_PAN);
        c = c + pdfTextRight("F1", 9, right, 340, "Date: " + date);
        c = c + pdfTextRight("F1", 9, right, 328, "Total Orders: " + orderCount);
        c = c + "0 0 0 RG\n";

        // --- Summary box ---
        double boxTop = 306;
        double boxBottom = 274;
        c = c + pdfRect(left, boxBottom, width, boxTop - boxBottom);
        c = c + pdfLine(300, boxBottom, 300, boxTop);
        c = c + pdfText("F2", 8.5, 40, 296, "Total Orders");
        c = c + pdfText("F1", 8.5, 150, 296, "" + orderCount);
        c = c + pdfText("F2", 8.5, 40, 282, "Total Revenue");
        c = c + pdfText("F1", 8.5, 150, 282, "Rs. " + money(totalRevenue));
        c = c + pdfText("F2", 8.5, 310, 296, "Most Popular");
        c = c + pdfText("F1", 8.5, 410, 296, products[bestIndex].getName()
                + " (" + soldQty[bestIndex] + " sold)");
        c = c + pdfText("F2", 8.5, 310, 282, "Total Items Sold");
        c = c + pdfText("F1", 8.5, 410, 282, totalItems + " NOS");

        // --- Sales table: Sr. | Product | Qty Sold | Rate | Revenue ---
        double[] colX = {30, 58, 300, 372, 452, 565};
        double tableTop = 266;
        double headerH = 16;
        double rowH = 15;
        int rows = 0;
        for (int i = 0; i < products.length; i++) {
            if (soldQty[i] > 0) {
                rows++;
            }
        }
        double tableBottom = tableTop - headerH - rowH * rows - rowH;
        c = c + "0.93 0.93 0.93 rg\n";
        c = c + colX[0] + " " + (tableTop - headerH) + " "
                + width + " " + headerH + " re f\n";
        c = c + "0 0 0 rg\n";
        c = c + pdfRect(left, tableBottom, width, tableTop - tableBottom);
        for (int i = 1; i < 5; i++) {
            c = c + pdfLine(colX[i], tableBottom, colX[i], tableTop);
        }
        c = c + pdfLine(left, tableTop - headerH, right, tableTop - headerH);
        c = c + pdfTextCentre("F2", 9, 44, tableTop - 11, "Sr.");
        c = c + pdfText("F2", 9, 64, tableTop - 11, "Name of Product");
        c = c + pdfTextCentre("F2", 9, 336, tableTop - 11, "Qty Sold");
        c = c + pdfTextCentre("F2", 9, 412, tableTop - 11, "Rate");
        c = c + pdfTextCentre("F2", 9, 508, tableTop - 11, "Revenue");
        int sr = 0;
        for (int i = 0; i < products.length; i++) {
            if (soldQty[i] == 0) {
                continue;
            }
            sr++;
            double rowTop = tableTop - headerH - rowH * (sr - 1);
            double y = rowTop - 10;
            if (sr > 1) {
                c = c + pdfLine(left, rowTop, right, rowTop);
            }
            c = c + pdfTextCentre("F1", 9, 44, y, "" + sr);
            c = c + pdfText("F1", 9, 64, y, products[i].getName());
            c = c + pdfTextCentre("F1", 9, 336, y, soldQty[i] + " NOS");
            c = c + pdfTextRight("F1", 9, 446, y,
                    "Rs. " + money(products[i].getPrice()));
            c = c + pdfTextRight("F1", 9, 559, y,
                    "Rs. " + money(soldQty[i] * products[i].getPrice()));
        }
        // Total row of the table
        double totalRowTop = tableTop - headerH - rowH * rows;
        c = c + pdfLine(left, totalRowTop, right, totalRowTop);
        double ty = totalRowTop - 10;
        c = c + pdfTextRight("F2", 9, 294, ty, "Total");
        c = c + pdfTextCentre("F2", 9, 336, ty, totalItems + " NOS");
        c = c + pdfTextRight("F2", 9, 559, ty, "Rs. " + money(grossSales));

        // --- Totals breakdown (right side, under the table) ---
        double tTop = tableBottom - 10;
        c = c + pdfText("F1", 9, 380, tTop, "Gross Sales:");
        c = c + pdfTextRight("F1", 9, right, tTop, "Rs. " + money(grossSales));
        c = c + pdfText("F1", 9, 380, tTop - 13, "Discount:");
        c = c + pdfTextRight("F1", 9, right, tTop - 13,
                "- Rs. " + money(totalDiscount));
        c = c + pdfText("F1", 9, 380, tTop - 26, "GST (12%):");
        c = c + pdfTextRight("F1", 9, right, tTop - 26,
                "+ Rs. " + money(totalGst));
        c = c + pdfLine(380, tTop - 32, right, tTop - 32);
        c = c + pdfText("F2", 10, 380, tTop - 46, "Net Revenue:");
        c = c + pdfTextRight("F2", 10, right, tTop - 46,
                "Rs. " + money(totalRevenue));

        // --- Seal (bottom left) ---
        double sealY = 72;
        c = c + "0.10 0.16 0.35 RG\n";
        c = c + pdfCircle(105, sealY, 24);
        c = c + pdfCircle(105, sealY, 20);
        c = c + "0.10 0.16 0.35 rg\n";
        c = c + pdfTextCentre("F2", 6.5, 105, sealY + 7, "LUFFY");
        c = c + pdfTextCentre("F2", 5.5, 105, sealY - 2, "FOOTWEARS");
        c = c + pdfTextCentre("F1", 4.5, 105, sealY - 10, "BANGALORE");
        c = c + "0 0 0 rg\n";

        // --- Digital signature (bottom right) ---
        c = c + "0.10 0.16 0.35 RG\n";
        c = c + "400 76 m\n415 92 425 64 440 82 c\n450 94 460 66 475 80 c\nS\n";
        c = c + pdfText("F1", 8, 400, 94, "For Luffy Footwears");
        c = c + pdfTextRight("F1", 8, right, 54, "Authorised Signatory");
        c = c + "0 0 0 RG\n";

        // --- Footer ---
        c = c + pdfTextCentre("F1", 8.5, 297, 24,
                "This is a computer-generated report.");
        c = c + pdfTextRight("F1", 7, right, 14, "Page 1 of 2");

        // --- Page 2: charts ---
        String p2 = "";
        p2 = p2 + "0.10 0.16 0.35 RG\n";
        p2 = p2 + pdfCircle(54, 372, 20);
        p2 = p2 + pdfCircle(54, 372, 15);
        p2 = p2 + "0.10 0.16 0.35 rg\n";
        p2 = p2 + pdfTextCentre("F2", 13, 54, 368, "LF");
        p2 = p2 + "0 0 0 rg\n";
        p2 = p2 + pdfText("F2", 19, 82, 378, SHOP_NAME);
        p2 = p2 + "0.45 0.45 0.45 rg\n";
        p2 = p2 + pdfText("F1", 9, 82, 364, "Walk with style and comfort");
        p2 = p2 + "0 0 0 rg\n";
        p2 = p2 + pdfTextRight("F2", 15, right, 380, "SALES REPORT");
        p2 = p2 + pdfTextRight("F1", 8, right, 366, "SALES CHARTS");
        p2 = p2 + "0.6 0.6 0.6 RG\n";
        p2 = p2 + pdfLine(left, 352, right, 352);
        p2 = p2 + pdfText("F1", 9, left, 340, SHOP_ADDRESS);
        p2 = p2 + pdfText("F1", 9, left, 328, "Ph: " + SHOP_PHONE);
        p2 = p2 + pdfText("F1", 9, left, 316,
                "GSTIN: " + SHOP_GSTIN + "   PAN: " + SHOP_PAN);
        p2 = p2 + pdfTextRight("F1", 9, right, 340, "Date: " + date);
        p2 = p2 + pdfTextRight("F1", 9, right, 328, "Total Orders: " + orderCount);
        p2 = p2 + "0 0 0 RG\n";

        // Bar chart: revenue by product
        p2 = p2 + pdfText("F2", 12, left, 300, "Revenue by Product (Rs.)");
        double maxRevenue = 0;
        for (int i = 0; i < products.length; i++) {
            double rev = soldQty[i] * products[i].getPrice();
            if (rev > maxRevenue) {
                maxRevenue = rev;
            }
        }
        double barY = 286;
        for (int i = 0; i < products.length; i++) {
            if (soldQty[i] == 0) {
                continue;
            }
            p2 = p2 + pdfHBar(barY, products[i].getName(),
                    soldQty[i] * products[i].getPrice(), maxRevenue, 340);
            barY = barY - 20;
        }

        // Pie chart: revenue share, with a legend on the right
        p2 = p2 + pdfText("F2", 12, left, 150, "Revenue Share");
        double[][] pieColors = {{0.10, 0.16, 0.35}, {0.15, 0.40, 0.70},
                {0.35, 0.65, 0.90}, {0.55, 0.60, 0.65},
                {0.75, 0.75, 0.75}, {0.20, 0.20, 0.20}};
        double pieX = 170;
        double pieY = 82;
        double pieR = 55;
        double angle = 90; // start at the top, go clockwise
        int colorIndex = 0;
        double legendY = 132;
        for (int i = 0; i < products.length; i++) {
            if (soldQty[i] == 0) {
                continue;
            }
            double rev = soldQty[i] * products[i].getPrice();
            double share = rev / grossSales;
            double sweep = share * 360;
            p2 = p2 + pdfPieSlice(pieX, pieY, pieR, angle, sweep,
                    pieColors[colorIndex]);
            angle = angle - sweep;
            double[] col = pieColors[colorIndex];
            p2 = p2 + col[0] + " " + col[1] + " " + col[2] + " rg\n";
            p2 = p2 + "300 " + (legendY - 3) + " 10 10 re f\n0 0 0 rg\n";
            p2 = p2 + pdfText("F1", 9, 318, legendY, products[i].getName());
            p2 = p2 + pdfTextRight("F1", 9, right, legendY,
                    String.format("%.0f%%", share * 100));
            legendY = legendY - 16;
            colorIndex++;
        }
        p2 = p2 + pdfTextRight("F1", 7, right, 14, "Page 2 of 2");

        if (writePdfFile(fileName, new String[]{c, p2})) {
            System.out.println("Sales report downloaded as " + fileName);
        }
    }

    // Writes the finished PDF file: header, one page object and one
    // content stream per page, plus the two fonts, then the
    // cross-reference table. Each page is half A4, landscape
    // (595 x 420 points). Returns true if the file was written.
    // pages[] holds one content stream per page.
    private static boolean writePdfFile(String fileName, String[] pages) {
        int n = pages.length;
        int fontF1 = 3 + 2 * n;
        int fontF2 = 4 + 2 * n;
        int totalObjects = 4 + 2 * n;

        // Everything in the file is plain ASCII, so the length of
        // the text is the same as its length in bytes.
        String pdf = "%PDF-1.4\n";
        int[] offset = new int[totalObjects + 1];
        offset[1] = pdf.length();
        pdf = pdf + "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n";
        offset[2] = pdf.length();
        String kids = "[";
        for (int i = 0; i < n; i++) {
            kids = kids + (3 + 2 * i) + " 0 R ";
        }
        kids = kids + "]";
        pdf = pdf + "2 0 obj\n<< /Type /Pages /Kids " + kids
                + " /Count " + n + " >>\nendobj\n";
        for (int i = 0; i < n; i++) {
            int pageObj = 3 + 2 * i;
            int contentObj = 4 + 2 * i;
            offset[pageObj] = pdf.length();
            pdf = pdf + pageObj + " 0 obj\n<< /Type /Page /Parent 2 0 R "
                    + "/MediaBox [0 0 595 420] /Resources << /Font << /F1 "
                    + fontF1 + " 0 R /F2 " + fontF2 + " 0 R >> >> "
                    + "/Contents " + contentObj + " 0 R >>\nendobj\n";
            offset[contentObj] = pdf.length();
            pdf = pdf + contentObj + " 0 obj\n<< /Length " + pages[i].length()
                    + " >>\nstream\n" + pages[i] + "\nendstream\nendobj\n";
        }
        offset[fontF1] = pdf.length();
        pdf = pdf + fontF1 + " 0 obj\n<< /Type /Font /Subtype /Type1 "
                + "/BaseFont /Helvetica >>\nendobj\n";
        offset[fontF2] = pdf.length();
        pdf = pdf + fontF2 + " 0 obj\n<< /Type /Font /Subtype /Type1 "
                + "/BaseFont /Helvetica-Bold >>\nendobj\n";
        int xrefAt = pdf.length();
        pdf = pdf + "xref\n0 " + (totalObjects + 1)
                + "\n0000000000 65535 f \n";
        for (int i = 1; i <= totalObjects; i++) {
            pdf = pdf + String.format("%010d 00000 n \n", offset[i]);
        }
        pdf = pdf + "trailer\n<< /Size " + (totalObjects + 1)
                + " /Root 1 0 R >>\nstartxref\n" + xrefAt + "\n%%EOF";

        // Unit V - try-with-resources: the file is closed automatically.
        try (FileOutputStream out = new FileOutputStream(fileName)) {
            out.write(pdf.getBytes(StandardCharsets.US_ASCII));
            return true;
        } catch (IOException e) {
            System.out.println("Could not save the PDF: " + e.getMessage());
            return false;
        }
    }

    private static void salesReport(Footwear[] products, Order[] orders,
                                    int orderCount, int[] soldQty) {
        System.out.println("\n--- Sales Report (End of Day) ---");
        if (orderCount == 0) {
            System.out.println("No orders yet today.");
            return;
        }
        double totalRevenue = 0;
        for (int i = 0; i < orderCount; i++) {
            totalRevenue += orders[i].calculateTotal();
        }
        System.out.println("Total orders : " + orderCount);
        System.out.printf("Total revenue: Rs.%.2f%n", totalRevenue);

        // Most popular product = highest soldQty
        int bestIndex = 0;
        for (int i = 1; i < products.length; i++) {
            if (soldQty[i] > soldQty[bestIndex]) {
                bestIndex = i;
            }
        }
        System.out.println("Most popular : " + products[bestIndex].getName()
                + " (" + soldQty[bestIndex] + " sold)");
    }

    // ---------- Safe input: never crash on letters / bad input ----------

    // Reads a whole line and parses it. Letters where a number is expected
    // just print a message and ask again - the program never crashes.
    private static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!sc.hasNextLine()) {
                return 5; // input ended: exit cleanly instead of crashing
            }
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input! Please enter a number.");
            }
        }
    }

    private static String readLine(Scanner sc, String prompt) {
        System.out.print(prompt);
        if (!sc.hasNextLine()) {
            return "";
        }
        return sc.nextLine().trim();
    }

    // Unit I - char: 'R' for Regular, 'M' for Member
    private static char readCustomerType(Scanner sc) {
        while (true) {
            System.out.print("Customer type (R for Regular / M for Member): ");
            String line = sc.nextLine().trim().toUpperCase();
            if (line.length() > 0 && (line.charAt(0) == 'R' || line.charAt(0) == 'M')) {
                return line.charAt(0);
            }
            System.out.println("Invalid type! Enter R or M.");
        }
    }
}
