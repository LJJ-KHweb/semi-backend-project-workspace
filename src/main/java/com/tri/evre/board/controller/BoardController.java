package com.tri.evre.board.controller;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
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

import com.tri.evre.board.model.dto.BoardDto;
import com.tri.evre.board.model.dto.BoardListResponse;
import com.tri.evre.board.model.service.BoardService;
import com.tri.evre.common.model.dto.PageInfo;
import com.tri.evre.global.api.model.vo.ApiResponse;
import com.tri.evre.global.api.model.vo.CustomHttpStatus;
import com.tri.evre.global.auth.model.vo.CustomUserDetails;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/boards")
public class BoardController {
	
	private BoardService boardService;
	
	private final Counter viewCounter;
	private final MeterRegistry regist;
	
	@Autowired
	public BoardController(MeterRegistry regist, BoardService boardService) {
		this.regist = regist;
		this.boardService = boardService;
		this.viewCounter = Counter.builder("board_view_total")
				.tag("type", "board")
				.description("게시글 조회 횟수")
				.register(regist);
		
		
		Gauge.builder("board_count_current", boardService, service -> service.findBoardCount())
		 	 .description("현재 게시글 수")
		 	 .register(regist);
	}
	
	//게시글 작성
	@PostMapping
	public ResponseEntity<ApiResponse<Void>> save(@ModelAttribute @Valid BoardDto board, 
												@RequestParam(name="file", required= false) List<MultipartFile> files, 
												@AuthenticationPrincipal CustomUserDetails user){
		boardService.save(board,files,user);
		return ResponseEntity.status(CustomHttpStatus.CREATE_SUCCESS.getCode()).body(ApiResponse.created("게시글 등록에 성공했습니다.", null));
	}
	
	//게시글 전체조회
	@GetMapping
	public ResponseEntity<ApiResponse<BoardListResponse>> findAll(@RequestParam(name="page",defaultValue = "1") int page,
			 													@RequestParam(name="size") int size){
		BoardListResponse boardsResponse = boardService.findAll(new PageInfo(page,size));
		Timer.Sample sample = Timer.start(regist);
		try {
			viewCounter.increment();
			return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("게시글 목록 조회에 성공했습니다.", boardsResponse));
		} finally {
			sample.stop(regist.timer("board_list_duration"));
		}
	}
	
	// 게시글 상세조회
	@GetMapping("/{boardNo}")
	public ResponseEntity<ApiResponse<BoardDto>> findByBoardNo(@PathVariable(name="boardNo") Long boardNo){
		BoardDto board = boardService.findByBoardNo(boardNo);
		viewCounter.increment();
		log.info("ㅋㅋ@@@@ : {}", board.getAiSummary());
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("게시글 상세 조회에 성공했습니다.", board));
	}
	
	// 게시글 수정
	@PatchMapping("/{boardNo}")
	public ResponseEntity<ApiResponse<Void>> update(@ModelAttribute @Valid BoardDto board,
													@RequestParam(name="file", required = false) List<MultipartFile> files,
													@AuthenticationPrincipal CustomUserDetails user,
													@PathVariable(name="boardNo") Long boardNo){
		
		board.setBoardNo(boardNo);
		boardService.update(board,files,user);
		return ResponseEntity.status(CustomHttpStatus.UPDATE_SUCCESS.getCode()).body(ApiResponse.success("게시글 수정에 성공했습니다.", null));
	}

	//게시글 삭제
	@DeleteMapping("/{boardNo}")
	public ResponseEntity<ApiResponse<Void>> delete(@PathVariable(name="boardNo") Long boardNo,
													@AuthenticationPrincipal CustomUserDetails user) {
		boardService.delete(boardNo, user);
		return ResponseEntity.status(CustomHttpStatus.DELETE_SUCCESS.getCode()).body(ApiResponse.success("게시글 삭제에 성공했습니다.", null));
	}

}
