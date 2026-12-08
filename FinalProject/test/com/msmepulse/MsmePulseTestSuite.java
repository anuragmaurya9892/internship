package com.msmepulse;

import com.msmepulse.dao.ProductDAO;
import com.msmepulse.exception.DuplicateRecordException;
import com.msmepulse.exception.InsufficientStockException;
import com.msmepulse.exception.InvalidStateTransitionException;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Expense;
import com.msmepulse.model.Insight;
import com.msmepulse.model.Message;
import com.msmepulse.model.Product;
import com.msmepulse.model.ProfitReportSummary;
import com.msmepulse.model.Purchase;
import com.msmepulse.model.Sale;
import com.msmepulse.model.StockMovement;
import com.msmepulse.model.Supplier;
import com.msmepulse.model.User;
import com.msmepulse.service.AdminService;
import com.msmepulse.service.AuthService;
import com.msmepulse.service.ExpenseService;
import com.msmepulse.service.ImapReplySyncService;
import com.msmepulse.service.InsightService;
import com.msmepulse.service.MessageService;
import com.msmepulse.service.PasswordResetService;
import com.msmepulse.service.ProductService;
import com.msmepulse.service.PurchaseService;
import com.msmepulse.service.ReportService;
import com.msmepulse.service.SalesService;
import com.msmepulse.service.SmtpMailService;
import com.msmepulse.service.SupplierService;
import com.msmepulse.util.DBConnection;
import com.msmepulse.util.DateUtil;
import com.msmepulse.util.PasswordUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * End-to-end automated verification suite covering PRD v1.0 Acceptance Tests,
 * DAO scoping, transactional rollbacks, concurrent stock locking, and CSV export.
 */
public class MsmePulseTestSuite {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== MSME Pulse v1.0 Automated Verification Suite ===");
        String runTag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        AuthService authService = new AuthService();
        ProductService productService = new ProductService();
        SupplierService supplierService = new SupplierService();
        PurchaseService purchaseService = new PurchaseService();
        SalesService salesService = new SalesService();
        ExpenseService expenseService = new ExpenseService();
        ReportService reportService = new ReportService();
        InsightService insightService = new InsightService();
        ProductDAO productDAO = new ProductDAO();

        // 1. Password hashing check
        runTest("PasswordUtil PBKDF2 hash and constant-time verification", () -> {
            String hash = PasswordUtil.hashPassword("Secret@2026");
            assertTrue(hash.startsWith("pbkdf2$"), "Hash should use PBKDF2 prefix");
            assertTrue(PasswordUtil.verifyPassword("Secret@2026", hash), "Valid password must verify");
            assertTrue(!PasswordUtil.verifyPassword("Wrong@2026", hash), "Invalid password must fail");
        });

        // 2. Valid registration + duplicate email rejection + invalid login check
        final User[] tenantA = new User[1];
        final User[] tenantB = new User[1];
        String emailA = "test.owner.a." + runTag.toLowerCase() + "@msmepulse.test";
        String emailB = "test.owner.b." + runTag.toLowerCase() + "@msmepulse.test";

        runTest("Valid business registration creates business + owner + default categories", () -> {
            tenantA[0] = authService.registerBusinessOwner(
                    "Alpha Retail " + runTag, "Retail Store", "Aarav Mehta",
                    emailA, "+91-9810000001", "Pass1234!", "Pass1234!", "Pune"
            );
            assertTrue(tenantA[0].getId() > 0 && tenantA[0].getBusinessId() > 0, "IDs must be generated");
            assertTrue(!productService.listCategories(tenantA[0].getBusinessId()).isEmpty(), "Default categories created");

            tenantB[0] = authService.registerBusinessOwner(
                    "Beta Traders " + runTag, "Wholesale & Retail", "Neha Nair",
                    emailB, "+91-9810000002", "Pass1234!", "Pass1234!", "Mumbai"
            );
            assertTrue(tenantB[0].getBusinessId() != tenantA[0].getBusinessId(), "Distinct businesses created");
        });

