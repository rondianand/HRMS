package com.thrikaal.service.impl;

import com.thrikaal.client.AuditFeignClient;
import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.*;
import com.thrikaal.entity.Document;
import com.thrikaal.enums.*;
import com.thrikaal.exception.*;
import com.thrikaal.feign.NotificationClient;
import com.thrikaal.repository.DocumentRepository;

import com.thrikaal.service.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * DocumentServiceImpl
 *
 * Core service responsible for managing employee documents.
 *
 * Responsibilities:
 * ------------------------------------------------------------ 1. Uploading
 * employee documents 2. Viewing and downloading documents securely 3. Deleting
 * documents 4. Verifying documents (admin workflow) 5. Tracking document status
 * per employee 6. Sending notifications for document lifecycle events 7.
 * Logging audit records for compliance
 *
 * Architecture Characteristics:
 * ------------------------------------------------------------ - Secure file
 * handling with ownership validation - Audit-aware operations (CREATE / READ /
 * DELETE) - Notification-driven communication - Document status tracking
 * (UPLOADED / PENDING / VERIFIED)
 *
 * Security: ------------------------------------------------------------ -
 * Employee-level access validation - Prevents unauthorized document access
 *
 * This service acts as a document lifecycle manager in a distributed
 * microservices environment.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentServiceImpl implements DocumentService {

	private final DocumentRepository documentRepository;
	private final NotificationClient notificationClient;
	private final AuditFeignClient auditFeignClient;

	private String getCurrentEmployeeId() {
		return CurrentUser.getCurrentUser().getEmployeeId();
	}

	private String getCurrentUserRole() {
		return CurrentUser.getCurrentUser().getAuthorities().stream().findFirst().map(a -> a.getAuthority())
				.orElse("UNKNOWN");
	}

	/**
	 * Uploads a new document for an employee.
	 *
	 * Workflow: ------------------------------------------------------------ 1.
	 * Check for duplicate document type 2. Convert MultipartFile to byte[] 3.
	 * Persist Document entity 4. Log audit entry 5. Send notification to employee
	 *
	 * Business Rules: ------------------------------------------------------------
	 * - One document per DocumentType per employee - Duplicate uploads are rejected
	 *
	 * @param employeeId   Target employee
	 * @param file         Multipart file
	 * @param documentType Type of document
	 * @param createdBy    Uploader employee ID
	 * @return DocumentResponseDTO
	 */
	@Override
	public DocumentResponseDTO uploadDocument(String employeeId, MultipartFile file, DocumentType documentType,
			String createdBy) {
		log.info("Uploading document. employeeId={}, documentType={}, createdBy={}", employeeId, documentType,
				createdBy);

		boolean exists = documentRepository.existsByEmployeeIdAndDocumentType(employeeId, documentType);

		if (exists) {
			log.warn("Duplicate document upload attempt | employeeId={}, documentType={}", employeeId, documentType);
			// Prevent multiple uploads for same document type
			throw new DuplicateDocumentException("Document already uploaded for type: " + documentType);
		}

		try {
			Document doc = Document.builder().employeeId(employeeId).fileName(file.getOriginalFilename())
					.fileType(file.getContentType()).fileSize(file.getSize()).status(DocumentStatus.UPLOADED)
					// Convert uploaded file to binary format for storage
					.fileData(file.getBytes()).documentType(documentType).createdBy(createdBy)
					.uploadedAt(LocalDateTime.now()).build();

			documentRepository.save(doc);
			log.info("Document uploaded successfully. documentId={}", doc.getId());

			// ================= AUDIT =================
			// Compliance audit logging (failure tolerant)
			try {

				auditFeignClient.logAudit(AuditRequest.builder().level("CREATE").user(getCurrentEmployeeId())
						.role(getCurrentUserRole()).action("UPLOAD_DOCUMENT").message("Document uploaded successfully")
						.module("DOCUMENT").entity("Document").entityId(String.valueOf(doc.getId()))
						.serviceName("document-service")
						.details("{\"employeeId\":\"" + employeeId + "\",\"documentType\":\"" + documentType + "\"}")
						.build());

			} catch (Exception ex) {
				log.warn("Audit logging failed (UPLOAD_DOCUMENT): {}", ex.getMessage());
			}

			String message = "Document uploaded successfully for " + employeeId;
			String title = "Document Uploaded: " + documentType;

			// Notify employee about successful upload
			NotificationDto dto = new NotificationDto();
			dto.setCreatedBy(createdBy);
			dto.setEmployeeId(employeeId);
			dto.setMessage(message);
			dto.setTitle(title);
			notificationClient.createNotificationForServices(dto);
			return mapToResponse(doc);

		} catch (IOException e) {
			log.error("File upload failed for employeeId={}", employeeId, e);
			throw new FileStorageException("File upload failed", e);
		}
	}

	/**
	 * Retrieves all uploaded documents for an employee.
	 *
	 * @param employeeId Employee identifier
	 * @return List of DocumentResponseDTO
	 */
	@Override
	public List<DocumentResponseDTO> getDocumentsByEmployee(String employeeId) {

		log.debug("Fetching all documents | employeeId={}", employeeId);

		List<Document> docs = documentRepository.findByEmployeeId(employeeId);

		log.info("Documents fetched | employeeId={}, count={}", employeeId, docs.size());
		return docs.stream().map(this::mapToResponse).toList();
	}

	/**
	 * Retrieves a specific document for viewing.
	 *
	 * Security Enforcement:
	 * ------------------------------------------------------------ - Validates
	 * document ownership - Prevents unauthorized access
	 *
	 * Processing: ------------------------------------------------------------ -
	 * Converts file data to Base64 - Logs audit entry
	 *
	 * @param documentId Document ID
	 * @param employeeId Employee ID
	 * @return DocumentGetResponseDTO
	 */
	@Override
	public DocumentGetResponseDTO getDocument(Long documentId, String employeeId) {

		log.debug("Fetching document. documentId={}, employeeId={}", documentId, employeeId);

		Document document = documentRepository.findById(documentId).orElseThrow(() -> {
			log.warn("Document not found. documentId={}", documentId);
			return new DocumentNotFoundException("Document not found: " + documentId);
		});

		// Ensure employee is authorized to access document
		if (!document.getEmployeeId().equals(employeeId)) {
			log.warn("Unauthorized document access. documentId={}, employeeId={}", documentId, employeeId);
			throw new UnauthorizedAccessException("Unauthorized access");
		}

		String base64Data = Base64.getEncoder().encodeToString(document.getFileData());

		// ================= AUDIT =================
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("READ").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("VIEW_DOCUMENT").message("Document viewed").module("DOCUMENT")
					.entity("Document").entityId(String.valueOf(documentId)).serviceName("document-service")
					.details("{\"employeeId\":\"" + employeeId + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (VIEW_DOCUMENT): {}", ex.getMessage());
		}

		return DocumentGetResponseDTO.builder().documentId(document.getId()).employeeId(document.getEmployeeId())
				.fileName(document.getFileName()).fileType(document.getFileType()).fileSize(document.getFileSize())
				.documentType(document.getDocumentType()).createdBy(document.getCreatedBy())
				.uploadedAt(document.getUploadedAt()).fileDataBase64(base64Data).build();
	}

	/**
	 * Downloads document as raw binary.
	 *
	 * Workflow: ------------------------------------------------------------ 1.
	 * Validate ownership 2. Log audit entry 3. Trigger notification
	 *
	 * @param documentId Document ID
	 * @param employeeId Employee ID
	 * @return DocumentDownloadDTO
	 */
	@Override
	public DocumentDownloadDTO downloadDocument(Long documentId, String employeeId) {
		log.info("Download requested | documentId={}, employeeId={}", documentId, employeeId);

		Document doc = getDocumentEntity(documentId, employeeId);
		Optional<Document> document = documentRepository.findById(documentId);
		String type = document.get().getDocumentType().toString();

		log.info("Document deleted successfully | documentId={}, employeeId={}", documentId, employeeId);

		String message = "Document Downloaded successfully";
		String title = "Document Downloaded: " + type;

		// ================= AUDIT =================
		// Audit log for document download activity
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("READ").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("DOWNLOAD_DOCUMENT").message("Document downloaded")
					.module("DOCUMENT").entity("Document").entityId(String.valueOf(documentId))
					.serviceName("document-service").details("{\"employeeId\":\"" + employeeId + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (DOWNLOAD_DOCUMENT): {}", ex.getMessage());
		}

		NotificationDto dto = new NotificationDto();
		dto.setEmployeeId(employeeId);
		dto.setMessage(message);
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);
		return new DocumentDownloadDTO(doc.getFileName(), doc.getFileType(), doc.getFileData(), doc.getDocumentType());
	}

	/**
	 * Deletes a document securely.
	 *
	 * Workflow: ------------------------------------------------------------ 1.
	 * Validate ownership 2. Log audit entry 3. Delete document 4. Notify employee
	 *
	 * @param documentId Document ID
	 * @param employeeId Employee ID
	 */
	@Override
	public void deleteDocument(Long documentId, String employeeId) {

		// ================= AUDIT =================
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("DELETE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("DELETE_DOCUMENT").message("Document deleted successfully")
					.module("DOCUMENT").entity("Document").entityId(String.valueOf(documentId))
					.serviceName("document-service").details("{\"employeeId\":\"" + employeeId + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (DELETE_DOCUMENT): {}", ex.getMessage());
		}

		log.warn("Delete document request received | documentId={}, employeeId={}", documentId, employeeId);
		// Validate document ownership before deletion
		Document doc = getDocumentEntity(documentId, employeeId);
		Optional<Document> document = documentRepository.findById(documentId);
		String type = document.get().getDocumentType().toString();
		String createdBy = document.get().getCreatedBy();
		documentRepository.delete(doc);

		log.info("Document deleted successfully | documentId={}, employeeId={}", documentId, employeeId);

		String message = "Document Deleted successfully for " + employeeId;
		String title = "Document Deleted: " + type;

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(createdBy);
		dto.setEmployeeId(employeeId);
		dto.setMessage(message);
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);
	}

	/**
	 * Retrieves document upload status for an employee.
	 *
	 * Logic: ------------------------------------------------------------ - Checks
	 * all DocumentType values - Marks as UPLOADED or PENDING
	 *
	 * Useful for onboarding workflow.
	 *
	 * @param employeeId Employee ID
	 * @return DocumentStatusResponseDTO
	 */
	@Override
	public DocumentStatusResponseDTO getDocumentStatus(String employeeId) {

		log.debug("Fetching document status | employeeId={}", employeeId);

		List<Document> uploadedDocs = documentRepository.findByEmployeeId(employeeId);

		Set<DocumentType> uploadedTypes = uploadedDocs.stream().map(Document::getDocumentType)
				.collect(Collectors.toSet());

		List<DocumentTypeStatusDTO> statusList = new ArrayList<>();

		for (DocumentType type : DocumentType.values()) {
			if (uploadedTypes.contains(type)) {
				statusList.add(new DocumentTypeStatusDTO(type, DocumentStatus.UPLOADED));
			} else {
				statusList.add(new DocumentTypeStatusDTO(type, DocumentStatus.PENDING));
			}
		}
		return new DocumentStatusResponseDTO(employeeId, uploadedDocs.size(), statusList);
	}

	/**
	 * Retrieves document status for all employees.
	 *
	 * Used for administrative monitoring.
	 *
	 * Groups documents by employee and builds status summary per employee.
	 *
	 * @return List of DocumentStatusResponseDTO
	 */
	@Override
	public List<DocumentStatusResponseDTO> getAllDocumentStatuses() {

		List<Document> allDocuments = documentRepository.findAll();

		Map<String, List<Document>> groupedByEmployee = allDocuments.stream()
				.collect(Collectors.groupingBy(Document::getEmployeeId));

		// ================= AUDIT =================
		// Audit log for bulk document status access
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("READ").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("VIEW_ALL_DOCUMENT_STATUS")
					.message("All document statuses fetched").module("DOCUMENT").entity("Document").entityId("BULK")
					.serviceName("document-service").details("{}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (VIEW_ALL_DOCUMENT_STATUS): {}", ex.getMessage());
		}
		return groupedByEmployee.entrySet().stream().map(entry -> buildStatusResponse(entry.getKey(), entry.getValue()))
				.toList();
	}

	private DocumentStatusResponseDTO buildStatusResponse(String employeeId, List<Document> documents) {

		List<DocumentTypeStatusDTO> documentStatuses = documents.stream().map(doc -> DocumentTypeStatusDTO.builder()
				.documentType(doc.getDocumentType()).status(doc.getStatus()).build()).toList();

		return DocumentStatusResponseDTO.builder().employeeId(employeeId).totalDocuments(documentStatuses.size())
				.documents(documentStatuses).build();
	}

	/**
	 * Fetches document entity by ID and employee ID.
	 *
	 * Ensures strict ownership validation.
	 *
	 * @throws DocumentNotFoundException if not found
	 */
	private Document getDocumentEntity(Long documentId, String employeeId) {

		return documentRepository.findByIdAndEmployeeId(documentId, employeeId).orElseThrow(() -> {
			log.warn("Delete failed | Document not found | documentId={}, employeeId={}", documentId, employeeId);
			return new DocumentNotFoundException("Document not found");
		});
	}

	/**
	 * Maps Document entity to DocumentResponseDTO.
	 *
	 * Avoids exposing raw file data.
	 */
	private DocumentResponseDTO mapToResponse(Document doc) {
		return new DocumentResponseDTO(doc.getId(), doc.getEmployeeId(), doc.getFileName(), doc.getFileType(),
				doc.getDocumentType(), doc.getUploadedAt(),doc.getStatus(), doc.isVerified());
	}

	/**
	 * Verifies an uploaded document.
	 *
	 * Typically performed by ADMIN.
	 *
	 * Workflow: ------------------------------------------------------------ 1.
	 * Validate document existence 2. Mark as verified 3. Save changes 4. Notify
	 * employee
	 *
	 * @param documentId Document ID
	 * @param employeeId Employee ID
	 * @return Confirmation message
	 */
	@Override
	public String verifyDocument(Long documentId, String employeeId) {
		Document document = documentRepository.findByIdAndEmployeeId(documentId, employeeId).orElseThrow(() -> {
			log.warn("Verify failed | Document not found | documentId={}, employeeId={}", documentId, employeeId);
			return new DocumentNotFoundException("Document not found");
		});
		document.setVerified(true);

		String type = document.getDocumentType().name();
		String createdBy = document.getCreatedBy();

		documentRepository.save(document);

		log.info("Document Verified successfully | documentId={}, employeeId={}", documentId, employeeId);

		String message = "Document Verified successfully for " + employeeId;
		String title = "Document Verified: " + type;

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(createdBy);
		dto.setEmployeeId(employeeId);
		dto.setMessage(message);
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);
		return "Document Verified Successfully";
	}

}