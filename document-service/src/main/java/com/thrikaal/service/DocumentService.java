package com.thrikaal.service;

import com.thrikaal.dto.DocumentDownloadDTO;
import com.thrikaal.dto.DocumentGetResponseDTO;
import com.thrikaal.dto.DocumentResponseDTO;
import com.thrikaal.dto.DocumentStatusResponseDTO;
import com.thrikaal.enums.DocumentType;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentService {
    DocumentResponseDTO uploadDocument(String employeeId, MultipartFile file, DocumentType documentType,String createdBy);

    List<DocumentResponseDTO> getDocumentsByEmployee(String employeeId);

    DocumentGetResponseDTO getDocument(Long documentId, String employeeId);

    DocumentDownloadDTO downloadDocument(Long documentId, String employeeId);

    void deleteDocument(Long documentId, String employeeId);

    DocumentStatusResponseDTO getDocumentStatus(String employeeId);

    DocumentResponseDTO updateDocument(Long documentId, String employeeId, MultipartFile file, DocumentType documentType, String updatedBy);

    List<DocumentStatusResponseDTO> getAllDocumentStatuses();
}
