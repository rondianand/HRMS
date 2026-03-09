package com.user_service.Controller;

import com.user_service.DTO.ResignationRequestDTO;
import com.user_service.DTO.ResignationResponseDTO;
import com.user_service.Service.ResignationService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resignations")
@RequiredArgsConstructor
public class ResignationController {

    private final ResignationService resignationService;

    /** ---------------- APPLY RESIGNATION ---------------- */
    @PostMapping(value = "/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResignationResponseDTO> applyResignation(
            @ModelAttribute ResignationRequestDTO request,
            @RequestParam("file") MultipartFile file) {

        String employeeId = getEmployeeId();

        ResignationResponseDTO response =
                resignationService.applyResignation(employeeId, request, file);

        System.out.println("File name: " + file.getOriginalFilename());

        return ResponseEntity.ok(response);
    }
    

    /** ---------------- MY RESIGNATIONS ---------------- */

    @GetMapping("/my-get")
    public ResponseEntity<List<ResignationResponseDTO>> getMyResignations() {

        String employeeId = getEmployeeId();

        return ResponseEntity.ok(
                resignationService.getMyResignations(employeeId)
        );
    }

    /** ---------------- ADMIN VIEW ALL ---------------- */

    @GetMapping("/admin/all")
    public ResponseEntity<List<ResignationResponseDTO>> getAllResignations() {

        return ResponseEntity.ok(
                resignationService.getAllResignations()
        );
    }
    
    /** ---------------- ADMIN VIEW PENDING ---------------- */
    
    @GetMapping("/admin/pending")
    public ResponseEntity<List<ResignationResponseDTO>> getPendingResignations() {

        String approverId = getEmployeeId();

        return ResponseEntity.ok(
                resignationService.getPendingResignationsForApprover(approverId)
        );
    }

    /** ---------------- ADMIN APPROVE ---------------- */

    @PutMapping("/admin/{id}/approve")
    public ResponseEntity<String> approveResignation(@PathVariable Long id) {

        String adminId = getEmployeeId();

        resignationService.approveResignation(id, adminId);

        return ResponseEntity.ok("Resignation approved successfully");
    }

    /** ---------------- ADMIN REJECT ---------------- */

    @PutMapping("/admin/{id}/reject")
    public ResponseEntity<String> rejectResignation(@PathVariable Long id) {

        String adminId = getEmployeeId();

        resignationService.rejectResignation(id, adminId);

        return ResponseEntity.ok("Resignation rejected successfully");
    }


    /** ---------------- GET CURRENT EMPLOYEE ID ---------------- */

    private String getEmployeeId() {

        Authentication auth = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            throw new RuntimeException("Unauthorized");
        }

        return (String) auth.getDetails();
    }
}