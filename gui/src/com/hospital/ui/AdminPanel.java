package com.hospital.ui;

import com.hospital.scheduling.*;
import com.hospital.security.*;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * CareFlow Administration & RBAC Console:
 * Departments, Doctors, Staff Users, and interactive Role-Permission Matrix.
 */
public final class AdminPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final DefaultTableModel deptModel;
    private final DefaultTableModel docModel;
    private final JTable docTable;
    private final DefaultTableModel userModel;
    private final JTable userTable;

    public AdminPanel(AppContext ctx) {
        this.ctx = ctx;
        setOpaque(false);
        setLayout(new BorderLayout());

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.smallBold());

        // Tab 1: Doctors
        RoundedCard docCard = new RoundedCard(new BorderLayout(0, 12));
        docModel = new DefaultTableModel(new String[]{"ID", "Doctor Name", "Department", "Specialty", "Fee (EGP)", "Slot", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        docTable = UiComponents.createModernTable(docModel, 6);
        JPanel docActs = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        docActs.setOpaque(false);
        ModernButton addDoc = new ModernButton("Add Doctor", Icons.Name.PLUS, BtnStyle.PRIMARY);
        ModernButton deactDoc = new ModernButton("Deactivate", Icons.Name.TRASH, BtnStyle.DANGER);
        addDoc.addActionListener(e -> openAddDoctorDialog());
        deactDoc.addActionListener(e -> deactivateSelectedDoctor());
        docActs.add(addDoc);
        docActs.add(deactDoc);
        docCard.add(UiComponents.sectionHeader("Doctors Management", "Schedules, departments, consultation fees & status", docActs), BorderLayout.NORTH);
        docCard.add(UiComponents.modernScroll(docTable), BorderLayout.CENTER);

        // Tab 2: Departments
        RoundedCard deptCard = new RoundedCard(new BorderLayout(0, 12));
        deptModel = new DefaultTableModel(new String[]{"Department ID", "Name", "Description", "Doctors", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable deptTable = UiComponents.createModernTable(deptModel, 4);
        ModernButton addDept = new ModernButton("Add Department", Icons.Name.PLUS, BtnStyle.BLUE);
        addDept.addActionListener(e -> openAddDeptDialog());
        deptCard.add(UiComponents.sectionHeader("Hospital Departments", "Extensible department configuration (OCP)", addDept), BorderLayout.NORTH);
        deptCard.add(UiComponents.modernScroll(deptTable), BorderLayout.CENTER);

        // Tab 3: Users & RBAC Accounts
        RoundedCard userCard = new RoundedCard(new BorderLayout(0, 12));
        userModel = new DefaultTableModel(new String[]{"User ID", "Username", "Role", "Permissions", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        userTable = UiComponents.createModernTable(userModel, 2, 4);
        JPanel userActs = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        userActs.setOpaque(false);
        ModernButton addUser = new ModernButton("Create User", Icons.Name.PLUS, BtnStyle.PRIMARY);
        ModernButton deactUser = new ModernButton("Deactivate", Icons.Name.TRASH, BtnStyle.DANGER);
        addUser.addActionListener(e -> openAddUserDialog());
        deactUser.addActionListener(e -> deactivateSelectedUser());
        userActs.add(addUser);
        userActs.add(deactUser);
        userCard.add(UiComponents.sectionHeader("Staff Accounts", "Hashed passwords & session-managed RBAC users", userActs), BorderLayout.NORTH);
        userCard.add(UiComponents.modernScroll(userTable), BorderLayout.CENTER);

        // Tab 4: Role-Permission Matrix
        RoundedCard matrixCard = buildPermissionMatrix();

        tabs.addTab("Doctors", docCard);
        tabs.addTab("Departments", deptCard);
        tabs.addTab("Staff Users", userCard);
        tabs.addTab("RBAC Matrix", matrixCard);

        add(tabs, BorderLayout.CENTER);
        refreshData();
    }

    private RoundedCard buildPermissionMatrix() {
        RoundedCard card = new RoundedCard(new BorderLayout(0, 10));
        Role[] roles = Role.values();
        String[] cols = new String[roles.length + 1];
        cols[0] = "Permission";
        for (int i = 0; i < roles.length; i++) cols[i + 1] = UiTheme.prettyEnum(roles[i].name()).replace("Administrator", "Admin");

        DefaultTableModel mm = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Permission p : Permission.values()) {
            Object[] row = new Object[roles.length + 1];
            row[0] = UiTheme.prettyEnum(p.name());
            for (int i = 0; i < roles.length; i++) {
                Set<Permission> set = ctx.userFactory.getDefaultPermissions(roles[i]);
                row[i + 1] = set.contains(p) ? "✓" : "—";
            }
            mm.addRow(row);
        }
        JTable tbl = UiComponents.createModernTable(mm);
        card.add(UiComponents.sectionHeader("Role–Permission Matrix", "Enforced live by AuthorizedServiceProxy", null), BorderLayout.NORTH);
        card.add(UiComponents.modernScroll(tbl), BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refreshData() {
        docModel.setRowCount(0);
        for (Doctor d : ctx.doctorRepo.findAll()) {
            docModel.addRow(new Object[]{
                    d.getId(), d.getFullName(), ctx.getDepartmentName(d.getDepartmentId()),
                    d.getSpecialty(), "EGP " + d.getConsultationFee().toPlainString(),
                    d.getSlotDurationMinutes() + " min", d.isActive() ? "ACTIVE" : "INACTIVE"
            });
        }

        deptModel.setRowCount(0);
        for (Department dep : ctx.departmentRepo.findAll()) {
            long count = ctx.doctorDepartmentService.getDoctorsByDepartment(dep.getId()).size();
            deptModel.addRow(new Object[]{
                    dep.getId(), dep.getName(), dep.getDescription(),
                    count + " doctors", dep.isActive() ? "ACTIVE" : "INACTIVE"
            });
        }

        userModel.setRowCount(0);
        for (User u : ctx.authService.listAllUsers()) {
            userModel.addRow(new Object[]{
                    u.getId(), u.getUsername(), u.getRole().name(),
                    ctx.userFactory.getDefaultPermissions(u.getRole()).size() + " perms",
                    u.isActive() ? "ACTIVE" : "INACTIVE"
            });
        }
    }

    private void openAddDeptDialog() {
        if (!ctx.hasPermission(Permission.MANAGE_DEPARTMENTS)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: MANAGE_DEPARTMENTS");
            return;
        }
        JDialog d = UiComponents.createDialog(this, "Add Department", 400, 280);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(18, 22, 12, 22));
        ModernTextField nameF = new ModernTextField("e.g. Dermatology");
        ModernTextField descF = new ModernTextField("Department description...");
        form.add(UiComponents.formRow("Department Name *", nameF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Description", descF));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btns.setBackground(UiTheme.surface());
        ModernButton cancel = new ModernButton("Cancel", BtnStyle.SECONDARY);
        ModernButton save = new ModernButton("Create", Icons.Name.CHECK, BtnStyle.PRIMARY);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            try {
                Department dep = ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.MANAGE_DEPARTMENTS,
                        s -> ctx.doctorDepartmentService.addDepartment(nameF.getText(), descF.getText()));
                ctx.logAudit("DEPARTMENT_ADDED", "Created department " + dep.getName());
                d.dispose();
                refreshData();
                UiComponents.toastSuccess(this, "Department " + dep.getName() + " added!");
            } catch (Exception ex) {
                UiComponents.showErrorDialog(d, "Error", ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);
        d.add(form, BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    private void openAddDoctorDialog() {
        if (!ctx.hasPermission(Permission.MANAGE_DOCTORS)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: MANAGE_DOCTORS");
            return;
        }
        JDialog d = UiComponents.createDialog(this, "Add Doctor", 460, 440);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(18, 22, 12, 22));

        ModernTextField nameF = new ModernTextField("Dr. Full Name");
        JComboBox<String> deptBox = UiComponents.styledCombo(new JComboBox<>());
        for (Department dep : ctx.departmentRepo.findAll()) deptBox.addItem(dep.getId() + " — " + dep.getName());
        ModernTextField specF = new ModernTextField("Specialty");
        ModernTextField feeF = new ModernTextField("500.00");
        ModernTextField slotF = new ModernTextField("30");

        form.add(UiComponents.formRow("Doctor Name *", nameF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Department *", deptBox));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Specialty *", specF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Consultation Fee (EGP) *", feeF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Slot Duration (minutes) *", slotF));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btns.setBackground(UiTheme.surface());
        ModernButton cancel = new ModernButton("Cancel", BtnStyle.SECONDARY);
        ModernButton save = new ModernButton("Add Doctor", Icons.Name.CHECK, BtnStyle.PRIMARY);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            try {
                String deptId = String.valueOf(deptBox.getSelectedItem()).split(" — ")[0];
                Map<DayOfWeek, TimeRange> hours = new EnumMap<>(DayOfWeek.class);
                for (DayOfWeek day : DayOfWeek.values()) hours.put(day, new TimeRange(LocalTime.of(9, 0), LocalTime.of(21, 0)));
                Doctor doc = ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.MANAGE_DOCTORS,
                        s -> ctx.doctorDepartmentService.addDoctor(nameF.getText().trim(), deptId, specF.getText().trim(),
                                new BigDecimal(feeF.getText().trim()), Integer.parseInt(slotF.getText().trim()), new DoctorSchedule(hours)));
                ctx.logAudit("DOCTOR_ADDED", "Added doctor " + doc.getFullName() + " (" + doc.getId() + ")");
                d.dispose();
                refreshData();
                UiComponents.toastSuccess(this, "Added " + doc.getFullName());
            } catch (Exception ex) {
                UiComponents.showErrorDialog(d, "Error", ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);
        d.add(form, BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    private void deactivateSelectedDoctor() {
        if (!ctx.hasPermission(Permission.MANAGE_DOCTORS)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: MANAGE_DOCTORS");
            return;
        }
        int r = docTable.getSelectedRow();
        if (r < 0) return;
        String id = String.valueOf(docModel.getValueAt(r, 0));
        if (!UiComponents.confirmAction(this, "Deactivate Doctor", "Deactivate doctor " + id + "?")) return;
        try {
            ctx.doctorDepartmentService.deactivateDoctor(id);
            ctx.logAudit("DOCTOR_DEACTIVATED", "Deactivated doctor " + id);
            refreshData();
            UiComponents.toastSuccess(this, "Doctor deactivated.");
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Error", ex.getMessage());
        }
    }

    private void openAddUserDialog() {
        if (!ctx.hasPermission(Permission.MANAGE_USERS)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: MANAGE_USERS");
            return;
        }
        JDialog d = UiComponents.createDialog(this, "Create Staff User", 400, 320);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(18, 22, 12, 22));
        ModernTextField uF = new ModernTextField("Username");
        ModernPasswordField pF = new ModernPasswordField("Min 4 chars");
        JComboBox<Role> roleBox = UiComponents.styledCombo(new JComboBox<>(Role.values()));
        form.add(UiComponents.formRow("Username *", uF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Password *", pF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Role *", roleBox));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btns.setBackground(UiTheme.surface());
        ModernButton cancel = new ModernButton("Cancel", BtnStyle.SECONDARY);
        ModernButton save = new ModernButton("Create User", Icons.Name.CHECK, BtnStyle.PRIMARY);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            try {
                User u = ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.MANAGE_USERS,
                        s -> ctx.authService.registerUser(uF.getText().trim(), new String(pF.getPassword()), (Role) roleBox.getSelectedItem()));
                ctx.logAudit("USER_CREATED", "Created user " + u.getUsername() + " [" + u.getRole() + "]");
                d.dispose();
                refreshData();
                UiComponents.toastSuccess(this, "User " + u.getUsername() + " created!");
            } catch (Exception ex) {
                UiComponents.showErrorDialog(d, "Error", ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);
        d.add(form, BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    private void deactivateSelectedUser() {
        if (!ctx.hasPermission(Permission.MANAGE_USERS)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: MANAGE_USERS");
            return;
        }
        int r = userTable.getSelectedRow();
        if (r < 0) return;
        String id = String.valueOf(userModel.getValueAt(r, 0));
        String uname = String.valueOf(userModel.getValueAt(r, 1));
        if (ctx.getCurrentSession().getUser().getId().equals(id)) {
            UiComponents.showErrorDialog(this, "Invalid Action", "You cannot deactivate your own active account.");
            return;
        }
        if (!UiComponents.confirmAction(this, "Deactivate User", "Deactivate account " + uname + "?")) return;
        try {
            ctx.authService.deactivateUser(id);
            ctx.logAudit("USER_DEACTIVATED", "Deactivated user " + uname + " (" + id + ")");
            refreshData();
            UiComponents.toastSuccess(this, "User deactivated.");
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Error", ex.getMessage());
        }
    }
}
