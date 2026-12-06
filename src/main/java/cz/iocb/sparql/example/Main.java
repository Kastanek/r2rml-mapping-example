package cz.iocb.sparql.example;

import java.io.File;
import java.nio.file.Paths;
import org.apache.catalina.Wrapper;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.ContextResource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.utility.DockerImageName;



public class Main
{
    public static void main(String[] args) throws Exception
    {
        String dockerPath = "src/main/resources/docker";
        String imageName = new ImageFromDockerfile("sparql-example").withFileFromPath(".", Paths.get(dockerPath)).get();
        DockerImageName image = DockerImageName.parse(imageName).asCompatibleSubstituteFor("postgres");

        @SuppressWarnings("resource")
        PostgreSQLContainer<?> container = new PostgreSQLContainer<>(image);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try
            {
                container.stop();
            }
            catch(Throwable ignored)
            {
            }
        }));

        container.start();

        System.out.println("container started");

        Tomcat tomcat = new Tomcat();
        tomcat.enableNaming();
        int port = Integer.getInteger("port", 8080);
        tomcat.setPort(port);
        tomcat.getConnector();

        File base = new File("target/tomcat");
        base.mkdirs();


        ContextResource datasource = new ContextResource();
        datasource.setName("jdbc");
        datasource.setAuth("Container");
        datasource.setType("javax.sql.DataSource");
        datasource.setScope("Sharable");
        datasource.setCloseMethod("close");
        datasource.setProperty("driverClassName", "org.postgresql.Driver");
        datasource.setProperty("url", container.getJdbcUrl());
        datasource.setProperty("username", container.getUsername());
        datasource.setProperty("password", container.getPassword());
        datasource.setProperty("factory", "org.apache.tomcat.jdbc.pool.DataSourceFactory");

        ContextResource config1 = new ContextResource();
        config1.setName("config-example1");
        config1.setAuth("Container");
        config1.setType("cz.iocb.sparql.engine.config.SparqlDatabaseConfiguration");
        config1.setSingleton(true);
        config1.setProperty("factory", "cz.iocb.sparql.example.R2RMLConfigurationFactory");
        config1.setProperty("datasource", "jdbc");
        config1.setProperty("source", "example1.ttl");

        ContextResource config2 = new ContextResource();
        config2.setName("config-example2");
        config2.setAuth("Container");
        config2.setType("cz.iocb.sparql.engine.config.SparqlDatabaseConfiguration");
        config2.setSingleton(true);
        config2.setProperty("factory", "cz.iocb.sparql.example.R2RMLConfigurationFactory");
        config2.setProperty("datasource", "jdbc");
        config2.setProperty("source", "example2.ttl");

        ContextResource config3 = new ContextResource();
        config3.setName("config-example3");
        config3.setAuth("Container");
        config3.setType("cz.iocb.sparql.engine.config.SparqlDatabaseConfiguration");
        config3.setSingleton(true);
        config3.setProperty("factory", "cz.iocb.sparql.example.R2RMLConfigurationFactory");
        config3.setProperty("datasource", "jdbc");
        config3.setProperty("source", "example3.ttl");
        config3.setProperty("base", "http://data.example.com/book/");

        StandardContext context = (StandardContext) tomcat.addContext("", base.getAbsolutePath());
        context.setParentClassLoader(Main.class.getClassLoader());
        context.setSessionTimeout(30);
        context.setParentClassLoader(Main.class.getClassLoader());
        context.getNamingResources().addResource(datasource);
        context.getNamingResources().addResource(config1);
        context.getNamingResources().addResource(config2);
        context.getNamingResources().addResource(config3);

        Wrapper servlet1 = context.createWrapper();
        servlet1.setName("servlet-example1");
        servlet1.addInitParameter("resource", "config-example1");
        servlet1.addInitParameter("fetch-size", "0");
        servlet1.setServletClass("cz.iocb.sparql.endpoint.EndpointServlet");
        servlet1.setLoadOnStartup(1);
        servlet1.setOverridable(true);
        servlet1.setParentClassLoader(Main.class.getClassLoader());

        Wrapper servlet2 = context.createWrapper();
        servlet2.setName("servlet-example2");
        servlet2.addInitParameter("resource", "config-example2");
        servlet2.addInitParameter("fetch-size", "0");
        servlet2.setServletClass("cz.iocb.sparql.endpoint.EndpointServlet");
        servlet2.setLoadOnStartup(1);
        servlet2.setOverridable(true);
        servlet2.setParentClassLoader(Main.class.getClassLoader());

        Wrapper servlet3 = context.createWrapper();
        servlet3.setName("servlet-example3");
        servlet3.addInitParameter("resource", "config-example3");
        servlet3.addInitParameter("fetch-size", "0");
        servlet3.setServletClass("cz.iocb.sparql.endpoint.EndpointServlet");
        servlet3.setLoadOnStartup(1);
        servlet3.setOverridable(true);
        servlet3.setParentClassLoader(Main.class.getClassLoader());

        context.addChild(servlet1);
        context.addServletMappingDecoded("/example1", "servlet-example1");

        context.addChild(servlet2);
        context.addServletMappingDecoded("/example2", "servlet-example2");

        context.addChild(servlet3);
        context.addServletMappingDecoded("/example3", "servlet-example3");

        tomcat.start();

        System.out.println("http://localhost:" + port + "/example1");
        System.out.println("http://localhost:" + port + "/example2");
        System.out.println("http://localhost:" + port + "/example3");

        tomcat.getServer().await();
    }
}
