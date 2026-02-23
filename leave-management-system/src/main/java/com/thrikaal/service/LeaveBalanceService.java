<<<<<<< HEAD
//package com.thrikaal.service;
//
//import com.thrikaal.client.UserServiceClient; 
//import com.thrikaal.dto.EmployeeDTO;
//import com.thrikaal.dto.LeaveBalanceDTO;
//import com.thrikaal.entity.EmployeeLeaveBalance;
//import com.thrikaal.repo.EmployeeLeaveBalanceRepository;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Service;
//import java.time.LocalDate;
//import java.time.temporal.ChronoUnit;
//import java.util.List;
//import java.util.stream.Collectors;
//
//@Service
//public class LeaveBalanceService {
//
//    @Autowired
//    private EmployeeLeaveBalanceRepository employeeLeaveBalanceRepository;
//
//    @Autowired
//    private UserServiceClient userServiceClient;  // Inject Feign Client
//
// // This method will be triggered periodically to generate leave balance for all employees
//    @Scheduled(cron = "0 0 0 * * ?") // Daily task at midnight
//    public void generateLeaveBalanceForAllEmployees() {
//        try {
//            // Fetch all employees from User Service via Feign Client
//            List<EmployeeDTO> employees = userServiceClient.findAll();
//
//            for (EmployeeDTO employee : employees) {
//                String employeeId = employee.getEmployeeId();
//                LocalDate doj = employee.getDateOfJoining(); // Get the Date of Joining (DOJ)
//                generateLeaveBalance(employeeId, doj);  // Generate leave balance for the employee
//            }
//
//        } catch (Exception e) {
//            // Handle any exceptions (e.g., if the User Service is down)
//            e.printStackTrace();
//        }
//    }
//    
//    // Method to generate leave balance for each employee
//    public void generateLeaveBalance(String employeeId, LocalDate dateOfJoining) {
//        LocalDate currentDate = LocalDate.now();
//        long daysSinceJoining = ChronoUnit.DAYS.between(dateOfJoining, currentDate);
//
//        // Generate Casual Leave (1 every 20 days)
//        int casualLeaves = (int) (daysSinceJoining / 20);
//
//        // Generate Sick Leave (1 every 30 days)
//        int sickLeaves = (int) (daysSinceJoining / 45);
//
//        // Fetch employee leave balance
//        EmployeeLeaveBalance employeeLeaveBalance = employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
//                .orElseGet(() -> new EmployeeLeaveBalance(employeeId, 0, 0, LocalDate.now()));
//
//        // Update the leave balance
//        employeeLeaveBalance.setCasualLeaveBalance(employeeLeaveBalance.getCasualLeaveBalance() + casualLeaves);
//        employeeLeaveBalance.setSickLeaveBalance(employeeLeaveBalance.getSickLeaveBalance() + sickLeaves);
//        employeeLeaveBalance.setLastAccruedDate(currentDate);
//
//        // Save the updated leave balance
//        employeeLeaveBalanceRepository.save(employeeLeaveBalance);
//    }
//    
// // Method to fetch the leave balance for all employees
//    public List<LeaveBalanceDTO> getAllLeaveBalances() {
//        // Fetch all employee leave balances from the database
//        List<EmployeeLeaveBalance> allLeaveBalances = employeeLeaveBalanceRepository.findAll();
//
//        // Calculate the total leave balance for each employee and return a list of LeaveBalanceDTO
//        return allLeaveBalances.stream().map(leaveBalance -> {
//            int totalLeaveBalance = leaveBalance.getCasualLeaveBalance() + leaveBalance.getSickLeaveBalance();
//            return new LeaveBalanceDTO(leaveBalance.getEmployeeId(), totalLeaveBalance);
//        }).collect(Collectors.toList());
//    }
//}

package com.thrikaal.service;

import com.thrikaal.client.AuditFeignClient;
import com.thrikaal.client.UserServiceClient;
import com.thrikaal.dto.AuditRequest;
import com.thrikaal.dto.EmployeeDTO;
import com.thrikaal.dto.LeaveBalanceDTO;
=======
package com.thrikaal.service;

import com.thrikaal.client.*;
import com.thrikaal.dto.*;

>>>>>>> main
import com.thrikaal.entity.EmployeeLeaveBalance;
import com.thrikaal.repo.EmployeeLeaveBalanceRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service responsible for managing employee leave balances.
 *
 * Handles: - Scheduled leave accrual for all employees - Casual and sick leave
 * calculations - Fetching leave balance summaries - Audit logging for leave
 * balance operations
 */
@Service
public class LeaveBalanceService {

<<<<<<< HEAD
    private static final int MESSAGE_MAX_LENGTH = 255;
    private static final int DETAILS_MAX_LENGTH = 2000;

    @Autowired
    private EmployeeLeaveBalanceRepository employeeLeaveBalanceRepository;

