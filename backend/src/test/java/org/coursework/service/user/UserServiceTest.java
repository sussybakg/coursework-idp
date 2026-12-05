package org.coursework.service.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.coursework.exception.user.UserNotFoundException;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.dto.user.UserDTO;
import org.coursework.model.entity.user.RoleEntity;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.user.Role;
import org.coursework.repository.user.UserRepository;
import org.coursework.util.PasswordEncoder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
	@Mock
	private UserRepository repository;

	private UserService service;

	@BeforeEach
	void setUp() {
		service = new UserService(repository);
	}

	private User user(long id, String name, Role role, String password) {
		RoleEntity roleEntity = new RoleEntity(role.name(), role.name(), Set.of());
		return new User(id, name, PasswordEncoder.encode(password), roleEntity);
	}

	@Test
	void saveStoresHashInsteadOfPassword() {
		User created = user(1, "newuser", Role.USER, "secret");
		when(repository.create(eq("newuser"), any(), eq(Role.USER))).thenReturn(created);

		service.save("newuser", "secret");

		ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
		verify(repository).create(eq("newuser"), hash.capture(), eq(Role.USER));
		assertNotEquals("secret", hash.getValue());
		assertTrue(PasswordEncoder.check("secret", hash.getValue()));
	}

	@Test
	void saveWithRolePassesRoleToRepository() {
		User boss = user(2, "boss", Role.ADMIN, "secret");
		when(repository.create(eq("boss"), any(), eq(Role.ADMIN))).thenReturn(boss);

		service.save("boss", "secret", Role.ADMIN);

		verify(repository).create(eq("boss"), any(), eq(Role.ADMIN));
	}

	@Test
	void authenticateWithCorrectPassword() {
		User alice = user(5, "alice", Role.ANALYST, "pass1234");
		when(repository.findByUsername("alice")).thenReturn(Optional.of(alice));

		Optional<Principal> principal = service.authenticate("alice", "pass1234");

		assertTrue(principal.isPresent());
		assertEquals(new Principal(5, "alice", Role.ANALYST), principal.get());
	}

	@Test
	void authenticateWithWrongPassword() {
		User alice = user(5, "alice", Role.USER, "pass1234");
		when(repository.findByUsername("alice")).thenReturn(Optional.of(alice));

		assertTrue(service.authenticate("alice", "wrong").isEmpty());
	}

	@Test
	void authenticateUnknownUser() {
		when(repository.findByUsername("ghost")).thenReturn(Optional.empty());

		assertTrue(service.authenticate("ghost", "whatever").isEmpty());
	}

	@Test
	void findAllConvertsToDto() {
		User admin = user(1, "admin", Role.ADMIN, "x");
		User bob = user(2, "bob", Role.USER, "x");
		when(repository.findAll()).thenReturn(List.of(admin, bob));

		assertEquals(List.of(new UserDTO(1, "admin", "ADMIN"), new UserDTO(2, "bob", "USER")), service.findAll());
	}

	@Test
	void updateHashesNewPasswordOnly() {
		User updated = user(2, "bobby", Role.ANALYST, "x");
		when(repository.update(eq("bob"), eq("bobby"), eq(Role.ANALYST), any())).thenReturn(updated);

		UserDTO result = service.update("bob", "bobby", Role.ANALYST, "newpass");

		assertEquals(new UserDTO(2, "bobby", "ANALYST"), result);

		ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
		verify(repository).update(eq("bob"), eq("bobby"), eq(Role.ANALYST), hash.capture());
		assertTrue(PasswordEncoder.check("newpass", hash.getValue()));
	}

	@Test
	void updateWithoutPasswordKeepsItNull() {
		User updated = user(2, "bob", Role.USER, "x");
		when(repository.update("bob", null, Role.USER, null)).thenReturn(updated);

		service.update("bob", null, Role.USER, null);

		verify(repository).update("bob", null, Role.USER, null);
	}

	@Test
	void deleteReturnsPrincipalOfDeletedUser() {
		User deleted = user(2, "bob", Role.USER, "x");
		when(repository.deleteByUsername("bob")).thenReturn(deleted);

		assertEquals(new Principal(2, "bob", Role.USER), service.deleteByUsername("bob"));
	}

	@Test
	void repositoryExceptionsPropagate() {
		when(repository.deleteByUsername("nobody")).thenThrow(new UserNotFoundException("nobody"));

		assertThrows(UserNotFoundException.class, () -> service.deleteByUsername("nobody"));
	}

	@Test
	void constructorRejectsNull() {
		assertThrows(NullPointerException.class, () -> new UserService(null));
	}
}