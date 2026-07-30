package com.tri.evre.admin.controller;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.tri.evre.admin.model.service.AdminService;
import com.tri.evre.admin.model.vo.AdminPage;
import com.tri.evre.answer.model.dto.InsertAnswerDto;
import com.tri.evre.answer.model.vo.Answer;
import com.tri.evre.board.model.dto.BoardDto;
import com.tri.evre.board.model.dto.BoardListResponse;
import com.tri.evre.charger.model.dto.ChargerDto;
import com.tri.evre.charger.model.dto.ChargerResponse;
import com.tri.evre.common.model.dto.PageInfo;
import com.tri.evre.file.model.dto.RequireListResponseAdmin;
import com.tri.evre.global.api.model.vo.ApiResponse;
import com.tri.evre.global.api.model.vo.CustomHttpStatus;
import com.tri.evre.global.auth.model.vo.CustomUserDetails;
import com.tri.evre.global.exception.product.MissingInventoryFieldException;
import com.tri.evre.mail.model.dto.MailDto;
import com.tri.evre.product.model.dto.ProductDto;
import com.tri.evre.product.model.dto.UpdateProductDto;
import com.tri.evre.require.model.service.RequireService;
import com.tri.evre.require.model.vo.RequireDetailResponse;
import com.tri.evre.shop.model.dto.ProductListResponse;
import com.tri.evre.shop.model.dto.PurchaseResponseDto;
import com.tri.evre.shop.model.dto.WeeklyProductPurchaseDto;
import com.tri.evre.station.model.dto.StationDto;
import com.tri.evre.station.model.dto.StationSearchRequest;
import com.tri.evre.user.model.dto.AllUserResponseDto;
import com.tri.evre.user.model.dto.UserRoleRequestDto;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

	private final AdminService adminService;
	private final RequireService requireService;
	private final JavaMailSender sender;
	
	@GetMapping("/boards")
	public ResponseEntity<ApiResponse<BoardListResponse>> findAll(@RequestParam(name = "page", defaultValue = "1") int page,
												@RequestParam(name = "size", defaultValue = "3") int size) {
		BoardListResponse boardListResponse = adminService.findAll(new PageInfo(page, size));
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("게시글 목록 조회에 성공했습니다.", boardListResponse));
	}
	
	@GetMapping("/boards/{boardNo}")
	public ResponseEntity<ApiResponse<BoardDto>> findByBoard(@PathVariable(name="boardNo") Long boardNo){
		
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("게시글 상세 조회에 성공했습니다.", adminService.findByBoard(boardNo)));
	}
	
	@DeleteMapping("/boards/{boardNo}")
	public ResponseEntity<ApiResponse<Void>> deleteBoard(@PathVariable(name="boardNo") Long boardNo, @AuthenticationPrincipal CustomUserDetails user){
		adminService.deleteBoard(boardNo,user);
		return ResponseEntity.status(CustomHttpStatus.DELETE_SUCCESS.getCode()).body(ApiResponse.success("게시글 삭제에 성공했습니다.", null));
	}
	
	
	
	
	// -------------07-01--김선겸-- 상품관리 기능중 전체 조회------------------------------- 
	@GetMapping("/products")
	public ResponseEntity<ApiResponse<ProductListResponse>> findAllProduct(@RequestParam(name="page", defaultValue = "1") int page
																   		  ,@RequestParam(name="size") int size){
		ProductListResponse response = adminService.findAllProduct(new PageInfo(page, size));
		
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("상품 목록 조회에 성공했습니다.", response));
		
	}
	
	//--------------상품 추가 기능---
	
	@PostMapping("/products")
	public ResponseEntity<ApiResponse<Void>> insertProduct(@ModelAttribute @Valid ProductDto product,
														   @RequestParam(name="file", required = false) MultipartFile file,
														   @AuthenticationPrincipal CustomUserDetails user){

		if (file == null || file.isEmpty()) {
		    throw new MissingInventoryFieldException("파일이 없습니다.");
		}
		
		
		adminService.insertProduct(user, product, file);
		
		return ResponseEntity.status(CustomHttpStatus.CREATE_SUCCESS.getCode())
							 .body(ApiResponse.created("상품 등록에 성공했습니다.", null));
		
	}
	
	// 상품 삭제
	
	@DeleteMapping("/products/{productNo}")
	public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable("productNo") Long productNo){
		
		adminService.deleteProduct(productNo);
		
		return ResponseEntity.status(CustomHttpStatus.DELETE_SUCCESS.getCode()).body(ApiResponse.success("상품 삭제에 성공했습니다.", null));
	}
	
	// 상품 수정
	@PatchMapping("/products/{productNo}")
	public ResponseEntity<ApiResponse<Void>> updateProduct(
	        @PathVariable("productNo") Long productNo,
	        @ModelAttribute @Valid UpdateProductDto product,
	        @RequestParam(name = "file", required = false) MultipartFile file) {
		
		
	    if ((product.getProductName() == null || product.getProductName().isBlank())
	            && product.getPrice() == null
	            && product.getAmount() == null
	            && (file == null || file.isEmpty())) {

	        throw new IllegalArgumentException("수정할 내용이 없습니다.");
	    }
	    
	    
	    adminService.updateProduct(productNo, product, file);

	    return ResponseEntity.status(CustomHttpStatus.UPDATE_SUCCESS.getCode()).body(ApiResponse.success("상품 수정에 성공했습니다.", null));
	}
	
	
	@PatchMapping("/products/{productNo}/restore")
	public ResponseEntity<ApiResponse<Void>> restoreProduct(@PathVariable(name="productNo") Long productNo){
		adminService.restoreProduct(productNo);
		return ResponseEntity.status(CustomHttpStatus.UPDATE_SUCCESS.getCode()).body(ApiResponse.success("상품 복구에 성공했습니다.", null));
	}
	// ======================== 07/06 김선겸
	// 문의사항 전체조회
	
	@GetMapping("/requires")
	public ResponseEntity<ApiResponse<RequireListResponseAdmin>> findAllRequires(@RequestParam(name = "page", defaultValue = "1") int page,
												@RequestParam(name = "size", defaultValue = "3") int size) {
		RequireListResponseAdmin requireListResponse = adminService.findAllRequires(new PageInfo(page, size));
		
		
		
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("문의사항 목록 조회에 성공했습니다.", requireListResponse));
	}
	
	
	// 문의사항 답변하기	
	@PostMapping("/requires/{requireNo}")
	public ResponseEntity<ApiResponse<Void>> insertAnswer( @PathVariable("requireNo") Long requireNo,
														   @RequestBody() @Valid InsertAnswerDto answerContent,
														   @AuthenticationPrincipal CustomUserDetails user){
		
		Answer answer = Answer.builder()
							  .requireNo(requireNo)
							  .answerContent(answerContent.getAnswerContent())
							  .userId(user.getUsername())
							  .build();
		
		adminService.insertAnswer(answer);
		
		return ResponseEntity.status(CustomHttpStatus.CREATE_SUCCESS.getCode()).body(ApiResponse.created("문의 답변 등록에 성공했습니다.", null));
	}
	// 문의사항 상세보기
	@GetMapping("/requires/{requireNo}")
	public ResponseEntity<ApiResponse<RequireDetailResponse>> findByRequireNo(@PathVariable("requireNo") Long requireNo) {
		
		RequireDetailResponse response = requireService.findByRequireNoAdmin(requireNo);
		
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("문의사항 상세 조회에 성공했습니다.", response));
	}
	
	
	
	// ======= 07/07 선겸
	// 관리자 메인페이지 총문의수 완료문의수, 미처리 문의수 총 유저수
	@GetMapping("/adminPage")
	public ResponseEntity<ApiResponse<AdminPage>> adminPage() {
		
		AdminPage adminPage = adminService.adminPage();
		
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("관리 페이지 정보 조회에 성공했습니다.", adminPage));
	}
	
	
	
	
	// --------- 07-02--이재준-- 관리자 페이지 요일별 총 구매수 차트--------------------------

	
	@GetMapping("/ranking")
	public ResponseEntity<ApiResponse<PurchaseResponseDto>> findAllPurchaseProduct(@RequestParam(name="page", defaultValue = "1")int page, 
																						@RequestParam(name="size")int size){
		
		PurchaseResponseDto response = adminService.findAllPurchaseProduct(new PageInfo(page,size));
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("상품 랭킹 조회에 성공했습니다.", response));
	}
	
	// ---------07-03--이재준-- 관리자 메인 페이지 요일별 상품 구매 차트 ----------------------
	@GetMapping("/charts")
	public ResponseEntity<ApiResponse<List<WeeklyProductPurchaseDto>>> findByPurchaseCount(){ 
		
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("요일별 상품 구매량 조회에 성공했습니다.", adminService.findByPurchaseCount()));
	}
	
	
	// 회원 관리페이지 회원 정보 전체 조회
	@GetMapping("/users")
	public ResponseEntity<ApiResponse<AllUserResponseDto>> findAllUser(@RequestParam(name="page", defaultValue = "1")int page, 
																	@RequestParam(name="size")int size,
																	@RequestParam(name="role")String role){ 
		
		
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode()).body(ApiResponse.success("회원 목록 조회에 성공했습니다.", adminService.findAllUser(new PageInfo(page,size),role)));
	}
	
	@PatchMapping("/users")
	public ResponseEntity<ApiResponse<Void>> updateUserRole(@RequestBody @Valid UserRoleRequestDto user){ 
		adminService.updateUserRole(user);
		return ResponseEntity.status(CustomHttpStatus.UPDATE_SUCCESS.getCode()).body(ApiResponse.success("회원 권한 수정에 성공했습니다.", null));
	}	
	

	@PostMapping("/users/mail")
	public ResponseEntity<ApiResponse<Void>> sendEmail(@RequestBody MailDto req) {
		MimeMessage message = sender.createMimeMessage();
	    try {
	        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
	        helper.setSubject(req.getSubject());
	        helper.setText(req.getContent(), true);
	        helper.setTo(req.getTo().toArray(new String[0]));
	        sender.send(message);
	    } catch (MessagingException e) {
	        e.printStackTrace();
	    }
		return ResponseEntity.status(CustomHttpStatus.CREATE_SUCCESS.getCode())
				.body(ApiResponse.success("메일 전송 성공", null));
	}
	
	
	//------07/03---심영도 - 충전소 전체 조회
		@GetMapping("/chargeStations")
		public ResponseEntity<ApiResponse<StationSearchRequest>> findAllStations(@RequestParam(name="page", defaultValue = "1") int page
												  							   , @RequestParam(name="size") int size) {
			StationSearchRequest stationRequest = adminService.findAllStations(new PageInfo(page, size));
			
			return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode())
					.body(ApiResponse.success("충전소 목록 조회에 성공했습니다.", stationRequest));
		}
		
		// 07/03 심영도 충전소 작성
		@PostMapping("/chargeStations")
		public ResponseEntity<ApiResponse<Void>> insertStation(@RequestBody @Valid StationDto station) {
			adminService.insertStation(station);
			return ResponseEntity.status(CustomHttpStatus.CREATE_SUCCESS.getCode())
					.body(ApiResponse.created("충전소 등록에 성공했습니다.", null));
		}
		
		// 07/04 심영도 충전기 상세보기
		@GetMapping("/chargeStations/{stationNo}")
		public ResponseEntity<ApiResponse<StationDto>> findByStationNo(@PathVariable(name="stationNo") Long stationNo){
			return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode())
					.body(ApiResponse.success("충전소 상세 조회에 성공했습니다.", adminService.findByStationNo(stationNo)));
		}
		
		// 07/04 심영도 충전소 수정
		@PatchMapping("/chargeStations/{stationNo}")
		public ResponseEntity<ApiResponse<Void>> updateStation(@PathVariable(name="stationNo") Long stationNo,
															   @RequestBody @Valid StationDto station) {
			adminService.updateStation(stationNo, station);
			return ResponseEntity.status(CustomHttpStatus.UPDATE_SUCCESS.getCode())
					.body(ApiResponse.created("충전소 수정에 성공했습니다.", null));
		}
		
		// 07/06 심영도 충전소 삭제
		@DeleteMapping("/chargeStations/{stationNo}")
		public ResponseEntity<ApiResponse<Void>> deleteStation(@PathVariable(name="stationNo") Long stationNo) {
			adminService.deleteStation(stationNo);
			return ResponseEntity.status(CustomHttpStatus.DELETE_SUCCESS.getCode())
					.body(ApiResponse.success("충전소 삭제에 성공했습니다.", null));
		}
		
		// 07/06 심영도 충전기 전체조회
		@GetMapping("/chargers")
		public ResponseEntity<ApiResponse<ChargerResponse>> findAllCharger(@RequestParam(name="page", defaultValue = "1") int page
												  		   				 , @RequestParam(name="size") int size) {
			return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode())
					.body(ApiResponse.success("충전기 목록 조회에 성공했습니다.", adminService.findAllCharger(new PageInfo(page, size))));
		}
		
		// 07/10 심영도 충전기 충전소 번호로 조회
		@GetMapping("/chargers/{stationNo}")
		public ResponseEntity<ApiResponse<ChargerResponse>> findChargerByStationNo(@PathVariable(name="stationNo") Long stationNo
																			     , @RequestParam(name="page", defaultValue = "1") int page
																  		   	     , @RequestParam(name="size") int size) {
			return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode())
					.body(ApiResponse.success("충전소별 충전기 조회에 성공했습니다.", adminService.findChargerByStationNo(stationNo, new PageInfo(page, size))));
		}
		
		// 07/06 심영도 충전기 추가
		@PostMapping("/chargers")
		public ResponseEntity<ApiResponse<Void>> insertCharger(@RequestParam(name="stationNo") Long stationNo){
			adminService.insertCharger(stationNo);
			return ResponseEntity.status(CustomHttpStatus.CREATE_SUCCESS.getCode())
					.body(ApiResponse.created("충전기 등록에 성공했습니다.", null));
		}
		
		// 07/07 심영도 충전기 수정
		@PatchMapping("/chargers/{chargerNo}")
		public ResponseEntity<ApiResponse<Void>> updateCharger(@PathVariable(name="chargerNo") Long chargerNo,
															   @RequestBody @Valid ChargerDto charger) {
			adminService.updateCharger(chargerNo, charger);
			return ResponseEntity.status(CustomHttpStatus.UPDATE_SUCCESS.getCode())
					.body(ApiResponse.success("충전기 수정에 성공했습니다.", null));
		}
		
		// 7.7 심영도 충전기 삭제
		@DeleteMapping("/chargers/{chargerNo}")
		public ResponseEntity<ApiResponse<Void>> deleteCharger(@PathVariable(name="chargerNo") Long chargerNo) {
			adminService.deleteCharger(chargerNo);
			return ResponseEntity.status(CustomHttpStatus.DELETE_SUCCESS.getCode())
					.body(ApiResponse.success("충전기 삭제에 성공했습니다.", null));
		}
		
}
