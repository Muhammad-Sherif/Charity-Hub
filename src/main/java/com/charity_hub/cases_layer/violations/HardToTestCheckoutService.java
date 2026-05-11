package com.charity_hub.cases_layer.violations;

import com.charity_hub.inventory.service.InventoryService;
import com.charity_hub.pricing.service.PricingService;
import com.charity_hub.loyalty.service.LoyaltyPointsService;
import com.charity_hub.notifications.service.NotificationService;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.*;

/**
 * ❌ ANTI-PATTERN VIOLATION #3: HARD TO TEST FUNCTION ❌
 *
 * This demonstrates a single function with business logic that depends on 4 services.
 * Testing this properly requires mocking all 4 dependencies and understanding
 * their interactions, making it complex and brittle.
 *
 * Located in violations layer to show what NOT to do.
 */
@Service
public class HardToTestCheckoutService {

    private final InventoryService inventoryService;
    private final PricingService pricingService;
    private final LoyaltyPointsService loyaltyPointsService;
    private final NotificationService notificationService;

    public HardToTestCheckoutService(
            InventoryService inventoryService,
            PricingService pricingService,
            LoyaltyPointsService loyaltyPointsService,
            NotificationService notificationService) {
        this.inventoryService = inventoryService;
        this.pricingService = pricingService;
        this.loyaltyPointsService = loyaltyPointsService;
        this.notificationService = notificationService;
    }

