package com.tri.evre.board.model.service;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.tri.evre.board.model.dao.BoardMapper;
import com.tri.evre.board.model.dto.BoardDeleteDto;
import com.tri.evre.board.model.dto.BoardDto;
import com.tri.evre.board.model.dto.BoardListResponse;
import com.tri.evre.board.model.vo.Board;
import com.tri.evre.common.model.dto.PageInfo;
import com.tri.evre.file.service.FileManagementService;
import com.tri.evre.global.auth.model.vo.CustomUserDetails;
import com.tri.evre.global.exception.board.BoardCreateException;
import com.tri.evre.global.exception.board.BoardDeleteException;
import com.tri.evre.global.exception.board.BoardDeleteForbiddenException;
import com.tri.evre.global.exception.board.BoardNotFoundException;
import com.tri.evre.global.exception.board.BoardReadException;
import com.tri.evre.global.exception.board.BoardUpdateException;
import com.tri.evre.global.exception.board.BoardUpdateForbiddenException;
import com.tri.evre.notice.model.dto.NoticeDto;
import com.tri.evre.notice.model.service.NoticeService;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class BoardService {

	private final BoardMapper boardMapper;
	private final FileManagementService fileService;
	private final NoticeService noticeService;
	
	private Counter errorCounter;
	private final MeterRegistry regist;
	
	private final ChatClient chatClient;
	
	//@Qualifier interface 구현체가 2개일때 어떤걸로 주입해줄지 결정해주는 에노테이션
	// 사용방법 RequiredArgsConstructor말고 직접 생성자 매개변수에 써서 주입해줘야됨
	public BoardService(BoardMapper boardMapper, NoticeService noticeService ,@Qualifier("boardFileService") FileManagementService fileService
						, MeterRegistry regist, ChatClient chatClient) {
		this.regist = regist;
		this.chatClient = chatClient;
		this.boardMapper = boardMapper;
		this.fileService = fileService;
		this.noticeService = noticeService;
		
		this.errorCounter = null;
	}
	
	// 게시글 작성
	@Transactional
	public void save(BoardDto board, List<MultipartFile> files, CustomUserDetails user) {

		Board boardEntity = Board.builder().boardTitle(board.getBoardTitle())
											.boardContent(board.getBoardContent())
											.userId(user.getUsername())
											.build();
		log.info("boardEntity : {}", boardEntity);
		
		int result = boardMapper.save(boardEntity);

		if (result < 1) {
			errorCounter = Counter.builder("board_error_total")
					.tag("type", "board.save")
					.description("게시글 예외 횟수")
					.register(regist);
			errorCounter.increment();
			throw new BoardCreateException("게시글 등록 실패");
		}
		
		if (files != null && !files.isEmpty()) {
			fileService.saveFile(files, boardEntity.getBoardNo());
		}
		
		// 파일 까지 들어간 상태
		
		
		
	}
	
	
	//게시글 전체조회
	@Transactional(readOnly = true)
	public BoardListResponse findAll(PageInfo pageInfo) {
		List<BoardDto> boards = boardMapper.findAll(pageInfo);	
		if (boards.isEmpty()) {
			errorCounter = Counter.builder("board_error_total")
				.tag("type", "board.findAll")
				.description("게시글 예외 횟수")
				.register(regist);
			errorCounter.increment();
			throw new BoardNotFoundException("조회 결과가 없습니다.");
		}
		pageInfo.setBoardCounts(boardMapper.findBoardsCount());
		List<NoticeDto> notices = noticeService.findPublicNotice();

		return BoardListResponse.builder()
								.pageInfo(pageInfo)
								.notices(notices)
								.boards(boards)
								.build();
	}

	@Transactional(readOnly = true)
	public int findBoardCount() {
		return boardMapper.findBoardsCount();
	}
	
	
	//게시글 상세 조회
	@Transactional(readOnly = true)
	public BoardDto findByBoardNo(Long boardNo) {
		BoardDto board = boardMapper.findByBoardNo(boardNo);
		if (board == null) {
			errorCounter = Counter.builder("board_error_total")
					.tag("type", "board.detail")
					.description("게시글 예외 횟수")
					.register(regist);
			errorCounter.increment();
			throw new BoardNotFoundException("조회 결과가 없습니다.");
		}
		plusViews(boardNo);
		board.setFiles(fileService.findAll(boardNo));
		summary(board);
		return board;
	}

	private void summary(BoardDto board) {
		board.setAiSummary(chatClient.prompt()
		 .system("""
		 		너는 10년 동안 내용만 요약해온 요약 마스터이다. 게시글 내용을 보고 최대 3줄로 요약해라.
		 		반드시 문장의 마무리는 ~다. 로 마무리해라.
		 		## 금지사항
		 		 - 게시글에 있는 내용으로만 요약하고 너의 생각을 적지 마라.
		 		 - 게시글에 대해서 ~가 부족하다, 못 했다 등 부정적인 표현을 사용하지 마라.
		 		## 출력예시
		 		
		 		""")
		 .user(board.getBoardContent())
		 .call()
		 .content());
		if(board.getAiSummary() == null) throw new BoardNotFoundException("게시글 요약이 없습니다.");
		log.info("ㅋㅋ@@@@ : {}", board.getAiSummary());
	}

	//게시글 수정
	@Transactional
	public void update(BoardDto board, List<MultipartFile> files, CustomUserDetails user) {
		validateNoticeExists(board.getBoardNo());
		Board boardEntity = Board.builder().boardNo(board.getBoardNo())
											.boardTitle(board.getBoardTitle())
											.boardContent(board.getBoardContent())
											.userId(user.getUsername())
											.build();
		
		int result = boardMapper.checkUser(boardEntity.getUserId());
		if (result < 1) {
			errorCounter = Counter.builder("board_error_total")
					.tag("type", "board.update.auth")
					.description("게시글 예외 횟수")
					.register(regist);
			errorCounter.increment();
			throw new BoardUpdateForbiddenException("게시글 수정은 작성자 또는 관리자만 할 수 있습니다.");
		}
		
		result = boardMapper.update(boardEntity);
		if (result < 1) {
			errorCounter = Counter.builder("board_error_total")
					.tag("type", "board.update")
					.description("게시글 예외 횟수")
					.register(regist);
			errorCounter.increment();
			throw new BoardUpdateException("게시글 수정 실패");
		}
		fileService.updateFile(files, board.getDeleteOrder(), boardEntity.getBoardNo());
	}

	//게시글 삭제
	@Transactional
	public void delete(Long boardNo, CustomUserDetails user) {
		validateNoticeExists(boardNo);
		BoardDeleteDto board = BoardDeleteDto.builder().boardNo(boardNo)
														.userId(user.getUsername())
														.build();
		
		int result = boardMapper.checkUser(board.getUserId());
		if(result < 1) {
			errorCounter = Counter.builder("board_error_total")
					.tag("type", "board.delete.auth")
					.description("게시글 예외 횟수")
					.register(regist);
			errorCounter.increment();
			throw new BoardDeleteForbiddenException("게시글 삭제는 작성자 또는 관리자만 할 수 있습니다.");
		}
		
		result = boardMapper.delete(board);
		if(result < 1) {
			errorCounter = Counter.builder("board_error_total")
					.tag("type", "board.delete")
					.description("게시글 예외 횟수")
					.register(regist);
			errorCounter.increment();
			throw new BoardDeleteException("게시글 삭제 실패");
		}
	}
	
	
	//조회수 증가 책임분리함
	@Transactional
	private void plusViews(Long boardNo) {
		int result = boardMapper.plusViews(boardNo);
		if(result < 1) {
			errorCounter = Counter.builder("board_error_total")
					.tag("type", "board.plusViews")
					.description("게시글 예외 횟수")
					.register(regist);
			errorCounter.increment();
			throw new BoardUpdateException("조회수 증가에 실패했습니다.");
		}
	}
	
	//해당 번호의 게시글의 존재 여부를 확인하는 메소드 
	private void validateNoticeExists(Long boardNo) {
		if(boardMapper.existsByBoardNo(boardNo) != 1) {
			errorCounter = Counter.builder("board_error_total")
					.tag("type", "board.validateNoticeExists")
					.description("게시글 예외 횟수")
					.register(regist);
			errorCounter.increment();
			throw new BoardReadException("해당 번호의 공지사항이 존재하지 않습니다.");
		}
	}

}
