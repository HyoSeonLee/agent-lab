package com.hslee.agentlab.member;

public record Member(Long id, String name, String email, MemberStatus status) {

	public Member(Long id, String name, String email) {
		this(id, name, email, MemberStatus.ACTIVE);
	}
}
