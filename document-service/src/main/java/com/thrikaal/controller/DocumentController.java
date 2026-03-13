package com.thrikaal.controller;

import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.*;
import com.thrikaal.exception.UnauthorizedAccessException;
import com.thrikaal.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST Controller responsible for handling Document Management operations.
 *
 * Functional Responsibilities: - Upload employee documents - Retrieve documents
 * - Download documents - Delete documents - Verify documents - Retrieve
 * document status summaries
 *
 * Security: - All endpoints require authenticated users. - Authorization
 * validation is performed before sensitive operations.
 *
 * Base URL: /api/documents
 */
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Slf4j
public class DocumentController {

	private final DocumentService documentService;

	/**
	 * Uploads a new document for a given employee.
	 *
	 * Business Flow: - Validates authenticated user - Accepts multipart file +
	 * metadata - Delegates storage and validation logic to service layer
	 *
	 * @param file Uploaded file
	 * @param data Metadata (employeeId, documentType)
	 * @param user Authenticated user
	 * @return Uploaded document details
	 */
	@PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<DocumentResponseDTO> uploadDocument(@RequestPart("file") MultipartFile file,
			@Valid @RequestPart("data") DocumentUploadRequestDTO data, @AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Upload API called | employeeId={}, documentType={}", user.getEmployeeId(), data.getDocumentType());

		DocumentResponseDTO response = documentService.uploadDocument(data.getEmployeeId(), file,
				data.getDocumentType(), user.getEmployeeId());

		log.info("Upload successful | employeeId={}, documentId={}", user.getEmployeeId(), response.getId());

		return ResponseEntity.ok(response);
	}

	/**
	 * Retrieves all documents for a given employee.
	 *
	 * @param employeeId Target employee ID
	 * @param user       Authenticated user
	 * @return List of DocumentResponseDTO
	 */
	@GetMapping("/getAll/{employeeId}")
	public ResponseEntity<List<DocumentResponseDTO>> getDocuments(@PathVariable String employeeId,
			@AuthenticationPrincipal CurrentUser user) {

		validateAuth(user);

		log.debug("Get all documents API called | employeeId={}", user.getEmployeeId());

		List<DocumentResponseDTO> docs = documentService.getDocumentsByEmployee(employeeId);

		log.info("Documents fetched | employeeId={}, count={}", user.getEmployeeId(), docs.size());

		return ResponseEntity.ok(docs);

	}

	/**
	 * Retrieves metadata and content details for a specific document.
	 *
	 * @param employeeId Employee identifier
	 * @param documentId Document identifier
	 * @param user       Authenticated user
	 * @return DocumentGetResponseDTO
	 */
	@GetMapping("/get/{employeeId}/{documentId}")
	public ResponseEntity<DocumentGetResponseDTO> getDocument(@PathVariable String employeeId,
			@PathVariable Long documentId, @AuthenticationPrincipal CurrentUser user) {

		log.debug("Get document API called | employeeId={}, documentId={}", user.getEmployeeId(), documentId);

		DocumentGetResponseDTO dto = documentService.getDocument(documentId, employeeId);

		log.info("Document fetched | documentId={}, employeeId={}", documentId, user.getEmployeeId());

		return ResponseEntity.ok(dto);
	}