    /**
     * COMPLEX FUNCTION WITH 4 DEPENDENCIES
     *
     * Business Logic:
     * 1. Check if all items are in stock (InventoryService)
     * 2. Calculate prices with bulk discounts and loyalty rewards (PricingService)
     * 3. Check if customer can redeem loyalty points (LoyaltyPointsService)
     * 4. Send low stock alerts if needed (NotificationService)
     *
     * This function is HARD TO TEST because:
     * - Needs 4 mocks configured correctly
     * - Complex interaction logic between services
     * - Multiple branching paths
     * - Side effects (notifications)
     * - Difficult to test all edge cases
     */
    public CheckoutResult processCheckout(UUID customerId, List<CartItem> items, boolean useLoyaltyPoints) {

        // ========================================
        // STEP 1: Check inventory availability
        // Dependency: InventoryService
        // ========================================
        Map<UUID, Integer> stockLevels = new HashMap<>();
        List<String> outOfStockItems = new ArrayList<>();
        List<String> lowStockItems = new ArrayList<>();

        for (CartItem item : items) {
            // Check current stock
            int availableStock = inventoryService.getAvailableStock(item.getProductId());
            stockLevels.put(item.getProductId(), availableStock);

            if (availableStock < item.getQuantity()) {
                // Not enough stock
                outOfStockItems.add(item.getProductName());
            } else if (availableStock < item.getQuantity() + 10) {
                // Low stock (less than 10 after this order)
                lowStockItems.add(item.getProductName());
            }
        }

        // Cannot proceed if any items are out of stock
        if (!outOfStockItems.isEmpty()) {
            return CheckoutResult.failed(
                "Out of stock: " + String.join(", ", outOfStockItems)
            );
        }

        // ========================================
        // STEP 2: Calculate pricing with discounts
        // Dependency: PricingService
        // ========================================
        BigDecimal subtotal = BigDecimal.ZERO;
        Map<UUID, BigDecimal> itemPrices = new HashMap<>();

        for (CartItem item : items) {
            // Get base price
            BigDecimal basePrice = pricingService.getProductPrice(item.getProductId());

            // Apply bulk discount if quantity >= 5
            BigDecimal itemPrice;
            if (item.getQuantity() >= 5) {
                // Get bulk discount (e.g., 10% off)
                BigDecimal discount = pricingService.calculateBulkDiscount(
                    item.getProductId(),
                    item.getQuantity()
                );
                itemPrice = basePrice.multiply(BigDecimal.valueOf(item.getQuantity()))
                                    .subtract(discount);
            } else {
                itemPrice = basePrice.multiply(BigDecimal.valueOf(item.getQuantity()));
            }

            itemPrices.put(item.getProductId(), itemPrice);
            subtotal = subtotal.add(itemPrice);
        }

        // Apply customer loyalty tier discount
        String loyaltyTier = pricingService.getCustomerLoyaltyTier(customerId);
        BigDecimal tierDiscount = BigDecimal.ZERO;

        switch (loyaltyTier) {
            case "GOLD":
                tierDiscount = subtotal.multiply(BigDecimal.valueOf(0.15)); // 15% off
                break;
            case "SILVER":
                tierDiscount = subtotal.multiply(BigDecimal.valueOf(0.10)); // 10% off
                break;
            case "BRONZE":
                tierDiscount = subtotal.multiply(BigDecimal.valueOf(0.05)); // 5% off
                break;
        }

        BigDecimal afterTierDiscount = subtotal.subtract(tierDiscount);

        // ========================================
        // STEP 3: Handle loyalty points redemption
        // Dependency: LoyaltyPointsService
        // ========================================
        BigDecimal pointsDiscount = BigDecimal.ZERO;
        int pointsRedeemed = 0;

        if (useLoyaltyPoints) {
            // Get customer's available points
            int availablePoints = loyaltyPointsService.getCustomerPoints(customerId);

            // Check if customer has minimum points (need at least 100)
            if (availablePoints < 100) {
                return CheckoutResult.failed(
                    "Insufficient loyalty points. You have " + availablePoints +
                    " points but need at least 100"
                );
            }

            // Calculate maximum points that can be used (up to 30% of order value)
            BigDecimal maxPointsValue = afterTierDiscount.multiply(BigDecimal.valueOf(0.30));

            // 1 point = $0.01
            BigDecimal pointsValue = BigDecimal.valueOf(availablePoints).divide(BigDecimal.valueOf(100));

            if (pointsValue.compareTo(maxPointsValue) > 0) {
                // Can only use up to 30% of order value
                pointsDiscount = maxPointsValue;
                pointsRedeemed = maxPointsValue.multiply(BigDecimal.valueOf(100)).intValue();
            } else {
                // Use all available points
                pointsDiscount = pointsValue;
                pointsRedeemed = availablePoints;
            }

            // Check if points redemption is allowed for this tier
            boolean canRedeemPoints = loyaltyPointsService.canRedeemPoints(customerId, pointsRedeemed);
            if (!canRedeemPoints) {
                return CheckoutResult.failed(
                    "Points redemption not allowed. You may have pending transactions."
                );
            }
        }

        // Calculate final total
        BigDecimal finalTotal = afterTierDiscount.subtract(pointsDiscount);

        // Minimum order value check
        if (finalTotal.compareTo(BigDecimal.valueOf(10)) < 0) {
            return CheckoutResult.failed(
                "Minimum order value is $10. Current total: $" + finalTotal
            );
        }

        // ========================================
        // STEP 4: Send notifications for low stock
        // Dependency: NotificationService
        // ========================================
        if (!lowStockItems.isEmpty()) {
            // Notify inventory team about low stock
            String message = "Low stock alert for items: " + String.join(", ", lowStockItems) +
                           ". Restock needed after processing order for customer: " + customerId;

            notificationService.sendToInventoryTeam(
                "Low Stock Alert",
                message,
                NotificationPriority.MEDIUM
            );

            // Also send notification to customer about limited availability
            notificationService.sendToCustomer(
                customerId,
                "Limited Stock Notice",
                "Some items in your order have limited stock. Complete checkout now to secure them!",
                NotificationChannel.EMAIL
            );
        }

        // Send checkout summary to customer
        notificationService.sendToCustomer(
            customerId,
            "Checkout Summary",
            buildCheckoutSummary(subtotal, tierDiscount, pointsDiscount, finalTotal),
            NotificationChannel.EMAIL
        );

        // ========================================
        // Return successful checkout result
        // ========================================
        return CheckoutResult.success(
            subtotal,
            tierDiscount,
            pointsDiscount,
            finalTotal,
            pointsRedeemed,
            loyaltyTier,
            stockLevels
        );
    }

    private String buildCheckoutSummary(
            BigDecimal subtotal,
            BigDecimal tierDiscount,
            BigDecimal pointsDiscount,
            BigDecimal total) {
        return String.format(
            "Subtotal: $%s\nLoyalty Discount: -$%s\nPoints Discount: -$%s\nTotal: $%s",
            subtotal, tierDiscount, pointsDiscount, total
        );
    }
}

