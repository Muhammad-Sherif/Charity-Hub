package com.charity_hub.cases_layer.violations;

import com.charity_hub.orders.repository.OrderRepository;
import com.charity_hub.orders.repository.OrderItemRepository;
import com.charity_hub.products.repository.ProductRepository;
import com.charity_hub.inventory.service.InventoryService;
import com.charity_hub.payments.service.PaymentGatewayService;
import com.charity_hub.shipping.service.ShippingService;
import com.charity_hub.notifications.service.EmailService;
import com.charity_hub.notifications.service.SmsService;
import com.charity_hub.loyalty.service.LoyaltyPointsService;
import com.charity_hub.analytics.service.AnalyticsService;
import com.charity_hub.audit.service.AuditLogService;
import com.charity_hub.cache.service.CacheService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

/**
 * ❌ ANTI-PATTERN VIOLATION #2: GOD OBJECT (ORDER SERVICE) ❌
 *
 * This demonstrates what NOT to do:
 * - God Object handling ALL order-related operations
 * - 12+ dependencies injected
 * - 1500-2000 lines of code
 * - Violates Single Responsibility Principle
 * - Handles: creation, validation, payment, shipping, cancellation,
 *   refunds, inventory, notifications, loyalty points, analytics, etc.
 * - Impossible to test properly
 * - Nightmare to maintain
 *
 * Located in violations layer to show what NOT to do.
 */
