package ourwavelets.demo.entity.enums;

public enum PaymentMethod {
    CREDIT_CARD("신용카드"),
    DEBIT_CARD("체크카드"),
    BANK_TRANSFER("계좌이체"),
    VIRTUAL_ACCOUNT("가상계좌"),
    MOBILE_PAYMENT("휴대폰결제"),
    KAKAO_PAY("카카오페이"),
    NAVER_PAY("네이버페이");

    private final String description;

    PaymentMethod(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public boolean isRealTime() {
        return this == CREDIT_CARD || this == DEBIT_CARD || this == KAKAO_PAY ||
                this == NAVER_PAY;
    }

    public boolean requiresApproval() {
        return this == BANK_TRANSFER || this == VIRTUAL_ACCOUNT;
    }
    }