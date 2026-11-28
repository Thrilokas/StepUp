# StepUp — Java Hackathon Problem 26

Menu-driven Java console billing program for a shoe store.
Java 17+ (tested on Java 21). Console only. **Arrays only.**

## How to run

```bash
# from this folder
javac -d out $(find src -name "*.java")
java -cp out stepup.Main
```

Or use the script:

```bash
./run.sh
```

Strictly console only, as the problem states: no web app, no GUI.
(The Swing window and HTML touch demo built earlier were moved out
of this project to `stepup-extras/` — they are NOT part of the
submission.)

On Windows:

```bat
javac -d out src\stepup\Main.java src\stepup\model\*.java src\stepup\exception\*.java
java -cp out stepup.Main
```

## Menu

```
1. View product list
2. New order
3. View bill
4. Sales report
5. Exit
```

In a new order: enter customer name, then `R` (Regular) or `M` (Member).
Then enter product id + quantity again and again.
`-1` removes the last product added (undo). `0` finishes the order.

Extra feature: in View Bill (menu 3), after the bill is printed the
program asks `Download bill as PDF? (Y/N):`. Type `Y` and it saves
the bill as e.g. `BILLS/SHO1-bill.pdf` — a real 1-page
PDF, made with only the Java standard library, no extra library
needed. All downloaded bills go into a `BILLS` folder (created
automatically the first time a bill is saved), so the main folder
stays clean. Type `N` (or anything else) and no file is saved.

The PDF is a professional TAX INVOICE on a half-A4 landscape page
(595 x 420 points), like a real shop bill: Luffy Footwears logo,
JP Nagar, Bangalore, Ph: +91 7398379277, GSTIN 29AAKFL4821P1Z5
(sample number) and PAN AAKFL4821P at the top; customer details
and Invoice No. / Invoice Date in a box; then a bordered table
(Sr. No. | Name of Product / Service | HSN / SAC | Qty | Rate |
Disc. (%) | Total) with a total row; Subtotal / Discount /
GST (12%) / Grand Total below it; a round Luffy Footwears seal
and a digital signature with "Authorised Signatory" at the
bottom, plus a thank-you line. Shop details are constants at
the top of Main.java, so they can be changed in one place.

Extra feature: in Sales Report (menu 4), after the report is
printed the program asks `Download sales report as PDF? (Y/N):`.
Type `Y` and it saves e.g. `BILLS/Sales-Report-22-Nov-2026.pdf`
in the same BILLS folder — same half-A4 TAX INVOICE style as the
bill (logo, shop details, seal, signature): a summary box (Total
Orders, Total Revenue, Most Popular, Total Items Sold), a bordered
table (Sr. No. | Name of Product | Qty Sold | Rate | Revenue) with
a total row, and Gross Sales / Discount / GST (12%) / Net Revenue
below it. Only products that were actually sold appear in the
table. Nothing is asked if there are no orders yet.

The sales report PDF is 2 pages: page 1 is the table above,
page 2 is charts — a bar chart of Revenue by Product and a pie
chart of Revenue Share with a legend (colour + product + %).
Both pages are half-A4 landscape, same Luffy Footwears header,
and carry "Page 1 of 2" / "Page 2 of 2" at the bottom. The bill
PDF is still 1 page. All amounts show Rs. (Indian Rupees).

## Billing

```
Subtotal -> minus discount -> plus 12% GST on the discounted amount
Regular: 0% discount | Member: 10% discount | GST: 12%
```

Token: odd token → Counter 1, even token → Counter 2
(`token & 1` in `Order.getCounter()`)

## Products

| ID | Name | Category | Price | Stock |
|----|------|----------|-------|-------|
| 101 | Running Shoes | Sports | ₹2,499 | 12 |
| 102 | Formal Shoes | Formal | ₹1,999 | 10 |
| 103 | Canvas Sneakers | Casual | ₹1,299 | 15 |
| 104 | Flip Flops | Casual | ₹299 | 40 |
| 105 | School Shoes | School | ₹899 | 25 |
| 106 | Sports Socks (3 pairs) | Accessory | ₹249 | 30 |

Stock below 10 shows `LOW`, else `OK`.

## Files

```
src/stepup/Main.java                  - menu (do-while + switch), safe input,
                                        order flow, view bill, sales report
src/stepup/model/Footwear.java        - product, LOW/OK with ?:
src/stepup/model/Person.java          - base class, final getStoreName()
src/stepup/model/Customer.java        - abstract, super(), final welcome message
src/stepup/model/Regular.java         - 0% discount
src/stepup/model/Member.java          - 10% discount
src/stepup/model/Order.java           - SHO1/SHO2 (static counter), recursive
                                        subtotal, overloaded addItem/printBill,
                                        Billable, token & 1
src/stepup/model/OrderItem.java       - one product + quantity on a bill
src/stepup/model/ItemStack.java       - own stack (array) for undo (-1)
src/stepup/model/Billable.java        - interface: calculateTotal(), printBill()
src/stepup/exception/FootwearNotFoundException.java   - checked exception
src/stepup/exception/InsufficientStockException.java  - checked exception
AI_LOG.txt                            - what was asked to AI, what was changed
```

## Test cases — all verified

| Case | Order | Expected | Got |
|------|-------|----------|-----|
| 1 | Regular: 2× Running Shoes, 1× School Shoes | ₹6,604.64 | ₹6,604.64 ✓ |
| 2 | Member: 3× Formal Shoes, 2× Sports Socks (3 pairs) | ₹6,546.96 | ₹6,546.96 ✓ |
| 3 | Regular: 11× Formal Shoes | InsufficientStockException, stock stays 10 | ✓ — error shown, order cancelled, stock still 10 |
| 4 | Product id 999 | FootwearNotFoundException, program continues | ✓ — error shown, next item still works |

Also verified: undo with `-1`, view bill by `SHO1`, sales report
(2 orders → ₹13,151.60, most popular Formal Shoes, 3 sold), letters where a
number is expected (`abc` at the menu → "Invalid input", no crash),
negative quantity rejected, and stock dropping below 10 shows `LOW`
(3× Formal Shoes → stock 7, LOW).

**Important:** stock is deducted only after the order is finished with `0`.
A rejected item never changes stock.

## What each unit uses — for the checkpoints

- **Unit I:** `Footwear[]`, `Order[]`, `int`, `double`, `char`, `boolean`,
  `final double GST = 0.12` (in `Main` and `Order`)
- **Unit II:** `do-while` + `switch` in `Main`, `?:` in `Footwear.getStatus()`,
  `token & 1` in `Order.getCounter()`
- **Unit III:** recursive `Order.calculateSubtotalRecursive()`,
  `ItemStack` for undo, constructors with `this`, overloaded
  `addItem()` / `printBill()`, `static` counter in `Order`
- **Unit IV:** packages `stepup.model` / `stepup.exception`,
  `Person → abstract Customer → Regular / Member` with `super`,
  overridden `getDiscountRate()`, `Billable` interface,
  `final` methods in `Person` / `Customer`, `toString()` everywhere
- **Unit V:** `throws` in `findFootwear()`, `throw` for both checked
  exceptions, multiple `catch`, nested `try`, `finally`,
  `try-with-resources` for the `Scanner` in `main()`