	/**
	 * Downloads the actual binary content of a document.
	 *
	 * @param documentId Document identifier
	 * @param user       Authenticated user
	 * @return File as byte array with appropriate headers
	 */
	@GetMapping("/download/{documentId}")
	public ResponseEntity<byte[]> downloadDocument(@PathVariable Long documentId,
			@AuthenticationPrincipal CurrentUser user) {

		log.info("Download API called | employeeId={}, documentId={}", user.getEmployeeId(), documentId);

		DocumentDownloadDTO dto = documentService.downloadDocument(documentId, user.getEmployeeId());

		log.info("Download ready | documentId={}, size={} bytes", documentId, dto.getFileData().length);

		return ResponseEntity.ok().contentType(MediaType.parseMediaType(dto.getFileType()))
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dto.getFileName() + "\"")
				.body(dto.getFileData());
	}

	/**
	 * Deletes a document for a given employee.
	 *
	 * @param employeeId Employee identifier
	 * @param documentId Document identifier
	 * @param user       Authenticated user
	 * @return No content response
	 */
	@DeleteMapping("/delete/{employeeId}/{documentId}")
	public ResponseEntity<Void> deleteDocument(@PathVariable String employeeId, @PathVariable Long documentId,
			@AuthenticationPrincipal CurrentUser user) {

		log.warn("Delete API called | employeeId={}, documentId={}", user.getEmployeeId(), documentId);

		documentService.deleteDocument(documentId, employeeId);

		log.info("Document deleted | documentId={}", documentId);

		return ResponseEntity.noContent().build();
	}

	/**
	 * Retrieves document verification status for a specific employee.
	 *
	 * @param employeeId Employee identifier
	 * @param user       Authenticated user
	 * @return DocumentStatusResponseDTO
	 */
	@GetMapping("/status/{employeeId}")
	public ResponseEntity<DocumentStatusResponseDTO> getStatus(@PathVariable String employeeId,
			@AuthenticationPrincipal CurrentUser user) {

		log.debug("Status API called | employeeId={}", user.getEmployeeId());

		DocumentStatusResponseDTO status = documentService.getDocumentStatus(employeeId);

		log.info("Status fetched | employeeId={}, totalDocs={}", user.getEmployeeId(), status.getTotalDocuments());

		return ResponseEntity.ok(status);
	}

	/**
	 * Retrieves document status summary for all employees (Admin view).
	 *
	 * @param user Authenticated admin
	 * @return List of DocumentStatusResponseDTO
	 */
	@GetMapping("/status")
	public ResponseEntity<List<DocumentStatusResponseDTO>> getAllStatuses(@AuthenticationPrincipal CurrentUser user) {

		log.info("Status API (ALL) called by admin={}", user.getEmployeeId());

		List<DocumentStatusResponseDTO> statuses = documentService.getAllDocumentStatuses();

		return ResponseEntity.ok(statuses);
	}

	/**
	 * Retrieves documents belonging to the currently authenticated user.
	 *
	 * @param user Authenticated user
	 * @return List of DocumentResponseDTO
	 */
	@GetMapping("/my")
	public ResponseEntity<List<DocumentResponseDTO>> getMyDocuments(@AuthenticationPrincipal CurrentUser user) {

		String employeeId = user.getEmployeeId();

		log.debug("Get documents API called | employeeId={}", employeeId);

		List<DocumentResponseDTO> docs = documentService.getDocumentsByEmployee(employeeId);

		log.info("Documents fetched | employeeId={}, count={}", employeeId, docs.size());

		return ResponseEntity.ok(docs);
	}

	/**
	 * Verifies a document for a given employee.
	 *
	 * Typically performed by an admin or authorized personnel.
	 *
	 * @param employeeId Employee identifier
	 * @param documentId Document identifier
	 * @param user       Authenticated user
	 * @return Verification status message
	 */
	@GetMapping("/verify/{employeeId}/{documentId}")
	public ResponseEntity<String> verifyDocument(@PathVariable String employeeId, @PathVariable Long documentId,
			@AuthenticationPrincipal CurrentUser user) {

		log.warn("Verify API called | employeeId={}, documentId={}", user.getEmployeeId(), documentId);

		String status = documentService.verifyDocument(documentId, employeeId);

		log.info("Document Verified | documentId={}", documentId);

		return ResponseEntity.ok(status);
	}

	/**
	 * Validates authentication of the current user.
	 *
	 * @param user Current authenticated user
	 * @throws UnauthorizedAccessException if authentication details are missing
	 */
	private void validateAuth(CurrentUser user) {
		if (user == null || user.getEmployeeId() == null) {
			log.error("Unauthorized access attempt");
			throw new UnauthorizedAccessException("Authentication required");
		}
	}
}