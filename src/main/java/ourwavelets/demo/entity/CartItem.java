package ourwavelets.demo.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ourwavelets.demo.entity.common.BaseEntity;

import java.math.BigDecimal;

/**
 * 장바구니 아이템 엔티티
 * - 장바구니에 담긴 상품, 수량, 단가(스냅샷)를 보관
 */
@Entity
@Table(name = "cart_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    /** 장바구니에 담긴 수량 */
    @Column(nullable = false)
    private Integer quantity;

    /** 담을 당시의 단가. 수량 변경 시 현재 가격으로 동기화됨 */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Builder
    public CartItem(Cart cart, Product product, Integer quantity, BigDecimal unitPrice) {
        this.cart = cart;
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    /**
     * 상품 수량을 변경. 상품 주문 가능 여부를 검증하고, 단가를 최신 가격으로 동기화
     */
    public void updateQuantity(Integer newQuantity, Product currentProduct) {
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("수량은 0보다 커야 합니다");
        }
        if (!currentProduct.canOrder(newQuantity)) {
            throw new IllegalArgumentException("해당 수량의 재고가 부족합니다");
        }
        
        this.quantity = newQuantity;
        // 가격이 변경되었을 수 있으므로 현재 가격으로 업데이트
        this.unitPrice = currentProduct.getPrice();
    }

    public BigDecimal getTotalPrice() {
        return this.unitPrice.multiply(new BigDecimal(this.quantity));
    }

    /** 단가를 갱신(프로모션 반영 등) */
    public void updatePrice(BigDecimal newPrice) {
        this.unitPrice = newPrice;
    }

    /** 상품 현재 가격과 담을 당시 단가 차이 여부 */
    public boolean isPriceChanged() {
        return !this.unitPrice.equals(this.product.getPrice());
    }

    /** 상품의 현재 가격으로 단가를 동기화 */
    public void syncPrice() {
        this.unitPrice = this.product.getPrice();
    }
}
