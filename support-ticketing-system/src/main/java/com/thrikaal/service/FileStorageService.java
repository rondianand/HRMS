package com.thrikaal.service;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

	// Directory for storing uploaded files (optional if we store in DB)
	@Value("${file.upload-dir}")
	private String uploadDir;

	public byte[] storeFile(MultipartFile file) throws IOException {
		// Return the file content as a byte array (binary data)
		return file.getBytes();
	}
}