package ourwavelets.demo.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 배송지 주소 값 타입(Embeddable)
 * - 주문/사용자 등 엔티티에 임베드되어 스냅샷으로 사용됩니다.
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Address {

    @Column(name = "recipient_name", nullable = false, length = 100)
    private String recipientName;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(name = "postal_code", nullable = false, length = 10)
    private String postalCode;

    @Column(name = "address_line1", nullable = false, length = 200)
    private String addressLine1;

    @Column(name = "address_line2", length = 200)
    private String addressLine2;

    @Column(name = "city", nullable = false, length = 50)
    private String city;

    @Column(name = "state", length = 50)
    private String state;

    @Column(name = "country", nullable = false, length = 50)
    private String country;

    @Builder
    public Address(String recipientName, String phoneNumber, String postalCode, 
                   String addressLine1, String addressLine2, String city, String state, String country) {
        this.recipientName = recipientName;
        this.phoneNumber = phoneNumber;
        this.postalCode = postalCode;
        this.addressLine1 = addressLine1;
        this.addressLine2 = addressLine2;
        this.city = city;
        this.state = state;
        this.country = country != null ? country : "KR";
    }

    /** 표기용 전체 주소 문자열을 반환하는 메서드 */
    public String getFullAddress() {
        
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(postalCode).append("] ");
        sb.append(addressLine1);

        if (addressLine2 != null && !addressLine2.trim().isEmpty()) {
            sb.append(" ").append(addressLine2);
        }
        sb.append(", ").append(city);
        if (state != null && !state.trim().isEmpty()) {
            sb.append(", ").append(state);
        }
        return sb.toString();
    }

    /** 필수 항목이 모두 채워졌는지에 대한 간단 검증 로직 */
    public boolean isValid() {
        return recipientName != null && !recipientName.trim().isEmpty() &&
               phoneNumber != null && !phoneNumber.trim().isEmpty() &&
               postalCode != null && !postalCode.trim().isEmpty() &&
               addressLine1 != null && !addressLine1.trim().isEmpty() &&
               city != null && !city.trim().isEmpty() &&
               country != null && !country.trim().isEmpty();
    }
}
