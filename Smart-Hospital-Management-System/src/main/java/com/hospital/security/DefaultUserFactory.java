package com.hospital.security;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public class DefaultUserFactory implements UserFactory {

    private final Map<Role, Set<Permission>> rolePermissionDefaults;

    public DefaultUserFactory() {
        Map<Role, Set<Permission>> defaults = new EnumMap<>(Role.class);
        defaults.put(Role.ADMINISTRATOR, EnumSet.allOf(Permission.class));

        defaults.put(Role.RECEPTIONIST, EnumSet.of(
                Permission.REGISTER_PATIENT,
                Permission.UPDATE_PATIENT,
                Permission.VIEW_PATIENT,
                Permission.BOOK_APPOINTMENT,
                Permission.RESCHEDULE_APPOINTMENT,
                Permission.CANCEL_APPOINTMENT,
                Permission.CHECK_IN_PATIENT,
                Permission.MANAGE_QUEUE,
                Permission.VIEW_SCHEDULE,
                Permission.VIEW_DASHBOARD
        ));

        defaults.put(Role.DOCTOR, EnumSet.of(
                Permission.VIEW_PATIENT,
                Permission.VIEW_SCHEDULE,
                Permission.CALL_NEXT_PATIENT,
                Permission.VIEW_MEDICAL_HISTORY,
                Permission.RECORD_CONSULTATION,
                Permission.REQUEST_LAB_TEST,
                Permission.CREATE_PRESCRIPTION,
                Permission.VIEW_DASHBOARD
        ));

        defaults.put(Role.PHARMACIST, EnumSet.of(
                Permission.VIEW_PATIENT,
                Permission.VIEW_PRESCRIPTIONS,
                Permission.DISPENSE_MEDICATION,
                Permission.MANAGE_INVENTORY,
                Permission.VIEW_DASHBOARD
        ));

        defaults.put(Role.ACCOUNTANT, EnumSet.of(
                Permission.VIEW_PATIENT,
                Permission.GENERATE_INVOICE,
                Permission.RECORD_PAYMENT,
                Permission.VIEW_BILLING_REPORTS,
                Permission.VIEW_REPORTS,
                Permission.VIEW_DASHBOARD
        ));

        this.rolePermissionDefaults = Collections.unmodifiableMap(defaults);
    }

    @Override
    public User createUser(String id, String username, String passwordHash, Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Role must not be null when creating a user.");
        }
        Set<Permission> permissions = rolePermissionDefaults.getOrDefault(role, EnumSet.noneOf(Permission.class));
        return switch (role) {
            case ADMINISTRATOR -> new AdminUser(id, username, passwordHash, permissions);
            case RECEPTIONIST -> new ReceptionistUser(id, username, passwordHash, permissions);
            case DOCTOR -> new DoctorUser(id, username, passwordHash, permissions);
            case PHARMACIST -> new PharmacistUser(id, username, passwordHash, permissions);
            case ACCOUNTANT -> new AccountantUser(id, username, passwordHash, permissions);
        };
    }

    public Set<Permission> getDefaultPermissions(Role role) {
        return Collections.unmodifiableSet(
                rolePermissionDefaults.getOrDefault(role, EnumSet.noneOf(Permission.class)));
    }
}