/**
 * ===========================================
 * TESTING NIGHTMARE - Look at what's needed:
 * ===========================================
 *
 * To test this function, you need to:
 *
 * 1. Mock InventoryService
 *    - getAvailableStock() for each product
 *    - Different scenarios: in stock, out of stock, low stock
 *
 * 2. Mock PricingService
 *    - getProductPrice() for each product
 *    - calculateBulkDiscount() for bulk orders
 *    - getCustomerLoyaltyTier() for tier discounts
 *    - Different scenarios: no discount, 5%, 10%, 15%, bulk discounts
 *
 * 3. Mock LoyaltyPointsService
 *    - getCustomerPoints() to return available points
 *    - canRedeemPoints() to validate redemption
 *    - Different scenarios: no points, insufficient points, partial points, full points
 *
 * 4. Mock NotificationService
 *    - sendToInventoryTeam() verification
 *    - sendToCustomer() verification (multiple calls)
 *    - Verify correct notifications sent
 *
 * TEST CASES NEEDED (20+ test cases):
 *
 * ✓ testSuccessfulCheckout_NoLoyaltyPoints()
 * ✓ testSuccessfulCheckout_WithLoyaltyPoints()
 * ✓ testFailure_OutOfStock()
 * ✓ testFailure_InsufficientPoints()
 * ✓ testFailure_MinimumOrderValue()
 * ✓ testFailure_CannotRedeemPoints()
 * ✓ testBulkDiscount_AppliedCorrectly()
 * ✓ testGoldTierDiscount_15Percent()
 * ✓ testSilverTierDiscount_10Percent()
 * ✓ testBronzeTierDiscount_5Percent()
 * ✓ testNoTierDiscount()
 * ✓ testLoyaltyPoints_LimitedTo30Percent()
 * ✓ testLowStockNotification_Sent()
 * ✓ testLowStockNotification_NotSent()
 * ✓ testCheckoutSummaryEmail_Sent()
 * ✓ testMultipleItems_DifferentDiscounts()
 * ✓ testCombinedDiscounts_TierAndBulk()
 * ✓ testCombinedDiscounts_TierBulkAndPoints()
 * ✓ testPartialStockAvailability()
 * ✓ testEdgeCase_ExactlyMinimumOrder()
 *
 * EXAMPLE TEST (extremely complex setup):
 */
class HardToTestCheckoutServiceTest {

    // All 4 dependencies need to be mocked
    private InventoryService inventoryService;
    private PricingService pricingService;
    private LoyaltyPointsService loyaltyPointsService;
    private NotificationService notificationService;

    private HardToTestCheckoutService checkoutService;

    // @BeforeEach
    void setUp() {
        // Create mocks
        inventoryService = mock(InventoryService.class);
        pricingService = mock(PricingService.class);
        loyaltyPointsService = mock(LoyaltyPointsService.class);
        notificationService = mock(NotificationService.class);

        checkoutService = new HardToTestCheckoutService(
            inventoryService,
            pricingService,
            loyaltyPointsService,
            notificationService
        );
    }

    // @Test
    void testSuccessfulCheckout_WithGoldTierAndLoyaltyPoints() {
        // Arrange - LOOK AT ALL THIS SETUP! 😱
        UUID customerId = UUID.randomUUID();
        UUID productId1 = UUID.randomUUID();
        UUID productId2 = UUID.randomUUID();

        List<CartItem> items = List.of(
            new CartItem(productId1, "Product 1", 6),  // Bulk quantity
            new CartItem(productId2, "Product 2", 2)
        );

        // Mock InventoryService (2 products)
        when(inventoryService.getAvailableStock(productId1)).thenReturn(50);
        when(inventoryService.getAvailableStock(productId2)).thenReturn(20);

        // Mock PricingService (base prices + discounts + tier)
        when(pricingService.getProductPrice(productId1)).thenReturn(BigDecimal.valueOf(20));
        when(pricingService.getProductPrice(productId2)).thenReturn(BigDecimal.valueOf(15));
        when(pricingService.calculateBulkDiscount(productId1, 6)).thenReturn(BigDecimal.valueOf(12)); // 10% off
        when(pricingService.getCustomerLoyaltyTier(customerId)).thenReturn("GOLD");

        // Mock LoyaltyPointsService (points redemption)
        when(loyaltyPointsService.getCustomerPoints(customerId)).thenReturn(5000); // $50 worth
        when(loyaltyPointsService.canRedeemPoints(customerId, anyInt())).thenReturn(true);

        // Act
        CheckoutResult result = checkoutService.processCheckout(customerId, items, true);

        // Assert - VERIFY EVERYTHING! 😱
        assertTrue(result.isSuccess());

        // Verify inventory was checked
        verify(inventoryService).getAvailableStock(productId1);
        verify(inventoryService).getAvailableStock(productId2);

        // Verify pricing was calculated
        verify(pricingService).getProductPrice(productId1);
        verify(pricingService).getProductPrice(productId2);
        verify(pricingService).calculateBulkDiscount(productId1, 6);
        verify(pricingService).getCustomerLoyaltyTier(customerId);

        // Verify loyalty points were checked
        verify(loyaltyPointsService).getCustomerPoints(customerId);
        verify(loyaltyPointsService).canRedeemPoints(eq(customerId), anyInt());

        // Verify checkout summary was sent
        verify(notificationService).sendToCustomer(
            eq(customerId),
            eq("Checkout Summary"),
            anyString(),
            eq(NotificationChannel.EMAIL)
        );

        // Verify calculations
        // Subtotal: (20 * 6 - 12) + (15 * 2) = 108 + 30 = 138
        // Gold discount: 138 * 0.15 = 20.70
        // After tier: 138 - 20.70 = 117.30
        // Points discount: min(50, 117.30 * 0.30) = min(50, 35.19) = 35.19
        // Final: 117.30 - 35.19 = 82.11
        assertEquals(BigDecimal.valueOf(138), result.getSubtotal());
        assertEquals(BigDecimal.valueOf(82.11), result.getFinalTotal());
    }

