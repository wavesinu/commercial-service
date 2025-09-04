package ourwavelets.demo.entity.enums;

public enum PaymentStatus {
    PENDING("결제대기"),
    PROCESSING("결제처리중"),
    COMPLETED("결제완료"),
    FAILED("결제실패"),
    CANCELLED("결제취소"),
    REFUNDED("환불완료"),
    PARTIAL_REFUNDED("부분환불");

    private final String description;

    PaymentStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public boolean isSuccessful() {
        return this == COMPLETED;
    }

    public boolean isFinal() {
        return this == COMPLETED || this == FAILED || this == CANCELLED || this == REFUNDED;
    }

    public boolean canRefund() {
        return this == COMPLETED;
    }

    public boolean canCancel() {
        return this == PENDING || this == PROCESSING;
    }
}