package com.tri.evre.health.controller;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tri.evre.global.api.model.vo.CustomHttpStatus;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/health")
public class HealthController {
	
	@Value("${spring.application.name}")
	private String appName;
	
	@Autowired
	private DataSource dataSource;
	
	@GetMapping
	public ResponseEntity<Map<String, Object>> adminHealth() {
		
		Map<String, Object> result = new HashMap<>();
		
		try (Connection conn = dataSource.getConnection()) {
			result.put("database", "UP");
		} catch (Exception e) {
			result.put("database", "DOWN");
		}
		
		if(result.get("database").equals("DOWN")) {
			result.put("status", "DOWN");
		} else {
			result.put("status", "UP");
		}
		
		result.put("timestamp", LocalDateTime.now());
		result.put("app", appName);
		
		return ResponseEntity.status(CustomHttpStatus.SELECT_SUCCESS.getCode())
				.body(result);
	}
}
