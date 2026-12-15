/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 15, 2026
 */
package com.stellarsolutions.erp.company;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stellarsolutions.erp.company.CompanyMembership.Role;
import com.stellarsolutions.erp.user.AppUser;
import com.stellarsolutions.erp.user.AppUserRepository;

@Service
public class CompanyMembershipService {

	private final CompanyMembershipRepository membershipRepository;
	private final CompanyRepository companyRepository;
	private final AppUserRepository userRepository;
	private final CompanyAccessService companyAccessService;

	public CompanyMembershipService(
			CompanyMembershipRepository membershipRepository,
			CompanyRepository companyRepository,
			AppUserRepository userRepository,
			CompanyAccessService companyAccessService) {
		this.membershipRepository = membershipRepository;
		this.companyRepository = companyRepository;
		this.userRepository = userRepository;
		this.companyAccessService = companyAccessService;
	}

	@Transactional(readOnly = true)
	public List<MemberResponse> list(long companyId, long actorUserId) {
		requireOwner(companyId, actorUserId);
		return membershipRepository.findAllByCompany_IdOrderByIdAsc(companyId).stream()
				.map(CompanyMembershipService::toResponse)
				.toList();
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public MemberResponse add(long companyId, long actorUserId, String email, Role role) {
		Company company = lockCompanyForChange(companyId, actorUserId);
		AppUser user = userRepository.findByEmailIgnoreCase(email.strip())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "Korisnički nalog nije pronađen."));

		if (membershipRepository.existsByCompany_IdAndUser_Id(companyId, user.getId())) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Korisnik već ima članstvo u ovoj firmi.");
		}

		return toResponse(membershipRepository.save(new CompanyMembership(company, user, role)));
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public MemberResponse update(
			long companyId, long actorUserId, long membershipId, Role role, boolean active) {
		lockCompanyForChange(companyId, actorUserId);
		CompanyMembership membership = membershipRepository.findByIdAndCompany_Id(membershipId, companyId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "Članstvo nije pronađeno u ovoj firmi."));

		boolean removesActiveOwner = membership.getRole() == Role.OWNER
				&& membership.isActive()
				&& membership.getUser().isActive()
				&& (role != Role.OWNER || !active);
		if (removesActiveOwner && membershipRepository.countActiveByCompanyAndRole(companyId, Role.OWNER) <= 1) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Firma mora imati bar jednog aktivnog vlasnika.");
		}

		membership.updateAccess(role, active);
		return toResponse(membership);
	}

	private Company lockCompanyForChange(long companyId, long actorUserId) {
		requireOwner(companyId, actorUserId);
		Company company = companyRepository.findByIdForUpdate(companyId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.FORBIDDEN, "Nemate aktivno članstvo u ovoj firmi."));
		// Uloga se može promijeniti dok zahtjev čeka na zaključavanje.
		requireOwner(companyId, actorUserId);
		return company;
	}

	private void requireOwner(long companyId, long actorUserId) {
		if (companyAccessService.requireActiveRole(companyId, actorUserId) != Role.OWNER) {
			throw new ResponseStatusException(
					HttpStatus.FORBIDDEN, "Upravljanje članstvima zahtijeva ulogu OWNER.");
		}
	}

	private static MemberResponse toResponse(CompanyMembership membership) {
		AppUser user = membership.getUser();
		return new MemberResponse(membership.getId(), user.getId(), user.getEmail(),
				user.getFirstName(), user.getLastName(), membership.getRole(), membership.isActive());
	}

	public record MemberResponse(
			long membershipId,
			long userId,
			String email,
			String firstName,
			String lastName,
			Role role,
			boolean active
	) {
	}
}