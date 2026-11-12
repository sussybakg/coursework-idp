package org.coursework.model.entity.lock;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "system_locks")
public class SystemLock {
	@Id
	private long id;

	protected SystemLock() {
	}

	public SystemLock(long id) {
		this.id = id;
	}
}
