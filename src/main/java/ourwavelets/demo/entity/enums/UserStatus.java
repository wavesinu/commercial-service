package ourwavelets.demo.entity.enums;

public enum UserStatus {
    ACTIVE("\1"),
    INACTIVE("D\1"),
    SUSPENDED("À");

    private final String description;

    UserStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}