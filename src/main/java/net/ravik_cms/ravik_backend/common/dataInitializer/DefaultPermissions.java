package net.ravik_cms.ravik_backend.common.dataInitializer;

import java.util.List;
import java.util.stream.Stream;

/**
 * Every permission the controllers check, in one place so the permissions seeder and the
 * default roles can't drift apart.
 */
public final class DefaultPermissions {

    /**
     * Opening balance and figures across all of a client's projects for each shared account.
     * Not prefixed READ_, so it stays out of {@link #ALL_READ}: only the client can grant it.
     */
    public static final String VIEW_CLIENT_ACCOUNT_SUMMARY = "VIEW_CLIENT_ACCOUNT_SUMMARY";

    public static final List<String> ALL = Stream.of(
            crud("PROJECT"),
            crud("USER"),
            crud("ROLE"),
            crud("PHASE"),
            crud("MILESTONE"),
            crud("SCHEDULE"),
            crud("DEPENDENCIES"),
            crud("ATTENDANCE"),
            List.of("CREATE_WAGE", "READ_WAGE", "DELETE_WAGE"),
            crud("LABOUR"),
            crud("JOB_TITLE"),
            crud("CALENDAR"),
            crud("EQUIPMENT"),
            crud("SUBCONTRACTOR"),
            crud("MATERIAL_LIST"),
            crud("MATERIAL_REQUIRED"),
            crud("MATERIAL_DELIVERED"),
            crud("MATERIAL_USED"),
            List.of("READ_MATERIALS_REPORT", "READ_MATERIAL_ALERTS"),
            crud("BUDGET"),
            crud("PAYMENT"),
            crud("PAYOUT"),
            crud("INCOME"),
            crud("EXPENSE"),
            crud("EXPENSE_CATEGORY"),
            crud("ACCOUNT"),
            List.of(VIEW_CLIENT_ACCOUNT_SUMMARY),
            crud("APPROVAL"),
            List.of("READ_CASH_SUMMARY", "READ_COST_SUMMARY", "READ_ACCOUNT_INSIGHTS", "READ_APPROVALS_REPORT",
                    "READ_OUTSTANDING_PAYABLES_REPORT", "READ_LABOUR_ATTENDANCE_REPORT",
                    "READ_EQUIPMENT_SUBCONTRACTOR_REPORT", "READ_EXECUTIVE_DASHBOARD"),
            List.of("UPLOAD_FILE", "READ_FILE", "DELETE_FILE")
    ).flatMap(List::stream).toList();

    public static final List<String> ALL_READ = ALL.stream()
            .filter(p -> p.startsWith("READ_"))
            .toList();

    private DefaultPermissions() {
    }

    public static List<String> crud(String group) {
        return List.of("CREATE_" + group, "READ_" + group, "UPDATE_" + group, "DELETE_" + group);
    }
}
