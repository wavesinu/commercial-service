package ourwavelets.demo.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ourwavelets.demo.entity.common.BaseEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * 카테고리 엔티티입니다.
 * - 부모-자식 계층 구조를 가진 트리 형태를 지원합니다.
 * - 활성화/비활성화 상태로 노출 제어가 가능합니다.
 */
@Entity
@Table(name = "categories")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Category extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    /** 정렬 우선순위(작을수록 먼저 노출) */
    @Column(nullable = false)
    private Integer sortOrder = 0;

    /** 노출 여부 제어 필드 */
    @Column(nullable = false)
    private Boolean active = true;

    /** 상위 카테고리 : null이면 루트 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;

    /** 하위 카테고리 목록 : 비활성화 시 자식들도 함께 비활성화 */
    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Category> children = new ArrayList<>();

    @OneToMany(mappedBy = "category", cascade = CascadeType.ALL)
    private List<Product> products = new ArrayList<>();

    @Builder
    public Category(String name, String description, Category parent, Integer sortOrder) {
        this.name = name;
        this.description = description;
        this.parent = parent;
        this.sortOrder = sortOrder != null ? sortOrder : 0;
        this.active = true;
    }

    public void updateInfo(String name, String description, Integer sortOrder) {
        this.name = name;
        this.description = description;
        this.sortOrder = sortOrder;
    }

    /**
     * 부모 카테고리를 변경합니다. 순환 참조를 방지
     */
    public void changeParent(Category newParent) {
        // 순환 참조 방지
        if (newParent != null && isAncestorOf(newParent)) {
            throw new IllegalArgumentException("하위 카테고리를 부모로 설정할 수 없습니다");
        }
        this.parent = newParent;
    }

    public void activate() {
        this.active = true;
    }

    /**
     * 카테고리를 비활성화하고, 모든 자식 카테고리도 함께 비활성화
     */
    public void deactivate() {
        this.active = false;
        // 자식 카테고리도 비활성화
        this.children.forEach(Category::deactivate);
    }

    public boolean isRootCategory() {
        return this.parent == null;
    }

    public boolean hasChildren() {
        return !this.children.isEmpty();
    }

    public boolean isAncestorOf(Category category) {
        if (category == null) return false;
        
        Category current = category.getParent();
        while (current != null) {
            if (current.equals(this)) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    public int getDepth() {
        int depth = 0;
        Category current = this.parent;
        while (current != null) {
            depth++;
            current = current.getParent();
        }
        return depth;
    }

    public List<Category> getPath() {
        List<Category> path = new ArrayList<>();
        Category current = this;
        while (current != null) {
            path.add(0, current);
            current = current.getParent();
        }
        return path;
    }
}