        runTest("Duplicate email registration is rejected", () -> {
            assertThrows(DuplicateRecordException.class, () ->
                    authService.registerBusinessOwner(
                            "Dup Biz", "Retail Store", "Dup Owner",
                            emailA, "+91-9810000003", "Pass1234!", "Pass1234!", "Delhi"
                    )
            );
        });

        runTest("Invalid login is denied with generic error message", () -> {
            try {
                authService.authenticate(emailA, "WrongPass99");
                throw new AssertionError("Expected ValidationException");
            } catch (ValidationException e) {
                assertTrue("Invalid email or password.".equals(e.getMessage()),
                        "Must not leak whether email or password was incorrect");
            }
            AuthService.AuthResult ok = authService.authenticate(emailA, "Pass1234!");
            assertTrue(ok.user().getId() == tenantA[0].getId(), "Valid login must succeed");
        });

        // 3. Product creation + OPENING stock movement + duplicate SKU check
        final long[] prodA1Id = new long[1];
        final long[] prodA2Id = new long[1];
        runTest("Create product with opening stock records OPENING stock movement", () -> {
            Product p1 = new Product();
            p1.setName("Premium Basmati " + runTag);
            p1.setSku("SKU-A1-" + runTag);
            p1.setPurchasePrice(new BigDecimal("100.00"));
            p1.setSellingPrice(new BigDecimal("150.00"));
            p1.setStockQuantity(10);
            p1.setMinimumStock(4);
            prodA1Id[0] = productService.createProduct(tenantA[0].getBusinessId(), tenantA[0].getId(), p1);

            List<StockMovement> moves = productService.listMovements(tenantA[0].getBusinessId(), prodA1Id[0]);
            assertTrue(moves.size() == 1 && "OPENING".equals(moves.get(0).getMovementType())
                    && moves.get(0).getQuantityChange() == 10, "OPENING stock movement recorded");

            Product p2 = new Product();
            p2.setName("Cooking Oil " + runTag);
            p2.setSku("SKU-A2-" + runTag);
            p2.setPurchasePrice(new BigDecimal("200.00"));
            p2.setSellingPrice(new BigDecimal("260.00"));
            p2.setStockQuantity(3);
            p2.setMinimumStock(5);
            prodA2Id[0] = productService.createProduct(tenantA[0].getBusinessId(), tenantA[0].getId(), p2);
        });

        runTest("Duplicate SKU within same business is rejected", () -> {
            Product dup = new Product();
            dup.setName("Duplicate SKU Item");
            dup.setSku("SKU-A1-" + runTag);
            dup.setPurchasePrice(new BigDecimal("50.00"));
            dup.setSellingPrice(new BigDecimal("70.00"));
            dup.setStockQuantity(5);
            dup.setMinimumStock(1);
            assertThrows(DuplicateRecordException.class, () ->
                    productService.createProduct(tenantA[0].getBusinessId(), tenantA[0].getId(), dup)
            );
        });

        // 4. Cross-business isolation (BR-01)
        runTest("Cross-business product access is denied", () -> {
            assertThrows(ResourceNotFoundException.class, () ->
                    productService.getProduct(tenantB[0].getBusinessId(), prodA1Id[0])
            );
            assertThrows(ResourceNotFoundException.class, () ->
                    salesService.createSale(tenantB[0].getBusinessId(), tenantB[0].getId(),
                            List.of(new SalesService.SaleLineRequest(prodA1Id[0], 1)))
            );
        });

        // 5. Valid sale reduces stock & snapshots unit cost; oversell rejects and rolls back atomically
        runTest("Valid sale reduces stock, creates SALE movement, and calculates server total", () -> {
            Sale sale = salesService.createSale(tenantA[0].getBusinessId(), tenantA[0].getId(),
                    List.of(new SalesService.SaleLineRequest(prodA1Id[0], 4)));
            assertTrue(new BigDecimal("600.00").compareTo(sale.getTotalAmount()) == 0, "Total must be 4 x 150 = 600.00");
            assertTrue(new BigDecimal("100.00").compareTo(sale.getItems().get(0).getUnitCostSnapshot()) == 0, "Unit cost snapshotted");

            Product after = productService.getProduct(tenantA[0].getBusinessId(), prodA1Id[0]);
            assertTrue(after.getStockQuantity() == 6, "Stock must drop from 10 to 6");
        });

