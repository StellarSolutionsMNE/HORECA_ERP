/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 10, 2026
 */
package com.stellarsolutions.erp.security;

import java.io.Serial;
import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.stellarsolutions.erp.user.AppUser;
import com.stellarsolutions.erp.user.AppUserRepository;

@Service
public class AppUserDetailsService implements UserDetailsService {

	private final AppUserRepository appUserRepository;

	public AppUserDetailsService(AppUserRepository appUserRepository) {
		this.appUserRepository = appUserRepository;
	}

	@Override
	public UserDetails loadUserByUsername(String email) {
		AppUser appUser = appUserRepository.findByEmailIgnoreCase(email.strip())
				.orElseThrow(() -> new UsernameNotFoundException("Korisnik nije pronađen."));

		return new AppUserPrincipal(appUser);
	}

	public static final class AppUserPrincipal extends User {

		@Serial
		private static final long serialVersionUID = 1L;

		private final long userId;

		private AppUserPrincipal(AppUser appUser) {
			super(
					appUser.getEmail(),
					appUser.getPasswordHash(),
					appUser.isActive(),
					true,
					true,
					true,
					List.of(new SimpleGrantedAuthority("ROLE_USER")));

			this.userId = appUser.getId();
		}

		public long getUserId() {
			return userId;
		}
	}
}