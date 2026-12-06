package cz.iocb.sparql.example;

import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import java.util.Enumeration;
import java.util.Hashtable;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.Name;
import javax.naming.NamingException;
import javax.naming.RefAddr;
import javax.naming.Reference;
import javax.naming.spi.ObjectFactory;
import javax.sql.DataSource;
import cz.iocb.sparql.engine.config.EngineSettings;
import cz.iocb.sparql.engine.config.ServiceSettings;
import cz.iocb.sparql.engine.config.SparqlDatabaseConfiguration;
import cz.iocb.sparql.mapping.r2rml.R2RMLLoader;
import cz.iocb.sparql.mapping.r2rml.R2RMLParseException;



/**
 * JNDI object factory of a configuration loaded from an R2RML mapping on the classpath. The resource names the data
 * source ({@code datasource}), the mapping ({@code source}) and optionally the service IRI ({@code service}) and the
 * base IRI of the generated IRIs ({@code base}); any other attribute sets an engine setting, like
 * {@code join-optimizer}.
 */
public class R2RMLConfigurationFactory implements ObjectFactory
{
    private static final String SERVICE_PREFIX = "service-";


    @Override
    public Object getObjectInstance(Object obj, Name name, Context context, Hashtable<?, ?> environment)
            throws NamingException
    {
        if(!(obj instanceof Reference))
            return null;

        Reference ref = (Reference) obj;
        RefAddr datasourceRef = ref.get("datasource");
        RefAddr serviceRef = ref.get("service");
        RefAddr sourceRef = ref.get("source");
        RefAddr baseRef = ref.get("base");

        if(datasourceRef == null || sourceRef == null)
            return null;

        Context env = (Context) (new InitialContext()).lookup("java:comp/env");
        DataSource datasource = (DataSource) env.lookup((String) datasourceRef.getContent());
        String service = serviceRef == null ? null : (String) serviceRef.getContent();
        String source = (String) sourceRef.getContent();
        String base = baseRef == null ? null : (String) baseRef.getContent();

        try(InputStream stream = R2RMLConfigurationFactory.class.getClassLoader().getResourceAsStream(source))
        {
            if(stream == null)
                throw new NamingException("mapping resource not found on the classpath: " + source);

            R2RMLLoader loader = new R2RMLLoader();
            SparqlDatabaseConfiguration config = base == null ? loader.load(service, datasource, stream)
                    : loader.load(service, datasource, stream, base);

            configure(config, ref);
            return config;
        }
        catch(R2RMLParseException | IOException | SQLException e)
        {
            NamingException ne = new NamingException(e.getMessage());
            ne.initCause(e);
            throw ne;
        }
    }


    /**
     * Applies the engine settings given by the other attributes of the resource, as the engine's own
     * {@code SparqlDatabaseConfigurationFactory} does: an attribute named by a setting of the engine sets it, and one
     * prefixed by {@code service-} sets the default of a setting of remote SERVICE calls.
     */
    private static void configure(SparqlDatabaseConfiguration config, Reference ref)
    {
        EngineSettings settings = config.getEngineSettings();
        ServiceSettings serviceSettings = config.getServiceSettings();

        for(Enumeration<RefAddr> all = ref.getAll(); all.hasMoreElements();)
        {
            RefAddr address = all.nextElement();
            String name = address.getType();

            if(!(address.getContent() instanceof String value))
                continue;

            String serviceName = name.startsWith(SERVICE_PREFIX) ? name.substring(SERVICE_PREFIX.length()) : null;

            if(EngineSettings.NAMES.contains(name))
                settings = settings.with(name, value);
            else if(serviceName != null && ServiceSettings.NAMES.contains(serviceName))
                serviceSettings = serviceSettings.with(serviceName, value);
        }

        config.setEngineSettings(settings);
        config.setServiceSettings(serviceSettings);
    }
}
