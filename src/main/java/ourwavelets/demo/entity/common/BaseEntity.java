package ourwavelets.demo.entity.common;

import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 모든 엔티티에서 공통으로 사용하는 Auditing 클래스입니다.
 * - 생성일, 수정일을 자동으로 기록합니다.
 */
@EntityListeners(AuditingEntityListener.class)
@MappedSuperclass
public abstract class BaseEntity {

    /**
     * 엔티티가 처음 저장된 시간
     * 비즈니스 로직에서 생성 시점 기준 정렬/필터링에 사용될 수 있습니다.
     */
    @CreatedDate
    protected LocalDateTime createdDate;

    /**
     * 엔티티가 마지막으로 갱신된 시간
     * 변경 내역 추적, 최신 상태 판단 등의 기준으로 활용합니다.
     */
    @LastModifiedDate
    protected LocalDateTime lastModifiedDate;
}
