package com.thrikaal.service;

import com.thrikaal.client.UserServiceClient;
import com.thrikaal.dto.EmployeeDTO;
import com.thrikaal.dto.LeaveBalanceDTO;
import com.thrikaal.entity.EmployeeLeaveBalance;
import com.thrikaal.repo.EmployeeLeaveBalanceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class LeaveBalanceService {

    @Autowired
    private EmployeeLeaveBalanceRepository employeeLeaveBalanceRepository;

    @Autowired
    private UserServiceClient userServiceClient;  // Inject Feign Client

    // This method will be triggered periodically to generate leave balance for all employees
    @Scheduled(cron = "0 0 0 * * ?") // Daily task at midnight
    public void generateLeaveBalanceForAllEmployees() {
        try {
            // Fetch all employees from User Service via Feign Client
            List<EmployeeDTO> employees = userServiceClient.findAll();

            for (EmployeeDTO employee : employees) {
                String employeeId = employee.getEmployeeId();
                LocalDate doj = employee.getDateOfJoining(); // Get the Date of Joining (DOJ)
                generateLeaveBalance(employeeId, doj);  // Generate leave balance for the employee
            }

        } catch (Exception e) {
            // Handle any exceptions (e.g., if the User Service is down)
            e.printStackTrace();
        }
    }

    // Method to generate leave balance for each employee
    public void generateLeaveBalance(String employeeId, LocalDate dateOfJoining) {
        LocalDate currentDate = LocalDate.now();
        long daysSinceJoining = ChronoUnit.DAYS.between(dateOfJoining, currentDate);

        // Fetch employee leave balance
        EmployeeLeaveBalance employeeLeaveBalance = employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
                .orElseGet(() -> new EmployeeLeaveBalance(employeeId, 0, 0, LocalDate.now()));

        // Check if leaves need to be generated based on last accrued date
        if (shouldGenerateLeave(employeeLeaveBalance, currentDate)) {
            // Calculate Casual Leave (1 every 20 days) and Sick Leave (1 every 45 days)
            int casualLeaves = (int) (daysSinceJoining / 20);  // Update for Casual Leave based on 20-day increment
            int sickLeaves = (int) (daysSinceJoining / 45);    // Update for Sick Leave based on 45-day increment

            // Update the leave balance only if the employee is eligible for new leave
            if (casualLeaves > 0) {
                employeeLeaveBalance.setCasualLeaveBalance(employeeLeaveBalance.getCasualLeaveBalance() + 1);
            }
            if (sickLeaves > 0) {
                employeeLeaveBalance.setSickLeaveBalance(employeeLeaveBalance.getSickLeaveBalance() + 1);
            }

            // Set the last accrued date to the current date
            employeeLeaveBalance.setLastAccruedDate(currentDate);

            // Save the updated leave balance
            employeeLeaveBalanceRepository.save(employeeLeaveBalance);
        }
    }

    // Check if leave balance should be generated (based on last accrued date and current date)
    private boolean shouldGenerateLeave(EmployeeLeaveBalance leaveBalance, LocalDate currentDate) {
        // If last accrued date is null, it means it's the first time, generate leave
        if (leaveBalance.getLastAccruedDate() == null) {
            return true;
        }

        // Calculate days since the last leave generation
        long daysSinceLastAccrued = ChronoUnit.DAYS.between(leaveBalance.getLastAccruedDate(), currentDate);

        // Generate new leave only if the required number of days have passed
        return daysSinceLastAccrued >= 20; // Adjust this condition based on your requirement (20 for Casual Leave, 45 for Sick Leave)
    }

    // Method to fetch the leave balance for all employees
    public List<LeaveBalanceDTO> getAllLeaveBalances() {
        // Fetch all employee leave balances from the database
        List<EmployeeLeaveBalance> allLeaveBalances = employeeLeaveBalanceRepository.findAll();

        // Calculate the total leave balance for each employee and return a list of LeaveBalanceDTO
        return allLeaveBalances.stream().map(leaveBalance -> {
            int totalLeaveBalance = leaveBalance.getCasualLeaveBalance() + leaveBalance.getSickLeaveBalance();
            return new LeaveBalanceDTO(leaveBalance.getEmployeeId(), totalLeaveBalance);
        }).collect(Collectors.toList());
    }
}
