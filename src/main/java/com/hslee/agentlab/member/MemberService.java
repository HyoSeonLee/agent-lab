package com.hslee.agentlab.member;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

@Service
public class MemberService {

	private final MemberRepository memberRepository;

	public MemberService(MemberRepository memberRepository) {
		this.memberRepository = memberRepository;
	}

	public Member getMember(Long id) {
		return memberRepository.findById(id)
			.orElseThrow(() -> new MemberNotFoundException(id));
	}

	public Optional<Member> findByEmail(String email) {
		return memberRepository.findByEmail(email);
	}

	public List<Member> getMembers() {
		return memberRepository.findAll();
	}

	public List<Member> getMembersByStatus(MemberStatus status) {
		return memberRepository.findAll().stream()
			.filter(member -> member.status() == status)
			.toList();
	}

	public long countMembers() {
		return memberRepository.count();
	}

	// 중복 확인과 저장 사이에 다른 등록이 끼어들지 않도록 동기화한다.
	public synchronized Member register(String name, String email) {
		requireNotBlank("name", name);
		requireNotBlank("email", email);
		if (memberRepository.findByEmail(email).isPresent()) {
			throw new DuplicateEmailException(email);
		}
		return memberRepository.save(new Member(null, name, email, MemberStatus.ACTIVE));
	}

	private void requireNotBlank(String field, String value) {
		if (value == null || value.isBlank()) {
			throw new InvalidMemberRequestException(field);
		}
	}

	public Member rename(Long id, String name) {
		Member member = getMember(id);
		if (member.status() == MemberStatus.SUSPENDED) {
			throw new MemberSuspendedException(id);
		}
		return memberRepository.save(new Member(member.id(), name, member.email(), member.status()));
	}

	public Member suspend(Long id) {
		return changeStatus(id, MemberStatus.SUSPENDED);
	}

	public Member activate(Long id) {
		return changeStatus(id, MemberStatus.ACTIVE);
	}

	private Member changeStatus(Long id, MemberStatus status) {
		Member member = getMember(id);
		if (member.status() == status) {
			return member;
		}
		return memberRepository.save(new Member(member.id(), member.name(), member.email(), status));
	}

	public void deleteMember(Long id) {
		if (!memberRepository.deleteById(id)) {
			throw new MemberNotFoundException(id);
		}
	}

}
