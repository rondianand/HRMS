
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

        // Generate Casual Leave (1 every 20 days)
        int casualLeaves = (int) (daysSinceJoining / 20);

        // Generate Sick Leave (1 every 30 days)
        int sickLeaves = (int) (daysSinceJoining / 45);

        // Fetch employee leave balance
        EmployeeLeaveBalance employeeLeaveBalance = employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
                .orElseGet(() -> new EmployeeLeaveBalance(employeeId, 0, 0, LocalDate.now()));

        // Update the leave balance
        employeeLeaveBalance.setCasualLeaveBalance(employeeLeaveBalance.getCasualLeaveBalance() + casualLeaves);
        employeeLeaveBalance.setSickLeaveBalance(employeeLeaveBalance.getSickLeaveBalance() + sickLeaves);
        employeeLeaveBalance.setLastAccruedDate(currentDate);

        // Save the updated leave balance
        employeeLeaveBalanceRepository.save(employeeLeaveBalance);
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
