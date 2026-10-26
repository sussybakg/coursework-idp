package org.coursework.config;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.persistence.FetchType;
import jakarta.persistence.SchemaManagementAction;
import org.coursework.user.User;
import org.hibernate.SessionFactory;
import org.hibernate.jpa.HibernatePersistenceConfiguration;

public class HibernateConfiguration {
    private static SessionFactory sessionFactory = null;
    private static final Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();

    public static synchronized SessionFactory getSessionFactory() {
        if(sessionFactory != null){
            return sessionFactory;
        }
        final String jdbcUrl = dotenv.get("DB_URL");
        if (jdbcUrl == null) {
            throw new RuntimeException("Не задана переменная окружения DB_URL");
        }
        final String user = dotenv.get("DB_USERNAME");
        if (user == null) {
            throw new RuntimeException("Не задана переменная окружения DB_USERNAME");
        }
        final String pass = dotenv.get("DB_PASSWORD");
        if (pass == null) {
            throw new RuntimeException("Не задана переменная окружения DB_PASSWORD");
        }
        final boolean showSql = Boolean.parseBoolean(dotenv.get("SHOW_SQL", "false"));

        sessionFactory = new HibernatePersistenceConfiguration("IDP")
                        .defaultToOneFetchType(FetchType.LAZY)
                        .managedClasses(User.class)
                        .jdbcUrl(jdbcUrl)
                        .jdbcCredentials(user, pass)
                        .showSql(showSql, showSql, showSql)
                        .schemaManagementDatabaseAction(SchemaManagementAction.DROP_AND_CREATE)
                        .createEntityManagerFactory();
        return sessionFactory;
    }

    public static synchronized void closeSessionFactory() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }
}
