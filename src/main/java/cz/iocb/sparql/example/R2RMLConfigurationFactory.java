package cz.iocb.sparql.example;

import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import java.util.Hashtable;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.Name;
import javax.naming.NamingException;
import javax.naming.RefAddr;
import javax.naming.Reference;
import javax.naming.spi.ObjectFactory;
import javax.sql.DataSource;
import cz.iocb.sparql.engine.config.SparqlDatabaseConfiguration;
import cz.iocb.sparql.mapping.r2rml.R2RMLLoader;
import cz.iocb.sparql.mapping.r2rml.R2RMLParseException;



public class R2RMLConfigurationFactory implements ObjectFactory
{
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
            return base == null ? loader.load(service, datasource, stream)
                    : loader.load(service, datasource, stream, base);
        }
        catch(R2RMLParseException | IOException | SQLException e)
        {
            NamingException ne = new NamingException(e.getMessage());
            ne.initCause(e);
            throw ne;
        }
    }
}
