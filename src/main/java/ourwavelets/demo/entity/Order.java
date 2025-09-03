package ourwavelets.demo.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ourwavelets.demo.entity.common.BaseEntity;
import ourwavelets.demo.entity.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 주문 엔티티입니다.
 * - 주문번호, 상태, 금액(상품합계/배송비/할인)을 관리합니다.
 * - 상태 전이에 따라 취소/환불 가능 여부가 달라지며, 취소 시 재고 복원 로직이 포함됩니다.
 */
@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 외부 노출/조회용 주문번호입니다(유니크). */
    @Column(unique = true, nullable = false, length = 36)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 주문 상태입니다. 결제/배송/완료 등 전이 규칙을 따릅니다. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    /** 총 결제 금액입니다(상품합계 + 배송비 - 할인). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    /** 배송비입니다. 지역/정책에 따라 변동될 수 있습니다. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal shippingFee = BigDecimal.ZERO;

    /** 할인 금액입니다(쿠폰/프로모션/포인트). */
    @Column(precision = 10, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    /** 배송지 정보입니다(값 타입 스냅샷). */
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "recipientName", column = @Column(name = "shipping_recipient_name")),
            @AttributeOverride(name = "phoneNumber", column = @Column(name = "shipping_phone_number")),
            @AttributeOverride(name = "postalCode", column = @Column(name = "shipping_postal_code")),
            @AttributeOverride(name = "addressLine1", column = @Column(name = "shipping_address_line1")),
            @AttributeOverride(name = "addressLine2", column = @Column(name = "shipping_address_line2")),
            @AttributeOverride(name = "city", column = @Column(name = "shipping_city")),
            @AttributeOverride(name = "state", column = @Column(name = "shipping_state")),
            @AttributeOverride(name = "country", column = @Column(name = "shipping_country"))
    })
    private Address shippingAddress;

    @Column(length = 500)
    private String orderNote;

    /** 주문 상품 목록입니다. 수량/가격 변경 시 총액 재계산을 유도합니다. */
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> orderItems = new ArrayList<>();

    /** 결제 내역입니다. 주문-결제는 1:N(부분 결제/재결제 등) 가능성을 고려합니다. */
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<Payment> payments = new ArrayList<>();

    @Builder
    public Order(User user, Address shippingAddress, String orderNote, BigDecimal shippingFee) {
        this.orderNumber = generateOrderNumber();
        this.user = user;
        this.shippingAddress = shippingAddress;
        this.orderNote = orderNote;
        this.shippingFee = shippingFee != null ? shippingFee : BigDecimal.ZERO;
        this.discountAmount = BigDecimal.ZERO;
        this.status = OrderStatus.PENDING;
        this.totalAmount = BigDecimal.ZERO;
    }

    /**
     * 주문 상품을 추가한 뒤 총액을 재계산합니다.
     */
    public void addOrderItem(Product product, Integer quantity, BigDecimal unitPrice) {
        OrderItem orderItem = OrderItem.builder()
                .order(this)
                .product(product)
                .quantity(quantity)
                .unitPrice(unitPrice)
                .build();
        
        this.orderItems.add(orderItem);
        calculateTotalAmount();
    }

    /** 현재 주문항목/배송비/할인을 기준으로 총 결제 금액을 계산합니다. */
    public void calculateTotalAmount() {
        BigDecimal itemsTotal = this.orderItems.stream()
                .map(OrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        this.totalAmount = itemsTotal.add(this.shippingFee).subtract(this.discountAmount);
    }

    /** 주문을 확정합니다. 결제 가능 상태로 전환됩니다. */
    public void confirm() {
        if (this.status != OrderStatus.PENDING) {
            throw new IllegalStateException("Only pending orders can be confirmed");
        }
        this.status = OrderStatus.CONFIRMED;
    }

    /** 결제 완료 상태로 전환합니다. */
    public void markAsPaid() {
        if (this.status != OrderStatus.CONFIRMED) {
            throw new IllegalStateException("Only confirmed orders can be marked as paid");
        }
        this.status = OrderStatus.PAID;
    }

    /** 상품 준비를 시작합니다. */
    public void startPreparing() {
        if (this.status != OrderStatus.PAID) {
            throw new IllegalStateException("Only paid orders can start preparing");
        }
        this.status = OrderStatus.PREPARING;
    }

    /** 배송을 시작합니다. */
    public void ship() {
        if (this.status != OrderStatus.PREPARING) {
            throw new IllegalStateException("Only preparing orders can be shipped");
        }
        this.status = OrderStatus.SHIPPED;
    }

    /** 배송 완료로 처리합니다. */
    public void deliver() {
        if (this.status != OrderStatus.SHIPPED) {
            throw new IllegalStateException("Only shipped orders can be delivered");
        }
        this.status = OrderStatus.DELIVERED;
    }

    /**
     * 주문을 취소로 처리합니다. 취소 가능 상태인지 검증하고, 포함된 상품 재고를 복원합니다.
     */
    public void cancel() {
        if (!this.status.isCancellable()) {
            throw new IllegalStateException("Order cannot be cancelled in current status: " + this.status);
        }
        this.status = OrderStatus.CANCELLED;
        
        // 재고 복원
        this.orderItems.forEach(item -> 
            item.getProduct().increaseStock(item.getQuantity()));
    }

    /** 환불을 처리합니다(상태 검증 포함). */
    public void refund() {
        if (!this.status.isRefundable()) {
            throw new IllegalStateException("Order cannot be refunded in current status: " + this.status);
        }
        this.status = OrderStatus.REFUNDED;
    }

    /** 할인 금액 변경 후 총액을 재계산합니다. */
    public void applyDiscount(BigDecimal discountAmount) {
        if (discountAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Discount amount cannot be negative");
        }
        this.discountAmount = discountAmount;
        calculateTotalAmount();
    }

    public BigDecimal getItemsTotal() {
        return this.orderItems.stream()
                .map(OrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int getTotalItemCount() {
        return this.orderItems.stream()
                .mapToInt(OrderItem::getQuantity)
                .sum();
    }

    public boolean canCancel() {
        return this.status.isCancellable();
    }

    public boolean canRefund() {
        return this.status.isRefundable();
    }

    public boolean isCompleted() {
        return this.status.isCompleted();
    }

    private String generateOrderNumber() {
        return "ORD-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
