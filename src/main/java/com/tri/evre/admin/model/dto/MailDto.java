package com.tri.evre.admin.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MailDto {
	private String sender;
	private String receiver;
	private String title;
	private String content;
}
