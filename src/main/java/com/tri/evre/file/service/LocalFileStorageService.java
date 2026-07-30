package com.tri.evre.file.service;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Slf4j
@RequiredArgsConstructor
@Service
public class LocalFileStorageService implements FileStorageService {

	private final S3Client s3Client;
	@Value("${cloud.s3.bucket}")
	private String bucketName;
	@Value("${cloud.region.static}")
	private String region;

	@Override
	public String store(MultipartFile file) {
		String originalFileName = file.getOriginalFilename();

		// 원본 파일 확장자 뽑기
		String ext = originalFileName.substring(originalFileName.lastIndexOf("."));

		// 2. 년월일시분초
		String currentTime = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());

		// 난수 뽑기
		int randNum = (int) (Math.random() * 900) + 100;

		String changeName = "EVRE_" + currentTime + "_" + randNum + ext;

		
		String fileName = UUID.randomUUID() + "_" + changeName;

		PutObjectRequest request = PutObjectRequest.builder().bucket(bucketName).key(fileName)
				.contentType(file.getContentType()).build();
		try {
			s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
		} catch (AwsServiceException | SdkClientException | IOException e) {
			e.printStackTrace();
		}
		return "https://" + bucketName + ".s3." + region + ".amazonaws.com/" + fileName;

	}

}
