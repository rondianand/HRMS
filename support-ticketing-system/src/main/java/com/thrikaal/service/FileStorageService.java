package com.thrikaal.service;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Service responsible for handling file storage operations.
 *
 * Currently, files are stored as binary data (byte array), typically intended
 * for database storage.
 */
@Service
public class FileStorageService {

	/**
	 * Configurable directory for storing uploaded files. This is optional and can
	 * be used if file-system storage is enabled in the future.
	 */
	@Value("${file.upload-dir}")
	private String uploadDir;

	/**
	 * Reads the uploaded file and returns its binary content.
	 *
	 * @param file multipart file received from the client
	 * @return byte array representing the file content
	 * @throws IOException if file reading fails
	 */
	public byte[] storeFile(MultipartFile file) throws IOException {

		// Return the file content as a byte array (binary data)
		return file.getBytes();
	}
}