        runTest("Multi-line sale exceeding stock on second item rolls back ALL stock changes", () -> {
            // prodA1 has stock 6, prodA2 has stock 3. Requesting qty 2 of A1 and qty 5 of A2 must fail & leave A1 at 6.
            assertThrows(InsufficientStockException.class, () ->
                    salesService.createSale(tenantA[0].getBusinessId(), tenantA[0].getId(),
                            List.of(
                                    new SalesService.SaleLineRequest(prodA1Id[0], 2),
                                    new SalesService.SaleLineRequest(prodA2Id[0], 5)
                            ))
            );
            assertTrue(productService.getProduct(tenantA[0].getBusinessId(), prodA1Id[0]).getStockQuantity() == 6,
                    "Prod A1 stock must remain 6 after rollback");
            assertTrue(productService.getProduct(tenantA[0].getBusinessId(), prodA2Id[0]).getStockQuantity() == 3,
                    "Prod A2 stock must remain 3 after rollback");
        });

        // 6. Concurrency test: Two simultaneous sales against stock=6, each requesting 4 units -> exactly ONE succeeds, stock never goes negative
        runTest("Concurrent sales against limited stock allow exactly one winner and never go negative", () -> {
            ExecutorService pool = Executors.newFixedThreadPool(2);
            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);
            AtomicInteger successes = new AtomicInteger(0);
            AtomicInteger stockFailures = new AtomicInteger(0);

            Runnable task = () -> {
                ready.countDown();
                try {
                    start.await();
                    salesService.createSale(tenantA[0].getBusinessId(), tenantA[0].getId(),
                            List.of(new SalesService.SaleLineRequest(prodA1Id[0], 4)));
                    successes.incrementAndGet();
                } catch (InsufficientStockException e) {
                    stockFailures.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            };

            Future<?> f1 = pool.submit(task);
            Future<?> f2 = pool.submit(task);
            try {
                ready.await();
                start.countDown();
                f1.get();
                f2.get();
            } catch (Exception e) {
                throw new RuntimeException(e);
            } finally {
                pool.shutdownNow();
            }

            int remainingStock = productService.getProduct(tenantA[0].getBusinessId(), prodA1Id[0]).getStockQuantity();
            assertTrue(successes.get() == 1, "Exactly 1 concurrent sale must succeed (actual=" + successes.get() + ")");
            assertTrue(stockFailures.get() == 1, "Exactly 1 concurrent sale must fail with InsufficientStockException");
            assertTrue(remainingStock == 2, "Remaining stock must be 6 - 4 = 2 (actual=" + remainingStock + ")");
        });

