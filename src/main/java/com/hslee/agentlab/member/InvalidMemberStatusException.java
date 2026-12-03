package com.hslee.agentlab.member;

public class InvalidMemberStatusException extends RuntimeException {

	public InvalidMemberStatusException(String value) {
		super("허용되지 않은 회원 상태입니다. status=" + value + " (허용: ACTIVE, SUSPENDED)");
	}

}