@Service
public class GodObjectOrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;
    private final PaymentGatewayService paymentGatewayService;
    private final ShippingService shippingService;
    private final EmailService emailService;
    private final SmsService smsService;
    private final LoyaltyPointsService loyaltyPointsService;
    private final AnalyticsService analyticsService;
    private final AuditLogService auditLogService;
    private final CacheService cacheService;

    public GodObjectOrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            InventoryService inventoryService,
            PaymentGatewayService paymentGatewayService,
            ShippingService shippingService,
            EmailService emailService,
            SmsService smsService,
            LoyaltyPointsService loyaltyPointsService,
            AnalyticsService analyticsService,
            AuditLogService auditLogService,
            CacheService cacheService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.inventoryService = inventoryService;
        this.paymentGatewayService = paymentGatewayService;
        this.shippingService = shippingService;
        this.emailService = emailService;
        this.smsService = smsService;
        this.loyaltyPointsService = loyaltyPointsService;
        this.analyticsService = analyticsService;
        this.auditLogService = auditLogService;
        this.cacheService = cacheService;
    }

    // ========================================
    // CREATE ORDER (200+ lines)
    // ========================================

    @Transactional
    public OrderDTO createOrder(CreateOrderRequest request) {
        // Validate customer
        UUID customerId = request.getCustomerId();
        validateCustomer(customerId);

        // Validate delivery address
        if (request.getShippingAddress() == null) {
            throw new InvalidAddressException("Shipping address is required");
        }
        validateAddress(request.getShippingAddress());

        // Create order entity
        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());
        order.setCustomerId(customerId);
        order.setOrderDate(new Date());
        order.setStatus(OrderStatus.PENDING);
        order.setShippingAddress(request.getShippingAddress());
        order.setBillingAddress(request.getBillingAddress() != null ?
                request.getBillingAddress() : request.getShippingAddress());
        order.setPaymentMethod(request.getPaymentMethod());
        order.setShippingMethod(request.getShippingMethod());

        // Process order items
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.getItems()) {
            // Validate product exists
            Product product = productRepository.findById(itemRequest.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException("Product not found: " + itemRequest.getProductId()));

            // Check product is active and available
            if (!product.isActive()) {
                throw new ProductNotAvailableException("Product is not available: " + product.getName());
            }

            // Validate quantity
            if (itemRequest.getQuantity() <= 0) {
                throw new InvalidQuantityException("Quantity must be positive");
            }

            // Check stock availability
            boolean inStock = inventoryService.checkStock(
                    itemRequest.getProductId(),
                    itemRequest.getQuantity()
            );

            if (!inStock) {
                throw new OutOfStockException("Product out of stock: " + product.getName());
            }

            // Reserve inventory
            inventoryService.reserveStock(
                    itemRequest.getProductId(),
                    itemRequest.getQuantity(),
                    order.getOrderNumber()
            );

            // Create order item
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProductId(itemRequest.getProductId());
            orderItem.setProductName(product.getName());
            orderItem.setProductSku(product.getSku());
            orderItem.setQuantity(itemRequest.getQuantity());
            orderItem.setUnitPrice(product.getPrice());
            orderItem.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity())));
            orderItems.add(orderItem);

            // Calculate subtotal
            subtotal = subtotal.add(orderItem.getTotalPrice());
        }

        order.setOrderItems(orderItems);
        order.setSubtotal(subtotal);

        // Apply discount if coupon provided
        BigDecimal discount = BigDecimal.ZERO;
        if (request.getCouponCode() != null) {
            discount = applyDiscount(request.getCouponCode(), subtotal, customerId);
            order.setCouponCode(request.getCouponCode());
            order.setDiscountAmount(discount);
        }

        // Calculate tax
        BigDecimal taxRate = getTaxRate(request.getShippingAddress().getCountry());
        BigDecimal taxAmount = subtotal.subtract(discount).multiply(taxRate);
        order.setTaxAmount(taxAmount);

        // Calculate shipping cost
        BigDecimal shippingCost = calculateShippingCost(
                request.getShippingMethod(),
                request.getShippingAddress(),
                getTotalWeight(orderItems)
        );
        order.setShippingCost(shippingCost);

        // Calculate total
        BigDecimal total = subtotal.subtract(discount).add(taxAmount).add(shippingCost);
        order.setTotalAmount(total);

        // Save order
        order = orderRepository.save(order);

        // Process payment
        PaymentResult paymentResult = processPayment(order, request.getPaymentDetails());
        order.setPaymentStatus(paymentResult.getStatus());
        order.setPaymentTransactionId(paymentResult.getTransactionId());

        if (paymentResult.isSuccess()) {
            order.setStatus(OrderStatus.CONFIRMED);
            order.setPaidDate(new Date());

            // Confirm inventory reservation
            for (OrderItem item : orderItems) {
                inventoryService.confirmReservation(
                        item.getProductId(),
                        item.getQuantity(),
                        order.getOrderNumber()
                );
            }

            // Award loyalty points
            int pointsEarned = calculateLoyaltyPoints(total);
            loyaltyPointsService.addPoints(customerId, pointsEarned, "Order: " + order.getOrderNumber());
            order.setLoyaltyPointsEarned(pointsEarned);

        } else {
            order.setStatus(OrderStatus.PAYMENT_FAILED);

            // Release inventory reservation
            for (OrderItem item : orderItems) {
                inventoryService.releaseReservation(
                        item.getProductId(),
                        item.getQuantity(),
                        order.getOrderNumber()
                );
            }
        }

        order = orderRepository.save(order);

        // Send confirmation email
        emailService.sendEmail(
                getCustomerEmail(customerId),
                "Order Confirmation - " + order.getOrderNumber(),
                buildOrderConfirmationEmail(order)
        );

        // Send SMS notification
        smsService.sendSms(
                getCustomerPhone(customerId),
                "Your order " + order.getOrderNumber() + " has been confirmed. Total: $" + total
        );

        // Track analytics
        analyticsService.trackEvent("order_created", Map.of(
                "order_id", order.getId(),
                "customer_id", customerId,
                "total_amount", total,
                "items_count", orderItems.size(),
                "payment_method", request.getPaymentMethod()
        ));

        // Audit log
        auditLogService.log(
                "ORDER_CREATED",
                customerId,
                "Order created: " + order.getOrderNumber() + ", Total: $" + total
        );

        // Clear customer's cart cache
        cacheService.delete("cart:" + customerId);

        return mapToDTO(order);
    }

    // ========================================
    // PROCESS PAYMENT (150+ lines)
    // ========================================

    private PaymentResult processPayment(Order order, PaymentDetails paymentDetails) {
        try {
            // Validate payment details
            validatePaymentDetails(paymentDetails);

            // Check for fraud
            boolean isFraudulent = checkForFraud(order, paymentDetails);
            if (isFraudulent) {
                auditLogService.log(
                        "PAYMENT_FRAUD_DETECTED",
                        order.getCustomerId(),
                        "Fraudulent payment attempt for order: " + order.getOrderNumber()
                );
                throw new FraudulentPaymentException("Payment flagged as fraudulent");
            }

            // Process based on payment method
            PaymentResult result;
            switch (order.getPaymentMethod()) {
                case "CREDIT_CARD":
                    result = processCreditCardPayment(order, paymentDetails);
                    break;
                case "DEBIT_CARD":
                    result = processDebitCardPayment(order, paymentDetails);
                    break;
                case "PAYPAL":
                    result = processPayPalPayment(order, paymentDetails);
                    break;
                case "STRIPE":
                    result = processStripePayment(order, paymentDetails);
                    break;
                case "BANK_TRANSFER":
                    result = processBankTransferPayment(order, paymentDetails);
                    break;
                case "CASH_ON_DELIVERY":
                    result = processCashOnDelivery(order);
                    break;
                default:
                    throw new UnsupportedPaymentMethodException("Payment method not supported");
            }

            // Log payment attempt
            auditLogService.log(
                    result.isSuccess() ? "PAYMENT_SUCCESS" : "PAYMENT_FAILED",
                    order.getCustomerId(),
                    "Payment for order " + order.getOrderNumber() + ": " + result.getMessage()
            );

            return result;

        } catch (Exception e) {
            auditLogService.log(
                    "PAYMENT_ERROR",
                    order.getCustomerId(),
                    "Payment error for order " + order.getOrderNumber() + ": " + e.getMessage()
            );

            return new PaymentResult(
                    false,
                    PaymentStatus.FAILED,
                    null,
                    "Payment processing failed: " + e.getMessage()
            );
        }
    }

    private PaymentResult processCreditCardPayment(Order order, PaymentDetails details) {
        // Call payment gateway
        PaymentGatewayResponse response = paymentGatewayService.chargeCreditCard(
                details.getCardNumber(),
                details.getExpiryMonth(),
                details.getExpiryYear(),
                details.getCvv(),
                order.getTotalAmount(),
                order.getOrderNumber()
        );

        if (response.isApproved()) {
            return new PaymentResult(
                    true,
                    PaymentStatus.PAID,
                    response.getTransactionId(),
                    "Payment successful"
            );
        } else {
            return new PaymentResult(
                    false,
                    PaymentStatus.DECLINED,
                    null,
                    response.getDeclineReason()
            );
        }
    }

    private PaymentResult processStripePayment(Order order, PaymentDetails details) {
        // Integrate with Stripe
        StripePaymentResponse response = paymentGatewayService.chargeStripe(
                details.getStripeToken(),
                order.getTotalAmount(),
                "Order: " + order.getOrderNumber()
        );

        return new PaymentResult(
                response.isSuccess(),
                response.isSuccess() ? PaymentStatus.PAID : PaymentStatus.FAILED,
                response.getChargeId(),
                response.getMessage()
        );
    }

    private PaymentResult processCashOnDelivery(Order order) {
        // No immediate payment, will be collected on delivery
        return new PaymentResult(
                true,
                PaymentStatus.PENDING_COD,
                "COD-" + order.getOrderNumber(),
                "Cash on delivery"
        );
    }

    // ========================================
    // UPDATE ORDER STATUS (120+ lines)
    // ========================================

    @Transactional
    public OrderDTO updateOrderStatus(UUID orderId, OrderStatus newStatus, String notes) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        OrderStatus oldStatus = order.getStatus();

        // Validate status transition
        if (!isValidStatusTransition(oldStatus, newStatus)) {
            throw new InvalidStatusTransitionException(
                    "Cannot transition from " + oldStatus + " to " + newStatus
            );
        }

        // Update status
        order.setStatus(newStatus);
        order.setStatusUpdatedDate(new Date());

        // Handle status-specific logic
        switch (newStatus) {
            case PROCESSING:
                handleProcessingStatus(order);
                break;
            case SHIPPED:
                handleShippedStatus(order);
                break;
            case DELIVERED:
                handleDeliveredStatus(order);
                break;
            case CANCELLED:
                handleCancelledStatus(order, notes);
                break;
            case REFUNDED:
                handleRefundedStatus(order);
                break;
        }

        order = orderRepository.save(order);

        // Send notification
        notifyCustomerAboutStatusChange(order, oldStatus, newStatus);

        // Track analytics
        analyticsService.trackEvent("order_status_changed", Map.of(
                "order_id", orderId,
                "old_status", oldStatus,
                "new_status", newStatus
        ));

        // Audit log
        auditLogService.log(
                "ORDER_STATUS_UPDATED",
                order.getCustomerId(),
                String.format("Order %s: %s -> %s. Notes: %s",
                        order.getOrderNumber(), oldStatus, newStatus, notes)
        );

        return mapToDTO(order);
    }

    private void handleProcessingStatus(Order order) {
        // Start picking items from warehouse
        for (OrderItem item : order.getOrderItems()) {
            inventoryService.pickItem(item.getProductId(), item.getQuantity());
        }

        // Generate packing slip
        String packingSlipUrl = generatePackingSlip(order);
        order.setPackingSlipUrl(packingSlipUrl);
    }

    private void handleShippedStatus(Order order) {
        // Create shipment
        ShipmentRequest shipmentRequest = new ShipmentRequest();
        shipmentRequest.setOrderNumber(order.getOrderNumber());
        shipmentRequest.setShippingMethod(order.getShippingMethod());
        shipmentRequest.setAddress(order.getShippingAddress());
        shipmentRequest.setItems(order.getOrderItems());

        ShipmentResponse shipment = shippingService.createShipment(shipmentRequest);

        order.setTrackingNumber(shipment.getTrackingNumber());
        order.setShippedDate(new Date());
        order.setEstimatedDeliveryDate(shipment.getEstimatedDeliveryDate());

        // Send tracking email
        emailService.sendEmail(
                getCustomerEmail(order.getCustomerId()),
                "Your order has shipped! - " + order.getOrderNumber(),
                buildShipmentEmail(order, shipment)
        );

        // Send SMS with tracking
        smsService.sendSms(
                getCustomerPhone(order.getCustomerId()),
                "Your order " + order.getOrderNumber() + " has shipped! Track: " + shipment.getTrackingUrl()
        );
    }

    private void handleDeliveredStatus(Order order) {
        order.setDeliveredDate(new Date());

        // If COD, mark payment as received
        if (order.getPaymentMethod().equals("CASH_ON_DELIVERY")) {
            order.setPaymentStatus(PaymentStatus.PAID);
            order.setPaidDate(new Date());
        }

        // Request review
        emailService.sendEmail(
                getCustomerEmail(order.getCustomerId()),
                "How was your order? - " + order.getOrderNumber(),
                buildReviewRequestEmail(order)
        );

        // Award loyalty points if not already awarded
        if (order.getLoyaltyPointsEarned() == null || order.getLoyaltyPointsEarned() == 0) {
            int points = calculateLoyaltyPoints(order.getTotalAmount());
            loyaltyPointsService.addPoints(
                    order.getCustomerId(),
                    points,
                    "Order delivered: " + order.getOrderNumber()
            );
            order.setLoyaltyPointsEarned(points);
        }
    }

    private void handleCancelledStatus(Order order, String reason) {
        order.setCancellationDate(new Date());
        order.setCancellationReason(reason);

        // Release inventory
        for (OrderItem item : order.getOrderItems()) {
            inventoryService.releaseStock(
                    item.getProductId(),
                    item.getQuantity(),
                    "Order cancelled: " + order.getOrderNumber()
            );
        }

        // Refund payment if already paid
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            processRefund(order, "Order cancelled");
        }

        // Deduct loyalty points if awarded
        if (order.getLoyaltyPointsEarned() != null && order.getLoyaltyPointsEarned() > 0) {
            loyaltyPointsService.deductPoints(
                    order.getCustomerId(),
                    order.getLoyaltyPointsEarned(),
                    "Order cancelled: " + order.getOrderNumber()
            );
        }

        // Send cancellation email
        emailService.sendEmail(
                getCustomerEmail(order.getCustomerId()),
                "Order Cancelled - " + order.getOrderNumber(),
                buildCancellationEmail(order, reason)
        );
    }

    private void handleRefundedStatus(Order order) {
        processRefund(order, "Order refunded");
    }

    // ========================================
    // CANCEL ORDER (100+ lines)
    // ========================================

    @Transactional
    public OrderDTO cancelOrder(UUID orderId, CancelOrderRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        // Validate cancellation is allowed
        if (!canBeCancelled(order)) {
            throw new OrderCannotBeCancelledException(
                    "Order cannot be cancelled in current status: " + order.getStatus()
            );
        }

        // Check cancellation window
        if (isCancellationWindowExpired(order)) {
            throw new CancellationWindowExpiredException(
                    "Cancellation window has expired for this order"
            );
        }

        return updateOrderStatus(orderId, OrderStatus.CANCELLED, request.getReason());
    }

    private boolean canBeCancelled(Order order) {
        return order.getStatus() == OrderStatus.PENDING ||
               order.getStatus() == OrderStatus.CONFIRMED ||
               order.getStatus() == OrderStatus.PROCESSING;
    }

    private boolean isCancellationWindowExpired(Order order) {
        // Allow cancellation within 24 hours of order
        Calendar cal = Calendar.getInstance();
        cal.setTime(order.getOrderDate());
        cal.add(Calendar.HOUR, 24);
        return new Date().after(cal.getTime());
    }

    // ========================================
    // PROCESS REFUND (100+ lines)
    // ========================================

    @Transactional
    public RefundDTO processRefund(Order order, String reason) {
        // Validate refund eligibility
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new RefundNotAllowedException("Order has not been paid");
        }

        if (order.getRefundStatus() != null && order.getRefundStatus() == RefundStatus.COMPLETED) {
            throw new AlreadyRefundedException("Order has already been refunded");
        }

        // Process refund through payment gateway
        RefundResult refundResult = paymentGatewayService.refund(
                order.getPaymentTransactionId(),
                order.getTotalAmount(),
                reason
        );

        if (refundResult.isSuccess()) {
            order.setRefundStatus(RefundStatus.COMPLETED);
            order.setRefundDate(new Date());
            order.setRefundTransactionId(refundResult.getRefundId());
            order.setRefundAmount(order.getTotalAmount());
            order.setRefundReason(reason);

            // Send refund confirmation email
            emailService.sendEmail(
                    getCustomerEmail(order.getCustomerId()),
                    "Refund Processed - " + order.getOrderNumber(),
                    buildRefundEmail(order)
            );

            // Track analytics
            analyticsService.trackEvent("order_refunded", Map.of(
                    "order_id", order.getId(),
                    "refund_amount", order.getTotalAmount(),
                    "reason", reason
            ));

            // Audit log
            auditLogService.log(
                    "ORDER_REFUNDED",
                    order.getCustomerId(),
                    "Order " + order.getOrderNumber() + " refunded: $" + order.getTotalAmount()
            );

        } else {
            order.setRefundStatus(RefundStatus.FAILED);
            throw new RefundFailedException("Refund failed: " + refundResult.getMessage());
        }

        orderRepository.save(order);

        return new RefundDTO(
                refundResult.getRefundId(),
                order.getTotalAmount(),
                RefundStatus.COMPLETED,
                new Date()
        );
    }

    // ========================================
    // GET ORDER TRACKING (80+ lines)
    // ========================================

    public OrderTrackingDTO getOrderTracking(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        OrderTrackingDTO tracking = new OrderTrackingDTO();
        tracking.setOrderNumber(orderNumber);
        tracking.setStatus(order.getStatus());
        tracking.setOrderDate(order.getOrderDate());
        tracking.setEstimatedDeliveryDate(order.getEstimatedDeliveryDate());

        // Build tracking timeline
        List<TrackingEvent> timeline = new ArrayList<>();

        timeline.add(new TrackingEvent(
                "Order Placed",
                order.getOrderDate(),
                "Your order has been placed successfully"
        ));

        if (order.getPaidDate() != null) {
            timeline.add(new TrackingEvent(
                    "Payment Confirmed",
                    order.getPaidDate(),
                    "Payment of $" + order.getTotalAmount() + " confirmed"
            ));
        }

        if (order.getStatusUpdatedDate() != null && order.getStatus() == OrderStatus.PROCESSING) {
            timeline.add(new TrackingEvent(
                    "Processing",
                    order.getStatusUpdatedDate(),
                    "Your order is being prepared for shipment"
            ));
        }

        if (order.getShippedDate() != null) {
            timeline.add(new TrackingEvent(
                    "Shipped",
                    order.getShippedDate(),
                    "Your order has been shipped"
            ));
        }

        if (order.getDeliveredDate() != null) {
            timeline.add(new TrackingEvent(
                    "Delivered",
                    order.getDeliveredDate(),
                    "Your order has been delivered"
            ));
        }

        tracking.setTimeline(timeline);

        // Get real-time shipping tracking if available
        if (order.getTrackingNumber() != null) {
            ShipmentTracking shipmentTracking = shippingService.trackShipment(order.getTrackingNumber());
            tracking.setCarrier(shipmentTracking.getCarrier());
            tracking.setTrackingNumber(order.getTrackingNumber());
            tracking.setCurrentLocation(shipmentTracking.getCurrentLocation());
            tracking.setShipmentEvents(shipmentTracking.getEvents());
        }

        return tracking;
    }

    // ========================================
    // HELPER METHODS (300+ lines)
    // ========================================

    private String generateOrderNumber() {
        return "ORD-" + System.currentTimeMillis() + "-" + new Random().nextInt(9999);
    }

    private void validateCustomer(UUID customerId) {
        // Check if customer exists and is active
        String customerStatus = cacheService.get("customer_status:" + customerId);
        if ("SUSPENDED".equals(customerStatus) || "DELETED".equals(customerStatus)) {
            throw new CustomerNotActiveException("Customer account is not active");
        }
    }

    private void validateAddress(Address address) {
        if (address.getStreet() == null || address.getStreet().isEmpty()) {
            throw new InvalidAddressException("Street is required");
        }
        if (address.getCity() == null || address.getCity().isEmpty()) {
            throw new InvalidAddressException("City is required");
        }
        if (address.getCountry() == null || address.getCountry().isEmpty()) {
            throw new InvalidAddressException("Country is required");
        }
        if (address.getPostalCode() == null || address.getPostalCode().isEmpty()) {
            throw new InvalidAddressException("Postal code is required");
        }
    }

    private BigDecimal applyDiscount(String couponCode, BigDecimal subtotal, UUID customerId) {
        // Check if coupon is valid
        Coupon coupon = getCoupon(couponCode);

        if (!coupon.isActive()) {
            throw new InvalidCouponException("Coupon is not active");
        }

        if (coupon.getExpiryDate().before(new Date())) {
            throw new ExpiredCouponException("Coupon has expired");
        }

        if (subtotal.compareTo(coupon.getMinimumOrderAmount()) < 0) {
            throw new MinimumOrderNotMetException(
                    "Minimum order amount not met. Required: $" + coupon.getMinimumOrderAmount()
            );
        }

        // Calculate discount
        BigDecimal discount;
        if (coupon.getDiscountType().equals("PERCENTAGE")) {
            discount = subtotal.multiply(coupon.getDiscountValue().divide(BigDecimal.valueOf(100)));
            if (coupon.getMaxDiscountAmount() != null && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount();
            }
        } else {
            discount = coupon.getDiscountValue();
        }

        // Increment coupon usage
        incrementCouponUsage(couponCode, customerId);

        return discount;
    }

    private BigDecimal getTaxRate(String country) {
        // In reality, would fetch from tax service or database
        Map<String, BigDecimal> taxRates = Map.of(
                "US", BigDecimal.valueOf(0.08),
                "UK", BigDecimal.valueOf(0.20),
                "CA", BigDecimal.valueOf(0.13),
                "AE", BigDecimal.valueOf(0.05)
        );
        return taxRates.getOrDefault(country, BigDecimal.ZERO);
    }

    private BigDecimal calculateShippingCost(String shippingMethod, Address address, double weight) {
        ShippingRateRequest request = new ShippingRateRequest();
        request.setMethod(shippingMethod);
        request.setDestination(address);
        request.setWeight(weight);

        ShippingRateResponse response = shippingService.calculateRate(request);
        return response.getRate();
    }

    private double getTotalWeight(List<OrderItem> items) {
        double totalWeight = 0;
        for (OrderItem item : items) {
            Product product = productRepository.findById(item.getProductId()).orElse(null);
            if (product != null) {
                totalWeight += product.getWeight() * item.getQuantity();
            }
        }
        return totalWeight;
    }

    private int calculateLoyaltyPoints(BigDecimal amount) {
        // 1 point per dollar spent
        return amount.intValue();
    }

    private boolean checkForFraud(Order order, PaymentDetails paymentDetails) {
        // Simplified fraud detection
        // In reality, would use sophisticated fraud detection service

        // Check if amount is suspiciously high
        if (order.getTotalAmount().compareTo(BigDecimal.valueOf(10000)) > 0) {
            return true;
        }

        // Check if customer has multiple failed payments recently
        long failedPayments = orderRepository.countRecentFailedPayments(
                order.getCustomerId(),
                24 // hours
        );

        return failedPayments > 3;
    }

    private void validatePaymentDetails(PaymentDetails details) {
        if (details == null) {
            throw new InvalidPaymentDetailsException("Payment details are required");
        }
        // Additional validation based on payment method
    }

    private boolean isValidStatusTransition(OrderStatus from, OrderStatus to) {
        // Define allowed transitions
        Map<OrderStatus, List<OrderStatus>> allowedTransitions = Map.of(
                OrderStatus.PENDING, List.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
                OrderStatus.CONFIRMED, List.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
                OrderStatus.PROCESSING, List.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
                OrderStatus.SHIPPED, List.of(OrderStatus.DELIVERED, OrderStatus.RETURNED),
                OrderStatus.DELIVERED, List.of(OrderStatus.REFUNDED)
        );

        return allowedTransitions.getOrDefault(from, Collections.emptyList()).contains(to);
    }

    private void notifyCustomerAboutStatusChange(Order order, OrderStatus oldStatus, OrderStatus newStatus) {
        String message = String.format(
                "Your order %s status has changed from %s to %s",
                order.getOrderNumber(), oldStatus, newStatus
        );

        emailService.sendEmail(
                getCustomerEmail(order.getCustomerId()),
                "Order Status Update - " + order.getOrderNumber(),
                buildStatusUpdateEmail(order, message)
        );
    }

    private String getCustomerEmail(UUID customerId) {
        return cacheService.get("customer_email:" + customerId);
    }

    private String getCustomerPhone(UUID customerId) {
        return cacheService.get("customer_phone:" + customerId);
    }

    private Coupon getCoupon(String code) {
        // Fetch from database or cache
        return new Coupon(); // Simplified
    }

    private void incrementCouponUsage(String code, UUID customerId) {
        // Track coupon usage
    }

    private String generatePackingSlip(Order order) {
        // Generate PDF packing slip
        return "https://storage.example.com/packing-slips/" + order.getOrderNumber() + ".pdf";
    }

    private String buildOrderConfirmationEmail(Order order) {
        return "Order confirmed..."; // Simplified
    }

    private String buildShipmentEmail(Order order, ShipmentResponse shipment) {
        return "Your order has shipped..."; // Simplified
    }

    private String buildCancellationEmail(Order order, String reason) {
        return "Order cancelled..."; // Simplified
    }

    private String buildRefundEmail(Order order) {
        return "Refund processed..."; // Simplified
    }

    private String buildReviewRequestEmail(Order order) {
        return "Please review your order..."; // Simplified
    }

    private String buildStatusUpdateEmail(Order order, String message) {
        return message; // Simplified
    }

    private OrderDTO mapToDTO(Order order) {
        return new OrderDTO(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getOrderDate()
        );
    }

    // ========================================
    // ADDITIONAL METHODS THAT WOULD PUSH THIS TO 1500-2000 LINES:
    // - getOrdersByCustomer()
    // - getOrdersByDateRange()
    // - getOrderStatistics()
    // - exportOrders()
    // - bulkUpdateOrders()
    // - retryFailedPayment()
    // - splitOrder()
    // - mergeOrders()
    // - calculateOrderProfitMargin()
    // - generateInvoice()
    // - sendInvoice()
    // - handlePartialRefund()
    // - processReturn()
    // - exchangeItems()
    // - updateShippingAddress()
    // - updateBillingAddress()
    // - addOrderNote()
    // - getOrderHistory()
    // - validateInventoryAvailability()
    // - reserveInventoryForOrder()
    // - releaseInventoryReservation()
    // - ... and many more!
    // ========================================

    /**
     * PROBLEMS WITH THIS MONOLITHIC SERVICE:
     *
     * 1. GOD OBJECT - Does everything related to orders
     * 2. 12 DEPENDENCIES - Impossible to mock and test
     * 3. 1500-2000 LINES - Hard to read and maintain
     * 4. VIOLATES SRP - Too many reasons to change
     * 5. TIGHT COUPLING - Depends on many external services
     * 6. HARD TO SCALE - Can't scale individual operations
     * 7. RISKY CHANGES - Any change can break multiple features
     *
     * BETTER APPROACH:
     * Split into focused services using architectural patterns:
     *
     * - OrderCreationService
     * - OrderPaymentService
     * - OrderShippingService
     * - OrderCancellationService
     * - OrderRefundService
     * - OrderTrackingService
     * - OrderNotificationService
     *
     * OR use Domain-Driven Design:
     * - Order Aggregate (handles order lifecycle)
     * - Payment Aggregate (handles payment processing)
     * - Shipment Aggregate (handles shipping)
     * - Use Cases for each operation
     * - Domain Events for cross-aggregate communication
     */
}
