package com.thrikaal.controller;


import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.*;
import com.thrikaal.enums.DocumentType;
import com.thrikaal.exception.UnauthorizedAccessException;
import com.thrikaal.service.DocumentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;



@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Slf4j
public class DocumentController {

    private final DocumentService documentService;

    // ✅ CREATE (UPLOAD)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponseDTO> uploadDocument(
            @RequestPart("file") MultipartFile file,
            @Valid @RequestPart("data") DocumentUploadRequestDTO data,
            @AuthenticationPrincipal CurrentUser user
    ) {
        validateAuth(user);

        log.info("Upload API called | employeeId={}, documentType={}",
                user.getEmployeeId(), data.getDocumentType());


        DocumentResponseDTO response =
                documentService.uploadDocument(data.getEmployeeId(), file, data.getDocumentType(), user.getEmployeeId());

        log.info("Upload successful | employeeId={}, documentId={}",
                user.getEmployeeId(), response.getId());

        return ResponseEntity.ok(response);
    }

    // ✅ READ ALL
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{employeeId}")
    public ResponseEntity<List<DocumentResponseDTO>> getDocuments(
           @PathVariable String employeeId,
           @AuthenticationPrincipal CurrentUser user) {

        validateAuth(user);

        log.debug("Get all documents API called | employeeId={}", user.getEmployeeId());

        List<DocumentResponseDTO> docs =
                documentService.getDocumentsByEmployee(employeeId);

        log.info("Documents fetched | employeeId={}, count={}",
                user.getEmployeeId(), docs.size());

        return ResponseEntity.ok(docs);

    }

    // ✅ READ ONE
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{employeeId}/{documentId}")
    public ResponseEntity<DocumentGetResponseDTO> getDocument(
            @PathVariable String employeeId,
            @PathVariable Long documentId,
            @AuthenticationPrincipal CurrentUser user) {

        log.debug("Get document API called | employeeId={}, documentId={}",
                user.getEmployeeId(), documentId);

        DocumentGetResponseDTO dto =
                documentService.getDocument(documentId, employeeId);

        log.info("Document fetched | documentId={}, employeeId={}",
                documentId, user.getEmployeeId());

        return ResponseEntity.ok(dto);
    }

    // ✅ DOWNLOAD
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/download/{employeeId}/{documentId}")
    public ResponseEntity<byte[]> downloadDocument(
            @PathVariable String employeeId,
            @PathVariable Long documentId,
            @AuthenticationPrincipal CurrentUser user) {

        log.info("Download API called | employeeId={}, documentId={}",
                user.getEmployeeId(), documentId);

        DocumentDownloadDTO dto =
                documentService.downloadDocument(documentId, employeeId);

        log.info("Download ready | documentId={}, size={} bytes",
                documentId, dto.getFileData().length);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(dto.getFileType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + dto.getFileName() + "\"")
                .body(dto.getFileData());
    }

    // ✅ UPDATE (Replace file or documentType)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(value = "/{employeeId}/{documentId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponseDTO> updateDocument(
            @PathVariable Long documentId,
            @RequestPart(value = "file", required = false) MultipartFile file,
            @Valid @RequestPart("data") DocumentUpdateRequestDTO request,
            @AuthenticationPrincipal CurrentUser user
    ) {
        log.info("Update API called | employeeId={}, documentId={}",
                user.getEmployeeId(), documentId);


        DocumentResponseDTO response =
                documentService.updateDocument(
                        documentId, request.getEmployeeId(), file, request.getDocumentType(), user.getEmployeeId()
                );

        log.info("Document updated | documentId={}", documentId);

        return ResponseEntity.ok(response);
    }

    // ✅ DELETE
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{employeeId}/{documentId}")
    public ResponseEntity<Void> deleteDocument(
            @PathVariable String employeeId,
            @PathVariable Long documentId,
            @AuthenticationPrincipal CurrentUser user) {

        log.warn("Delete API called | employeeId={}, documentId={}",
                user.getEmployeeId(), documentId);

        documentService.deleteDocument(documentId, employeeId);

        log.info("Document deleted | documentId={}", documentId);

        return ResponseEntity.noContent().build();
    }

    // ✅ STATUS
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/status/{employeeId}")
    public ResponseEntity<DocumentStatusResponseDTO> getStatus(
            @PathVariable String employeeId,
            @AuthenticationPrincipal CurrentUser user) {

        log.debug("Status API called | employeeId={}", user.getEmployeeId());

        DocumentStatusResponseDTO status =
                documentService.getDocumentStatus(employeeId);

        log.info("Status fetched | employeeId={}, totalDocs={}",
                user.getEmployeeId(), status.getTotalDocuments());

        return ResponseEntity.ok(status);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/status")
    public ResponseEntity<List<DocumentStatusResponseDTO>> getAllStatuses(
            @AuthenticationPrincipal CurrentUser user) {

        log.info("Status API (ALL) called by admin={}", user.getEmployeeId());

        List<DocumentStatusResponseDTO> statuses =
                documentService.getAllDocumentStatuses();

        return ResponseEntity.ok(statuses);
    }
    
    
    
    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/my")
    public ResponseEntity<List<DocumentResponseDTO>> getMyDocuments(
            @AuthenticationPrincipal CurrentUser user
    ) {
      
        String employeeId = user.getEmployeeId();

        log.debug("Get documents API called | employeeId={}", employeeId);

        List<DocumentResponseDTO> docs =
                documentService.getDocumentsByEmployee(employeeId);

        log.info("Documents fetched | employeeId={}, count={}",
                employeeId, docs.size());

        return ResponseEntity.ok(docs);
    }



    private void validateAuth(CurrentUser user) {
        if (user == null || user.getEmployeeId() == null) {
            log.error("Unauthorized access attempt");
            throw new UnauthorizedAccessException("Authentication required");
        }
    }
}

