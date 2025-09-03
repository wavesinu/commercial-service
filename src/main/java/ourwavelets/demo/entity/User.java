package ourwavelets.demo.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ourwavelets.demo.entity.common.BaseEntity;
import ourwavelets.demo.entity.enums.UserRole;
import ourwavelets.demo.entity.enums.UserStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * 회원 엔티티.
 * - 이메일을 식별자로 사용하고, 권한/상태에 따라 접근 및 기능 제어
 * - 주문과 1:N 관계
 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 100)
    private String email;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(length = 20)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    /** 계정 상태: 로그인 가능 여부 등 시스템 접근 제어에 활용 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status;

    /** 사용자가 생성한 주문 목록. 사용자 삭제 시 주문은 보존하기 위해 orphanRemoval 전략을 사용하지 않는다 */
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Order> orders = new ArrayList<>();

    @Builder
    public User(String email, String password, String username, String phoneNumber, UserRole role) {
        this.email = email;
        this.password = password;
        this.username = username;
        this.phoneNumber = phoneNumber;
        this.role = role != null ? role : UserRole.CUSTOMER;
        this.status = UserStatus.ACTIVE;
    }

    public void updateProfile(String username, String phoneNumber) {
        this.username = username;
        this.phoneNumber = phoneNumber;
    }

    public void changePassword(String newPassword) {
        this.password = newPassword;
    }

    public void deactivate() {
        this.status = UserStatus.INACTIVE;
    }

    public void activate() {
        this.status = UserStatus.ACTIVE;
    }

    public boolean isActive() {
        return this.status == UserStatus.ACTIVE;
    }

    public boolean isAdmin() {
        return this.role == UserRole.ADMIN;
    }

    public boolean isSeller() {
        return this.role == UserRole.SELLER;
    }

    public boolean isCustomer() {
        return this.role == UserRole.CUSTOMER;
    }
}
