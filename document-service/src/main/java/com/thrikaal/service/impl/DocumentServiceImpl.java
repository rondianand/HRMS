package com.thrikaal.service.impl;

import com.thrikaal.client.AuditFeignClient;
import com.thrikaal.client.UserServiceClient;
import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.*;
import com.thrikaal.entity.Document;
import com.thrikaal.enums.DocumentStatus;
import com.thrikaal.enums.DocumentType;
import com.thrikaal.exception.*;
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

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentServiceImpl implements DocumentService {

	private final DocumentRepository documentRepository;
	private final UserServiceClient userServiceClient;
	private final AuditFeignClient auditFeignClient;

	CurrentUser user = null;
	String role = null;

	// CREATE
	@Override
	public DocumentResponseDTO uploadDocument(String employeeId, MultipartFile file, DocumentType documentType,
			String createdBy) {
		log.info("Uploading document. employeeId={}, documentType={}, createdBy={}", employeeId, documentType,
				createdBy);

		// validateEmployee(employeeId);
		boolean exists = documentRepository.existsByEmployeeIdAndDocumentType(employeeId, documentType);

		if (exists) {
			log.warn("Duplicate document upload attempt | employeeId={}, documentType={}", employeeId, documentType);
			throw new DuplicateDocumentException("Document already uploaded for type: " + documentType);
		}

		try {
			Document doc = Document.builder().employeeId(employeeId).fileName(file.getOriginalFilename())
					.fileType(file.getContentType()).fileSize(file.getSize()).status(DocumentStatus.UPLOADED)
					.fileData(file.getBytes()).documentType(documentType).createdBy(createdBy)
					.uploadedAt(LocalDateTime.now()).build();

			documentRepository.save(doc);
			log.info("Document uploaded successfully. documentId={}", doc.getId());

			// ================= AUDIT =================
			try {
				user = CurrentUser.getCurrentUser();
				role = user.getAuthorities().stream().findFirst().map(a -> a.getAuthority()).orElse("UNKNOWN");

				auditFeignClient.logAudit(AuditRequest.builder().level("CREATE").user(user.getEmployeeId()).role(role)
						.action("UPLOAD_DOCUMENT").message("Document uploaded successfully").module("DOCUMENT")
						.entity("Document").entityId(String.valueOf(doc.getId())).serviceName("document-service")
						.details("{\"employeeId\":\"" + employeeId + "\",\"documentType\":\"" + documentType + "\"}")
						.build());

			} catch (Exception ex) {
				log.warn("Audit logging failed (UPLOAD_DOCUMENT): {}", ex.getMessage());
			}

			return mapToResponse(doc);

		} catch (IOException e) {
			log.error("File upload failed for employeeId={}", employeeId, e);
			throw new FileStorageException("File upload failed", e);
		}
	}

	// READ ALL
	@Override
	public List<DocumentResponseDTO> getDocumentsByEmployee(String employeeId) {
		log.debug("Fetching all documents | employeeId={}", employeeId);

		// validateEmployee(employeeId);
		List<Document> docs = documentRepository.findByEmployeeId(employeeId);

		log.info("Documents fetched | employeeId={}, count={}", employeeId, docs.size());
		return docs.stream().map(this::mapToResponse).toList();
	}

	// READ ONE
	@Override
	public DocumentGetResponseDTO getDocument(Long documentId, String employeeId) {
		log.debug("Fetching document. documentId={}, employeeId={}", documentId, employeeId);

		validateEmployee(employeeId);
		Document document = documentRepository.findById(documentId).orElseThrow(() -> {
			log.warn("Document not found. documentId={}", documentId);
			return new DocumentNotFoundException("Document not found: " + documentId);
		});

		if (!document.getEmployeeId().equals(employeeId)) {
			log.warn("Unauthorized document access. documentId={}, employeeId={}", documentId, employeeId);
			throw new UnauthorizedAccessException("Unauthorized access");
		}

		String base64Data = Base64.getEncoder().encodeToString(document.getFileData());

		// ================= AUDIT =================
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("READ").user(user.getEmployeeId()).role(role)
					.action("VIEW_DOCUMENT").message("Document viewed").module("DOCUMENT").entity("Document")
					.entityId(String.valueOf(documentId)).serviceName("document-service")
					.details("{\"employeeId\":\"" + employeeId + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (VIEW_DOCUMENT): {}", ex.getMessage());
		}

		return DocumentGetResponseDTO.builder().documentId(document.getId()).employeeId(document.getEmployeeId())
				.fileName(document.getFileName()).fileType(document.getFileType()).fileSize(document.getFileSize())
				.documentType(document.getDocumentType()).createdBy(document.getCreatedBy())
				.uploadedAt(document.getUploadedAt()).fileDataBase64(base64Data).build();
	}

	// DOWNLOAD
	@Override
	public DocumentDownloadDTO downloadDocument(Long documentId, String employeeId) {
		log.info("Download requested | documentId={}, employeeId={}", documentId, employeeId);
		validateEmployee(employeeId);
		Document doc = getDocumentEntity(documentId, employeeId);

		// ================= AUDIT =================
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("READ").user(user.getEmployeeId()).role(role)
					.action("DOWNLOAD_DOCUMENT").message("Document downloaded").module("DOCUMENT").entity("Document")
					.entityId(String.valueOf(documentId)).serviceName("document-service")
					.details("{\"employeeId\":\"" + employeeId + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (DOWNLOAD_DOCUMENT): {}", ex.getMessage());
		}

		return new DocumentDownloadDTO(doc.getFileName(), doc.getFileType(), doc.getFileData(), doc.getDocumentType());
	}

	// UPDATE
	@Override
	public DocumentResponseDTO updateDocument(Long documentId, String employeeId, MultipartFile file,
			DocumentType documentType, String updatedBy) {

		log.info("Update request | documentId={}, employeeId={}", documentId, employeeId);
		validateEmployee(employeeId);

		try {
			Document doc = getDocumentEntity(documentId, employeeId);

			if (file != null) {
				doc.setFileName(file.getOriginalFilename());
				doc.setFileType(file.getContentType());
				doc.setFileSize(file.getSize());
				doc.setFileData(file.getBytes());
			}

			if (documentType != null) {
				doc.setDocumentType(documentType);
			}

			doc.setCreatedBy(updatedBy);
			documentRepository.save(doc);

			log.info("Document updated | documentId={}", documentId);

			// ================= AUDIT =================
			try {

				auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(user.getEmployeeId()).role(role)
						.action("UPDATE_DOCUMENT").message("Document updated successfully").module("DOCUMENT")
						.entity("Document").entityId(String.valueOf(documentId)).serviceName("document-service")
						.details("{\"employeeId\":\"" + employeeId + "\",\"documentType\":\"" + doc.getDocumentType()
								+ "\"}")
						.build());

			} catch (Exception ex) {
				log.warn("Audit logging failed (UPDATE_DOCUMENT): {}", ex.getMessage());
			}

			return mapToResponse(doc);

		} catch (IOException e) {
			log.error("Document update failed | documentId={}", documentId, e);
			throw new FileStorageException("Document update failed", e);
		}
	}

	// DELETE
	@Override
	public void deleteDocument(Long documentId, String employeeId) {

		log.warn("Delete document request received | documentId={}, employeeId={}", documentId, employeeId);
		// ================= AUDIT =================
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("DELETE").user(user.getEmployeeId()).role(role)
					.action("DELETE_DOCUMENT").message("Document deleted successfully").module("DOCUMENT")
					.entity("Document").entityId(String.valueOf(documentId)).serviceName("document-service")
					.details("{\"employeeId\":\"" + employeeId + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (DELETE_DOCUMENT): {}", ex.getMessage());
		}

		validateEmployee(employeeId);
		Document doc = getDocumentEntity(documentId, employeeId);
		documentRepository.delete(doc);

		log.info("Document deleted successfully | documentId={}, employeeId={}", documentId, employeeId);
	}

	// STATUS
	@Override
	public DocumentStatusResponseDTO getDocumentStatus(String employeeId) {

		log.debug("Fetching document status | employeeId={}", employeeId);

		validateEmployee(employeeId);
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

	// 🔹 All employees (ADMIN)
	@Override
	public List<DocumentStatusResponseDTO> getAllDocumentStatuses() {

		List<Document> allDocuments = documentRepository.findAll();

		Map<String, List<Document>> groupedByEmployee = allDocuments.stream()
				.collect(Collectors.groupingBy(Document::getEmployeeId));

		// ================= AUDIT =================
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("READ").user(user.getEmployeeId()).role(role)
					.action("VIEW_ALL_DOCUMENT_STATUS").message("All document statuses fetched").module("DOCUMENT")
					.entity("Document").entityId("BULK").serviceName("document-service").details("{}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (VIEW_ALL_DOCUMENT_STATUS): {}", ex.getMessage());
		}

		return groupedByEmployee.entrySet().stream().map(entry -> buildStatusResponse(entry.getKey(), entry.getValue()))
				.toList();
	}

	// 🔁 Common mapper (CORE LOGIC)
	private DocumentStatusResponseDTO buildStatusResponse(String employeeId, List<Document> documents) {

		List<DocumentTypeStatusDTO> documentStatuses = documents.stream().map(doc -> DocumentTypeStatusDTO.builder()
				.documentType(doc.getDocumentType()).status(doc.getStatus()).build()).toList();

		return DocumentStatusResponseDTO.builder().employeeId(employeeId).totalDocuments(documentStatuses.size())
				.documents(documentStatuses).build();
	}

	// 🔒 Helper
	private Document getDocumentEntity(Long documentId, String employeeId) {
		validateEmployee(employeeId);
		return documentRepository.findByIdAndEmployeeId(documentId, employeeId).orElseThrow(() -> {
			log.warn("Delete failed | Document not found | documentId={}, employeeId={}", documentId, employeeId);
			return new DocumentNotFoundException("Document not found");
		});
	}

	private DocumentResponseDTO mapToResponse(Document doc) {
		return new DocumentResponseDTO(doc.getId(), doc.getEmployeeId(), doc.getFileName(), doc.getFileType(),
				doc.getDocumentType(), doc.getUploadedAt());
	}

	private void validateEmployee(String employeeId) {
		Boolean exists = userServiceClient.employeeExists(employeeId);

		if (exists == null || !exists) {
			log.warn("Employee validation failed. employeeId={}", employeeId);
			throw new EmployeeNotFoundException("Employee not found: " + employeeId);
		}
	}

}