    /**
     * PROBLEMS WITH THIS APPROACH:
     *
     * 1. TEST SETUP IS MASSIVE
     *    - Need to configure 4 different mocks
     *    - Each mock may have multiple method calls
     *    - Easy to forget or misconfigure a mock
     *
     * 2. TEST IS BRITTLE
     *    - If implementation details change, test breaks
     *    - Hard to understand what's being tested
     *    - Test knows too much about implementation
     *
     * 3. HARD TO MAINTAIN
     *    - Adding new dependency means updating all tests
     *    - Changing business logic requires updating multiple mocks
     *    - Tests become longer than the code they test
     *
     * 4. POOR TEST COVERAGE
     *    - Too complex to test all edge cases
     *    - Interaction between services hard to verify
     *    - Easy to miss important scenarios
     *
     * 5. SLOW TESTS
     *    - Complex mocking takes time
     *    - Many verifications slow down execution
     *
     * BETTER APPROACH:
     *
     * Split the function into smaller, focused functions:
     * - validateInventory(items) → InventoryValidator
     * - calculatePricing(items, customerId) → PricingCalculator
     * - applyLoyaltyPoints(total, customerId) → LoyaltyPointsHandler
     * - sendNotifications(result) → NotificationHandler
     *
     * Each can be tested independently with 1-2 mocks!
     */
}

// Supporting classes
class CartItem {
    private UUID productId;
    private String productName;
    private int quantity;

    public CartItem(UUID productId, String productName, int quantity) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
    }

    public UUID getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
}

class CheckoutResult {
    private boolean success;
    private String errorMessage;
    private BigDecimal subtotal;
    private BigDecimal tierDiscount;
    private BigDecimal pointsDiscount;
    private BigDecimal finalTotal;
    private int pointsRedeemed;
    private String loyaltyTier;
    private Map<UUID, Integer> stockLevels;

    public static CheckoutResult failed(String message) {
        CheckoutResult result = new CheckoutResult();
        result.success = false;
        result.errorMessage = message;
        return result;
    }

    public static CheckoutResult success(
            BigDecimal subtotal,
            BigDecimal tierDiscount,
            BigDecimal pointsDiscount,
            BigDecimal finalTotal,
            int pointsRedeemed,
            String loyaltyTier,
            Map<UUID, Integer> stockLevels) {
        CheckoutResult result = new CheckoutResult();
        result.success = true;
        result.subtotal = subtotal;
        result.tierDiscount = tierDiscount;
        result.pointsDiscount = pointsDiscount;
        result.finalTotal = finalTotal;
        result.pointsRedeemed = pointsRedeemed;
        result.loyaltyTier = loyaltyTier;
        result.stockLevels = stockLevels;
        return result;
    }

    public boolean isSuccess() { return success; }
    public String getErrorMessage() { return errorMessage; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getFinalTotal() { return finalTotal; }
}

enum NotificationPriority { LOW, MEDIUM, HIGH }
enum NotificationChannel { EMAIL, SMS, PUSH }