        // 7. Purchase workflow: DRAFT leaves stock unchanged -> RECEIVE increases stock once -> second RECEIVE rejected
        runTest("Purchase DRAFT -> RECEIVED updates stock once and blocks double-receive", () -> {
            Supplier sup = new Supplier();
            sup.setName("Reliable Supply Co " + runTag);
            sup.setPhone("+91-9811112222");
            long supId = supplierService.createSupplier(tenantA[0].getBusinessId(), sup);

            int stockBefore = productService.getProduct(tenantA[0].getBusinessId(), prodA1Id[0]).getStockQuantity();
            Purchase draft = purchaseService.createDraftPurchase(
                    tenantA[0].getBusinessId(), tenantA[0].getId(), supId,
                    List.of(new PurchaseService.PurchaseLineRequest(prodA1Id[0], 10, new BigDecimal("98.00")))
            );
            assertTrue("DRAFT".equals(draft.getStatus()), "New purchase must be DRAFT");
            assertTrue(productService.getProduct(tenantA[0].getBusinessId(), prodA1Id[0]).getStockQuantity() == stockBefore,
                    "DRAFT purchase must NOT change stock");

            Purchase received = purchaseService.receivePurchase(tenantA[0].getBusinessId(), tenantA[0].getId(), draft.getId());
            assertTrue("RECEIVED".equals(received.getStatus()), "Purchase status must become RECEIVED");
            assertTrue(productService.getProduct(tenantA[0].getBusinessId(), prodA1Id[0]).getStockQuantity() == stockBefore + 10,
                    "Stock must increase by 10 after receive");

            assertThrows(InvalidStateTransitionException.class, () ->
                    purchaseService.receivePurchase(tenantA[0].getBusinessId(), tenantA[0].getId(), draft.getId())
            );
            assertTrue(productService.getProduct(tenantA[0].getBusinessId(), prodA1Id[0]).getStockQuantity() == stockBefore + 10,
                    "Double-receive attempt must NOT alter stock");
        });

        // 8. Inactive product cannot be sold (BR-12)
        runTest("Inactive product cannot be used in new sales", () -> {
            productService.setActive(tenantA[0].getBusinessId(), prodA2Id[0], false);
            assertThrows(ValidationException.class, () ->
                    salesService.createSale(tenantA[0].getBusinessId(), tenantA[0].getId(),
                            List.of(new SalesService.SaleLineRequest(prodA2Id[0], 1)))
            );
            productService.setActive(tenantA[0].getBusinessId(), prodA2Id[0], true);
        });

        // 9. Expense recording + Profit calculation reconciliation + Low-stock + Insights + CSV export
        runTest("Expenses, estimated profit reconciliation, low-stock alerts, insights, and CSV export", () -> {
            Expense exp = new Expense();
            exp.setCategory("Utilities");
            exp.setAmount(new BigDecimal("150.00"));
            exp.setExpenseDate(DateUtil.today());
            exp.setDescription("Electricity bill " + runTag);
            expenseService.createExpense(tenantA[0].getBusinessId(), tenantA[0].getId(), exp);

            LocalDate today = DateUtil.today();
            ProfitReportSummary pr = reportService.getProfitReport(tenantA[0].getBusinessId(), today.minusDays(1), today);
            // Total sold: 8 units of prodA1 @ 150 = 1200 revenue, COGS = 8 x 100 = 800, gross = 400, expenses = 150, opProfit = 250
            assertTrue(new BigDecimal("1200.00").compareTo(pr.getSalesRevenue()) == 0, "Revenue should be 1200.00");
            assertTrue(new BigDecimal("800.00").compareTo(pr.getCostOfGoodsSold()) == 0, "COGS should be 800.00");
            assertTrue(new BigDecimal("400.00").compareTo(pr.getGrossProfit()) == 0, "Gross profit should be 400.00");
            assertTrue(new BigDecimal("150.00").compareTo(pr.getOperatingExpenses()) == 0, "Expenses should be 150.00");
            assertTrue(new BigDecimal("250.00").compareTo(pr.getEstimatedOperatingProfit()) == 0, "Operating profit should be 250.00");

            List<Product> lowStock = productDAO.findLowStock(tenantA[0].getBusinessId());
            assertTrue(lowStock.stream().anyMatch(p -> p.getId() == prodA2Id[0]), "Prod A2 (stock 3 <= min 5) must appear in low-stock alerts");

            List<Insight> insights = insightService.generateInsights(tenantA[0].getBusinessId(), 30);
            assertTrue(!insights.isEmpty(), "Insights engine must generate deterministic insights");

            String csv = reportService.exportCsv(tenantA[0].getBusinessId(), "profit", today.minusDays(1), today, "DAILY");
            assertTrue(csv.contains("Estimated Operating Profit") && csv.contains("250.00"), "CSV export must include profit summary");
        });

