package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
class CreatedByMigrationTest {

    private static final String POSTGRES_IMAGE = "docker.io/library/postgres:18";
    private static final String POSTGRES_COMPATIBLE_NAME = "postgres";
    private static final String CHANGELOG = "db/changelog/db.changelog-master.yaml";
    private static final int CHANGESETS_BEFORE_CREATED_BY = 3;
    private static final String LEGACY_LOGIN = "legacy";
    private static final UUID LEGACY_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID NEW_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final String DROP_SCHEMA = "drop schema public cascade; create schema public";
    private static final String INSERT_WITHOUT_CREATED_BY = """
            insert into credit_application (id, company_name, tax_id, amount, currency, term_months, status, created_at)
            values (?, 'Acme', '1234567890', 1000.00, 'PLN', 12, 'SUBMITTED', now())""";
    private static final String INSERT_WITH_CREATED_BY = """
            insert into credit_application (id, company_name, tax_id, amount, currency, term_months, status, created_at, created_by)
            values (?, 'Acme', '1234567890', 1000.00, 'PLN', 12, 'SUBMITTED', now(), ?)""";
    private static final String SELECT_CREATED_BY = "select created_by from credit_application where id = ?";

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse(POSTGRES_IMAGE).asCompatibleSubstituteFor(POSTGRES_COMPATIBLE_NAME));

    private Connection connection;

    @BeforeEach
    void resetSchema() throws Exception {
        connection = openConnection();
        connection.setAutoCommit(true);
        connection.createStatement().execute(DROP_SCHEMA);
    }

    @AfterEach
    void closeConnection() throws SQLException {
        connection.close();
    }

    @Test
    void existingRowsGetLegacyCreatedBy() throws Exception {
        migrate(CHANGESETS_BEFORE_CREATED_BY);
        insert(INSERT_WITHOUT_CREATED_BY, LEGACY_ID);

        migrateToLatest();

        assertThat(createdBy(LEGACY_ID)).isEqualTo(LEGACY_LOGIN);
    }

    @Test
    void newRowsMustProvideCreatedBy() throws Exception {
        migrate(CHANGESETS_BEFORE_CREATED_BY);
        migrateToLatest();

        assertThatThrownBy(() -> insert(INSERT_WITHOUT_CREATED_BY, NEW_ID))
                .isInstanceOf(SQLException.class)
                .hasMessageContaining("created_by");
    }

    @Test
    void newRowsKeepTheGivenCreatedBy() throws Exception {
        migrateToLatest();

        try (PreparedStatement statement = connection.prepareStatement(INSERT_WITH_CREATED_BY)) {
            statement.setObject(1, NEW_ID);
            statement.setString(2, "analyst");
            statement.executeUpdate();
        }

        assertThat(createdBy(NEW_ID)).isEqualTo("analyst");
    }

    private void migrate(int changeSets) throws Exception {
        try (Connection own = openConnection()) {
            liquibase(own).update(changeSets, "");
        }
    }

    private void migrateToLatest() throws Exception {
        try (Connection own = openConnection()) {
            liquibase(own).update("");
        }
    }

    private Liquibase liquibase(Connection own) throws Exception {
        Database database = DatabaseFactory.getInstance()
                .findCorrectDatabaseImplementation(new JdbcConnection(own));
        return new Liquibase(CHANGELOG, new ClassLoaderResourceAccessor(), database);
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private void insert(String sql, UUID id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            statement.executeUpdate();
        }
    }

    private String createdBy(UUID id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_CREATED_BY)) {
            statement.setObject(1, id);
            ResultSet result = statement.executeQuery();
            result.next();
            return result.getString(1);
        }
    }
}
