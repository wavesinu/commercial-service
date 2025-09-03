package ourwavelets.demo.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ourwavelets.demo.entity.common.BaseEntity;

import java.math.BigDecimal;

/**
 * 주문 상품(아이템) 엔티티입니다.
 * - 주문 시점의 상품 정보를 스냅샷으로 보관하여 이후 상품 변경과 무관하게 주문 내역을 재현합니다.
 */
@Entity
@Table(name = "order_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    /** 주문 시점의 상품명 스냅샷입니다. */
    @Column(nullable = false, length = 200)
    private String productName;

    @Column(nullable = false)
    private Integer quantity;

    /** 주문 시점의 단가 스냅샷입니다. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(length = 500)
    private String productImageUrl;

    @Column(length = 100)
    private String productSku;

    @Builder
    public OrderItem(Order order, Product product, Integer quantity, BigDecimal unitPrice) {
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        
        // 주문 시점의 상품 정보를 스냅샷으로 저장
        this.productName = product.getName();
        this.productImageUrl = product.getImageUrl();
        this.productSku = product.getSku();
    }

    public BigDecimal getTotalPrice() {
        return this.unitPrice.multiply(new BigDecimal(this.quantity));
    }

    /**
     * 수량을 변경하고 주문 총액 재계산을 유도합니다.
     * 결제 이후 단계에서는 변경 불가 정책을 따릅니다.
     */
    public void updateQuantity(Integer newQuantity) {
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        
        // 주문 상태에 따라 수량 변경 가능 여부 확인
        if (this.order.getStatus().ordinal() > 2) { // PAID 이후에는 수량 변경 불가
            throw new IllegalStateException("Cannot modify quantity after order is paid");
        }
        
        this.quantity = newQuantity;
        this.order.calculateTotalAmount();
    }

    /** 현재 상품 가격과 주문 시점 단가 차이가 있는지 여부입니다. */
    public boolean isPriceChanged() {
        return !this.unitPrice.equals(this.product.getPrice());
    }

    public BigDecimal getPriceDifference() {
        return this.product.getPrice().subtract(this.unitPrice);
    }

    /** 스냅샷 정보(이름/이미지/SKU)를 최신 상품 정보로 동기화합니다. */
    public void updateProductSnapshot() {
        this.productName = this.product.getName();
        this.productImageUrl = this.product.getImageUrl();
        this.productSku = this.product.getSku();
    }
}
