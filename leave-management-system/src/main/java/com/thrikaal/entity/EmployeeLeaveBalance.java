<<<<<<< HEAD

=======
>>>>>>> main
package com.thrikaal.entity;

import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeLeaveBalance {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String employeeId;
	private int casualLeaveBalance;
	private int sickLeaveBalance;
	private LocalDate lastCasualAccruedDate;
	private LocalDate lastSickAccruedDate;

<<<<<<< HEAD

    @PrePersist
    @PreUpdate
    public void updateTimestamps() {
        if (this.lastAccruedDate == null) {
            this.lastAccruedDate = LocalDate.now();
        }
    }
}
=======
	public EmployeeLeaveBalance(String employeeId, int casualLeaveBalance, int sickLeaveBalance,
			LocalDate dateOfJoining) {
		this.employeeId = employeeId;
		this.casualLeaveBalance = casualLeaveBalance;
		this.sickLeaveBalance = sickLeaveBalance;
		this.lastCasualAccruedDate = dateOfJoining;
		this.lastSickAccruedDate = dateOfJoining;
	}
}
>>>>>>> main