    @Autowired
    private UserServiceClient userServiceClient;
=======
	/** Accrual rule: 1 casual leave for every 20 days */
	private static final int CASUAL_ACCRUAL_DAYS = 20;

	/** Accrual rule: 1 sick leave for every 45 days */
	private static final int SICK_ACCRUAL_DAYS = 45;

	/** Audit message length limits to avoid DB overflow */
	private static final int MESSAGE_MAX_LENGTH = 255;
	private static final int DETAILS_MAX_LENGTH = 2000;

	/** Repository for leave balance persistence */
	@Autowired
	private EmployeeLeaveBalanceRepository repository;
>>>>>>> main

	/** Feign client to fetch employee data from User Service */
	@Autowired
	private UserServiceClient userServiceClient;

<<<<<<< HEAD
    // ================== SCHEDULED JOB ==================
    // Runs daily at midnight
    @Scheduled(cron = "0 0 0 * * ?")
    public void generateLeaveBalanceForAllEmployees() {

        try {
            List<EmployeeDTO> employees = userServiceClient.getMyEmployees();

            for (EmployeeDTO employee : employees) {
                String employeeId = employee.getEmployeeId();
                LocalDate doj = employee.getDateOfJoining();

                try {
                    generateLeaveBalance(employeeId, doj);

                    logAudit(
                            employeeId,
                            "CREATE",
                            "LEAVE_BALANCE_GENERATION",
                            "Leave balance generated successfully",
                            "Leave balance generated for employeeId=" + employeeId
                    );

                } catch (Exception ex) {
                    logAudit(
                            employeeId,
                            "ERROR",
                            "LEAVE_BALANCE_GENERATION_FAILED",
                            ex.getMessage(),
                            "Failed to generate leave balance for employeeId=" + employeeId
                    );
                }
            }

        } catch (Exception e) {
            logAudit(
                    "SYSTEM",
                    "ERROR",
                    "LEAVE_BALANCE_GENERATION_FAILED",
                    e.getMessage(),
                    "Failed to generate leave balance for all employees"
            );
        }
    }

    // ================== CORE LOGIC ==================
    public void generateLeaveBalance(String employeeId, LocalDate dateOfJoining) {

        LocalDate currentDate = LocalDate.now();
        long daysSinceJoining = ChronoUnit.DAYS.between(dateOfJoining, currentDate);

        int casualLeaves = (int) (daysSinceJoining / 20);
        int sickLeaves = (int) (daysSinceJoining / 45);

        EmployeeLeaveBalance employeeLeaveBalance =
                employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
                        .orElseGet(() ->
                                new EmployeeLeaveBalance(employeeId, 0, 0, LocalDate.now())
                        );

        employeeLeaveBalance.setCasualLeaveBalance(
                employeeLeaveBalance.getCasualLeaveBalance() + casualLeaves
        );
        employeeLeaveBalance.setSickLeaveBalance(
                employeeLeaveBalance.getSickLeaveBalance() + sickLeaves
        );
        employeeLeaveBalance.setLastAccruedDate(currentDate);

        employeeLeaveBalanceRepository.save(employeeLeaveBalance);

        logAudit(
                employeeId,
                "CREATE",
                "LEAVE_BALANCE_UPDATE",
                "Leave balance updated successfully",
                "Casual=" + employeeLeaveBalance.getCasualLeaveBalance()
                        + ", Sick=" + employeeLeaveBalance.getSickLeaveBalance()
        );
    }

    // ================== FETCH ALL BALANCES ==================
    public List<LeaveBalanceDTO> getAllLeaveBalances() {

        return employeeLeaveBalanceRepository.findAll()
                .stream()
                .map(balance -> new LeaveBalanceDTO(
                        balance.getEmployeeId(),
                        balance.getCasualLeaveBalance() + balance.getSickLeaveBalance()
                ))
                .collect(Collectors.toList());
    }

    // ================== AUDIT HELPER ==================
    private void logAudit(
            String user,
            String level,
            String action,
            String message,
            String details
    ) {
        try {
            AuditRequest audit = AuditRequest.builder()
                    .user(user)
                    .role("SYSTEM")
                    .level(level)
                    .action(action)
                    .module("LEAVE")
                    .entity("EmployeeLeaveBalance")
                    .entityId(user)
                    .message(truncate(message, MESSAGE_MAX_LENGTH))
                    .details(truncate(details, DETAILS_MAX_LENGTH))
                    .serviceName("LEAVE-SERVICE")
                    .ipAddress("SYSTEM_TASK")
                    .build();

            auditFeignClient.logAudit(audit);
        } catch (Exception ignored) {
        }
    }

