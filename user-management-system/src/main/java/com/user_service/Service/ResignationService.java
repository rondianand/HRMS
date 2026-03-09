package com.user_service.Service;

import com.user_service.DTO.ResignationRequestDTO;
import com.user_service.DTO.ResignationResponseDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ResignationService {

    ResignationResponseDTO applyResignation(
            String employeeId,
            ResignationRequestDTO request,
            MultipartFile file);

    List<ResignationResponseDTO> getMyResignations(String employeeId);

    List<ResignationResponseDTO> getAllResignations();

    void approveResignation(Long id, String adminId);

    void rejectResignation(Long id, String adminId);

    List<ResignationResponseDTO> getPendingResignationsForApprover(String approverId);
}