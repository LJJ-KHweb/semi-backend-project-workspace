package com.tri.evre.file.service;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.tri.evre.file.model.dao.FileMapper;
import com.tri.evre.file.model.dto.FileDto;
import com.tri.evre.file.model.vo.NoticeFile;
import com.tri.evre.global.exception.board.file.BoardFileCreateException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeFileService implements FileManagementService {

	private final FileStorageService fileStorageService;
	private final FileMapper fileMapper;
	private final S3Client s3Client;
	@Value("${cloud.s3.bucket}")
	private String bucketName;
	@Value("${cloud.region.static}")
	private String region;
	

	@Override
	@Transactional
	public void saveFile(List<MultipartFile> files, Long noticeNo) {
		if(files.isEmpty()) {
			return;
		}
		int count = 1;
		for(MultipartFile file : files) {
			if(count >5) {
				throw new BoardFileCreateException("파일이 너무 많습니다.");
			}
			String filePath = fileStorageService.store(file);
			NoticeFile fileEntity = NoticeFile.builder()
									.filePath(filePath)
									.fileOrder(count)
									.originalName(file.getOriginalFilename())
									.noticeNo(noticeNo)
									.build();
			saveNoticeFile(fileEntity);
			count++;
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<FileDto> findAll(Long noticeNo) {
		return findNoticeFiles(noticeNo);
	
	}

	

	@Override
	@Transactional
	public void updateFile(List<MultipartFile> files, List<Integer> deleteOrder, Long noticeNo) {
		if (deleteOrder != null && !deleteOrder.isEmpty()) {
			for(Integer order : deleteOrder) {
				try {
					URL url;
					url = new URL(fileMapper.findByNoticeDeleteNo(noticeNo, order));
					String path = url.getPath();
					String key = path.substring(1);
					DeleteObjectRequest request = DeleteObjectRequest.builder()
																		.bucket(bucketName)
																		.key(key)
																		.build();
					s3Client.deleteObject(request);
				} catch (MalformedURLException e) {
					e.printStackTrace();
				}
				fileMapper.deleteNoticeFile(noticeNo, order);
			}
		}
		
		int maxOrder = fileMapper.findNoticeFileCounts(noticeNo);
		int count = maxOrder+1;
		if(files != null&& !files.isEmpty()) {
			if(files.size() > 0) {
				for(MultipartFile file : files) {
					String filePath = fileStorageService.store(file);
					NoticeFile fileEntity = NoticeFile.builder()
							.filePath(filePath)
							.fileOrder(count++)
							.originalName(file.getOriginalFilename())
							.noticeNo(noticeNo)
							.build();
					saveNoticeFile(fileEntity);
				}
			}
		}
	
	}
	//공지사항 테이블에 저장해주는 메소드 
	@Transactional
	private void saveNoticeFile(NoticeFile file) {
		int result = fileMapper.saveNoticeFile(file);
		if(result < 1) {
			throw new BoardFileCreateException("파일이 이상합니다.");
		}
	}
	
	
	// 공지사항 테이블에 file이 있는지 없는지 검증
	@Transactional
	private int  countNoticeFiles(Long noticeNo) {
		int noticeFileCounts =fileMapper.findNoticeFileCounts(noticeNo);
		if(noticeFileCounts < 1) {
			throw new BoardFileCreateException("파일이 이상합니다.");
		}
		return noticeFileCounts;
	}
	// 공지사항 테이블에 file 전체조회
	@Transactional(readOnly = true)
	private List<FileDto> findNoticeFiles(Long noticeNo) {
		List<FileDto> files= fileMapper.findNoticeFileAll(noticeNo);
		return files;
		// 예외 처리 안한이유 파일이 없을수도 있음
		
	}
	
	public void deleteFile(Long noticeNo) {
		countNoticeFiles(noticeNo);
		int result = fileMapper.deleteFile(noticeNo);
		if(result < 1) {
			throw new BoardFileCreateException("파일 삭제 실패했습니다.");
		}
	}
}
