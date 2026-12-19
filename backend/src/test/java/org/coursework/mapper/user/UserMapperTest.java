package org.coursework.mapper.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;

import org.coursework.model.dto.user.UserDTO;
import org.coursework.model.entity.user.RoleEntity;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.user.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Маппинг User/RoleEntity -> UserDTO")
class UserMapperTest {

	private static User user(long id, String username, Role role) {
		RoleEntity roleEntity = new RoleEntity(role.name(), role.name(), Set.of());
		User user = new User(username, "hash", roleEntity);
		try {
			var field = User.class.getDeclaredField("id");
			field.setAccessible(true);
			field.setLong(user, id);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
		return user;
	}

	@Test
	@DisplayName("Все поля переносятся в DTO")
	void allFields() {
		User user = user(42, "alice", Role.ADMIN);
		UserDTO dto = UserMapper.toDto(user);
		assertEquals(42L, dto.id());
		assertEquals("alice", dto.username());
		assertEquals("ADMIN", dto.role());
	}

	@Test
	@DisplayName("Роль берётся из roleEntity.code")
	void roleFromCode() {
		User user = user(1, "bob", Role.ANALYST);
		assertEquals("ANALYST", UserMapper.toDto(user).role());
	}

	@Test
	@DisplayName("Principal.from совпадает по полям")
	void principalFrom() {
		User user = user(7, "carol", Role.GUEST);
		var p = org.coursework.model.dto.user.Principal.from(user);
		assertEquals(7L, p.id());
		assertEquals("carol", p.username());
		assertEquals(Role.GUEST, p.role());
	}

	@Test
	@DisplayName("User.getRole() падает, если code не из enum")
	void badCodeFails() {
		RoleEntity bad = new RoleEntity("NOT_A_ROLE", "x", Set.of());
		User user = new User("u", "h", bad);
		assertThrows(IllegalArgumentException.class, user::getRole);
	}
}
