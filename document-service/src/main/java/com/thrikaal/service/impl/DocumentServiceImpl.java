package com.thrikaal.service.impl;

import com.thrikaal.dto.*;
import com.thrikaal.entity.Document;
import com.thrikaal.enums.DocumentStatus;
import com.thrikaal.enums.DocumentType;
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

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentServiceImpl implements DocumentService {

	private final DocumentRepository documentRepository;
	private final NotificationClient notificationClient;

	@Override
	public DocumentResponseDTO uploadDocument(String employeeId, MultipartFile file, DocumentType documentType,
			String createdBy) {
		log.info("Uploading document. employeeId={}, documentType={}, createdBy={}", employeeId, documentType,
				createdBy);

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
			
			String message="Document uploaded successfully for "+employeeId;
			String title="Document Uploaded: "+documentType;
			
			NotificationDto dto=new NotificationDto();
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

	@Override
	public List<DocumentResponseDTO> getDocumentsByEmployee(String employeeId) {

		log.debug("Fetching all documents | employeeId={}", employeeId);

		List<Document> docs = documentRepository.findByEmployeeId(employeeId);

		log.info("Documents fetched | employeeId={}, count={}", employeeId, docs.size());
		return docs.stream().map(this::mapToResponse).toList();
	}

	@Override
	public DocumentGetResponseDTO getDocument(Long documentId, String employeeId) {

		log.debug("Fetching document. documentId={}, employeeId={}", documentId, employeeId);

		Document document = documentRepository.findById(documentId).orElseThrow(() -> {
			log.warn("Document not found. documentId={}", documentId);
			return new DocumentNotFoundException("Document not found: " + documentId);
		});

		if (!document.getEmployeeId().equals(employeeId)) {
			log.warn("Unauthorized document access. documentId={}, employeeId={}", documentId, employeeId);
			throw new UnauthorizedAccessException("Unauthorized access");
		}

		String base64Data = Base64.getEncoder().encodeToString(document.getFileData());
		return DocumentGetResponseDTO.builder().documentId(document.getId()).employeeId(document.getEmployeeId())
				.fileName(document.getFileName()).fileType(document.getFileType()).fileSize(document.getFileSize())
				.documentType(document.getDocumentType()).createdBy(document.getCreatedBy())
				.uploadedAt(document.getUploadedAt()).fileDataBase64(base64Data).build();
	}

	@Override
	public DocumentDownloadDTO downloadDocument(Long documentId, String employeeId) {
		log.info("Download requested | documentId={}, employeeId={}", documentId, employeeId);

		Document doc = getDocumentEntity(documentId, employeeId);
		Optional<Document> document=documentRepository.findById(documentId);
		String type=document.get().getDocumentType().toString();
		
		log.info("Document deleted successfully | documentId={}, employeeId={}", documentId, employeeId);
		
		String message="Document Downloaded successfully";
		String title="Document Downloaded: "+type;
		
		NotificationDto dto=new NotificationDto();
		dto.setEmployeeId(employeeId);
		dto.setMessage(message);
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);
		return new DocumentDownloadDTO(doc.getFileName(), doc.getFileType(), doc.getFileData(), doc.getDocumentType());
	}


	@Override
	public void deleteDocument(Long documentId, String employeeId) {

		log.warn("Delete document request received | documentId={}, employeeId={}", documentId, employeeId);

		Document doc = getDocumentEntity(documentId, employeeId);
		Optional<Document> document=documentRepository.findById(documentId);
		String type=document.get().getDocumentType().toString();
		String createdBy	=document.get().getCreatedBy();
		documentRepository.delete(doc);

		log.info("Document deleted successfully | documentId={}, employeeId={}", documentId, employeeId);
		
		String message="Document Deleted successfully for "+employeeId;
		String title="Document Deleted: "+type;
		
		NotificationDto dto=new NotificationDto();
		dto.setCreatedBy(createdBy);
		dto.setEmployeeId(employeeId);
		dto.setMessage(message);
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);
	}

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

	@Override
	public List<DocumentStatusResponseDTO> getAllDocumentStatuses() {

		List<Document> allDocuments = documentRepository.findAll();

		Map<String, List<Document>> groupedByEmployee = allDocuments.stream()
				.collect(Collectors.groupingBy(Document::getEmployeeId));

		return groupedByEmployee.entrySet().stream().map(entry -> buildStatusResponse(entry.getKey(), entry.getValue()))
				.toList();
	}

	private DocumentStatusResponseDTO buildStatusResponse(String employeeId, List<Document> documents) {

		List<DocumentTypeStatusDTO> documentStatuses = documents.stream().map(doc -> DocumentTypeStatusDTO.builder()
				.documentType(doc.getDocumentType()).status(doc.getStatus()).build()).toList();

		return DocumentStatusResponseDTO.builder().employeeId(employeeId).totalDocuments(documentStatuses.size())
				.documents(documentStatuses).build();
	}

	private Document getDocumentEntity(Long documentId, String employeeId) {

		return documentRepository.findByIdAndEmployeeId(documentId, employeeId).orElseThrow(() -> {
			log.warn("Delete failed | Document not found | documentId={}, employeeId={}", documentId, employeeId);
			return new DocumentNotFoundException("Document not found");
		});
	}

	private DocumentResponseDTO mapToResponse(Document doc) {
		return new DocumentResponseDTO(doc.getId(), doc.getEmployeeId(), doc.getFileName(), doc.getFileType(),
				doc.getDocumentType(), doc.getUploadedAt());
	}

}
