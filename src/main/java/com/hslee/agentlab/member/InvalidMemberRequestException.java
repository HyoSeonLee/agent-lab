package com.hslee.agentlab.member;

public class InvalidMemberRequestException extends RuntimeException {

	public InvalidMemberRequestException(String field) {
		super("필수 값이 비어 있습니다. field=" + field);
	}

}
