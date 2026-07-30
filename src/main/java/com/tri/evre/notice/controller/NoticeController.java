package com.tri.evre.notice.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.tri.evre.common.model.dto.PageInfo;
import com.tri.evre.global.api.model.vo.ApiResponse;
import com.tri.evre.global.api.model.vo.CustomHttpStatus;
import com.tri.evre.global.auth.model.vo.CustomUserDetails;
import com.tri.evre.notice.model.dto.NoticeDto;
import com.tri.evre.notice.model.dto.NoticeListResponse;
import com.tri.evre.notice.model.service.NoticeService;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/notices")
public class NoticeController {

	private NoticeService noticeService;
	
	private final Counter viewCounter;
	private final MeterRegistry regist;
	
	@Autowired
	public NoticeController(MeterRegistry regist, NoticeService noticeService) {
		this.regist = regist;
		this.noticeService = noticeService;
		this.viewCounter = Counter.builder("board_view_total")
				.tag("type", "notice")
				.description("공지사항 조회 횟수")
				.register(regist);
		
		
		Gauge.builder("board_count_current", noticeService, service -> service.findNoticeCount())
			 .tag("type", "notice")
		 	 .description("현재 공지사항 수")
		 	 .register(regist);
	}

	// 공지사항 작성
	@PostMapping
	public ResponseEntity<ApiResponse<Void>> save(@ModelAttribute @Valid NoticeDto notice,
													@AuthenticationPrincipal CustomUserDetails user,
													@RequestParam(name = "file", required = false) List<MultipartFile> file) {
		noticeService.save(notice, user, file);
		return ResponseEntity.status(CustomHttpStatus.CREATE_SUCCESS.getCode())
				.body(ApiResponse.created("공지사항 등록에 성공했습니다.", null));
	}

	// 공지사항 전체조회
	@GetMapping
	public ResponseEntity<ApiResponse<NoticeListResponse>> findAll(@RequestParam(name = "page") int page,
																@RequestParam(name = "size") int size) {

		Timer.Sample sample = Timer.start(regist);
		try {
			viewCounter.increment();
			return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode())
					.body(ApiResponse.success("공지사항 목록 조회에 성공했습니다.", noticeService.findAll(new PageInfo(page, size))));
		} finally {
			sample.stop(regist.timer("board_list_duration"));
		}
	}
	
	
	@GetMapping("/admin")
	public ResponseEntity<ApiResponse<NoticeListResponse>> findAllAdmin(@RequestParam(name = "page") int page,
																		@RequestParam(name = "size") int size) {

		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode())
				.body(ApiResponse.success("공지사항 목록 조회에 성공했습니다.", noticeService.findAllAdmin(new PageInfo(page, size))));
	}
	

	// 공지사항 상세조회
	@GetMapping("/{noticeNo}")
	public ResponseEntity<ApiResponse<NoticeDto>> findByNoticeNo(@PathVariable(name = "noticeNo") Long noticeNo) {
		NoticeDto notice = noticeService.findByNoticeNo(noticeNo);
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode())
				.body(ApiResponse.success("공지사항 상세 조회에 성공했습니다.", notice));
	}

	// 관리자 페이지 공지사항 상세조회
	@GetMapping("/admin/{noticeNo}")
	public ResponseEntity<ApiResponse<NoticeDto>> findByNoticeNoAdmin(@PathVariable(name = "noticeNo") Long noticeNo) {
		NoticeDto notice = noticeService.findByNoticeNoAdmin(noticeNo);
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode())
				.body(ApiResponse.success("공지사항 상세 조회에 성공했습니다.", notice));
	}
	
	
	
	
	
	
	// 공지사항 수정
	@PatchMapping("/{noticeNo}")
	public ResponseEntity<ApiResponse<Void>> update(@ModelAttribute @Valid NoticeDto notice,
													@RequestParam(name = "file", required = false) List<MultipartFile> files, 
													@PathVariable(name = "noticeNo") Long noticeNo) {
		notice.setNoticeNo(noticeNo);
		noticeService.update(notice, files);
		return ResponseEntity.status(CustomHttpStatus.UPDATE_SUCCESS.getCode())
				.body(ApiResponse.success("공지사항 수정에 성공했습니다.", null));
	}

	
	// 공지사항 복구
	@PatchMapping("/restore/{noticeNo}")
	public ResponseEntity<ApiResponse<Void>> restore(@PathVariable(name = "noticeNo") Long noticeNo) {
		noticeService.restoreNotice(noticeNo);
		
		
		return ResponseEntity.status(CustomHttpStatus.UPDATE_SUCCESS.getCode())
				.body(ApiResponse.created("공지사항 복구에 성공했습니다.", null));
	}

	
	// 공지사항 삭제
	@DeleteMapping("/{noticeNo}")
	public ResponseEntity<ApiResponse<Void>> delete(@PathVariable(name = "noticeNo") Long noticeNo,
													@AuthenticationPrincipal CustomUserDetails user) {
		noticeService.delete(noticeNo, user);
		return ResponseEntity.status(CustomHttpStatus.DELETE_SUCCESS.getCode()).body(ApiResponse.success("공지사항 삭제에 성공했습니다.", null));
	}
}
