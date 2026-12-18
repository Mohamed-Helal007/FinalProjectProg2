package com.hospital.scheduling;
import com.hospital.core.BaseEntity;

public class Department extends BaseEntity {
    private String name,description;
    private boolean active;

    public Department(String departmentId, String name, String description, boolean active) {
        super(departmentId);
        this.name = name;
        this.description = description;
        this.active = active;
    }

    public String getDepartmentId() {
        return getId();
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public void setName(String name) {
        this.name = name;
        touch(); 
    }

    public void setDescription(String description) {
        this.description = description;
        touch(); 
    }

    public void setActive(boolean active) {
        this.active = active;
        touch();
    }

}
