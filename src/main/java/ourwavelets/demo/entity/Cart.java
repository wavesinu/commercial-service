package ourwavelets.demo.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ourwavelets.demo.entity.common.BaseEntity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 장바구니 엔티티
 * - 사용자별로 담긴 상품 목록을 관리
 * - 수량 변경/삭제에 따라 합계 금액과 유효성을 판단
 */
@Entity
@Table(name = "carts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Cart extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 장바구니 소유자 : 1:1 관계 */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 장바구니 아이템 목록 : 수량/가격 변경 시 합계에 반영 */
    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CartItem> cartItems = new ArrayList<>();

    @Builder
    public Cart(User user) {
        this.user = user;
    }

    /**
     * 상품을 장바구니에 추가(이미 존재 시 수량은 누적하여 증가). 상품 상태/재고를 검증
     */
    public void addItem(Product product, Integer quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("수량은 0보다 커야 합니다");
        }
        if (!product.canOrder(quantity)) {
            throw new IllegalArgumentException("해당 상품은 현재 주문하실 수 없습니다");
        }

        CartItem existingItem = findCartItem(product);
        if (existingItem != null) {
            existingItem.updateQuantity(existingItem.getQuantity() + quantity, product);
        } else {
            CartItem newItem = CartItem.builder()
                    .cart(this)
                    .product(product)
                    .quantity(quantity)
                    .unitPrice(product.getPrice())
                    .build();
            this.cartItems.add(newItem);
        }
    }

    /** 특정 상품의 수량을 변경(0 이하는 제거). */
    public void updateItemQuantity(Product product, Integer newQuantity) {
        if (newQuantity <= 0) {
            removeItem(product);
            return;
        }

        CartItem cartItem = findCartItem(product);
        if (cartItem == null) {
            throw new IllegalArgumentException("장바구니에 해당 상품이 없습니다");
        }

        cartItem.updateQuantity(newQuantity, product);
    }

    /** 특정 상품을 장바구니에서 제거 */
    public void removeItem(Product product) {
        CartItem cartItem = findCartItem(product);
        if (cartItem != null) {
            this.cartItems.remove(cartItem);
        }
    }

    /** 장바구니 비우기(전체 상품 삭제) */
    public void clear() {
        this.cartItems.clear();
    }

    /** 현재 장바구니에 담긴 상품들의 총 금액 */
    public BigDecimal getTotalAmount() {
        return this.cartItems.stream()
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int getTotalItemCount() {
        return this.cartItems.stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
    }

    public boolean isEmpty() {
        return this.cartItems.isEmpty();
    }

    public boolean hasItem(Product product) {
        return findCartItem(product) != null;
    }

    private CartItem findCartItem(Product product) {
        return this.cartItems.stream()
                .filter(item -> item.getProduct().equals(product))
                .findFirst()
                .orElse(null);
    }

    /**
     * 결제 진행 전 유효성을 검증(빈 장바구니/재고/상태 확인)
     */
    public void validateForCheckout() {
        if (isEmpty()) {
            throw new IllegalStateException("장바구니가 비어있습니다");
        }

        for (CartItem item : cartItems) {
            if (!item.getProduct().canOrder(item.getQuantity())) {
                throw new IllegalStateException("상품 " + item.getProduct().getName() + "은(는) 현재 주문하실 수 없습니다");
            }
        }
    }
}