        // 10. Business <-> Admin SMTP messaging, CRLF header sanitization, tenant isolation, and status notifications
        MessageService messageService = new MessageService();
        AdminService adminService = new AdminService();
        runTest("Business <-> Admin messaging, header sanitization, and tenant isolation", () -> {
            assertTrue("Clean Subject".equals(SmtpMailService.sanitizeHeader("Clean\r\nSubject")),
                    "CRLF characters must be stripped from SMTP headers");

            User admin = messageService.getPrimaryAdmin();
            assertTrue(admin != null && admin.getEmail() != null && !admin.getEmail().isBlank(),
                    "Active platform admin must exist");

            Message ownerMsg = messageService.sendOwnerToAdmin(
                    tenantA[0].getBusinessId(),
                    tenantA[0].getId(),
                    "Billing question " + runTag,
                    "Please clarify monthly billing options."
            );
            assertTrue(ownerMsg != null && "OWNER".equals(ownerMsg.getSenderRole()), "Owner message must be saved");
            assertTrue(admin.getEmail().equalsIgnoreCase(ownerMsg.getRecipientEmail()),
                    "Owner message must target primary admin email");

            // Tenant B must not see or retry Tenant A's messages
            List<Message> tenantBMessages = messageService.listForOwnerAndMarkRead(tenantB[0].getBusinessId());
            assertTrue(tenantBMessages.stream().noneMatch(m -> m.getId() == ownerMsg.getId()),
                    "Tenant B must not see Tenant A messages");
            assertThrows(ResourceNotFoundException.class, () ->
                    messageService.resendEmailForOwner(tenantB[0].getBusinessId(), ownerMsg.getId()));

            // Admin replies to Tenant A
            Message adminReply = messageService.sendAdminToOwner(
                    admin.getId(),
                    tenantA[0].getBusinessId(),
                    "Re: Billing question " + runTag,
                    "Happy to help — your account is on the free plan."
            );
            assertTrue(adminReply != null && "ADMIN".equals(adminReply.getSenderRole()), "Admin reply must be saved");
            assertTrue(tenantA[0].getEmail().equalsIgnoreCase(adminReply.getRecipientEmail()),
                    "Admin reply must target Tenant A owner email");
            assertTrue(messageService.countUnreadForOwner(tenantA[0].getBusinessId()) >= 1,
                    "Unread count for owner must reflect admin reply");
            List<Message> tenantAMessages = messageService.listForOwnerAndMarkRead(tenantA[0].getBusinessId());
            assertTrue(tenantAMessages.size() >= 2, "Tenant A must see both sent message and admin reply");
            assertTrue(messageService.countUnreadForOwner(tenantA[0].getBusinessId()) == 0,
                    "Listing owner messages must mark admin messages read");
        });

        runTest("Admin account status change logs automated notification message", () -> {
            User admin = messageService.getPrimaryAdmin();
            adminService.updateBusinessStatus(admin.getId(), tenantB[0].getBusinessId(), "SUSPENDED");
            adminService.updateBusinessStatus(admin.getId(), tenantB[0].getBusinessId(), "ACTIVE");
            List<Message> notices = messageService.listForOwnerAndMarkRead(tenantB[0].getBusinessId());
            assertTrue(notices.stream().anyMatch(m -> m.getSubject().contains("Account Suspended")),
                    "Suspending a business must log an Account Suspended notification");
            assertTrue(notices.stream().anyMatch(m -> m.getSubject().contains("Account Activated")),
                    "Activating a business must log an Account Activated notification");
        });

        runTest("IMAP reply parser strips Gmail quotes and extracts business thread tags", () -> {
            assertTrue(Long.valueOf(42L).equals(
                    ImapReplySyncService.extractBusinessIdFromSubject("Re: [MSME Pulse #B42 - Sharma Traders] Stock query")),
                    "Business tag #B42 must be extracted from reply subject");
            assertTrue("Re: Stock query".equals(
                    ImapReplySyncService.cleanSubject("Re: [MSME Pulse #B42 - Sharma Traders] Stock query")),
                    "MSME Pulse tag must be stripped cleanly from displayed subject");
            String rawGmailReply = "Thanks! We received the shipment today.\n\nOn Tue, Dec 8, 2026 at 7:45 AM MSME Pulse Admin <admin@example.com> wrote:\n> Original message body";
            assertTrue("Thanks! We received the shipment today.".equals(
                    ImapReplySyncService.stripQuotedReply(rawGmailReply)),
                    "Gmail quoted reply history must be stripped");
        });

