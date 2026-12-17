import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.UUID;

public class TiDbJdbcProbe {
    public static void main(String[] args) throws Exception {
        boolean checkEmpty = args.length == 1 && "--check-empty".equals(args[0]);
        if (args.length != 0 && !checkEmpty) {
            throw new IllegalArgumentException("Uso: TiDbJdbcProbe.java [--check-empty]");
        }
        String url = required("DB_URL");
        if (!url.matches("jdbc:mysql://[a-zA-Z0-9.-]+:[0-9]+/[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("DB_URL deve conter apenas host, porta e banco.");
        }

        Properties settings = new Properties();
        settings.setProperty("user", required("DB_USERNAME"));
        settings.setProperty("password", required("DB_PASSWORD"));
        settings.setProperty("sslMode", "VERIFY_IDENTITY");
        settings.setProperty("fallbackToSystemTrustStore", "false");
        settings.setProperty("connectTimeout", "10000");
        settings.setProperty("socketTimeout", "10000");

        Path caFile = Path.of(required("DB_TLS_CA_FILE"));
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        trustStore.load(null, null);
        try (InputStream pem = Files.newInputStream(caFile)) {
            trustStore.setCertificateEntry("tidb-root",
                    CertificateFactory.getInstance("X.509").generateCertificate(pem));
        }

        String password = UUID.randomUUID().toString();
        Path trustStoreFile = Files.createTempFile("tidb-jdbc-", ".p12");
        int exitCode = 0;
        try {
            try (var output = Files.newOutputStream(trustStoreFile)) {
                trustStore.store(output, password.toCharArray());
            }
            settings.setProperty("trustCertificateKeyStoreUrl", trustStoreFile.toUri().toString());
            settings.setProperty("trustCertificateKeyStoreType", "PKCS12");
            settings.setProperty("trustCertificateKeyStorePassword", password);

            try (var connection = DriverManager.getConnection(url, settings);
                 var statement = connection.createStatement()) {
                try (var result = statement.executeQuery("SELECT DATABASE(), VERSION()")) {
                    if (!result.next()) {
                        throw new IllegalStateException("O TiDB não retornou o banco e a versão.");
                    }
                    System.out.printf("Banco = %s%nVersão = %s%n", result.getString(1), result.getString(2));
                }
                try (var result = statement.executeQuery("SHOW SESSION STATUS LIKE 'Ssl_cipher'")) {
                    if (!result.next() || result.getString(2) == null || result.getString(2).isBlank()) {
                        throw new IllegalStateException("O TiDB não informou uma cifra TLS ativa.");
                    }
                    System.out.printf("TLS = VERIFY_IDENTITY%nSsl_cipher = %s%n", result.getString(2));
                }
                if (checkEmpty) {
                    try (var objects = statement.executeQuery("""
                            SELECT TABLE_NAME, TABLE_TYPE
                            FROM information_schema.TABLES
                            WHERE TABLE_SCHEMA = DATABASE()
                            ORDER BY TABLE_NAME
                            """)) {
                        if (objects.next()) {
                            System.err.println("O esquema contém tabelas ou views:");
                            do {
                                System.err.printf("%s (%s)%n", objects.getString(1), objects.getString(2));
                            } while (objects.next());
                            exitCode = 2;
                        } else {
                            System.out.println("Nenhuma tabela ou view visível neste esquema.");
                        }
                    }
                }
            }
        } catch (SQLException e) {
            // A mensagem do servidor pode incluir o usuário. Exiba somente o estado e o código.
            System.err.printf("Falha JDBC (SQLState=%s, código=%d).%n", e.getSQLState(), e.getErrorCode());
            for (Throwable cause = e.getCause(); cause != null; cause = cause.getCause()) {
                if (cause instanceof javax.net.ssl.SSLException) {
                    System.err.println("Falha na negociação TLS ou na validação do certificado.");
                    break;
                }
            }
            exitCode = 1;
        } finally {
            Files.deleteIfExists(trustStoreFile);
        }
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Defina a variável de ambiente " + name + ".");
        }
        return value;
    }
}
