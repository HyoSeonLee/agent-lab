package com.hslee.agentlab.member;

public class MemberSuspendedException extends RuntimeException {

	public MemberSuspendedException(Long id) {
		super("정지된 회원은 이름을 변경할 수 없습니다. id=" + id);
	}

}