    private String truncate(String input, int maxLength) {
        if (input == null) return null;
        return input.length() <= maxLength ? input : input.substring(0, maxLength);
    }
}
=======
	/** Feign client to publish audit logs */
	@Autowired
	private AuditFeignClient auditFeignClient;

	// ================== SCHEDULED JOB ==================

	/**
	 * Scheduled job that runs daily at midnight.
	 *
	 * Generates or updates leave balances for all employees based on accrual rules
	 * and logs audit information.
	 */
	@Scheduled(cron = "0 0 0 * * ?")
	public void generateLeaveBalanceForAllEmployees() {

		List<EmployeeDTO> employees = userServiceClient.getMyEmployees();

		for (EmployeeDTO employee : employees) {
			try {
				/** Generate or update leave balance for an employee */
				generateLeaveBalance(employee.getEmployeeId(), employee.getDateOfJoining());

				/** Audit success case */
				logAudit(employee.getEmployeeId(), "CREATE", "LEAVE_BALANCE_GENERATION",
						"Leave balance generated successfully", "Scheduled accrual completed");

			} catch (Exception ex) {
				/** Audit failure case without interrupting the batch */
				logAudit(employee.getEmployeeId(), "ERROR", "LEAVE_BALANCE_GENERATION_FAILED", ex.getMessage(),
						"Accrual failed");
			}
		}

	}

	// ================== CORE LOGIC ==================

	/**
	 * Calculates and updates casual and sick leave balances for a given employee
	 * based on accrual rules.
	 *
	 * @param employeeId    employee identifier
	 * @param dateOfJoining employee joining date
	 */
	public void generateLeaveBalance(String employeeId, LocalDate dateOfJoining) {

		LocalDate today = LocalDate.now();

		/** Fetch existing balance or create a new one for first-time employees */
		EmployeeLeaveBalance balance = repository.findByEmployeeId(employeeId)
				.orElseGet(() -> new EmployeeLeaveBalance(employeeId, 0, 0, dateOfJoining));

		// ---------- CASUAL LEAVE CALCULATION ----------

		/** Start accrual from last accrued date or date of joining */
		LocalDate casualFrom = balance.getLastCasualAccruedDate() != null ? balance.getLastCasualAccruedDate()
				: dateOfJoining;

		long casualDays = ChronoUnit.DAYS.between(casualFrom, today);
		int newCasualLeaves = (int) (casualDays / CASUAL_ACCRUAL_DAYS);

		if (newCasualLeaves > 0) {
			balance.setCasualLeaveBalance(balance.getCasualLeaveBalance() + newCasualLeaves);
			balance.setLastCasualAccruedDate(casualFrom.plusDays((long) newCasualLeaves * CASUAL_ACCRUAL_DAYS));
		}

		// ---------- SICK LEAVE CALCULATION ----------

		/** Start accrual from last accrued date or date of joining */
		LocalDate sickFrom = balance.getLastSickAccruedDate() != null ? balance.getLastSickAccruedDate()
				: dateOfJoining;

		long sickDays = ChronoUnit.DAYS.between(sickFrom, today);
		int newSickLeaves = (int) (sickDays / SICK_ACCRUAL_DAYS);

		if (newSickLeaves > 0) {
			balance.setSickLeaveBalance(balance.getSickLeaveBalance() + newSickLeaves);
			balance.setLastSickAccruedDate(sickFrom.plusDays((long) newSickLeaves * SICK_ACCRUAL_DAYS));
		}

		/** Persist updated leave balance */
		repository.save(balance);
	}

	// ================== FETCH ==================

	/**
	 * Returns a simplified view of leave balances for all employees.
	 *
	 * @return list of employee leave balance summaries
	 */
	public List<LeaveBalanceDTO> getAllLeaveBalances() {
		return repository.findAll().stream()
				.map(b -> new LeaveBalanceDTO(b.getEmployeeId(), b.getCasualLeaveBalance() + b.getSickLeaveBalance()))
				.collect(Collectors.toList());
	}

	// ================== AUDIT ==================

	/**
	 * Sends audit logs to the Audit Service.
	 *
	 * Audit failures are silently ignored to avoid impacting business logic
	 * execution.
	 */
	private void logAudit(String user, String level, String action, String message, String details) {

		try {
			AuditRequest audit = AuditRequest.builder().user(user).role("SYSTEM").level(level).action(action)
					.module("LEAVE").entity("EmployeeLeaveBalance").entityId(user)
					.message(truncate(message, MESSAGE_MAX_LENGTH)).details(truncate(details, DETAILS_MAX_LENGTH))
					.serviceName("LEAVE-SERVICE").ipAddress("SYSTEM_TASK").build();

			auditFeignClient.logAudit(audit);
		} catch (Exception ignored) {
			/**
			 * Intentionally ignored to prevent audit failures from affecting main
			 * application flow
			 */
		}
	}

	/**
	 * Truncates text to a safe length for persistence.
	 */
	private String truncate(String input, int maxLength) {
		if (input == null)
			return null;
		return input.length() <= maxLength ? input : input.substring(0, maxLength);
	}
}
>>>>>>> main
