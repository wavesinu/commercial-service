package ourwavelets.demo.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ourwavelets.demo.entity.common.BaseEntity;
import ourwavelets.demo.entity.enums.ProductStatus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 상품 엔티티입니다.
 * - 가격/재고/상태 등 판매 가능 여부를 판단하는 핵심 속성을 포함합니다.
 * - 카테고리와 N:1, 장바구니/주문 아이템과 1:N 관계를 가집니다.
 */
@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** 판매가 : 금액 계산 시 기준값으로 사용 */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** 재고 수량: 0이면 품절 처리 로직과 연동 */
    @Column(nullable = false)
    private Integer stockQuantity = 0;

    @Column(length = 100)
    private String brand;

    /** 상품 식별용 SKU(외부/내부 시스템 연동 식별자) */
    @Column(length = 100)
    private String sku; // Stock Keeping Unit

    /** 판매 상태(판매중/중지/품절/단종): 화면 노출 및 주문 가능 여부에 영향을 줌 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductStatus status;

    /** 추천 상품 여부: 리스트/메인 노출에 활용 */
    @Column(nullable = false)
    private Boolean featured = false;

    /** 상품 이미지 URL : 추후 AWS S3 연동 예정 */
    @Column(length = 500)
    private String imageUrl;

    /** 소속 카테고리: 카테고리 비활성화 정책과 함께 노출 제어가 가능함 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL)
    private List<CartItem> cartItems = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL)
    private List<OrderItem> orderItems = new ArrayList<>();

    @Builder
    public Product(String name, String description, BigDecimal price, Integer stockQuantity,
                   String brand, String sku, Category category, String imageUrl) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.stockQuantity = stockQuantity != null ? stockQuantity : 0;
        this.brand = brand;
        this.sku = sku;
        this.category = category;
        this.imageUrl = imageUrl;
        this.status = ProductStatus.ACTIVE;
        this.featured = false;
    }

    public void updateBasicInfo(String name, String description, BigDecimal price, String brand) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.brand = brand;
    }

    /**
     * 재고 수량을 설정하고 상태를 재평가합니다.
     * - 수량이 0이면 품절(OUT_OF_STOCK), 0보다 크면 판매중(ACTIVE)으로 전환
     */
    public void updateStock(Integer quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("재고 수량은 0보다 작을 수 없습니다");
        }
        this.stockQuantity = quantity;

        // 재고가 0이면 품절 상태로 변경
        if (quantity == 0 && this.status == ProductStatus.ACTIVE) {
            this.status = ProductStatus.OUT_OF_STOCK;
        } else if (quantity > 0 && this.status == ProductStatus.OUT_OF_STOCK) {
            this.status = ProductStatus.ACTIVE;
        }
    }

    public void decreaseStock(Integer quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("감소할 수량은 0보다 커야 합니다");
        }
        if (this.stockQuantity < quantity) {
            throw new IllegalArgumentException("재고가 부족합니다");
        }
        updateStock(this.stockQuantity - quantity);
    }

    public void increaseStock(Integer quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("증가할 수량은 0보다 커야 합니다");
        }
        updateStock(this.stockQuantity + quantity);
    }

    public void changeCategory(Category category) {
        this.category = category;
    }

    public void updateImage(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    /** 재고/상태 기준으로 판매 가능 상태로 전환하는 메서드 */
    public void activate() {
        if (this.stockQuantity > 0) {
            this.status = ProductStatus.ACTIVE;
        } else {
            this.status = ProductStatus.OUT_OF_STOCK;
        }
    }

    /** 판매 중지 메서드 */
    public void deactivate() {
        this.status = ProductStatus.INACTIVE;
    }

    /** 단종 처리 메서드 */
    public void discontinue() {
        this.status = ProductStatus.DISCONTINUED;
    }

    public void setFeatured(Boolean featured) {
        this.featured = featured;
    }

    /** 현재 판매 가능 여부(상태=ACTIVE 이고 재고>0) */
    public boolean isAvailable() {
        return this.status == ProductStatus.ACTIVE && this.stockQuantity > 0;
    }

    public boolean isInStock() {
        return this.stockQuantity > 0;
    }

    /** 요청 수량 기준 주문 가능 여부 */
    public boolean canOrder(Integer requestQuantity) {
        return isAvailable() && this.stockQuantity >= requestQuantity;
    }
}
