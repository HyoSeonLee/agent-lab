package com.hslee.agentlab.common.error;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.hslee.agentlab.member.DuplicateEmailException;
import com.hslee.agentlab.member.InvalidMemberRequestException;
import com.hslee.agentlab.member.InvalidMemberStatusException;
import com.hslee.agentlab.member.MemberNotFoundException;
import com.hslee.agentlab.member.MemberSuspendedException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(MemberNotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public ErrorResponse handleMemberNotFound(MemberNotFoundException e) {
		return new ErrorResponse("MEMBER_NOT_FOUND", e.getMessage());
	}

	@ExceptionHandler(InvalidMemberRequestException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErrorResponse handleInvalidMemberRequest(InvalidMemberRequestException e) {
		return new ErrorResponse("INVALID_MEMBER_REQUEST", e.getMessage());
	}

	@ExceptionHandler(InvalidMemberStatusException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErrorResponse handleInvalidMemberStatus(InvalidMemberStatusException e) {
		return new ErrorResponse("INVALID_MEMBER_STATUS", e.getMessage());
	}

	@ExceptionHandler(MemberSuspendedException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public ErrorResponse handleMemberSuspended(MemberSuspendedException e) {
		return new ErrorResponse("MEMBER_SUSPENDED", e.getMessage());
	}

	@ExceptionHandler(DuplicateEmailException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public ErrorResponse handleDuplicateEmail(DuplicateEmailException e) {
		return new ErrorResponse("EMAIL_ALREADY_EXISTS", e.getMessage());
	}

}
