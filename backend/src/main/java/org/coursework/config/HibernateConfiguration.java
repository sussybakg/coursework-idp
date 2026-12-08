package org.coursework.config;

import org.coursework.model.entity.audit.AuditLog;
import org.coursework.model.entity.document.Document;
import org.coursework.model.entity.document.DocumentText;
import org.coursework.model.entity.document.DocumentTypeEntity;
import org.coursework.model.entity.document.ExtractedFieldEntity;
import org.coursework.model.entity.document.Report;
import org.coursework.model.entity.lock.SystemLock;
import org.coursework.model.entity.settings.OcrSettingsEntity;
import org.coursework.model.entity.user.RoleEntity;
import org.coursework.model.entity.user.User;
import org.hibernate.SessionFactory;
import org.hibernate.jpa.HibernatePersistenceConfiguration;
import org.hibernate.tool.schema.Action;

public final class HibernateConfiguration {
	private HibernateConfiguration() {
	}

	private static final class Holder {
		private static final SessionFactory INSTANCE = create(ServerConfig.get());
	}

	public static SessionFactory get() {
		return Holder.INSTANCE;
	}

	private static SessionFactory create(ServerConfig serverConfig) {
		return new HibernatePersistenceConfiguration("IDP")
		    .managedClasses(User.class, RoleEntity.class, Document.class, DocumentTypeEntity.class, DocumentText.class, ExtractedFieldEntity.class,
		        Report.class, AuditLog.class, SystemLock.class, OcrSettingsEntity.class)
		    .jdbcUrl(serverConfig.dbUrl()).jdbcCredentials(serverConfig.dbUsername(), serverConfig.dbPassword()).showSql(serverConfig.showSql(), true, false)
		    .schemaToolingAction(Action.UPDATE).createEntityManagerFactory();
    }
}
