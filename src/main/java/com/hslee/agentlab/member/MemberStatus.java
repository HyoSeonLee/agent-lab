package com.hslee.agentlab.member;

public enum MemberStatus {
	ACTIVE,
	SUSPENDED;

	/**
	 * 쿼리 파라미터 문자열을 상태로 변환한다. 대문자 이름과 정확히 일치할 때만 허용한다.
	 */
	public static MemberStatus from(String value) {
		for (MemberStatus status : values()) {
			if (status.name().equals(value)) {
				return status;
			}
		}
		throw new InvalidMemberStatusException(value);
	}
}
