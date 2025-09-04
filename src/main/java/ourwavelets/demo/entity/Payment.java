package ourwavelets.demo.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ourwavelets.demo.entity.common.BaseEntity;
import ourwavelets.demo.entity.enums.PaymentMethod;
import ourwavelets.demo.entity.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 결제 엔티티
 * - 주문에 대한 결제 시도/완료/실패/취소/환불 상태와 금액을 관리
 * - 외부 PG 연동 식별자/사유/승인/취소/환불 시각 등을 기록
 */
@Entity
@Table(name = "payments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 내부 생성 결제 키입니다(유니크). 외부/내부 시스템 추적에 사용됩니다. */
    @Column(unique = true, nullable = false, length = 36)
    private String paymentKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /** 결제 수단(카드/계좌이체 등) */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod method;

    /** 결제 상태 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    /** 결제 요청/완료 금액 */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(length = 100)
    private String providerTransactionId;

    @Column(length = 50)
    private String providerName;

    @Column(columnDefinition = "TEXT")
    private String failureReason;

    /** 승인(완료)된 시각 */
    @Column
    private LocalDateTime approvedAt;

    /** 취소 처리된 시각 */
    @Column
    private LocalDateTime cancelledAt;

    /** 환불 처리된 시각(전체/부분 환불 모두 기록) */
    @Column
    private LocalDateTime refundedAt;

    /** 누적 환불 금액(부분 환불 지원) */
    @Column(precision = 10, scale = 2)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Builder
    public Payment(Order order, PaymentMethod method, BigDecimal amount, String providerName) {
        this.paymentKey = generatePaymentKey();
        this.order = order;
        this.method = method;
        this.amount = amount;
        this.providerName = providerName;
        this.status = PaymentStatus.PENDING;
        this.refundedAmount = BigDecimal.ZERO;
    }

    /* ---------------------------- 결제 관련 메서드 ---------------------------- */

    /** 결제 처리 시작(대기 -> 처리중) */
    public void startProcessing() {
        if (this.status != PaymentStatus.PENDING) {
            throw new IllegalStateException("Only pending payments can start processing");
        }
        this.status = PaymentStatus.PROCESSING;
    }

    /** 결제 승인 완료 처리(처리중 -> 완료) 및 승인 시각을 기록 */
    public void complete(String providerTransactionId) {
        if (this.status != PaymentStatus.PROCESSING) {
            throw new IllegalStateException("Only processing payments can be completed");
        }
        this.status = PaymentStatus.COMPLETED;
        this.providerTransactionId = providerTransactionId;
        this.approvedAt = LocalDateTime.now();
    }

    /** 결제 실패 처리(최종 상태 전환 전까지만 가능) 및 사유를 기록 */
    public void fail(String failureReason) {
        if (this.status.isFinal()) {
            throw new IllegalStateException("Cannot fail a final payment");
        }
        this.status = PaymentStatus.FAILED;
        this.failureReason = failureReason;
    }

    /** 결제 취소 처리(허용 상태에서만 가능) 및 취소 시각을 기록 */
    public void cancel() {
        if (!this.status.canCancel()) {
            throw new IllegalStateException("Payment cannot be cancelled in current status: " + this.status);
        }
        this.status = PaymentStatus.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
    }

    /**
     * 환불 처리. 누적 환불 금액을 갱신하고 전체/부분 환불 상태를 반영
     */
    public void refund(BigDecimal refundAmount) {
        if (!this.status.canRefund()) {
            throw new IllegalStateException("Payment cannot be refunded in current status: " + this.status);
        }
        
        BigDecimal totalRefunded = this.refundedAmount.add(refundAmount);
        if (totalRefunded.compareTo(this.amount) > 0) {
            throw new IllegalArgumentException("Refund amount exceeds payment amount");
        }

        this.refundedAmount = totalRefunded;
        this.refundedAt = LocalDateTime.now();

        if (totalRefunded.compareTo(this.amount) == 0) {
            this.status = PaymentStatus.REFUNDED;
        } else {
            this.status = PaymentStatus.PARTIAL_REFUNDED;
        }
    }

    /** 외부 PG사 거래 식별자/이름 정보를 변경 */
    public void updateProviderInfo(String providerTransactionId, String providerName) {
        this.providerTransactionId = providerTransactionId;
        this.providerName = providerName;
    }

    public BigDecimal getRefundableAmount() {
        return this.amount.subtract(this.refundedAmount);
    }

    /** 추가 환불 가능 여부(상태와 잔액 기준) */
    public boolean isRefundable() {
        return this.status.canRefund() && getRefundableAmount().compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean isSuccessful() {
        return this.status.isSuccessful();
    }

    public boolean isFailed() {
        return this.status == PaymentStatus.FAILED;
    }

    public boolean isCancelled() {
        return this.status == PaymentStatus.CANCELLED;
    }

    public boolean isRefunded() {
        return this.status == PaymentStatus.REFUNDED || this.status == PaymentStatus.PARTIAL_REFUNDED;
    }

    private String generatePaymentKey() {
        return "PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }
}
