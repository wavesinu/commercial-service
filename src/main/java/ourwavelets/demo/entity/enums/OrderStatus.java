package ourwavelets.demo.entity.enums;

public enum OrderStatus {
    PENDING("주문대기"),
    CONFIRMED("주문확인"),
    PAID("결제완료"),
    PREPARING("상품준비중"),
    SHIPPED("배송중"),
    DELIVERED("배송완료"),
    CANCELLED("주문취소"),
    REFUNDED("환불완료");

    private final String description;

    OrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public boolean isCancellable() {
        return this == PENDING || this == CONFIRMED || this == PAID;
    }

    public boolean isRefundable() {
        return this == PAID || this == PREPARING || this == SHIPPED || this == DELIVERED;
    }

    public boolean isCompleted() {
        return this == DELIVERED || this == CANCELLED || this == REFUNDED;
    }
}