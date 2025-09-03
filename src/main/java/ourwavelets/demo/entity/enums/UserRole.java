package ourwavelets.demo.entity.enums;

public enum UserRole {
    CUSTOMER("고객"),
    SELLER("판매자"), 
    ADMIN("관리자");

    private final String description;

    UserRole(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