        // 11. Forgot / Reset Password flow (single-use SHA-256 token + no enumeration)
        PasswordResetService passwordResetService = new PasswordResetService();
        runTest("Forgot/Reset password issues single-use token, updates password, and blocks replay", () -> {
            PasswordResetService.ResetRequestResult unknownRes =
                    passwordResetService.requestPasswordReset("nobody." + runTag.toLowerCase() + "@msmepulse.test",
                            "http://localhost:8080/msmepulse");
            assertTrue(!unknownRes.tokenIssued() && unknownRes.rawToken() == null,
                    "Unknown email must not issue a reset token");

            PasswordResetService.ResetRequestResult res =
                    passwordResetService.requestPasswordReset(emailA, "http://localhost:8080/msmepulse");
            assertTrue(res.tokenIssued() && res.rawToken() != null && res.rawToken().length() >= 32,
                    "Active user must receive a high-entropy reset token");

            User validated = passwordResetService.validateResetToken(res.rawToken());
            assertTrue(validated != null && validated.getId() == tenantA[0].getId(),
                    "Reset token must validate to the matching active user");

            passwordResetService.resetPassword(res.rawToken(), "NewPass99!", "NewPass99!");

            // Old password must fail, new password must succeed
            assertThrows(ValidationException.class, () -> authService.authenticate(emailA, "Pass1234!"));
            AuthService.AuthResult authAfterReset = authService.authenticate(emailA, "NewPass99!");
            assertTrue(authAfterReset.user().getId() == tenantA[0].getId(),
                    "User must authenticate with the new reset password");

            // Replay of the same token must be rejected
            assertTrue(passwordResetService.validateResetToken(res.rawToken()) == null,
                    "Used reset token must no longer validate");
            assertThrows(ValidationException.class, () ->
                    passwordResetService.resetPassword(res.rawToken(), "AnotherPass1!", "AnotherPass1!"));
        });

        // Clean up synthetic test tenants so test runs leave zero test users in the database
        cleanupTestBusiness(tenantA[0]);
        cleanupTestBusiness(tenantB[0]);

        System.out.println("====================================================");
        System.out.println("Tests Passed: " + passed + " | Tests Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void cleanupTestBusiness(User tenantUser) {
        if (tenantUser == null || tenantUser.getBusinessId() <= 0) {
            return;
        }
        long businessId = tenantUser.getBusinessId();
        String[] childTables = {
                "messages", "stock_movements", "expenses", "purchase_items", "purchases",
                "sale_items", "sales", "suppliers", "products", "categories", "users"
        };
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            for (String table : childTables) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + table + " WHERE business_id = ?")) {
                    ps.setLong(1, businessId);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM businesses WHERE id = ?")) {
                ps.setLong(1, businessId);
                ps.executeUpdate();
            }
            conn.commit();
        } catch (Exception e) {
            DBConnection.rollbackQuietly(conn);
            System.err.println("[WARN] Unable to clean up synthetic test business #" + businessId + ": " + e.getMessage());
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }
    }

    private static void runTest(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.err.println("[FAIL] " + name + " -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
            t.printStackTrace(System.err);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertThrows(Class<? extends Throwable> expected, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return;
            }
            throw new AssertionError("Expected " + expected.getSimpleName() + " but got " + t.getClass().getSimpleName() + ": " + t.getMessage(), t);
        }
        throw new AssertionError("Expected " + expected.getSimpleName() + " to be thrown, but nothing was thrown.");
    }
}
