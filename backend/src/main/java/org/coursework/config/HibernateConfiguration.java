package org.coursework.config;

import org.coursework.document.entity.Document;
import org.coursework.user.entity.User;
import org.hibernate.SessionFactory;
import org.hibernate.jpa.HibernatePersistenceConfiguration;
import org.hibernate.tool.schema.Action;

public class HibernateConfiguration {
    private static SessionFactory INSTANCE;

    public static synchronized SessionFactory create(ServerConfig serverConfig) {
        if(INSTANCE != null){
            return INSTANCE;
        }

        INSTANCE = new HibernatePersistenceConfiguration("IDP")
                .managedClasses(User.class, Document.class)
                .jdbcUrl(serverConfig.getDbUrl())
                .jdbcCredentials(
                        serverConfig.getDbUsername(),
                        serverConfig.getDbPassword()
                )
                .showSql(serverConfig.isShowSql(), true, false)
                .schemaToolingAction(Action.UPDATE)
                .createEntityManagerFactory();

        return INSTANCE;
    }
}
