[INFO] Scanning for projects...
[INFO] 
[INFO] -----------------------< com.lab:lab-share-auth >-----------------------
[INFO] Building lab-share-auth 1.0.0
[INFO]   from pom.xml
[INFO] --------------------------------[ jar ]---------------------------------
[INFO] 
[INFO] >>> spring-boot:3.3.5:run (default-cli) > test-compile @ lab-share-auth >>>
[INFO] 
[INFO] --- resources:3.3.1:resources (default-resources) @ lab-share-auth ---
[INFO] Copying 1 resource from src\main\resources to target\classes
[INFO] Copying 3 resources from src\main\resources to target\classes
[INFO] 
[INFO] --- compiler:3.13.0:compile (default-compile) @ lab-share-auth ---
[INFO] Nothing to compile - all classes are up to date.
[INFO] 
[INFO] --- resources:3.3.1:testResources (default-testResources) @ lab-share-auth ---
[INFO] Copying 1 resource from src\test\resources to target\test-classes
[INFO] 
[INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ lab-share-auth ---
[INFO] Nothing to compile - all classes are up to date.
[INFO] 
[INFO] <<< spring-boot:3.3.5:run (default-cli) < test-compile @ lab-share-auth <<<
[INFO] 
[INFO] 
[INFO] --- spring-boot:3.3.5:run (default-cli) @ lab-share-auth ---
[INFO] Attaching agents: []

  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/

 :: Spring Boot ::                (v3.3.5)

2026-12-12T16:05:12.201+08:00  INFO 27684 --- [           main] com.lab.share.auth.LabShareApplication   : Starting LabShareApplication using Java 17.0.21 with PID 27684 (D:\BMAD-Team-Project\.idea\nfr-verification-20261212155954\project\backend\target\classes started by xsy in D:\BMAD-Team-Project\.idea\nfr-verification-20261212155954\project\backend)
2026-12-12T16:05:12.203+08:00  INFO 27684 --- [           main] com.lab.share.auth.LabShareApplication   : No active profile set, falling back to 1 default profile: "default"
2026-12-12T16:05:12.828+08:00  INFO 27684 --- [           main] .s.d.r.c.RepositoryConfigurationDelegate : Bootstrapping Spring Data JPA repositories in DEFAULT mode.
2026-12-12T16:05:12.890+08:00  INFO 27684 --- [           main] .s.d.r.c.RepositoryConfigurationDelegate : Finished Spring Data repository scanning in 55 ms. Found 2 JPA repository interfaces.
2026-12-12T16:05:13.533+08:00  INFO 27684 --- [           main] o.s.b.w.embedded.tomcat.TomcatWebServer  : Tomcat initialized with port 8080 (http)
2026-12-12T16:05:13.542+08:00  INFO 27684 --- [           main] o.apache.catalina.core.StandardService   : Starting service [Tomcat]
2026-12-12T16:05:13.542+08:00  INFO 27684 --- [           main] o.apache.catalina.core.StandardEngine    : Starting Servlet engine: [Apache Tomcat/10.1.31]
2026-12-12T16:05:13.610+08:00  INFO 27684 --- [           main] o.a.c.c.C.[Tomcat].[localhost].[/]       : Initializing Spring embedded WebApplicationContext
2026-12-12T16:05:13.610+08:00  INFO 27684 --- [           main] w.s.c.ServletWebServerApplicationContext : Root WebApplicationContext: initialization completed in 1368 ms
2026-12-12T16:05:13.785+08:00  INFO 27684 --- [           main] com.zaxxer.hikari.HikariDataSource       : HikariPool-1 - Starting...
2026-12-12T16:05:13.877+08:00  INFO 27684 --- [           main] com.zaxxer.hikari.pool.HikariPool        : HikariPool-1 - Added connection com.mysql.cj.jdbc.ConnectionImpl@7ceb6c45
2026-12-12T16:05:13.878+08:00  INFO 27684 --- [           main] com.zaxxer.hikari.HikariDataSource       : HikariPool-1 - Start completed.
2026-12-12T16:05:13.915+08:00  INFO 27684 --- [           main] org.flywaydb.core.FlywayExecutor         : Database: jdbc:mysql://127.0.0.1:13320/nfr_repro_20261212160507 (MySQL 8.4)
2026-12-12T16:05:13.926+08:00  WARN 27684 --- [           main] o.f.c.internal.database.base.Database    : Flyway upgrade recommended: MySQL 8.4 is newer than this version of Flyway and support has not been tested. The latest supported version of MySQL is 8.1.
2026-12-12T16:05:13.942+08:00  INFO 27684 --- [           main] o.f.c.i.s.JdbcTableSchemaHistory         : Schema history table `nfr_repro_20261212160507`.`flyway_schema_history` does not exist yet
2026-12-12T16:05:13.945+08:00  INFO 27684 --- [           main] o.f.core.internal.command.DbValidate     : Successfully validated 3 migrations (execution time 00:00.012s)
2026-12-12T16:05:13.962+08:00  INFO 27684 --- [           main] o.f.c.i.s.JdbcTableSchemaHistory         : Creating Schema History table `nfr_repro_20261212160507`.`flyway_schema_history` ...
2026-12-12T16:05:14.006+08:00  INFO 27684 --- [           main] o.f.core.internal.command.DbMigrate      : Current version of schema `nfr_repro_20261212160507`: << Empty Schema >>
2026-12-12T16:05:14.013+08:00  INFO 27684 --- [           main] o.f.core.internal.command.DbMigrate      : Migrating schema `nfr_repro_20261212160507` to version "1 - accounts and sessions"
2026-12-12T16:05:14.088+08:00  INFO 27684 --- [           main] o.f.core.internal.command.DbMigrate      : Migrating schema `nfr_repro_20261212160507` to version "2 - equipment and reservation occupation"
2026-12-12T16:05:14.163+08:00  INFO 27684 --- [           main] o.f.core.internal.command.DbMigrate      : Migrating schema `nfr_repro_20261212160507` to version "3 - usage records"
2026-12-12T16:05:14.193+08:00  INFO 27684 --- [           main] o.f.core.internal.command.DbMigrate      : Successfully applied 3 migrations to schema `nfr_repro_20261212160507`, now at version v3 (execution time 00:00.134s)
2026-12-12T16:05:14.243+08:00  INFO 27684 --- [           main] o.hibernate.jpa.internal.util.LogHelper  : HHH000204: Processing PersistenceUnitInfo [name: default]
2026-12-12T16:05:14.272+08:00  INFO 27684 --- [           main] org.hibernate.Version                    : HHH000412: Hibernate ORM core version 6.5.3.Final
2026-12-12T16:05:14.291+08:00  INFO 27684 --- [           main] o.h.c.internal.RegionFactoryInitiator    : HHH000026: Second-level cache disabled
2026-12-12T16:05:14.459+08:00  INFO 27684 --- [           main] o.s.o.j.p.SpringPersistenceUnitInfo      : No LoadTimeWeaver setup: ignoring JPA class transformer
2026-12-12T16:05:14.514+08:00  WARN 27684 --- [           main] org.hibernate.orm.incubating             : HHH90006001: Encountered incubating setting [hibernate.type.preferred_instant_jdbc_type].  See javadoc on corresponding `org.hibernate.cfg.AvailableSettings` constant for details.
2026-12-12T16:05:14.590+08:00  WARN 27684 --- [           main] org.hibernate.orm.incubating             : HHH90006001: Encountered incubating setting [hibernate.type.preferred_instant_jdbc_type].  See javadoc on corresponding `org.hibernate.cfg.AvailableSettings` constant for details.
2026-12-12T16:05:14.592+08:00  WARN 27684 --- [           main] org.hibernate.orm.incubating             : HHH90006001: Encountered incubating setting [hibernate.type.preferred_instant_jdbc_type].  See javadoc on corresponding `org.hibernate.cfg.AvailableSettings` constant for details.
2026-12-12T16:05:14.592+08:00  WARN 27684 --- [           main] org.hibernate.orm.incubating             : HHH90006001: Encountered incubating setting [hibernate.type.preferred_instant_jdbc_type].  See javadoc on corresponding `org.hibernate.cfg.AvailableSettings` constant for details.
2026-12-12T16:05:14.609+08:00  WARN 27684 --- [           main] org.hibernate.orm.incubating             : HHH90006001: Encountered incubating setting [hibernate.type.preferred_instant_jdbc_type].  See javadoc on corresponding `org.hibernate.cfg.AvailableSettings` constant for details.
2026-12-12T16:05:14.958+08:00  INFO 27684 --- [           main] o.h.e.t.j.p.i.JtaPlatformInitiator       : HHH000489: No JTA platform available (set 'hibernate.transaction.jta.platform' to enable JTA platform integration)
2026-12-12T16:05:14.978+08:00  INFO 27684 --- [           main] j.LocalContainerEntityManagerFactoryBean : Initialized JPA EntityManagerFactory for persistence unit 'default'
2026-12-12T16:05:15.145+08:00  INFO 27684 --- [           main] o.s.d.j.r.query.QueryEnhancerFactory     : Hibernate is in classpath; If applicable, HQL parser will be used.
2026-12-12T16:05:16.005+08:00  INFO 27684 --- [           main] o.s.b.w.embedded.tomcat.TomcatWebServer  : Tomcat started on port 8080 (http) with context path '/'
2026-12-12T16:05:16.011+08:00  INFO 27684 --- [           main] com.lab.share.auth.LabShareApplication   : Started LabShareApplication in 4.096 seconds (process running for 4.491)
2026-12-12T16:05:23.817+08:00  INFO 27684 --- [nio-8080-exec-3] o.a.c.c.C.[Tomcat].[localhost].[/]       : Initializing Spring DispatcherServlet 'dispatcherServlet'
2026-12-12T16:05:23.817+08:00  INFO 27684 --- [nio-8080-exec-3] o.s.web.servlet.DispatcherServlet        : Initializing Servlet 'dispatcherServlet'
2026-12-12T16:05:23.818+08:00  INFO 27684 --- [nio-8080-exec-3] o.s.web.servlet.DispatcherServlet        : Completed initialization in 1 ms
